package com.adesk.app

import android.app.Application
import android.os.StrictMode
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import com.adesk.app.core.util.AppLogger
import com.adesk.app.core.util.DeviceTier
import com.adesk.app.di.AppContainer
import com.adesk.app.di.AppGraph
import com.adesk.app.shared.data.work.ArchiveCleanupWorker
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

class App : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun newImageLoader(): ImageLoader {
        val lowEnd = ::container.isInitialized && container.deviceProfile.tier == DeviceTier.LOW
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (lowEnd) 0.12 else 0.25)
                    .build()
            }
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::container.isInitialized) container.memoryPolicy.onTrimMemory(level)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (::container.isInitialized) container.memoryPolicy.onLowMemory()
    }

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
        }
        AppLogger.init(this)
        container = AppContainer(this)
        AppLogger.info("App", "Старт приложения ${BuildConfig.VERSION_NAME}")
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            AppLogger.error("Crash", "Необработанная ошибка в потоке ${thread.name}", throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }
        AppGraph.init(container)
        container.appScope.launch {
            File(this@App.cacheDir, "attachments").deleteRecursively()
            container.promptRepository.ensureBuiltIn()
            container.recoverStaleStateUseCase()
            if (!container.settingsDataStore.wasUpdateChecked()) {
                container.settingsDataStore.markUpdateChecked()
                container.updateRepository.checkForUpdate()
            }
            val cleanup = PeriodicWorkRequestBuilder<ArchiveCleanupWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(this@App).enqueueUniquePeriodicWork(
                "archive_cleanup",
                ExistingPeriodicWorkPolicy.KEEP,
                cleanup
            )
        }
    }
}
