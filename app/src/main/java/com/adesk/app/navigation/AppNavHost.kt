package com.adesk.app.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.design.component.LocalAppMessenger
import com.adesk.app.core.design.theme.AIDeskTheme
import com.adesk.app.core.design.theme.LocalAppSettings
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.archive.ArchiveScreen
import com.adesk.app.feature.chatinfo.ChatInfoScreen
import com.adesk.app.feature.netscan.NetScanScreen
import com.adesk.app.feature.prompts.PromptsScreen
import com.adesk.app.feature.providers.ProvidersScreen
import com.adesk.app.feature.ssh.SshScreen
import com.adesk.app.feature.terminal.TerminalScreen
import com.adesk.app.feature.themes.ThemesScreen
import com.adesk.app.feature.update.UpdateScreen
import com.adesk.app.feature.workspace.WorkspaceScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppNavHost() {
    val settings by AppGraph.container.settingsDataStore.settings.collectAsStateWithLifecycle(
        initialValue = AppSettings()
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val messenger: (String) -> Unit = remember(snackbarHostState, scope) {
        { message ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
            }
        }
    }
    CompositionLocalProvider(
        LocalAppSettings provides settings,
        LocalAppMessenger provides messenger
    ) {
        AIDeskTheme(theme = settings.theme) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .semantics { testTagsAsResourceId = true }
            ) {
                NavHostContent()
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun NavHostContent() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = WorkspaceRoute(),
        enterTransition = {
            fadeIn(tween(220)) +
                slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 10 } +
                scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.98f)
        },
        exitTransition = {
            fadeOut(tween(160)) +
                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 12 } +
                scaleOut(tween(220, easing = FastOutSlowInEasing), targetScale = 0.99f)
        },
        popEnterTransition = {
            fadeIn(tween(220)) +
                slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 10 } +
                scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.98f)
        },
        popExitTransition = {
            fadeOut(tween(160)) +
                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 12 } +
                scaleOut(tween(220, easing = FastOutSlowInEasing), targetScale = 0.99f)
        }
    ) {
        composable<WorkspaceRoute> { entry ->
            val route = entry.toRoute<WorkspaceRoute>()
            WorkspaceScreen(
                initialChatId = route.chatId.takeIf { it > 0L },
                onOpenChatInfo = { id -> navController.navigate(ChatInfoRoute(id)) },
                onOpenTerminal = { navController.navigate(TerminalRoute) },
                onOpenNetScan = { navController.navigate(NetScanRoute) },
                onOpenSsh = { navController.navigate(SshRoute) },
                onOpenProviders = { navController.navigate(ProvidersRoute) },
                onOpenPrompts = { navController.navigate(PromptsRoute) },
                onOpenArchive = { navController.navigate(ArchiveRoute) },
                onOpenThemes = { navController.navigate(ThemesRoute) },
                onOpenUpdate = { navController.navigate(UpdateRoute) }
            )
        }
        composable<ProvidersRoute> { ProvidersScreen(onBack = { navController.popBackStack() }) }
        composable<PromptsRoute> { PromptsScreen(onBack = { navController.popBackStack() }) }
        composable<ArchiveRoute> { ArchiveScreen(onBack = { navController.popBackStack() }) }
        composable<ThemesRoute> { ThemesScreen(onBack = { navController.popBackStack() }) }
        composable<UpdateRoute> { UpdateScreen(onBack = { navController.popBackStack() }) }
        composable<TerminalRoute> { TerminalScreen(onBack = { navController.popBackStack() }) }
        composable<NetScanRoute> { NetScanScreen(onBack = { navController.popBackStack() }) }
        composable<SshRoute> { SshScreen(onBack = { navController.popBackStack() }) }
        composable<ChatInfoRoute> { entry ->
            val route = entry.toRoute<ChatInfoRoute>()
            ChatInfoScreen(
                chatId = route.chatId,
                onBack = { navController.popBackStack() },
                onOpenChat = { id ->
                    navController.navigate(WorkspaceRoute(id)) {
                        popUpTo<WorkspaceRoute> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}
