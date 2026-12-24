package com.adesk.app.core.util

import android.animation.ValueAnimator
import android.app.ActivityManager
import android.content.Context
import android.provider.Settings
import kotlin.math.sqrt

enum class DeviceTier { LOW, MEDIUM, HIGH }

/**
 * Профиль устройства: определяет запас памяти, ядра и класс Android,
 * чтобы подстроить окно сообщений, предзагрузку, анимации и частоту записи стрима.
 */
data class DeviceProfile(
    val tier: DeviceTier,
    val totalRamMb: Long,
    val memoryClassMb: Int,
    val cpuCores: Int,
    val lowRamDevice: Boolean,
    val messageWindowPage: Int,
    val prefetchAhead: Int,
    val prefetchOlderThreshold: Int,
    val animationsEnabled: Boolean,
    val streamFlushMillis: Long,
    val backgroundMaxPixels: Int?
) {
    fun backgroundDimensions(width: Int, height: Int): Pair<Int, Int> {
        val maxPixels = backgroundMaxPixels ?: return width to height
        val pixels = width.toLong() * height.toLong()
        if (pixels <= maxPixels) return width to height
        val scale = sqrt(maxPixels.toDouble() / pixels.toDouble())
        return maxOf(1, (width * scale).toInt()) to maxOf(1, (height * scale).toInt())
    }

    companion object {
        fun tierFor(
            totalRamMb: Long,
            memoryClassMb: Int,
            cpuCores: Int,
            lowRamDevice: Boolean
        ): DeviceTier = when {
            lowRamDevice || totalRamMb < 3072L || memoryClassMb < 192 || cpuCores <= 4 -> DeviceTier.LOW
            totalRamMb >= 6144L && cpuCores >= 8 && memoryClassMb >= 256 -> DeviceTier.HIGH
            else -> DeviceTier.MEDIUM
        }

        fun detect(context: Context): DeviceProfile {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val info = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(info)
            val totalMb = (info.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
            val memoryClass = am?.memoryClass ?: 128
            val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
            val lowRam = am?.isLowRamDevice == true
            val tier = tierFor(totalMb, memoryClass, cores, lowRam)
            val systemAnimationsEnabled = runCatching {
                Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
            }.getOrDefault(true) && ValueAnimator.areAnimatorsEnabled()
            return when (tier) {
                DeviceTier.LOW -> DeviceProfile(
                    tier = tier,
                    totalRamMb = totalMb,
                    memoryClassMb = memoryClass,
                    cpuCores = cores,
                    lowRamDevice = lowRam,
                    messageWindowPage = 40,
                    prefetchAhead = 20,
                    prefetchOlderThreshold = 8,
                    animationsEnabled = false,
                    streamFlushMillis = 1500L,
                    backgroundMaxPixels = 2_000_000
                )
                DeviceTier.MEDIUM -> DeviceProfile(
                    tier = tier,
                    totalRamMb = totalMb,
                    memoryClassMb = memoryClass,
                    cpuCores = cores,
                    lowRamDevice = lowRam,
                    messageWindowPage = 80,
                    prefetchAhead = 40,
                    prefetchOlderThreshold = 15,
                    animationsEnabled = systemAnimationsEnabled,
                    streamFlushMillis = 1000L,
                    backgroundMaxPixels = 4_000_000
                )
                DeviceTier.HIGH -> DeviceProfile(
                    tier = tier,
                    totalRamMb = totalMb,
                    memoryClassMb = memoryClass,
                    cpuCores = cores,
                    lowRamDevice = lowRam,
                    messageWindowPage = 100,
                    prefetchAhead = 60,
                    prefetchOlderThreshold = 20,
                    animationsEnabled = systemAnimationsEnabled,
                    streamFlushMillis = 700L,
                    backgroundMaxPixels = null
                )
            }
        }
    }
}
