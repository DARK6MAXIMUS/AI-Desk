package com.adesk.app.feature.update.domain

import com.adesk.app.shared.data.update.UpdateState
import kotlinx.coroutines.flow.StateFlow

interface UpdateRepository {
    val state: StateFlow<UpdateState>
    suspend fun checkForUpdate()
    suspend fun downloadUpdate()
    fun installDownloaded(): Result<Unit>
}
