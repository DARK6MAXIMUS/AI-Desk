package com.adesk.app.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(packageName = "com.adesk.app") {
            pressHome()
            startActivityAndWait()
            device.wait(Until.hasObject(By.text("AI Desk")), 5_000)

            val chat = device.findObject(By.res("chat_card"))
            if (chat != null) {
                chat.click()
                device.wait(Until.hasObject(By.res("chat_input")), 5_000)
                val cx = device.displayWidth / 2
                val top = (device.displayHeight * 0.3f).toInt()
                val bottom = (device.displayHeight * 0.75f).toInt()
                device.swipe(cx, bottom, cx, top, 12)
                device.swipe(cx, top, cx, bottom, 12)
                device.pressBack()
            }

            device.findObject(By.desc("Меню"))?.click()
            device.wait(Until.hasObject(By.text("Настройки")), 2_000)
            device.findObject(By.text("Настройки"))?.click()
            device.wait(Until.hasObject(By.res("settings_list")), 3_000)
            val cx = device.displayWidth / 2
            val top = (device.displayHeight * 0.3f).toInt()
            val bottom = (device.displayHeight * 0.75f).toInt()
            device.swipe(cx, bottom, cx, top, 12)
            device.swipe(cx, top, cx, bottom, 12)
            device.pressBack()
        }
    }
}
