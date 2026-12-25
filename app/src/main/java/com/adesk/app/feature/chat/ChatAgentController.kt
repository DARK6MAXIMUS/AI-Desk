package com.adesk.app.feature.chat

import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.core.util.AppLogger
import com.adesk.app.feature.chat.domain.ChatRepository
import com.adesk.app.shared.domain.model.MessageEntity
import com.adesk.app.shared.domain.model.TerminalCommandResult
import com.adesk.app.shared.domain.usecase.GuardVerdict
import com.adesk.app.shared.domain.usecase.TerminalCommandGuard
import com.adesk.app.shared.domain.usecase.TerminalCommandParser
import kotlinx.coroutines.flow.first

/**
 * Обработка ответа ИИ с командами терминала: классификация команд политикой,
 * подтверждение опасных, выполнение и автоматическое продолжение диалога.
 * Работает внутри корутины чата (sendJob), чтобы кнопка «Стоп» останавливала всё.
 */
class ChatAgentController(
    private val chatId: Long,
    private val repo: ChatRepository,
    private val updateUi: ((ChatUiState) -> ChatUiState) -> Unit
) {
    suspend fun processAnswer(round: Int) {
        val msgs = repo.messagesOnce(chatId)
        val last = msgs.lastOrNull { it.role == "assistant" && it.status == "sent" } ?: return
        val commands = TerminalCommandParser.extract(last.content)
        if (commands.isEmpty()) return
        val mode = repo.observeAgentMode().first()
        if (mode == AgentMode.READ) {
            updateUi { it.copy(message = "Режим чтения: команды ИИ не выполняются") }
            return
        }
        val allowed = mutableListOf<String>()
        val blocked = mutableListOf<TerminalCommandResult>()
        var confirmNeeded = mode == AgentMode.SAFE
        commands.forEach { command ->
            val decision = TerminalCommandGuard.classify(command)
            when (decision.verdict) {
                GuardVerdict.DENY -> blocked += repo.recordBlockedCommand(
                    command, decision.reason ?: "запрещено политикой безопасности"
                )
                GuardVerdict.CONFIRM -> {
                    allowed += command
                    confirmNeeded = true
                }
                GuardVerdict.ALLOW -> allowed += command
            }
        }
        if (blocked.isNotEmpty()) appendTerminalResult(TerminalCommandParser.formatResults(blocked))
        if (allowed.isEmpty()) return
        if (confirmNeeded) {
            updateUi { it.copy(pendingCommands = allowed, pendingCommandsMessageId = last.id) }
        } else {
            execute(allowed, round, "auto")
        }
    }

    suspend fun execute(commands: List<String>, round: Int, approval: String) {
        updateUi { it.copy(agentRunning = true) }
        try {
            val results = repo.runTerminalCommands(commands, approval)
            appendTerminalResult(TerminalCommandParser.formatResults(results))
            if (round >= MAX_AGENT_ROUNDS) return
            val current = repo.getChat(chatId)
            val limit = current?.tokenLimit?.toLong() ?: repo.observeTokenLimit().first()
            val tokens = current?.tokensTotal ?: 0L
            if (tokens >= limit) {
                updateUi {
                    it.copy(message = "Лимит токенов чата исчерпан — команды выполнены, продолжение ИИ остановлено")
                }
                return
            }
            repo.sendMessage(chatId, "", insertUser = false).onFailure { e ->
                AppLogger.error("Chat", "Ошибка ответа ИИ после терминала", e)
                updateUi { it.copy(message = ChatUiMapper.sendErrorMessage(e)) }
            }.onSuccess {
                processAnswer(round + 1)
            }
        } finally {
            updateUi { it.copy(agentRunning = false) }
        }
    }

    private suspend fun appendTerminalResult(output: String) {
        repo.addMessage(MessageEntity(chatId = chatId, role = "terminal", content = output, status = "sent"))
        repo.recalculateTokens(chatId)
    }

    companion object {
        const val MAX_AGENT_ROUNDS = 2
    }
}
