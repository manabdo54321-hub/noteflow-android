package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** شاشة البحث: بتفتح من الرئيسية وبتعرض حالة البداية. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SearchScreenInstrumentedTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun searchScreenOpensWithEmptyState() {
        hilt.inject()
        compose.onNodeWithContentDescription("بحث").performClick()
        awaitTrue(25_000) {
            compose.onAllNodesWithText("ابدأ الكتابة للبحث").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
