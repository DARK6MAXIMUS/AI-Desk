package com.adesk.app.ui

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.adesk.app.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkspaceSmokeTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appStartsAndRendersWorkspace() {
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("AI Desk").fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodesWithText("Чат").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
