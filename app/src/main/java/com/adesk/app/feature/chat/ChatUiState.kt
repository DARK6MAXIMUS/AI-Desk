package com.adesk.app.feature.chat

import androidx.compose.runtime.Immutable
import com.adesk.app.shared.domain.usecase.SearchMatch

@Immutable
data class ChatUiState(
    val isRestoring: Boolean = true,
    val isGenerating: Boolean = false,
    val agentRunning: Boolean = false,
    val message: String? = null,
    val showModelPicker: Boolean = false,
    val modelFilter: String = "",
    val initialScroll: Int = 0,
    val availableModels: List<String> = emptyList(),
    val showBackgroundMenu: Boolean = false,
    val providerAvailable: Boolean = true,
    val menuMessageId: Long? = null,
    val selectionMessageId: Long? = null,
    val searchActive: Boolean = false,
    val searchQuery: String = "",
    val searchMatches: List<SearchMatch> = emptyList(),
    val searchIndex: Int = 0,
    val showTopMenu: Boolean = false,
    val showAgentModeMenu: Boolean = false,
    val pendingCommands: List<String> = emptyList(),
    val pendingCommandsMessageId: Long? = null
)

sealed interface ChatEvent {
    data class DraftChange(val value: String) : ChatEvent
    data object Send : ChatEvent
    data object Stop : ChatEvent
    data object Regenerate : ChatEvent
    data class AttachDocument(val uri: android.net.Uri) : ChatEvent
    data class ApplyBackground(val uri: android.net.Uri, val width: Int, val height: Int) : ChatEvent
    data object RemoveBackground : ChatEvent
    data class SelectModel(val model: String) : ChatEvent
    data object LoadOlder : ChatEvent
    data object ClearMessage : ChatEvent
    data class SelectAgentMode(val mode: com.adesk.app.core.datastore.AgentMode) : ChatEvent
    data object ApproveCommands : ChatEvent
    data object DenyCommands : ChatEvent
}
