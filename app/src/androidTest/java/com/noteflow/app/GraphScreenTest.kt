package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** فتح شاشة الجراف من الصفحة الرئيسية: لازم تظهر أدواتها من غير كراش. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class GraphScreenTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun graphScreenOpens() {
        hilt.inject()
        compose.onNodeWithContentDescription("الجراف").performClick()

        // شاشة الجراف فيها WebView، فبنستنى بالـ polling بدل waitUntil.
        awaitTrue(30_000) {
            compose.onAllNodesWithContentDescription("اظهر الكل").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithContentDescription("أقصر مسار").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
