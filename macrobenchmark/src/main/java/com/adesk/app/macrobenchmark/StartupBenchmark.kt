package com.adesk.app.macrobenchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StartupBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun coldStartupBaselineProfiles() = startup(CompilationMode.Partial())

    @Test
    fun coldStartupNone() = startup(CompilationMode.None())

    private fun startup(compilationMode: CompilationMode) {
        rule.measureRepeated(
            packageName = "com.adesk.app",
            metrics = listOf(StartupTimingMetric()),
            iterations = 5,
            startupMode = StartupMode.COLD,
            compilationMode = compilationMode,
            setupBlock = { pressHome() }
        ) {
            startActivityAndWait()
            device.wait(Until.hasObject(By.text("AI Desk")), 5_000)
        }
    }
}
