package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** الإعدادات: بتتفتح على طول براوت "settings" — خيارات النسخ الاحتياطي واستيراد بيسأل الأول. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SettingsBackupInstrumentedTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("settings")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun backupOptionsAndImportConfirm() {
        hilt.inject()
        awaitTrue(25_000) { compose.tagExists("settings_screen") }

        awaitTrue(25_000) {
            compose.onAllNodesWithText("تصدير نسخة احتياطية").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("استيراد من نسخة احتياطية")[0].performClick()
        awaitTrue(15_000) {
            compose.onAllNodesWithText("استيراد نسخة احتياطية؟").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("إلغاء")[0].performClick()
        awaitTrue(15_000) {
            compose.onAllNodesWithText("استيراد نسخة احتياطية؟").fetchSemanticsNodes().isEmpty()
        }
    }
}
