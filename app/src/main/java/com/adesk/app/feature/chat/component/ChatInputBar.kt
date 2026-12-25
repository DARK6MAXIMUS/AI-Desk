package com.adesk.app.feature.chat.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adesk.app.core.datastore.AgentMode
import com.adesk.app.feature.chat.ChatUiState
import com.adesk.app.feature.chat.ChatViewModel
import com.adesk.app.shared.domain.model.AttachmentMeta

/**
 * Поле ввода подписано только на черновик: набор текста не перерисовывает экран чата.
 */
@Composable
internal fun ChatInputBar(
    vm: ChatViewModel,
    ui: ChatUiState,
    attachments: List<AttachmentMeta>,
    modelCaption: String,
    limitReached: Boolean,
    currentModel: String,
    agentMode: AgentMode,
    onAttachClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val sendEnabled = (draft.isNotBlank() || attachments.any { it.status == "ready" || it.status == "sending" }) &&
        !limitReached
    InputDock(
        modifier = modifier,
        draft = draft,
        onDraftChange = vm::onDraftChange,
        onSend = vm::send,
        onStop = vm::stop,
        isGenerating = ui.isGenerating,
        sendEnabled = sendEnabled,
        inputEnabled = !limitReached,
        attachments = attachments,
        onAttachClick = onAttachClick,
        onAttachmentRetry = vm::retryAttach,
        onAttachmentRemove = vm::removeAttachment,
        onAttachmentCancel = vm::cancelAttach,
        modelCaption = modelCaption,
        modelSwitchEnabled = !ui.isGenerating && ui.providerAvailable,
        showModelPicker = ui.showModelPicker,
        modelFilter = ui.modelFilter,
        models = ui.availableModels,
        currentModel = currentModel,
        onModelOpen = vm::openModelPicker,
        onModelDismiss = vm::closeModelPicker,
        onModelFilter = vm::editModelFilter,
        onModelSelect = vm::selectModel,
        agentMode = agentMode,
        showAgentModeMenu = ui.showAgentModeMenu,
        onAgentModeOpen = vm::openAgentModeMenu,
        onAgentModeDismiss = vm::closeAgentModeMenu,
        onAgentModeSelect = vm::selectAgentMode
    )
}
