package com.adesk.app.feature.update

import com.adesk.app.shared.data.update.UpdateState

internal object UpdateUiMapper {
    fun toUi(state: UpdateState): UpdateUiState = UpdateUiState(state = state)
}
