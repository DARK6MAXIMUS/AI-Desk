package com.adesk.app.shared.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Фон чата: ImageDecoder (всеядный, HEIC/PNG/WebP), для Android 8-9 — BitmapFactory.
 * Центральный кроп под экран + даунсемпл. Хранение в приватной папке.
 */
class BackgroundStore(private val context: Context) {

    suspend fun importAndCrop(chatId: Long, source: Uri, screenW: Int, screenH: Int): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                require(screenW > 0 && screenH > 0) { "Не удалось определить размер экрана" }
                val bitmap = decode(source, screenW, screenH)
                    ?: error("Не удалось открыть картинку. Выберите другое изображение.")

                var cropped: Bitmap? = null
                var scaled: Bitmap? = null
                try {
                    val targetAspect = screenW.toFloat() / screenH
                    val srcAspect = bitmap.width.toFloat() / bitmap.height
                    val cropW: Int
                    val cropH: Int
                    if (srcAspect > targetAspect) {
                        cropH = bitmap.height
                        cropW = (cropH * targetAspect).toInt().coerceAtLeast(1)
                    } else {
                        cropW = bitmap.width
                        cropH = (cropW / targetAspect).toInt().coerceAtLeast(1)
                    }
                    val x = ((bitmap.width - cropW) / 2).coerceAtLeast(0)
                    val y = ((bitmap.height - cropH) / 2).coerceAtLeast(0)
                    cropped = Bitmap.createBitmap(bitmap, x, y, cropW.coerceAtMost(bitmap.width), cropH.coerceAtMost(bitmap.height))
                    scaled = Bitmap.createScaledBitmap(cropped, screenW, screenH, true)

                    val dir = File(context.filesDir, "backgrounds").apply { mkdirs() }
                    val out = File(dir, "chat_${chatId}_${System.currentTimeMillis()}.jpg")
                    val outBitmap = scaled ?: error("Не удалось подготовить картинку. Попробуйте другую.")
                    FileOutputStream(out).use { outBitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                    Result.success(out.absolutePath)
                } finally {
                    if (scaled != null && scaled !== bitmap) scaled.recycle()
                    if (cropped != null && cropped !== bitmap && cropped !== scaled) cropped.recycle()
                    bitmap.recycle()
                }
            } catch (c: CancellationException) {
                throw c
            } catch (t: Exception) {
                Result.failure(t)
            }
        }

    private fun decode(uri: Uri, screenW: Int, screenH: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= 28) {
            try {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height, screenW, screenH))
                }
            } catch (e: Exception) {
                legacyDecode(uri, screenW, screenH)
            }
        } else {
            legacyDecode(uri, screenW, screenH)
        }
    }

    private fun legacyDecode(uri: Uri, screenW: Int, screenH: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, screenW, screenH)
        }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun sampleSize(w: Int, h: Int, screenW: Int, screenH: Int): Int {
        var sample = 1
        while (w / (sample * 2) >= screenW && h / (sample * 2) >= screenH) sample *= 2
        return sample
    }

    fun delete(chatId: Long) = deleteAll(context, chatId)

    fun deleteAllExcept(chatId: Long, keepPath: String) {
        val dir = File(context.filesDir, "backgrounds")
        dir.listFiles()?.forEach { file ->
            val name = file.name
            if (file.absolutePath != keepPath && (name == "chat_$chatId.jpg" || name.startsWith("chat_${chatId}_"))) {
                file.delete()
            }
        }
    }

    companion object {
        fun deleteAll(context: Context, chatId: Long) {
            val dir = File(context.filesDir, "backgrounds")
            dir.listFiles()?.forEach { file ->
                val name = file.name
                if (name == "chat_$chatId.jpg" || name.startsWith("chat_${chatId}_")) file.delete()
            }
        }
    }
}