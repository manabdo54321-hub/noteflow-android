package com.noteflow.app

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.model.Note
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import javax.inject.Inject

/**
 * العيب الأخطر في فيديو عبدو: فتح ملاحظة موجودة للتعديل بيطلع المحرر فاضي،
 * وأي حفظ بعدها كان بيمسح المحتوى.
 *
 * السيناريو: قائمة الملاحظات ← افتح الملاحظة ← دوس «تعديل» ← استنى المحرر
 * (WebView) يحمّل ← خد سكرين شوت من الشاشة نفسها (بتتسجل في اللوج base64 عشان
 * تبقى دليل بصري من التشغيل الفعلي) ← اتأكد إن القاعدة ما اتغيّرتش.
 *
 * مهم: بعد ما المحرر (WebView) يظهر، أي نداء على Compose بيستنى التطبيق يبقى idle
 * والـWebView ما بيوصلش للحالة دي، فالاختبار كان بيفضل معلّق. عشان كده بعد فتح
 * المحرر بنستخدم UiAutomation (إطار أندرويد نفسه، مش Compose).
 *
 * ملاحظة: شجرة الـaccessibility بترجع فاضية على الأجهزة الافتراضية، فمش بنعتمد
 * عليها كتأكيد — بنسجل اللي فيها للعلم، والدليل البصري هو السكرين شوت.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class EditExistingNoteTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("notes")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var repo: NoteRepository

    @Test
    fun openingAndEditingExistingNoteKeepsContent() {
        hilt.inject()
        val body = "سطر أول\n\n## عنوان فرعي\n\n- نقطة **غامقة**\n- نقطة تانية"
        val title = "ملاحظة التجربة"
        val id = runBlocking { repo.saveNote(Note(title = title, content = body)) }

        compose.awaitOrDump("قائمة الملاحظات", 30_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(2_000)
        compose.onAllNodesWithText(title)[0].performClick()

        compose.awaitOrDump("شاشة الملاحظة", 25_000) {
            compose.onAllNodesWithText("تعديل").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(3_000)
        compose.onAllNodesWithText("تعديل")[0].performClick()

        // نستنى المحرر يفتح ونحمّل الـWebView (بدون أي نداء Compose).
        Thread.sleep(12_000)

        val screenText = runCatching { collectScreenText() }.getOrDefault("")
        Log.e(TAG, "SCREEN_TEXT_BEGIN\n$screenText\nSCREEN_TEXT_END")
        Log.e(TAG, "SCREEN_TEXT_HAS_NOTE_TEXT=" + (screenText.contains("عنوان فرعي") || screenText.contains("سطر أول")))

        captureScreenshotToLog()

        // المحرر ظاهر شوية كمان عشان الفيديو يلقطه.
        Thread.sleep(4_000)

        val saved = runBlocking { repo.getNoteById(id) }
        assertNotNull("الملاحظة اختفت بعد فتح المحرر", saved)
        assertEquals("المحتوى اتمسح بعد فتح المحرر", body, saved!!.content)
        assertEquals("العنوان اتغيّر لوحده", title, saved.title)
    }

    /** يقرأ كل النصوص الظاهرة على الشاشة عبر UiAutomation (لو متاحة). */
    private fun collectScreenText(): String {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val root = automation.rootInActiveWindow ?: return ""
        val sb = StringBuilder()
        fun walk(node: AccessibilityNodeInfo?) {
            if (node == null) return
            node.text?.let { if (it.isNotBlank()) sb.append(it).append('\n') }
            node.contentDescription?.let { if (it.isNotBlank()) sb.append(it).append('\n') }
            for (i in 0 until node.childCount) {
                runCatching { walk(node.getChild(i)) }
            }
        }
        runCatching { walk(root) }
        return sb.toString()
    }

    /**
     * سكرين شوت مصغّر للشاشة الحالية، متسجل في اللوج على أجزاء base64.
     * ده الدليل البصري اللي بيتقرأ بعد التشغيل من غير ما نحتاج access للجهاز.
     */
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
        small.compress(Bitmap.CompressFormat.JPEG, 50, out)
        val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        val chunk = 1000
        val total = (encoded.length + chunk - 1) / chunk
        Log.e(TAG, "SHOT_BEGIN " + shot.width + "x" + shot.height + " parts=" + total)
        for (i in 0 until total) {
            val part = encoded.substring(i * chunk, minOf(encoded.length, (i + 1) * chunk))
            Log.e(TAG, "SHOT_PART " + (i + 1) + "/" + total + " " + part)
        }
        Log.e(TAG, "SHOT_END")
    }

    private companion object {
        const val TAG = "NF_EDITOR_DUMP"
    }
}
