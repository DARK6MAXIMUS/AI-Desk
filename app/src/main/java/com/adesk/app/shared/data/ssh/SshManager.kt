package com.adesk.app.shared.data.ssh

import android.content.Context
import android.net.Uri
import com.adesk.app.shared.domain.model.SshExecOutcome
import com.adesk.app.shared.domain.model.SshHostKey
import com.adesk.app.shared.domain.model.SshRequest
import com.adesk.app.shared.domain.usecase.SshCommandParser
import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.HostKey
import com.jcraft.jsch.HostKeyRepository
import com.jcraft.jsch.JSch
import com.jcraft.jsch.JSchException
import com.jcraft.jsch.Session
import com.jcraft.jsch.UserInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.Base64

/**
 * SSH-клиент на чистом Java (JSch), без нативных бинарников и root.
 * Проверяет ключи хостов через known_hosts: первый контакт возвращает
 * HostKeyUnknown с отпечатком, после подтверждения пользователем ключ
 * сохраняется и сверяется строго; изменившийся ключ блокирует подключение.
 * Пароль не логируется и не сохраняется; ключ импортируется в filesDir/terminal/ssh.
 */
class SshManager(context: Context) {
    private val appContext = context.applicationContext
    private val sshDir = File(appContext.filesDir, "terminal/ssh").apply { mkdirs() }
    private val knownHosts = KnownHostsStore(File(sshDir, "known_hosts"))
    private val defaultKeyFile = File(sshDir, "id_key")

    fun hasIdentity(): Boolean = defaultKeyFile.isFile

    fun identityPath(name: String?): File? {
        if (name == null) return defaultKeyFile.takeIf { it.isFile }
        if (!KEY_NAME_REGEX.matches(name)) return null
        return File(sshDir, name).takeIf { it.isFile }
    }

