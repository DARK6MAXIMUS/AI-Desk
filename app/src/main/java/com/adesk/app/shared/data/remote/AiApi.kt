package com.adesk.app.shared.data.remote

import com.adesk.app.core.network.createHttpClient
import com.adesk.app.shared.data.remote.dto.ChatMessageDto
import com.adesk.app.shared.data.remote.dto.ChatRequestDto
import com.adesk.app.shared.data.remote.dto.ChatResponseDto
import com.adesk.app.shared.data.remote.dto.ChatStreamChunkDto
import com.adesk.app.shared.data.remote.dto.ModelsResponseDto
import com.adesk.app.shared.data.remote.dto.UsageDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.io.IOException
import java.net.SocketTimeoutException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface StreamEvent {
    data class Delta(val text: String) : StreamEvent
    data class Done(val usage: UsageDto?, val model: String?) : StreamEvent
}

/**
 * Сеть: OpenAI-совместимые прокси.
 * Полный ответ: ретраи max 2 (2с/6с), 429 уважает Retry-After.
 * Поток: без ретраев — частичный текст нельзя дублировать.
 */
class AiApi(
    private val json: Json,
    private val client: OkHttpClient = createHttpClient()
) {
    suspend fun fetchModels(baseUrl: String, apiKey: String): Result<List<String>> =
        withContext(Dispatchers.IO) {
            try {
                val models = withRetry {
                    val request = Request.Builder()
                        .url(endpoint(baseUrl, "models"))
                        .header("Authorization", "Bearer $apiKey")
                        .get()
                        .build()
                    client.newCall(request).await().use { response ->
                        if (!response.isSuccessful) throw httpError(response)
                        val body = response.body?.string().orEmpty()
                        json.decodeFromString(ModelsResponseDto.serializer(), body)
                            .data.map { it.id }.sorted()
                    }
                }
                Result.success(models)
            } catch (c: CancellationException) {
                throw c
            } catch (t: Exception) {
                Result.failure(mapError(t))
            }
        }

    suspend fun chatCompletion(
        baseUrl: String,
        apiKey: String,
        model: String,
        messages: List<ChatMessageDto>,
        temperature: Double,
        maxTokens: Int?
    ): Result<ChatResponseDto> = withContext(Dispatchers.IO) {
        try {
            val dto = ChatRequestDto(model, messages, temperature, maxTokens, stream = false)
            val requestBody = json.encodeToString(ChatRequestDto.serializer(), dto).toRequestBody(JSON_MEDIA)
            val parsed = withRetry {
                val request = Request.Builder()
                    .url(endpoint(baseUrl, "chat/completions"))
                    .header("Authorization", "Bearer $apiKey")
                    .post(requestBody)
                    .build()
                client.newCall(request).await().use { response ->
                    if (!response.isSuccessful) throw httpError(response)
                    val text = response.body?.string().orEmpty()
                    val result = json.decodeFromString(ChatResponseDto.serializer(), text)
                    if (result.choices.isEmpty()) throw ApiError(response.code, "Сервис ИИ вернул пустой ответ. Попробуйте ещё раз.")
                    result
                }
            }
            Result.success(parsed)
        } catch (c: CancellationException) {
            throw c
        } catch (t: Exception) {
            Result.failure(mapError(t))
        }
    }

    fun chatCompletionStream(
        baseUrl: String,
        apiKey: String,
        model: String,
        messages: List<ChatMessageDto>,
        temperature: Double,
        maxTokens: Int?
    ): Flow<StreamEvent> = callbackFlow {
        val dto = ChatRequestDto(model, messages, temperature, maxTokens, stream = true)
        val body = json.encodeToString(ChatRequestDto.serializer(), dto).toRequestBody(JSON_MEDIA)
        val request = Request.Builder()
            .url(endpoint(baseUrl, "chat/completions"))
            .header("Authorization", "Bearer $apiKey")
            .post(body)
            .build()

        var lastUsage: UsageDto? = null
        var lastModel: String? = null

        val listener = object : EventSourceListener() {
            override fun onOpen(eventSource: EventSource, response: Response) {
                if (!response.isSuccessful) {
                    close(httpError(response))
                    eventSource.cancel()
                }
            }

            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                if (data == "[DONE]") {
                    trySend(StreamEvent.Done(lastUsage, lastModel))
                    close()
                    eventSource.cancel()
                    return
                }
                val chunk = try {
                    json.decodeFromString(ChatStreamChunkDto.serializer(), data)
                } catch (e: SerializationException) {
                    null
                }
                if (chunk != null) {
                    chunk.usage?.let { lastUsage = it }
                    chunk.model?.let { lastModel = it }
                    val delta = chunk.choices.firstOrNull()?.delta?.content
                    if (!delta.isNullOrEmpty()) trySend(StreamEvent.Delta(delta))
                }
            }

            override fun onClosed(eventSource: EventSource) {
                trySend(StreamEvent.Done(lastUsage, lastModel))
                close()
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                val err = when {
                    response != null -> httpError(response)
                    t is Exception -> mapError(t)
                    else -> ApiError(null, "Сбой потока ответа")
                }
                close(err)
            }
        }

        val eventSource = EventSources.createFactory(client).newEventSource(request, listener)
        awaitClose { eventSource.cancel() }
    }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { runCatching { cancel() } }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                cont.resume(response) { _, _, _ -> response.close() }
            }
        })
    }

    private suspend fun <T> withRetry(block: suspend () -> T): T {
        var attempt = 0
        var pauseMs = 2000L
        while (true) {
            try {
                return block()
            } catch (c: CancellationException) {
                throw c
            } catch (e: ApiError) {
                if (e.httpCode == 429 && attempt < 2) {
                    attempt++
                    delay((e.retryAfterSeconds?.times(1000L) ?: pauseMs).coerceAtMost(30_000L))
                    pauseMs = 6000L
                    continue
                }
                throw e
            } catch (e: IOException) {
                if (attempt < 2) {
                    attempt++
                    delay(pauseMs)
                    pauseMs = 6000L
                    continue
                }
                throw e
            }
        }
    }

    private fun httpError(response: Response): ApiError {
        val retryAfter = response.header("Retry-After")?.toIntOrNull()
        return ApiError(response.code, httpMessage(response.code), retryAfter)
    }

    private fun endpoint(baseUrl: String, path: String): String =
        baseUrl.trimEnd('/') + "/" + path

    private fun mapError(t: Exception): ApiError = when (t) {
        is ApiError -> t
        is SocketTimeoutException -> ApiError(null, "Сервис ИИ не ответил вовремя. Проверьте интернет и попробуйте ещё раз.")
        is IOException -> ApiError(null, "Нет связи с сервисом ИИ. Проверьте интернет и адрес сервиса.")
        is SerializationException -> ApiError(null, "Сервис ИИ вернул непонятный ответ. Проверьте адрес сервиса.")
        else -> ApiError(null, "Что-то пошло не так. Попробуйте ещё раз.")
    }

    private fun httpMessage(code: Int): String = when (code) {
        401 -> "Ключ доступа не подошёл. Проверьте его в разделе «Сервисы ИИ»."
        403 -> "Доступ запрещён. Проверьте права ключа доступа."
        404 -> "Адрес сервиса или модель не найдены. Проверьте их в настройках чата."
        429 -> "Слишком много запросов. Подождите немного и повторите."
        in 500..599 -> "Сервис ИИ временно недоступен. Попробуйте позже."
        else -> "Ошибка сервиса (код $code)."
    }

    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}
