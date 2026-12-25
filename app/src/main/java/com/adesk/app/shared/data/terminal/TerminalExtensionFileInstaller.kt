package com.adesk.app.shared.data.terminal

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.adesk.app.shared.domain.model.TerminalExtensionInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Установка расширения из выбранного пользователем файла (.zip с manifest.json
 * и скриптом или одиночного .sh). Файл читается с ограничением размера и
 * проходит обязательную проверку в [TerminalExtensionValidator].
 */
class TerminalExtensionFileInstaller(
    context: Context,
    private val json: Json,
    private val rootDir: File,
    private val onInstall: (TerminalExtensionInfo, String) -> TerminalExtensionInfo
) {
    private val appContext = context.applicationContext

    suspend fun installFromUri(uri: Uri): Result<TerminalExtensionInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = readPackageBytes(uri)
            val fileName = displayName(uri).orEmpty().lowercase()
            val isZip = (bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) ||
                fileName.endsWith(".zip")
            val parsed = if (isZip) {
                TerminalExtensionValidator.parseZip(json, bytes, rootDir)
            } else {
                TerminalExtensionValidator.parseScriptFile(bytes, fileName, rootDir)
            }
            onInstall(parsed.info, parsed.scriptText)
        }
    }

    private fun readPackageBytes(uri: Uri): ByteArray {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: error("Не удалось открыть выбранный файл")
        val limit = TerminalExtensionValidator.maxPackageBytes()
        return input.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var read = stream.read(buffer)
            while (read >= 0) {
                out.write(buffer, 0, read)
                if (out.size() > limit) error("Файл слишком большой (максимум 256 КБ)")
                read = stream.read(buffer)
            }
            out.toByteArray()
        }
    }

    private fun displayName(uri: Uri): String? {
        runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) return cursor.getString(index)
                    }
                }
        }
        return uri.lastPathSegment
    }
}
