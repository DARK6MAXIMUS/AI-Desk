package com.adesk.app.feature.chat

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.design.component.MarkdownCache
import com.adesk.app.core.util.AppLogger
import com.adesk.app.core.util.DeviceProfile
import com.adesk.app.shared.domain.model.AttachmentMeta
import com.adesk.app.shared.domain.model.ChatEntity
import com.adesk.app.shared.domain.model.MessageEntity
import com.adesk.app.shared.domain.usecase.TerminalCommandParser
import com.adesk.app.feature.chat.domain.ChatRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    private val chatId: Long,
    private val repo: ChatRepository,
    private val deviceProfile: DeviceProfile,
    private val appScope: CoroutineScope
) : ViewModel() {

    val prefetchOlderThreshold: Int = deviceProfile.prefetchOlderThreshold

    val tokenLimit: StateFlow<Long> = repo.observeTokenLimit()
        .catch { emit(AppSettings.DEFAULT_CHAT_TOKEN_LIMIT.toLong()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings.DEFAULT_CHAT_TOKEN_LIMIT.toLong())

    val agentMode: StateFlow<AgentMode> = repo.observeAgentMode()
        .catch { emit(AgentMode.SAFE) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AgentMode.SAFE)

    val chat: StateFlow<ChatEntity?> = repo.observeChat(chatId)
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val windowLimit = MutableStateFlow(deviceProfile.messageWindowPage)

    val messages: StateFlow<List<MessageEntity>?> = windowLimit
        .flatMapLatest { limit -> repo.observeRecentMessages(chatId, limit) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val totalMessages: StateFlow<Int> = repo.observeMessageCount(chatId)
        .catch { emit(0) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val attachments: StateFlow<List<AttachmentMeta>> = repo.observeAttachments(chatId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _draft = MutableStateFlow("")
    val draft: StateFlow<String> = _draft

    private val _ui = MutableStateFlow(ChatUiState())
    val ui: StateFlow<ChatUiState> = _ui

    private val searchController = ChatSearchController(chatId, repo, viewModelScope) { transform -> _ui.update(transform) }

    private val attachmentController = ChatAttachmentController(chatId, repo, appScope) { transform ->
        _ui.update(transform)
    }

    private var sendJob: Job? = null
    private var draftJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.Default) {
            messages.collect { list ->
                list?.forEach { message -> MarkdownCache.prewarm(message.content) }
            }
        }
        viewModelScope.launch {
            try {
                val c = repo.getChat(chatId)
                if (c == null) {
                    _ui.update { it.copy(isRestoring = false) }
                    return@launch
                }
                _draft.value = c.draft
                val count = repo.messageCount(chatId)
                val savedScroll = c.scrollIndex.coerceIn(0, maxOf(0, count - 1))
                windowLimit.value = maxOf(
                    windowLimit.value,
                    count - savedScroll + deviceProfile.messageWindowPage + deviceProfile.prefetchAhead
                )
                val provider = c.providerId?.let { repo.provider(it) }
                _ui.update {
                    it.copy(
                        initialScroll = savedScroll,
                        availableModels = provider?.let(repo::modelsOf) ?: emptyList(),
                        providerAvailable = provider != null,
                        isRestoring = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.error("Chat", "Не удалось загрузить чат", e)
                _ui.update { it.copy(isRestoring = false, message = "Не удалось загрузить чат") }
            }
        }
    }

    fun onDraftChange(v: String) {
        _draft.value = v
        draftJob?.cancel()
        draftJob = appScope.launch {
            delay(500)
            repo.saveDraft(chatId, v)
        }
    }

    fun send() {
        val text = _draft.value.trim()
        if (text.isBlank() || _ui.value.isGenerating) return
        draftJob?.cancel()
        _draft.value = ""
        appScope.launch { repo.saveDraft(chatId, "") }
        generate(text, insertUser = true)
    }

    override fun onCleared() {
        draftJob?.cancel()
        repo.cancelTerminalCommands()
        val draft = _draft.value
        appScope.launch { repo.saveDraft(chatId, draft) }
        super.onCleared()
    }

    fun stop() {
        repo.cancelTerminalCommands()
        sendJob?.cancel()
    }

    fun regenerate() {
        if (_ui.value.isGenerating) return
        viewModelScope.launch {
            val msgs = repo.messagesOnce(chatId)
            val lastUser = msgs.lastOrNull { it.role == "user" } ?: return@launch
            val lastAssistant = msgs.lastOrNull { it.role == "assistant" }
            if (lastAssistant != null && lastAssistant.id > lastUser.id) {
                repo.deleteMessage(lastAssistant.id)
                repo.recalculateTokens(chatId)
            }
            generate(lastUser.content, insertUser = false)
        }
    }

    fun editUserMessage(message: MessageEntity, newText: String) {
        val text = newText.trim()
        if (text.isBlank() || _ui.value.isGenerating || message.role != "user") return
        viewModelScope.launch {
            try {
                repo.updateMessage(message.copy(content = text))
                val all = repo.messagesOnce(chatId)
                all.filter { it.id > message.id }.forEach { repo.deleteMessage(it.id) }
                repo.recalculateTokens(chatId)
                generate(text, insertUser = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(message = e.message ?: "Не удалось изменить сообщение") }
            }
        }
    }

    private fun generate(text: String, insertUser: Boolean) {
        _ui.update { it.copy(isGenerating = true) }
        sendJob = viewModelScope.launch {
            try {
                repo.sendMessage(chatId, text, insertUser).onFailure { e ->
                    AppLogger.error("Chat", "Ошибка ответа ИИ", e)
                    _ui.update { it.copy(message = ChatUiMapper.sendErrorMessage(e)) }
                }.onSuccess {
                    processLastAnswer(0)
                }
            } finally {
                _ui.update { it.copy(isGenerating = false, agentRunning = false) }
            }
        }
    }

    private suspend fun processLastAnswer(round: Int) {
        val msgs = repo.messagesOnce(chatId)
        val last = msgs.lastOrNull { it.role == "assistant" && it.status == "sent" } ?: return
        val commands = TerminalCommandParser.extract(last.content)
        if (commands.isEmpty()) return
        when (repo.observeAgentMode().first()) {
            AgentMode.READ -> _ui.update { it.copy(message = "Режим чтения: команды ИИ не выполняются") }
            AgentMode.SAFE -> _ui.update { it.copy(pendingCommands = commands, pendingCommandsMessageId = last.id) }
            AgentMode.TERMINAL -> executeAgentCommands(commands, round)
        }
    }

    private suspend fun executeAgentCommands(commands: List<String>, round: Int) {
        _ui.update { it.copy(agentRunning = true) }
        try {
            val results = repo.runTerminalCommands(commands)
            val output = TerminalCommandParser.formatResults(results)
            repo.addMessage(MessageEntity(chatId = chatId, role = "terminal", content = output, status = "sent"))
            repo.recalculateTokens(chatId)
            if (round < MAX_AGENT_ROUNDS) {
                repo.sendMessage(chatId, "", insertUser = false).onFailure { e ->
                    AppLogger.error("Chat", "Ошибка ответа ИИ после терминала", e)
                    _ui.update { it.copy(message = ChatUiMapper.sendErrorMessage(e)) }
                }.onSuccess {
                    processLastAnswer(round + 1)
                }
            }
        } finally {
            _ui.update { it.copy(agentRunning = false) }
        }
    }

    fun approveCommands() {
        val commands = _ui.value.pendingCommands
        if (commands.isEmpty() || _ui.value.isGenerating) return
        _ui.update {
            it.copy(pendingCommands = emptyList(), pendingCommandsMessageId = null, isGenerating = true)
        }
        sendJob = viewModelScope.launch {
            try {
                executeAgentCommands(commands, 1)
            } finally {
                _ui.update { it.copy(isGenerating = false, agentRunning = false) }
            }
        }
    }

    fun denyCommands() = _ui.update {
        it.copy(pendingCommands = emptyList(), pendingCommandsMessageId = null, message = "Команды ИИ отклонены")
    }

    fun openAgentModeMenu() = _ui.update { it.copy(showAgentModeMenu = true) }
    fun closeAgentModeMenu() = _ui.update { it.copy(showAgentModeMenu = false) }

    fun selectAgentMode(mode: AgentMode) {
        _ui.update { it.copy(showAgentModeMenu = false, message = "Режим ИИ: ${mode.title}") }
        viewModelScope.launch { repo.setAgentMode(mode) }
    }

    fun attachDocument(uri: Uri) = attachmentController.attachDocument(uri)
    fun retryAttach(attachment: AttachmentMeta) = attachmentController.retryAttach(attachment)
    fun cancelAttach(attachment: AttachmentMeta) = attachmentController.cancelAttach(attachment)
    fun removeAttachment(attachment: AttachmentMeta) = attachmentController.removeAttachment(attachment)
    fun applyBackground(uri: Uri, screenW: Int, screenH: Int) =
        attachmentController.applyBackground(uri, screenW, screenH)
    fun removeBackground() = attachmentController.removeBackground()

    fun openMessageMenu(id: Long) = _ui.update { it.copy(menuMessageId = id) }
    fun closeMessageMenu() = _ui.update { it.copy(menuMessageId = null) }

    fun openTopMenu() = _ui.update { it.copy(showTopMenu = true) }
    fun closeTopMenu() = _ui.update { it.copy(showTopMenu = false) }

    fun openSearch() = searchController.openSearch()
    fun closeSearch() = searchController.closeSearch()
    fun onSearchQuery(v: String) = searchController.onSearchQuery(v)
    fun nextMatch() = searchController.nextMatch()
    fun prevMatch() = searchController.prevMatch()

    fun openModelPicker() = _ui.update { it.copy(showModelPicker = true, modelFilter = "") }
    fun closeModelPicker() = _ui.update { it.copy(showModelPicker = false) }
    fun editModelFilter(v: String) = _ui.update { it.copy(modelFilter = v) }

    fun selectModel(model: String) {
        viewModelScope.launch {
            repo.setModel(chatId, model.trim())
            _ui.update { it.copy(showModelPicker = false, message = "Выбрана модель: ${model.trim()}") }
        }
    }

    fun openBackgroundMenu() = _ui.update { it.copy(showBackgroundMenu = true) }
    fun closeBackgroundMenu() = _ui.update { it.copy(showBackgroundMenu = false) }

    fun loadOlder() {
        val total = totalMessages.value
        if (total > 0 && windowLimit.value >= total) return
        windowLimit.update { it + deviceProfile.messageWindowPage }
    }

    fun ensureWindowIncludes(position: Int) {
        val total = totalMessages.value
        if (total <= 0 || position < 0 || position >= total) return
        val needed = total - position + SEARCH_WINDOW_PAD
        if (needed > windowLimit.value) windowLimit.value = needed
    }

    fun saveScroll(index: Int) {
        viewModelScope.launch { repo.saveScroll(chatId, index) }
    }

    fun clearMessage() = _ui.update { it.copy(message = null) }

    companion object {
        private const val SEARCH_WINDOW_PAD = 10
        private const val MAX_AGENT_ROUNDS = 2
    }
}
