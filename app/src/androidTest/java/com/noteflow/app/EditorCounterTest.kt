
package com.noteflow.app

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.model.Note
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import javax.inject.Inject

/**
 * البند ١٧ (تكملة): عدّاد الكلمات والحروف اللي جوه شاشة المحرر.
 *
 * السيناريو: نفتح ملاحظة موجودة ← «تعديل» ← نكتب نص عربي جوه المحرر نفسه
 * (BasicTextField بتاع NoteComposeEditor) ← نقرأ العدّاد من الشاشة.
 *
 * المطلوب إثباته: العدّاد بيتحدّث، أرقامه لاتينية، والأرقام معقولة بالنسبة للنص.
 * وبعدها نكتب نص فيه تنسيق (# و **) ونتأكد إن علامات الماركداون **مش** بتتحسب
 * ككلمات — ده اللي عبدو اشتكى منه.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class EditorCounterTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("notes")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var repo: NoteRepository

    @Test
    fun editorCounterCountsVisibleArabicAndIgnoresMarkdown() {
        hilt.inject()
        val title = "ملاحظة العدّاد"
        val id = runBlocking { repo.saveNote(Note(title = title, content = "")) }

        compose.awaitOrDump("قائمة الملاحظات", 30_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(2_000)
        compose.onAllNodesWithText(title)[0].performClick()

        compose.awaitOrDump("شاشة الملاحظة", 25_000) {
            compose.onAllNodesWithText("تعديل").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(2_000)
        compose.onAllNodesWithText("تعديل")[0].performClick()

        compose.awaitOrDump("محرر الملاحظة", 25_000) {
            compose.onAllNodesWithTag(EDITOR_TAG).fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(1_500)

        // ١) نص عربي بسيط.
        val plainText = "مرحبا يا عبدو"
        typeIntoEditor(plainText)
        Thread.sleep(2_000)
        val counter = counterText()
        Log.e(TAG, "COUNTER_PLAIN=[$counter] EXPECT_WORDS=3 EXPECT_CHARS=13")
        captureScreenshotToLog()
        assertCounter(counter, words = 3, chars = 13)

        // ٢) نص فيه تنسيق ماركداون: «# عنوان» و«**غامق**».
        val mdText = "# عنوان\n\n**غامق** ونص"
        typeIntoEditor(mdText)
        Thread.sleep(2_000)
        val counterMd = counterText()
        Log.e(TAG, "COUNTER_MARKDOWN=[$counterMd] EXPECT_WORDS=3 EXPECT_CHARS=13")
        captureScreenshotToLog()
        assertCounter(counterMd, words = 3, chars = 13)

        val saved = runBlocking { repo.getNoteById(id) }
        Log.e(TAG, "SAVED_CONTENT=[" + (saved?.content ?: "null") + "]")
        Thread.sleep(2_000)
    }

    private fun typeIntoEditor(text: String) {
        val nodes = compose.onAllNodesWithTag(EDITOR_TAG)
        runCatching { nodes[0].performScrollTo() }
        nodes[0].performTextReplacement(text)
    }

    private fun assertCounter(counter: String?, words: Int, chars: Int) {
        assertTrue("العدّاد مش ظاهر على الشاشة", counter != null)
        val digits = counter!!.filter { it.isDigit() }
        assertTrue("العدّاد فيه أرقام مش لاتينية: $counter", digits.isNotEmpty() && digits.all { it in '0'..'9' })
        val actualWords = Regex("(\\d+) كلمة").find(counter)?.groupValues?.get(1)?.toIntOrNull()
        val actualChars = Regex("(\\d+) حرف").find(counter)?.groupValues?.get(1)?.toIntOrNull()
        Log.e(TAG, "COUNTER_PARSED words=$actualWords chars=$actualChars")
        assertEquals("عدد الكلمات غلط في «$counter»", words, actualWords)
        assertEquals("عدد الحروف غلط في «$counter»", chars, actualChars)
    }

    /** نص العدّاد اللي على الشاشة، أو null لو مش موجود. */
    private fun counterText(): String? = runCatching {
        val nodes = compose.onAllNodesWithTag(COUNTER_TAG).fetchSemanticsNodes()
        if (nodes.isEmpty()) return null
        nodes[0].config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }
    }.getOrNull()

    private fun captureScreenshotToLog() {
        val shot = runCatching {
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        }.getOrNull()
        if (shot == null) {
            Log.e(TAG, "SHOT_FAILED")
            return
        }
        val width = 360
        val height = (shot.height * width / shot.width.toFloat()).toInt().coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(shot, width, height, true)
        val out = ByteArrayOutputStream()
        small.compress(Bitmap.CompressFormat.JPEG, 55, out)
        val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        val chunk = 1000
        val total = (encoded.length + chunk - 1) / chunk
        Log.e(TAG, "SHOT_BEGIN " + shot.width + "x" + shot.height + " parts=" + total)
        for (i in 0 until total) {
            Log.e(TAG, "SHOT_PART " + (i + 1) + "/" + total + " " +
                encoded.substring(i * chunk, minOf(encoded.length, (i + 1) * chunk)))
        }
        Log.e(TAG, "SHOT_END")
    }

    private companion object {
        const val TAG = "NF_COUNTER"
        const val EDITOR_TAG = "note_editor_input"
        const val COUNTER_TAG = "note_counter"
    }
}
