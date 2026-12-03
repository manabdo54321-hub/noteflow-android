package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * العيب اللي بلّغ عنه عبدو: الكتابة من الصفحة الرئيسية من غير عنوان ما كانتش بتتحفظ.
 * الاختبار بيكتب نص من غير عنوان ويستنى ظهور «تم الحفظ» الحقيقي.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class QuickNoteSaveTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun quickNoteWithoutTitleIsSaved() {
        hilt.inject()

        compose.onNodeWithContentDescription("اكتب").performClick()
        compose.waitForIdle()

        compose.onAllNodesWithText("اكتب أفكارك هنا...")[0].performTextInput("اشتري لبن")

        // الحفظ بيحصل بعد 400ms + كتابة قاعدة البيانات.
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("✅ تم الحفظ").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(true)
    }
}
