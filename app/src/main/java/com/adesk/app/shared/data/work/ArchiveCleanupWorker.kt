package com.adesk.app.shared.data.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.adesk.app.App
import kotlinx.coroutines.flow.first

class ArchiveCleanupWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as App).container
        val settings = container.settingsDataStore.settings.first()
        if (settings.autoCleanup) container.chatRepository.cleanupArchive()
        return Result.success()
    }
}