    suspend fun importIdentity(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = appContext.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(8 * 1024)
                while (true) {
                    val read = input.read(chunk)
                    if (read < 0) break
                    buffer.write(chunk, 0, read)
                    if (buffer.size() > MAX_KEY_BYTES) error("Файл ключа слишком большой (максимум 64 КБ)")
                }
                buffer.toByteArray()
            } ?: error("Не удалось открыть файл ключа")
            val text = bytes.toString(Charsets.UTF_8)
            require(!text.contains('\u0000')) { "Файл ключа повреждён" }
            require(text.contains("PRIVATE KEY")) { "Файл не похож на приватный SSH-ключ (PEM или OpenSSH)" }
            sshDir.mkdirs()
            defaultKeyFile.writeText(text)
            defaultKeyFile.setReadable(true, true)
            defaultKeyFile.name
        }
    }

    suspend fun execute(
        request: SshRequest,
        password: String? = null,
        passphrase: String? = null,
        trustHostKey: SshHostKey? = null
    ): SshExecOutcome = withContext(Dispatchers.IO) {
        var repo: AppHostKeyRepository? = null
        var session: Session? = null
        try {
            val valid = SshCommandParser.buildRequest(
                request.user, request.host, request.port, request.command, request.identityName
            )
            if (trustHostKey != null) knownHosts.add(trustHostKey)
            val jsch = JSch()
            val keyRepo = AppHostKeyRepository(knownHosts, valid.host, valid.port)
            repo = keyRepo
            jsch.hostKeyRepository = keyRepo
            val sshSession = jsch.getSession(valid.user, valid.host, valid.port)
            session = sshSession
            sshSession.setConfig("StrictHostKeyChecking", "yes")
            sshSession.setConfig("PreferredAuthentications", "publickey,password,keyboard-interactive")
            val keyFile = identityPath(valid.identityName)
            if (keyFile != null) {
                jsch.addIdentity(keyFile.absolutePath, passphrase ?: "")
            }
            if (!password.isNullOrEmpty()) sshSession.setPassword(password)
            if (keyFile == null && password.isNullOrEmpty()) {
                return@withContext SshExecOutcome.Error(
                    "Нет ключа и пароля SSH. Импортируйте ключ на экране SSH или введите пароль."
                )
            }
            sshSession.connect(CONNECT_TIMEOUT_MS)
            runExec(sshSession, valid.command, keyRepo)
        } catch (e: JSchException) {
            val message = e.message.orEmpty()
            val pending = repo?.pending
            val changed = repo?.changed == true
            when {
                pending != null && message.contains("UnknownHostKey", ignoreCase = true) ->
                    SshExecOutcome.HostKeyUnknown(pending)
                changed || message.contains("HostKey has been changed", ignoreCase = true) ->
                    SshExecOutcome.Error("Ключ хоста SSH изменился! Подключение прервано, возможна атака.")
                message.contains("Auth fail", ignoreCase = true) ||
                    message.contains("Auth cancel", ignoreCase = true) ||
                    message.contains("USERAUTH", ignoreCase = true) ->
                    SshExecOutcome.Error("Ошибка аутентификации SSH: проверьте логин, пароль или ключ.")
                message.contains("timeout", ignoreCase = true) || message.contains("timed out", ignoreCase = true) ->
                    SshExecOutcome.Error("Истекло время подключения к ${request.host}:${request.port}.")
                message.contains("Connection refused", ignoreCase = true) ->
                    SshExecOutcome.Error("Соединение отклонено: ${request.host}:${request.port}.")
                message.contains("UnknownHost", ignoreCase = true) || message.contains("No route", ignoreCase = true) ->
                    SshExecOutcome.Error("Хост ${request.host} не найден или недоступен.")
                message.contains("passphrase", ignoreCase = true) || message.contains("key", ignoreCase = true) &&
                    message.contains("invalid", ignoreCase = true) ->
                    SshExecOutcome.Error("Не удалось прочитать ключ SSH: проверьте формат и парольную фразу.")
                else -> SshExecOutcome.Error("Ошибка SSH: ${message.take(200).ifBlank { e.javaClass.simpleName }}")
            }
        } catch (e: IllegalArgumentException) {
            SshExecOutcome.Error(e.message ?: "Некорректные параметры SSH")
        } catch (e: Exception) {
            SshExecOutcome.Error("Ошибка SSH: ${e.message ?: e.javaClass.simpleName}")
        } finally {
            runCatching { session?.disconnect() }
        }
    }

    private suspend fun runExec(session: Session, command: String, repo: AppHostKeyRepository): SshExecOutcome {
        val channel = session.openChannel("exec") as ChannelExec
        try {
            channel.setCommand(command)
            val out = LimitedOutputStream(MAX_OUTPUT_BYTES)
            val err = LimitedOutputStream(MAX_OUTPUT_BYTES)
            channel.setOutputStream(out, true)
            channel.setErrStream(err, true)
            channel.connect(CHANNEL_TIMEOUT_MS)
            while (!channel.isClosed) delay(30)
            return SshExecOutcome.Success(
                exitCode = channel.exitStatus,
                stdout = out.text(),
                stderr = err.text(),
                fingerprint = repo.acceptedFingerprint.orEmpty()
            )
        } finally {
            runCatching { channel.disconnect() }
        }
    }

    private class AppHostKeyRepository(
        private val store: KnownHostsStore,
        private val host: String,
        private val port: Int
    ) : HostKeyRepository {
        @Volatile
        var pending: SshHostKey? = null

        @Volatile
        var changed: Boolean = false

        @Volatile
        var acceptedFingerprint: String? = null

        override fun check(host: String, key: ByteArray): Int {
            val parsed = parseKey(key)
            if (parsed == null) {
                pending = SshHostKey(this.host, port, "unknown", Base64.getEncoder().encodeToString(key), KnownHostsStore.fingerprint(key))
                return HostKeyRepository.NOT_INCLUDED
            }
            val existing = store.find(this.host, port)
            if (existing.any { it.keyType == parsed.first && it.keyBase64 == parsed.second }) {
                acceptedFingerprint = KnownHostsStore.fingerprint(key)
                return HostKeyRepository.OK
            }
            if (existing.isNotEmpty()) {
                changed = true
                return HostKeyRepository.CHANGED
            }
            pending = SshHostKey(this.host, port, parsed.first, parsed.second, KnownHostsStore.fingerprint(key))
            return HostKeyRepository.NOT_INCLUDED
        }

        override fun add(hostkey: HostKey?, ui: UserInfo?) = Unit

        override fun remove(host: String?, type: String?) {
            store.remove(this.host, port)
        }

        override fun remove(host: String?, type: String?, key: ByteArray?) {
            store.remove(this.host, port)
        }

        override fun getKnownHostsRepositoryID(): String = "aidesk-known-hosts"

        override fun getHostKey(): Array<HostKey> = emptyArray()

        override fun getHostKey(host: String?, type: String?): Array<HostKey> = emptyArray()

        private fun parseKey(key: ByteArray): Pair<String, String>? {
            if (key.size < 4) return null
            val length = ((key[0].toInt() and 0xFF) shl 24) or
                ((key[1].toInt() and 0xFF) shl 16) or
                ((key[2].toInt() and 0xFF) shl 8) or
                (key[3].toInt() and 0xFF)
            if (length <= 0 || length > key.size - 4) return null
            val type = String(key, 4, length, Charsets.US_ASCII)
            return type to Base64.getEncoder().encodeToString(key)
        }
    }

    private class LimitedOutputStream(private val maxBytes: Int) : OutputStream() {
        private val buffer = ByteArrayOutputStream()

        @Volatile
        private var truncated: Boolean = false

        @Synchronized
        override fun write(b: Int) {
            if (buffer.size() < maxBytes) buffer.write(b) else truncated = true
        }

        @Synchronized
        override fun write(b: ByteArray, off: Int, len: Int) {
            val room = maxBytes - buffer.size()
            if (room > 0) buffer.write(b, off, minOf(len, room))
            if (len > room) truncated = true
        }

        @Synchronized
        fun text(): String {
            val text = buffer.toByteArray().toString(Charsets.UTF_8).trimEnd()
            return if (truncated) "$text\n…[вывод обрезан]" else text
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val CHANNEL_TIMEOUT_MS = 15_000
        private const val MAX_OUTPUT_BYTES = 128 * 1024
        private const val MAX_KEY_BYTES = 64 * 1024
        private val KEY_NAME_REGEX = Regex("[A-Za-z0-9_.-]{1,64}")
    }
}
