package com.adesk.app.core.util

import android.content.Context
import coil.Coil
import java.io.File

/**
 * Умная политика памяти: кэш изображений и временные файлы обновлений
 * освобождаются по сигналам системы, размер кэша зависит от класса устройства.
 */
class MemoryPolicy(
    private val context: Context,
    private val deviceProfile: DeviceProfile
) {
    fun imageCachePercent(): Double = when (deviceProfile.tier) {
        DeviceTier.LOW -> 0.12
        DeviceTier.MEDIUM -> 0.20
        DeviceTier.HIGH -> 0.25
    }

    fun onTrimMemory(level: Int) {
        clearImageCache()
        if (level >= 40) pruneOldUpdates()
    }

    fun onLowMemory() {
        clearImageCache()
        pruneOldUpdates()
    }

    fun clearImageCache() {
        Coil.imageLoader(context).memoryCache?.clear()
    }

    private fun pruneOldUpdates() {
        val dir = File(context.cacheDir, "updates")
        val cutoff = System.currentTimeMillis() - UPDATE_KEEP_MS
        dir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) file.delete()
        }
    }

    private companion object {
        const val UPDATE_KEEP_MS = 7L * 24 * 60 * 60 * 1000
    }
}
