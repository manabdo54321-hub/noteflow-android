package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * كل شاشة رئيسية: بتفتح من القائمة الجانبية من غير كراش، وفيها عنصرها الأساسي.
 * كل اختبار بيفتح الشاشة من جديد عشان الحالة متتأثرش.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ScreensSmokeTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openFromDrawer(label: String) {
        compose.onNodeWithContentDescription("القائمة").performClick()
        compose.waitForIdle()
        compose.onNodeWithText(label).performClick()
        compose.waitForIdle()
    }

    private fun waitForText(text: String, timeout: Long = 15_000) {
        compose.waitUntil(timeoutMillis = timeout) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun notesScreenOpens() {
        hilt.inject()
        openFromDrawer("الملاحظات")
        compose.waitForIdle()
        // شاشة الملاحظات فيها زر إضافة أو قائمة؛ المهم إن النشاط لسه شغال.
        compose.onNodeWithContentDescription("إضافة").performClick()
        compose.waitForIdle()
    }

    @Test
    fun statsScreenOpens() {
        hilt.inject()
        openFromDrawer("الإحصائيات")
        compose.waitForIdle()
        waitForText("الإحصائيات")
    }

    @Test
    fun tasksScreenOpensFromDrawer() {
        hilt.inject()
        openFromDrawer("المهام")
        waitForText("المهام")
    }
}
