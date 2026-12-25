package com.adesk.app.feature.prompts

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adesk.app.App
import com.adesk.app.core.design.component.AppTopBar
import com.adesk.app.core.design.component.BackIconButton
import com.adesk.app.core.design.component.EmptyState
import com.adesk.app.core.design.component.rememberSmoothFlingBehavior
import com.adesk.app.core.design.component.screenContentPadding
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.shared.domain.model.PromptEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromptsScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as App
    val vm: PromptsViewModel = viewModel(factory = PromptsViewModel.factory())
    val prompts by vm.prompts.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            AppTopBar(
                title = "Инструкции для ИИ",
                subtitle = "Правила, которые ИИ получает перед ответом",
                navigationIcon = { BackIconButton(onBack) }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.openEditor(null) },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Создать") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (prompts.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Description,
                title = "Инструкций пока нет",
                subtitle = "Инструкция — это правило, которое ИИ получает перед каждым ответом. Например: «Отвечай коротко и простыми словами».",
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                flingBehavior = rememberSmoothFlingBehavior(),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = screenContentPadding(),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceM)
            ) {
                itemsIndexed(
                    prompts,
                    key = { _, p -> p.id },
                    contentType = { _, _ -> "prompt" }
                ) { index, p ->
                    PromptCard(
                        prompt = p,
                        modifier = Modifier.animateItem(),
                        canMoveUp = index > 0,
                        canMoveDown = index < prompts.lastIndex,
                        onMoveUp = { vm.moveUp(p.id) },
                        onMoveDown = { vm.moveDown(p.id) },
                        onActivate = { vm.setActive(p.id) },
                        onEdit = { vm.openEditor(p.id) },
                        onDuplicate = { vm.duplicate(p.id) },
                        onDelete = { vm.askDelete(p) }
                    )
                }
            }
        }
    }

    ui.editor?.let { editor ->
        AlertDialog(
            onDismissRequest = vm::closeEditor,
            title = { Text(if (editor.id == null) "Новая инструкция" else "Изменить инструкцию") },
            text = {
                Column {
                    OutlinedTextField(
                        value = editor.title,
                        onValueChange = vm::editTitle,
                        label = { Text("Название") },
                        placeholder = { Text("Например: Короткие ответы") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(DesignTokens.spaceS))
                    OutlinedTextField(
                        value = editor.body,
                        onValueChange = vm::editBody,
                        label = { Text("Текст инструкции") },
                        supportingText = { Text("Напишите, как ИИ должен отвечать: тон, язык, длина, запреты.") },
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth()
                    )
                    editor.error?.let {
                        Spacer(Modifier.height(DesignTokens.spaceS))
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = { TextButton(onClick = vm::saveEditor) { Text("Сохранить") } },
            dismissButton = { TextButton(onClick = vm::closeEditor) { Text("Отмена") } }
        )
    }

    ui.deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = vm::cancelDelete,
            title = { Text("Удалить инструкцию?") },
            text = { Text("Инструкция «${target.title}» будет удалена навсегда. Это действие нельзя отменить.") },
            confirmButton = { TextButton(onClick = vm::confirmDelete) { Text("Удалить", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = vm::cancelDelete) { Text("Отмена") } }
        )
    }
}

@Composable
private fun PromptCard(
    prompt: PromptEntity,
    modifier: Modifier = Modifier,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(DesignTokens.radiusM)
    ) {
        Column(Modifier.padding(DesignTokens.spaceL)) {
            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceXs)
            ) {
                Text(prompt.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(
                    Icons.Outlined.DragHandle,
                    contentDescription = "Перетащить инструкцию",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(DesignTokens.iconSizeM)
                        .pointerInput(prompt.id, canMoveUp, canMoveDown) {
                            var accumulated = 0f
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                accumulated += dragAmount.y
                                val threshold = 44.dp.toPx()
                                if (accumulated > threshold && canMoveDown) {
                                    onMoveDown()
                                    accumulated = 0f
                                } else if (accumulated < -threshold && canMoveUp) {
                                    onMoveUp()
                                    accumulated = 0f
                                }
                            }
                        }
                )
                IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                    Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Поднять выше")
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Опустить ниже")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)) {
                if (prompt.isActive) {
                    Text("сейчас используется", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                if (prompt.isBuiltIn) {
                    Text("встроенная", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(DesignTokens.spaceS))
            Text(
                text = prompt.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(DesignTokens.spaceS))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState(), flingBehavior = rememberSmoothFlingBehavior()),
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)
            ) {
                if (!prompt.isActive) {
                    TextButton(onClick = onActivate) { Text("Использовать") }
                }
                TextButton(onClick = onEdit) { Text("Изменить") }
                TextButton(onClick = onDuplicate) { Text("Сделать копию") }
                TextButton(onClick = onDelete) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}
