package com.adesk.app.shared.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.adesk.app.BuildConfig
import com.adesk.app.core.util.AppLogger
import com.adesk.app.shared.data.remote.dto.UpdateManifestDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * OTA-обновления: манифест по BuildConfig.UPDATE_MANIFEST_URL,
 * скачивание APK в cacheDir/updates и установка через FileProvider.
 */
class UpdateRepository(
    private val context: Context,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
    baseClient: OkHttpClient? = null
) {
    private val client = (baseClient?.newBuilder() ?: OkHttpClient.Builder())
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow(UpdateState())
    val state: StateFlow<UpdateState> = _state

    suspend fun checkForUpdate() {
        if (_state.value.checking || _state.value.downloading) return
        val url = BuildConfig.UPDATE_MANIFEST_URL.trim()
        if (url.isBlank()) {
            _state.update {
                it.copy(
                    checking = false,
                    available = null,
                    error = "Сервер обновлений не настроен. Укажите UPDATE_MANIFEST_URL при сборке приложения.",
                    notConfigured = true,
                    lastCheckedAt = System.currentTimeMillis()
                )
            }
            return
        }
        if (!isAllowedUrl(url)) {
            _state.update {
                it.copy(
                    checking = false,
                    available = null,
                    error = "Адрес манифеста обновлений должен начинаться с https://.",
                    notConfigured = false,
                    lastCheckedAt = System.currentTimeMillis()
                )
            }
            return
        }
        _state.update { it.copy(checking = true, error = null, notConfigured = false) }
        try {
            val manifest = withContext(Dispatchers.IO) {
                val request = Request.Builder().url(url).get().build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                    val body = response.body?.string().orEmpty()
                    json.decodeFromString(UpdateManifestDto.serializer(), body)
                }
            }
            val available = if (manifest.versionCode > BuildConfig.VERSION_CODE) {
                UpdateInfo(
                    versionName = manifest.versionName.ifBlank { "новая версия" },
                    versionCode = manifest.versionCode,
                    apkUrl = manifest.apkUrl,
                    releaseNotes = manifest.releaseNotes,
                    publishedAt = manifest.publishedAt,
                    sha256 = manifest.sha256.trim().lowercase()
                )
            } else {
                null
            }
            _state.update {
                it.copy(
                    checking = false,
                    available = available,
                    downloadedFile = null,
                    downloadProgress = 0f,
                    error = null,
                    lastCheckedAt = System.currentTimeMillis()
                )
            }
            AppLogger.info("OTA", "Проверка завершена: доступно=${available?.versionName ?: "нет"}")
        } catch (c: CancellationException) {
            throw c
        } catch (t: Exception) {
            AppLogger.error("OTA", "Ошибка проверки обновлений", t)
            _state.update {
                it.copy(checking = false, error = mapError(t), lastCheckedAt = System.currentTimeMillis())
            }
        }
    }

    suspend fun downloadUpdate() {
        val info = _state.value.available ?: return
        if (_state.value.downloading) return
        val url = info.apkUrl.trim()
        if (!isAllowedUrl(url)) {
            _state.update { it.copy(error = "В манифесте обновления не указан https-адрес APK.") }
            return
        }
        _state.update { it.copy(downloading = true, downloadProgress = 0f, error = null) }
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val out = File(dir, "aidesk-${info.versionCode}.apk")
        try {
            withContext(Dispatchers.IO) {
                val request = Request.Builder().url(url).get().build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                    val body = response.body ?: throw IOException("Пустой ответ")
                    val total = body.contentLength()
                    var lastPercent = -1
                    body.byteStream().use { input ->
                        FileOutputStream(out).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var readTotal = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                readTotal += read
                                if (total > 0) {
                                    val percent = ((readTotal * 100) / total).toInt()
                                    if (percent != lastPercent) {
                                        lastPercent = percent
                                        _state.update { it.copy(downloadProgress = (percent / 100f).coerceIn(0f, 1f)) }
                                    }
                                }
                            }
                        }
                    }
                    if (total > 0 && out.length() != total) throw IOException("Файл скачан не полностью")
                }
            }
            val actualSha = sha256Of(out)
            if (info.sha256.isNotBlank()) {
                if (!actualSha.equals(info.sha256, ignoreCase = true)) {
                    out.delete()
                    throw IOException("Контрольная сумма APK не совпадает с манифестом")
                }
            } else if (!BuildConfig.DEBUG) {
                out.delete()
                throw IOException("В манифесте обновления нет SHA-256")
            }
            _state.update { it.copy(downloading = false, downloadedFile = out, downloadProgress = 1f) }
            AppLogger.info("OTA", "Обновление ${info.versionName} скачано")
        } catch (c: CancellationException) {
            out.delete()
            throw c
        } catch (t: Exception) {
            AppLogger.error("OTA", "Ошибка скачивания обновления", t)
            out.delete()
            _state.update { it.copy(downloading = false, error = mapError(t)) }
        }
    }

    fun installDownloaded(): Result<Unit> {
        val file = _state.value.downloadedFile
            ?: return Result.failure(IllegalStateException("Обновление ещё не скачано"))
        if (!file.exists()) {
            return Result.failure(IllegalStateException("Файл обновления не найден. Скачайте его заново."))
        }
        if (!verifyApkSignature(file)) {
            return Result.failure(
                IllegalStateException("Подпись APK не совпадает с установленным приложением. Установка отменена.")
            )
        }
        if (!context.packageManager.canRequestPackageInstalls()) {
            return try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                Result.failure(IllegalStateException("Разрешите установку из этого приложения и нажмите «Установить» ещё раз."))
            } catch (t: Exception) {
                Result.failure(IllegalStateException("Не удалось открыть разрешение на установку."))
            }
        }
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            Result.success(Unit)
        } catch (t: Exception) {
            Result.failure(IllegalStateException("Не удалось запустить установку обновления."))
        }
    }

    private fun sha256Of(file: File): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    @Suppress("DEPRECATION")
    private fun verifyApkSignature(file: File): Boolean = runCatching {
        val pm = context.packageManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val flags = android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
            val archive = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: return false
            if (archive.packageName != context.packageName) return false
            val installed = pm.getPackageInfo(context.packageName, flags)
            val archiveDigests = signingDigests(archive.signingInfo)
            val installedDigests = signingDigests(installed.signingInfo)
            archiveDigests.isNotEmpty() && archiveDigests.all { it in installedDigests }
        } else {
            val flags = android.content.pm.PackageManager.GET_SIGNATURES
            val archive = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: return false
            if (archive.packageName != context.packageName) return false
            val installed = pm.getPackageInfo(context.packageName, flags)
            val archiveDigests = archive.signatures?.map { digestHex(it.toByteArray()) }?.toSet().orEmpty()
            val installedDigests = installed.signatures?.map { digestHex(it.toByteArray()) }?.toSet().orEmpty()
            archiveDigests.isNotEmpty() && archiveDigests.all { it in installedDigests }
        }
    }.getOrDefault(false)

    @androidx.annotation.RequiresApi(android.os.Build.VERSION_CODES.P)
    private fun signingDigests(info: android.content.pm.SigningInfo?): Set<String> {
        if (info == null) return emptySet()
        val signers = info.apkContentsSigners?.toList()
            ?: info.signingCertificateHistory?.toList()
            ?: emptyList()
        return signers.map { digestHex(it.toByteArray()) }.toSet()
    }

    private fun digestHex(bytes: ByteArray): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun isAllowedUrl(url: String): Boolean =
        url.startsWith("https://") || (BuildConfig.DEBUG && url.startsWith("http://"))

    private fun mapError(t: Exception): String = when (t) {
        is IllegalArgumentException -> "Адрес сервера обновлений указан неверно."
        is SerializationException -> "Сервер обновлений вернул непонятный ответ."
        is IOException -> {
            val msg = t.message.orEmpty()
            if (msg.startsWith("HTTP ")) {
                "Сервер обновлений ответил ошибкой ($msg)."
            } else {
                "Нет связи с сервером обновлений. Проверьте интернет и повторите."
            }
        }
        else -> "Не удалось проверить обновления. Попробуйте ещё раз."
    }
}
