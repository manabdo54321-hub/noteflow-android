package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** الإعدادات: خيارات النسخ الاحتياطي ظاهرة، واستيراد نسخة بيسأل الأول و«إلغاء» بيقفل الحوار. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SettingsBackupInstrumentedTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun backupOptionsAndImportConfirm() {
        hilt.inject()
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithText("WELCOME BACK").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("WELCOME BACK").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("إعدادات التطبيق").performClick()
        compose.waitForIdle()

        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithText("تصدير نسخة احتياطية").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("استيراد من نسخة احتياطية").performClick()
        compose.waitForIdle()

        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("استيراد نسخة احتياطية؟").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("إلغاء").performClick()
        compose.waitForIdle()

        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("استيراد نسخة احتياطية؟").fetchSemanticsNodes().isEmpty()
        }
    }
}
