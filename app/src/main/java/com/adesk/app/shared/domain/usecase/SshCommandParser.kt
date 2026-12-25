package com.adesk.app.shared.domain.usecase

import com.adesk.app.shared.domain.model.SshRequest

/**
 * Разбор команды `ssh user@host [-p порт] [-i имя_ключа] команда...`.
 * Пароль в командной строке запрещён: аутентификация по ключу или через экран SSH.
 */
object SshCommandParser {
    private val userRegex = Regex("[A-Za-z0-9._-]{1,64}")
    private val hostRegex = Regex("[A-Za-z0-9._:-]{1,253}")
    private val keyNameRegex = Regex("[A-Za-z0-9_.-]{1,64}")
    private val simpleCommandRegex = Regex("^ssh(?:\\s+(?:\"[^\"]*\"|'[^']*'|[^\\s;&|`<>]+))*\\s*$")

    fun isSshCommand(command: String): Boolean = simpleCommandRegex.matches(command.trim())

    fun parseCommandLine(command: String): SshRequest? {
        val trimmed = command.trim()
        if (!isSshCommand(trimmed)) return null
        val tokens = splitArgs(trimmed).drop(1)
        return parseTokens(tokens)
    }

    fun buildRequest(user: String, host: String, port: Int, command: String, identityName: String? = null): SshRequest {
        require(userRegex.matches(user.trim())) { "Некорректное имя пользователя SSH" }
        require(hostRegex.matches(host.trim())) { "Некорректный адрес хоста SSH" }
        require(port in 1..65535) { "Порт SSH должен быть от 1 до 65535" }
        require(command.isNotBlank()) { "Укажите команду для выполнения на сервере" }
        require(command.length <= 4_000) { "Слишком длинная команда (максимум 4000 символов)" }
        if (identityName != null) require(keyNameRegex.matches(identityName)) { "Некорректное имя ключа" }
        return SshRequest(
            user = user.trim(),
            host = host.trim(),
            port = port,
            command = command.trim(),
            identityName = identityName?.trim()
        )
    }

    private fun parseTokens(tokens: List<String>): SshRequest {
        if (tokens.isEmpty()) throw IllegalArgumentException("Использование: ssh user@host [-p порт] [-i ключ] команда")
        val target = tokens[0]
        val at = target.lastIndexOf('@')
        if (at <= 0 || at == target.length - 1) {
            throw IllegalArgumentException("Укажите пользователя и хост: ssh user@host \"команда\"")
        }
        val user = target.substring(0, at)
        val host = target.substring(at + 1)
        var port = 22
        var identity: String? = null
        val commandParts = mutableListOf<String>()
        var index = 1
        var collectingCommand = false
        while (index < tokens.size) {
            val token = tokens[index]
            if (!collectingCommand) {
                when (token) {
                    "-p" -> {
                        val raw = tokens.getOrNull(index + 1)
                            ?: throw IllegalArgumentException("После -p укажите порт SSH")
                        port = raw.toIntOrNull() ?: throw IllegalArgumentException("Порт SSH должен быть числом")
                        index++
                    }
                    "-i" -> {
                        val raw = tokens.getOrNull(index + 1)
                            ?: throw IllegalArgumentException("После -i укажите имя ключа")
                        identity = raw
                        index++
                    }
                    "--" -> collectingCommand = true
                    else -> {
                        collectingCommand = true
                        commandParts += token
                    }
                }
            } else {
                commandParts += token
            }
            index++
        }
        val command = commandParts.joinToString(" ").trim()
        if (command.isBlank()) {
            throw IllegalArgumentException("Интерактивный SSH недоступен в терминале. Укажите команду: ssh user@host \"uname -a\"")
        }
        return buildRequest(user, host, port, command, identity)
    }

    private fun splitArgs(command: String): List<String> =
        Regex("\"[^\"]*\"|'[^']*'|\\S+").findAll(command)
            .map { it.value.trim('"', '\'') }
            .toList()
}
