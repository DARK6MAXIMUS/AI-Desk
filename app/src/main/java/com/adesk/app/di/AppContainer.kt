package com.adesk.app.di

import android.content.Context
import android.util.Log
import com.adesk.app.core.datastore.SettingsDataStore
import com.adesk.app.core.network.createHttpClient
import com.adesk.app.core.util.AppLogger
import com.adesk.app.core.util.DeviceProfile
import com.adesk.app.core.util.MemoryPolicy
import com.adesk.app.shared.data.local.AiDeskDatabase
import com.adesk.app.shared.data.media.BackgroundStore
import com.adesk.app.shared.data.network.NetworkScanner
import com.adesk.app.shared.data.network.NetworkTools
import com.adesk.app.shared.data.remote.AiApi
import com.adesk.app.shared.data.repository.ChatRepository
import com.adesk.app.shared.data.repository.PromptRepository
import com.adesk.app.shared.data.repository.ProviderRepository
import com.adesk.app.shared.data.security.KeyVault
import com.adesk.app.shared.data.ssh.SshManager
import com.adesk.app.shared.data.ssh.SshTools
import com.adesk.app.shared.data.terminal.TerminalEngine
import com.adesk.app.shared.data.terminal.TerminalExecutor
import com.adesk.app.shared.data.terminal.TerminalExtensionManager
import com.adesk.app.shared.data.terminal.TerminalHistoryStore
import com.adesk.app.shared.data.update.UpdateRepository
import com.adesk.app.shared.data.usecase.ImportAttachmentUseCase
import com.adesk.app.shared.domain.usecase.AgentCommandRunner
import com.adesk.app.shared.domain.usecase.RecoverStaleStateUseCase
import com.adesk.app.shared.domain.usecase.SearchInChatUseCase
import com.adesk.app.shared.domain.usecase.SendMessageUseCase
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class AppContainer(context: Context) {
    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("AiDesk", "Фоновая ошибка: ${throwable.javaClass.simpleName}")
        AppLogger.error("Coroutine", "Фоновая ошибка", throwable)
    }
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
    val deviceProfile = DeviceProfile.detect(context)
    val memoryPolicy = MemoryPolicy(context, deviceProfile)

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    val httpClient = createHttpClient()
    val database = AiDeskDatabase.get(context)
    val keyVault = KeyVault(context)
    val backgroundStore = BackgroundStore(context)
    val settingsDataStore = SettingsDataStore(context)
    val apiClient = AiApi(json, httpClient)
    val providerRepository = ProviderRepository(database, keyVault, apiClient, json)
    val promptRepository = PromptRepository(database)
    val chatRepository = ChatRepository(database, settingsDataStore, context)
    val sendMessageUseCase = SendMessageUseCase(
        chatRepository, providerRepository, promptRepository, apiClient, settingsDataStore,
        deviceProfile.streamFlushMillis
    )
    val importAttachmentUseCase = ImportAttachmentUseCase(context, chatRepository)
    val recoverStaleStateUseCase = RecoverStaleStateUseCase(chatRepository)
    val searchInChatUseCase = SearchInChatUseCase(chatRepository)
    val updateRepository = UpdateRepository(context, json, httpClient)
    val appContext: Context = context.applicationContext
    val terminalEngine = TerminalEngine(context)
    val terminalHistory = TerminalHistoryStore(java.io.File(context.filesDir, "terminal/journal.json"))
    val terminalExtensions = TerminalExtensionManager(context, json, httpClient)
    val networkScanner = NetworkScanner(context)
    val networkTools = NetworkTools(networkScanner)
    val sshManager = SshManager(context)
    val sshTools = SshTools(sshManager)
    val terminalExecutor = TerminalExecutor(terminalEngine, terminalExtensions, networkTools, sshTools)
    val agentCommandRunner = AgentCommandRunner(terminalExecutor, terminalHistory)

    init {
        appScope.launch { terminalExtensions.ensureEnv() }
    }
}
