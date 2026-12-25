package com.adesk.app.shared.data.ssh

import com.adesk.app.shared.domain.model.SshHostKey
import java.io.File
import java.security.MessageDigest
import java.util.Base64

/**
 * Простое хранилище известных ключей хостов в формате OpenSSH known_hosts:
 * «хост тип_ключа base64». Для нестандартного порта хост пишется как [host]:port.
 */
class KnownHostsStore(private val file: File) {
    data class Entry(val hostToken: String, val keyType: String, val keyBase64: String)

    private val lock = Any()

    fun hostToken(host: String, port: Int): String = if (port == 22) host else "[$host]:$port"

    fun find(host: String, port: Int): List<Entry> {
        val token = hostToken(host, port)
        return readEntries().filter { it.hostToken == token }
    }

    fun add(key: SshHostKey) {
        synchronized(lock) {
            val token = hostToken(key.host, key.port)
            val entries = readEntries().filterNot { it.hostToken == token && it.keyType == key.keyType } +
                Entry(token, key.keyType, key.keyBase64)
            writeEntries(entries)
        }
    }

    fun remove(host: String, port: Int) {
        synchronized(lock) {
            val token = hostToken(host, port)
            writeEntries(readEntries().filterNot { it.hostToken == token })
        }
    }

    fun count(): Int = readEntries().size

    private fun readEntries(): List<Entry> {
        if (!file.exists()) return emptyList()
        return runCatching {
            file.readLines().mapNotNull { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) return@mapNotNull null
                val parts = trimmed.split(Regex("\\s+"))
                if (parts.size >= 3) Entry(parts[0], parts[1], parts[2]) else null
            }
        }.getOrDefault(emptyList())
    }

    private fun writeEntries(entries: List<Entry>) {
        file.parentFile?.mkdirs()
        val text = entries.joinToString("\n") { "${it.hostToken} ${it.keyType} ${it.keyBase64}" }
        file.writeText(if (text.isEmpty()) "" else "$text\n")
    }

    companion object {
        fun fingerprint(keyBytes: ByteArray): String =
            "SHA256:" + Base64.getEncoder().withoutPadding()
                .encodeToString(MessageDigest.getInstance("SHA-256").digest(keyBytes))
    }
}
