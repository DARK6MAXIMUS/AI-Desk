package com.adesk.app.shared.domain.usecase

import com.adesk.app.core.util.DeviceProfile
import com.adesk.app.core.util.DeviceTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceProfileTest {

    @Test
    fun lowEndDeviceDetectedByRam() {
        assertEquals(DeviceTier.LOW, DeviceProfile.tierFor(2048L, 256, 8, false))
    }

    @Test
    fun lowEndDeviceDetectedByLowRamFlag() {
        assertEquals(DeviceTier.LOW, DeviceProfile.tierFor(8192L, 512, 8, true))
    }

    @Test
    fun lowEndDeviceDetectedByCores() {
        assertEquals(DeviceTier.LOW, DeviceProfile.tierFor(4096L, 256, 4, false))
    }

    @Test
    fun highEndDeviceDetected() {
        assertEquals(DeviceTier.HIGH, DeviceProfile.tierFor(8192L, 256, 8, false))
    }

    @Test
    fun middleDeviceDetected() {
        assertEquals(DeviceTier.MEDIUM, DeviceProfile.tierFor(4096L, 256, 8, false))
    }

    @Test
    fun backgroundDimensionsRespectPixelLimit() {
        val profile = DeviceProfile(
            tier = DeviceTier.LOW,
            totalRamMb = 2048L,
            memoryClassMb = 128,
            cpuCores = 4,
            lowRamDevice = false,
            messageWindowPage = 40,
            prefetchAhead = 20,
            prefetchOlderThreshold = 8,
            animationsEnabled = false,
            streamFlushMillis = 1500L,
            backgroundMaxPixels = 2_000_000
        )
        val (width, height) = profile.backgroundDimensions(1080, 2400)
        assertTrue(width.toLong() * height.toLong() <= 2_000_000L)
        assertEquals(1080 to 2400, profile.copy(backgroundMaxPixels = null).backgroundDimensions(1080, 2400))
    }
}
