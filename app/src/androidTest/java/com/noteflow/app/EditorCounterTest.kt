package com.noteflow.app

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.model.Note
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * البند ١٧ (تكملة): عدّاد الكلمات والحروف اللي جوه شاشة المحرر.
 *
 * السيناريو الحقيقي: نفتح ملاحظة موجودة ← «تعديل» ← نكتب نص عربي جوه المحرر نفسه
 * (CodeMirror جوه WebView) ← نقرأ العدّاد من الشاشة.
 *
 * المطلوب إثباته: العدّاد بيتحدّث، وأرقامه لاتينية مش عربية، والأرقام معقولة
 * بالنسبة للنص المكتوب. ونسجّل كمان العدّاد بعد ما نكتب **غامق** عشان نعرف
 * إذا كانت علامات الماركداون بتتحسب (بند منفصل مش إصلاح صامت).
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
    fun editorCounterCountsTypedArabicWithLatinDigits() {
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
        Thread.sleep(12_000)

        val text = "مرحبا يا عبدو"
        val typed = typeIntoEditor(text)
        Log.e(TAG, "TYPED=$typed")
        Thread.sleep(3_000)

        val counter = counterText()
        Log.e(TAG, "COUNTER_AFTER_TYPING=[$counter]")
        captureScreenshotToLog()

        assertTrue("العدّاد مش ظاهر على الشاشة", counter != null)
        val digits = counter!!.filter { it.isDigit() }
        assertTrue("العدّاد فيه أرقام مش لاتينية: $counter", digits.isNotEmpty() && digits.all { it in '0'..'9' })
        val words = Regex("(\\d+) كلمة").find(counter)?.groupValues?.get(1)?.toIntOrNull()
        val chars = Regex("(\\d+) حرف").find(counter)?.groupValues?.get(1)?.toIntOrNull()
        Log.e(TAG, "COUNTER_WORDS=$words COUNTER_CHARS=$chars EXPECTED_CHARS=${text.length}")
        assertTrue("عدد الكلمات مش معقول ($words) للنص «$text»", words != null && words in 3..4)
        assertTrue("عدد الحروف مش معقول ($chars) للنص اللي طوله ${text.length}", chars != null && chars >= text.length && chars <= text.length + 2)

        typeIntoEditor("\n\n**غامق**")
        Thread.sleep(3_000)
        val counterMd = counterText()
        Log.e(TAG, "COUNTER_WITH_MARKDOWN=[$counterMd]")

        val saved = runBlocking { repo.getNoteById(id) }
        Log.e(TAG, "SAVED_CONTENT=[" + (saved?.content ?: "null") + "]")
        Thread.sleep(2_000)
    }

    /** نص العدّاد اللي على الشاشة، أو null لو مش موجود. */
    private fun counterText(): String? = runCatching {
        val nodes = compose.onAllNodesWithTag("note_counter").fetchSemanticsNodes()
        if (nodes.isEmpty()) return null
        nodes[0].config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }
    }.getOrNull()

    /** بيكتب جوه محرر CodeMirror نفسه (مش عن طريق setContent) ويرجّع true لو الكود اتنفّذ. */
    private fun typeIntoEditor(text: String): Boolean {
        val activity = compose.activity
        val web = runCatching { findWebView(activity.window.decorView) }.getOrNull() ?: return false
        val jsText = text.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n")
        val js = "(function(){var el=document.querySelector('.cm-content');" +
            "if(!el){return 'no-cm';}el.focus();" +
            "var ok=document.execCommand('insertText',false,'" + jsText + "');" +
            "return 'exec:'+ok;})()"
        val latch = CountDownLatch(1)
        var result = ""
        activity.runOnUiThread {
            runCatching {
                web.evaluateJavascript(js) { r -> result = r ?: ""; latch.countDown() }
            }.onFailure { Log.e(TAG, "TYPE_THROW=" + it.message); latch.countDown() }
        }
        latch.await(15, TimeUnit.SECONDS)
        Log.e(TAG, "TYPE_RESULT=[$result]")
        return result.contains("exec:true")
    }

    private fun findWebView(view: View): WebView? {
        if (view is WebView) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findWebView(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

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
    }
}
