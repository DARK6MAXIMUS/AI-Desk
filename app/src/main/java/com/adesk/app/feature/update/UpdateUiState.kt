package com.adesk.app.feature.update

import androidx.compose.runtime.Immutable
import com.adesk.app.shared.data.update.UpdateState

@Immutable
data class UpdateUiState(
    val state: UpdateState = UpdateState()
)

sealed interface UpdateEvent {
    data object Check : UpdateEvent
    data object Download : UpdateEvent
}
