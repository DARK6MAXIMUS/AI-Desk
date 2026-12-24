package com.adesk.app.macrobenchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun openAndScrollChat() = rule.measureRepeated(
        packageName = "com.adesk.app",
        metrics = listOf(FrameTimingMetric()),
        iterations = 5,
        startupMode = StartupMode.WARM,
        compilationMode = CompilationMode.Partial(),
        setupBlock = {
            pressHome()
            startActivityAndWait()
            device.wait(Until.hasObject(By.res("chat_card")), 5_000)
        }
    ) {
        val card = device.findObject(By.res("chat_card"))
        if (card != null) {
            card.click()
            device.wait(Until.hasObject(By.res("chat_input")), 5_000)
            val cx = device.displayWidth / 2
            val top = (device.displayHeight * 0.3f).toInt()
            val bottom = (device.displayHeight * 0.75f).toInt()
            repeat(3) {
                device.swipe(cx, bottom, cx, top, 12)
                device.swipe(cx, top, cx, bottom, 12)
            }
            device.pressBack()
        }
    }
}
