package com.adesk.app.feature.update.data

import com.adesk.app.feature.update.domain.UpdateRepository
import com.adesk.app.shared.data.update.UpdateState
import kotlinx.coroutines.flow.StateFlow
import com.adesk.app.shared.data.update.UpdateRepository as SharedUpdateRepository

class UpdateRepositoryImpl(private val repo: SharedUpdateRepository) : UpdateRepository {
    override val state: StateFlow<UpdateState> = repo.state
    override suspend fun checkForUpdate() = repo.checkForUpdate()
    override suspend fun downloadUpdate() = repo.downloadUpdate()
    override fun installDownloaded(): Result<Unit> = repo.installDownloaded()
}
