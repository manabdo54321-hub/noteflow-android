package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** شاشة الجراف: بتتفتح على طول براوت "graph". */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class GraphScreenTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("graph")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun graphScreenOpens() {
        hilt.inject()
        // شاشة الجراف فيها WebView، فبنستنى بالـ polling بدل waitUntil.
        awaitTrue(30_000) {
            compose.descExists("اظهر الكل") || compose.descExists("أقصر مسار")
        }
    }
}
