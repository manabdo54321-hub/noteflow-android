package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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

    private fun openLeftDrawer() {
        compose.onAllNodesWithContentDescription("القائمة")[0].performClick()
        awaitTrue(10_000) {
            compose.onAllNodesWithTag("drawer_الأهداف").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun comingSoonBadgesAndNewEntriesAreVisible() {
        hilt.inject()
        openLeftDrawer()

        val badges = compose.onAllNodesWithText("قريبًا").fetchSemanticsNodes().size
        assertTrue("لافتات «قريبًا» مش ظاهرة في الدرج: $badges", badges >= 2)

        compose.onNodeWithTag("drawer_الأهداف").performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithTag("goals_screen").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
