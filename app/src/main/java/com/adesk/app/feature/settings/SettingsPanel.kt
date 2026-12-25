package com.adesk.app.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.core.design.component.AppTopBar
import com.adesk.app.core.design.component.BackIconButton
import com.adesk.app.core.design.component.HelpDialog

/**
 * Правая панель рабочего пространства: настройки, сгруппированные по
 * каталогам. Корень — список из пяти категорий, внутри категории — её разделы.
 * Так настройки не «расползаются» одной длинной лентой, а физический «Назад»
 * возвращает из категории к списку, а не закрывает приложение.
 */
@Composable
fun SettingsPanel(
    onOpenChatList: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenPrompts: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenNetScan: () -> Unit,
    onOpenSsh: () -> Unit
) {
    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory())
    val ui by vm.ui.collectAsStateWithLifecycle()
    val message = ui.message
    val snackbarHostState = remember { SnackbarHostState() }
    var categoryId by rememberSaveable { mutableStateOf<String?>(null) }
    val category = SettingsCategory.fromId(categoryId)
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    val nav = SettingsNavigation(
        openChatList = onOpenChatList,
        openProviders = onOpenProviders,
        openPrompts = onOpenPrompts,
        openArchive = onOpenArchive,
        openThemes = onOpenThemes,
        openUpdate = onOpenUpdate,
        openTerminal = onOpenTerminal,
        openNetScan = onOpenNetScan,
        openSsh = onOpenSsh
    )

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    BackHandler(enabled = category != null) {
        categoryId = null
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            if (category == null) {
                AppTopBar(
                    title = "Настройки",
                    subtitle = SettingsUiMapper.settingsSubtitle(),
                    navigationIcon = {
                        IconButton(onClick = onOpenChatList) {
                            Icon(Icons.Outlined.Forum, contentDescription = "К списку чатов")
                        }
                    }
                )
            } else {
                AppTopBar(
                    title = category.title,
                    subtitle = category.subtitle,
                    navigationIcon = { BackIconButton { categoryId = null } }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        AnimatedContent(
            targetState = category,
            modifier = Modifier.fillMaxSize().padding(padding),
            transitionSpec = {
                (
                    fadeIn(tween(180)) +
                        slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 14 }
                ) togetherWith (
                    fadeOut(tween(120)) +
                        slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { -it / 20 }
                )
            },
            label = "settingsCategory"
        ) { current ->
            if (current == null) {
                SettingsCategoryList(onSelect = { categoryId = it.id })
            } else {
                SettingsCategoryDetails(
                    category = current,
                    settings = ui.settings,
                    totalTokens = ui.totalTokens,
                    vm = vm,
                    nav = nav,
                    onShowHelp = { showHelp = true },
                    onRequestReset = { showResetDialog = true }
                )
            }
        }
    }

    if (showHelp) {
        HelpDialog(onDismiss = { showHelp = false })
    }
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Сбросить настройки?") },
            text = {
                Text(
                    "Тема, лимиты, режим ИИ, размер шрифта терминала и остальные параметры вернутся к значениям по умолчанию. " +
                        "Чаты, сервисы ИИ, ключи и расширения останутся на месте."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        vm.resetSettings()
                    }
                ) { Text("Сбросить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Отмена") }
            }
        )
    }
}
