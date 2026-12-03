package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * الأزرار اللي لسه مش متعملة (مزامنة/إشعارات/أمان/مظهر/تصدير/خريطة الروابط/تسجيل الخروج)
 * بتفضل ظاهرة وعليها «قريبًا»، والأهداف والوسوم والأرشيف موصولين فعلًا.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class DrawerComingSoonTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun comingSoonBadgesAndNewEntriesAreVisible() {
        hilt.inject()
        assertTrue("الدرج مش اتفتح", compose.openDrawer("drawer_الأهداف"))

        val badges = compose.onAllNodesWithText("قريبًا").fetchSemanticsNodes().size
        assertTrue("لافتات «قريبًا» مش ظاهرة في الدرج: $badges", badges >= 2)

        compose.clickTag("drawer_الأهداف")
        awaitTrue(20_000) { compose.tagExists("goals_screen") }
    }
}
