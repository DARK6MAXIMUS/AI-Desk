package com.adesk.app.feature.chat

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.chat.data.ChatRepositoryImpl

internal fun chatViewModelFactory(chatId: Long): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        val c = AppGraph.container
        ChatViewModel(
            chatId = chatId,
            repo = ChatRepositoryImpl(
                c.chatRepository, c.providerRepository, c.sendMessageUseCase,
                c.importAttachmentUseCase, c.searchInChatUseCase, c.backgroundStore,
                c.settingsDataStore, c.agentCommandRunner
            ),
            deviceProfile = c.deviceProfile,
            appScope = c.appScope
        )
    }
}
