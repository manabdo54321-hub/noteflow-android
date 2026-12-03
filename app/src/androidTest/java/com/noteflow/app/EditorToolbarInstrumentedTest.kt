package com.noteflow.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.input.TextFieldValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.noteflow.app.ui.components.ObsidianToolbar
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * العيب اللي بلّغ عنه عبدو: الضغط على # أو [[ في شريط أدوات المحرر كان بيقفل التطبيق.
 * الاختبار ده بيدوس الزرارين فعلًا ويتأكد إن النص اتغيّر والتطبيق لسه شغال.
 */
@RunWith(AndroidJUnit4::class)
class EditorToolbarInstrumentedTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun tagAndWikiLinkButtonsInsertTextWithoutCrashing() {
        var value by mutableStateOf(TextFieldValue("ملاحظة"))
        compose.setContent {
            val state = remember { mutableStateOf(TextFieldValue("ملاحظة")) }
            value = state.value
            Column {
                BasicTextField(
                    value = state.value,
                    onValueChange = { state.value = it },
                    modifier = Modifier
                )
                ObsidianToolbar(
                    value = state.value,
                    onValueChange = { state.value = it }
                )
            }
        }

        compose.onNodeWithText("#").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("[[").performClick()
        compose.waitForIdle()

        assertTrue("التاج لازم يتحط في النص", value.text.contains("#"))
        assertTrue("رابط الويكي لازم يتحط في النص", value.text.contains("[["))
    }
}
