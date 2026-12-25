package com.adesk.app.feature.chat.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.adesk.app.core.design.theme.DesignTokens
import com.adesk.app.shared.domain.model.MessageEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Стрелки прокрутки живут отдельно от списка сообщений:
 * их появление и скрытие не перерисовывают переписку.
 */
@Composable
internal fun ChatScrollArrows(
    listState: LazyListState,
    msgs: List<MessageEntity>,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val scrolling by remember { derivedStateOf { listState.isScrollInProgress } }
    var visible by remember { mutableStateOf(false) }
    var arrowBusy by remember { mutableStateOf(false) }

    LaunchedEffect(scrolling) {
        if (scrolling) {
            visible = true
        } else if (visible) {
            delay(DesignTokens.arrowsIdleHideMillis)
            visible = false
        }
    }

    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(DesignTokens.arrowsFadeInMillis)),
            exit = fadeOut(tween(DesignTokens.arrowsFadeOutMillis))
        ) {
            Column(
                modifier = Modifier.padding(DesignTokens.spaceS),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.spaceS)
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        if (arrowBusy) return@SmallFloatingActionButton
                        arrowBusy = true
                        scope.launch {
                            try {
                                listState.animateScrollToItem(0)
                                delay(DesignTokens.arrowsIdleHideMillis)
                            } finally {
                                arrowBusy = false
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) { Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Наверх") }
                SmallFloatingActionButton(
                    onClick = {
                        if (arrowBusy || msgs.isEmpty()) return@SmallFloatingActionButton
                        arrowBusy = true
                        scope.launch {
                            try {
                                listState.animateScrollToItem(msgs.size - 1)
                                delay(DesignTokens.arrowsIdleHideMillis)
                            } finally {
                                arrowBusy = false
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Вниз") }
            }
        }
    }
}
