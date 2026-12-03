package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * الشاشات بتفتح من القائمة الجانبية — الاختبار ده مخصص للدرج نفسه.
 * لو الدرج ما فتحش، [openDrawer] بيطبع شجرة الـsemantics الحقيقية في اللوج قبل الفشل.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ScreensSmokeTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openFromDrawer(itemTag: String, screenTag: String) {
        org.junit.Assert.assertTrue("الدرج مش اتفتح ($itemTag)", compose.openDrawer(itemTag))
        compose.clickTag(itemTag)
        awaitTrue(25_000) { compose.tagExists(screenTag) }
    }

    @Test
    fun notesScreenOpens() {
        hilt.inject()
        openFromDrawer("drawer_الملاحظات", "notes_screen")
        compose.clickTag("notes_new")
        awaitTrue(25_000) { compose.tagExists("tb_bold") }
    }

    @Test
    fun statsScreenOpens() {
        hilt.inject()
        openFromDrawer("drawer_الإحصائيات", "stats_screen")
    }

    @Test
    fun tasksScreenOpensFromDrawer() {
        hilt.inject()
        openFromDrawer("drawer_المهام", "tasks_add")
    }
}
