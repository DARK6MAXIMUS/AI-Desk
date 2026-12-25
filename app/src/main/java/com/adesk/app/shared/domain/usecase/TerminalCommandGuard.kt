package com.adesk.app.shared.domain.usecase

/**
 * Политика команд, которые предлагает выполнить ИИ.
 * ALLOW — безопасное чтение, можно выполнить автоматически в режиме «Терминал»;
 * CONFIRM — только после подтверждения пользователем;
 * DENY — запрещено всегда (сеть, системное управление, доступ к данным приложения, рекурсивное удаление).
 * Ручной ввод в терминале этой политикой не ограничивается.
 */
enum class GuardVerdict { ALLOW, CONFIRM, DENY }

data class GuardDecision(val verdict: GuardVerdict, val reason: String? = null)

object TerminalCommandGuard {
    private val denyRules: List<Pair<Regex, String>> = listOf(
        Regex(
            """(?i)(^|[;&|(\s])(curl|wget|nc|ncat|netcat|socat|telnet|ssh|scp|sftp|ftp|rsync|ping|traceroute|nslookup|dig)(\s|$)"""
        ) to "сетевые команды запрещены агенту",
        Regex("""(?i)\bhttps?://|ftp://""") to "сетевые адреса запрещены агенту",
        Regex(
            """(?i)(^|[;&|(\s])(su|sudo|magisk|reboot|shutdown|poweroff|halt|mkfs(\.\w+)?|fdisk|parted|mount|umount|insmod|rmmod|setprop|adb|fastboot|dd)(\s|$)"""
        ) to "системные команды запрещены агенту",
        Regex(
            """(?i)(^|[;&|(\s])(pm|am|cmd|settings|svc|content|monkey|input|wm)(\s|$)"""
        ) to "управление системой и приложениями запрещено агенту",
        Regex("""(?i)(^|[;&|(\s])rm\s+(-[A-Za-z]*[rR][A-Za-z]*|--recursive)(\s|$)""") to
            "рекурсивное удаление запрещено агенту",
        Regex("""(?i)(^|[;&|(\s])find\b[^\n]*\s-(delete|exec|execdir|ok|okdir)(\s|$)""") to
            "удаление или запуск команд через find запрещены агенту",
        Regex("""(?i)(aidesk\.db|aidesk_settings|shared_prefs|databases/|datastore/|keystore|/data/data|/data/user|/data/app|/data/misc)""") to
            "доступ к защищённым данным приложения запрещён агенту",
        Regex("""(^|[\s/'"=])\.\.(/|$|[\s'"])""") to "выход за пределы рабочей папки запрещён агенту",
        Regex("""(?i)>\s*/(system|data|vendor|etc|proc|dev|sdcard|storage)""") to
            "запись в системные пути запрещена агенту"
    )

    private val confirmRules: List<Pair<Regex, String>> = listOf(
        Regex("""[|;&<>`\\\n]|\$\(""") to "составная команда, перенаправление или подстановка требуют подтверждения",
        Regex(
            """(?i)(^|[;&|(\s])(sh|bash|dash|mksh|zsh|python|python3|perl|ruby|node|php|lua|awk|sed|eval|exec|source)(\s|$)"""
        ) to "запуск интерпретатора или сложной обработки требует подтверждения",
        Regex(
            """(?i)(^|[;&|(\s])(rm|mv|cp|touch|mkdir|rmdir|ln|chmod|chown|kill|killall|pkill|tar|zip|unzip|gzip|gunzip|base64|truncate|tee|install|find\b[^\n]*\s-(exec|execdir|ok|okdir))(\s|$)"""
        ) to "изменение файлов или процессов требует подтверждения"
    )

    private val allowHeads = setOf(
        "ls", "pwd", "whoami", "id", "uname", "date", "echo", "cat", "head", "tail", "wc",
        "grep", "stat", "du", "df", "free", "ps", "uptime", "which", "type", "file",
        "basename", "dirname", "realpath", "readlink", "sort", "uniq", "cut", "tr", "nl",
        "od", "hexdump", "strings", "true", "false", "getprop", "find"
    )

    private val appHandledRegex = Regex(
        """^(pkg|netscan|ssh)(?:\s+(?:"[^"]*"|'[^']*'|[^\s;&|`<>]+))*\s*$"""
    )

    fun classify(command: String): GuardDecision {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return GuardDecision(GuardVerdict.DENY, "пустая команда")
        if (appHandledRegex.matches(trimmed)) {
            return GuardDecision(GuardVerdict.CONFIRM, "команда выполняется приложением и требует подтверждения")
        }
        for ((regex, reason) in denyRules) {
            if (regex.containsMatchIn(trimmed)) return GuardDecision(GuardVerdict.DENY, reason)
        }
        for ((regex, reason) in confirmRules) {
            if (regex.containsMatchIn(trimmed)) return GuardDecision(GuardVerdict.CONFIRM, reason)
        }
        val head = trimmed.takeWhile { !it.isWhitespace() }
        if (head in allowHeads) return GuardDecision(GuardVerdict.ALLOW)
        return GuardDecision(GuardVerdict.CONFIRM, "команда не входит в список безопасных чтения")
    }

    fun isDangerous(command: String): Boolean = classify(command).verdict == GuardVerdict.DENY
}
