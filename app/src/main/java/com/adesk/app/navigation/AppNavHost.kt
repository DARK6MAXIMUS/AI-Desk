package com.adesk.app.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.adesk.app.core.datastore.AppSettings
import com.adesk.app.core.design.theme.AIDeskTheme
import com.adesk.app.core.design.theme.LocalAppSettings
import com.adesk.app.di.AppGraph
import com.adesk.app.feature.archive.ArchiveScreen
import com.adesk.app.feature.chat.ChatScreen
import com.adesk.app.feature.chatinfo.ChatInfoScreen
import com.adesk.app.feature.home.HomeScreen
import com.adesk.app.feature.prompts.PromptsScreen
import com.adesk.app.feature.providers.ProvidersScreen
import com.adesk.app.feature.settings.SettingsScreen
import com.adesk.app.feature.terminal.TerminalScreen
import com.adesk.app.feature.themes.ThemesScreen
import com.adesk.app.feature.update.UpdateScreen

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppNavHost() {
    val settings by AppGraph.container.settingsDataStore.settings.collectAsStateWithLifecycle(
        initialValue = AppSettings()
    )
    CompositionLocalProvider(LocalAppSettings provides settings) {
        AIDeskTheme(theme = settings.theme) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .semantics { testTagsAsResourceId = true }
            ) {
                NavHostContent()
            }
        }
    }
}

@Composable
private fun NavHostContent() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        enterTransition = {
            fadeIn(tween(200)) + slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 10 }
        },
        exitTransition = {
            fadeOut(tween(150)) + slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 12 }
        },
        popEnterTransition = {
            fadeIn(tween(200)) + slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 10 }
        },
        popExitTransition = {
            fadeOut(tween(150)) + slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 12 }
        }
    ) {
        composable<HomeRoute> {
            HomeScreen(
                onOpenProviders = { navController.navigate(ProvidersRoute) },
                onOpenPrompts = { navController.navigate(PromptsRoute) },
                onOpenArchive = { navController.navigate(ArchiveRoute) },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onOpenThemes = { navController.navigate(ThemesRoute) },
                onOpenUpdate = { navController.navigate(UpdateRoute) },
                onOpenTerminal = { navController.navigate(TerminalRoute) },
                onOpenChat = { id -> navController.navigate(ChatRoute(id)) }
            )
        }
        composable<ProvidersRoute> { ProvidersScreen(onBack = { navController.popBackStack() }) }
        composable<PromptsRoute> { PromptsScreen(onBack = { navController.popBackStack() }) }
        composable<ArchiveRoute> { ArchiveScreen(onBack = { navController.popBackStack() }) }
        composable<SettingsRoute> {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenProviders = { navController.navigate(ProvidersRoute) },
                onOpenPrompts = { navController.navigate(PromptsRoute) },
                onOpenThemes = { navController.navigate(ThemesRoute) },
                onOpenUpdate = { navController.navigate(UpdateRoute) },
                onOpenTerminal = { navController.navigate(TerminalRoute) }
            )
        }
        composable<ThemesRoute> { ThemesScreen(onBack = { navController.popBackStack() }) }
        composable<UpdateRoute> { UpdateScreen(onBack = { navController.popBackStack() }) }
        composable<TerminalRoute> { TerminalScreen(onBack = { navController.popBackStack() }) }
        composable<ChatRoute> { entry ->
            val route = entry.toRoute<ChatRoute>()
            ChatScreen(
                chatId = route.chatId,
                onBack = { navController.popBackStack() },
                onOpenInfo = { id -> navController.navigate(ChatInfoRoute(id)) },
                onOpenTerminal = { navController.navigate(TerminalRoute) }
            )
        }
        composable<ChatInfoRoute> { entry ->
            val route = entry.toRoute<ChatInfoRoute>()
            ChatInfoScreen(
                chatId = route.chatId,
                onBack = { navController.popBackStack() },
                onOpenChat = { id -> navController.navigate(ChatRoute(id)) }
            )
        }
    }
}