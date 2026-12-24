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

/**
 * Сценарий генерации требует настроенного сервиса ИИ и хотя бы одного чата.
 * Если чата нет, сценарий завершается без отправки запроса.
 */
@RunWith(AndroidJUnit4::class)
class GenerationBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun streamReplyFrames() = rule.measureRepeated(
        packageName = "com.adesk.app",
        metrics = listOf(FrameTimingMetric()),
        iterations = 3,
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
            device.wait(Until.hasObject(By.res("chat_text_field")), 5_000)
            val field = device.findObject(By.res("chat_text_field"))
            if (field != null) {
                field.click()
                device.executeShellCommand("input text Hello")
                device.wait(Until.hasObject(By.desc("Отправить сообщение")), 2_000)
                device.findObject(By.desc("Отправить сообщение"))?.click()
                device.waitForIdle(5_000)
            }
            device.pressBack()
        }
    }
}
