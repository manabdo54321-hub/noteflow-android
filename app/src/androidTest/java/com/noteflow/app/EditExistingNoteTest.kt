package com.noteflow.app

import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

/**
 * العيب الأخطر في فيديو عبدو: فتح ملاحظة موجودة للتعديل بيطلع المحرر فاضي،
 * وأي حفظ بعدها كان بيمسح المحتوى.
 *
 * السيناريو: قائمة الملاحظات ← افتح الملاحظة ← دوس «تعديل» ← اتأكد إن النص
 * ظاهر على الشاشة جوه المحرر (مش في القاعدة بس) ← واتأكد إن القاعدة ما اتغيّرتش.
 *
 * مهم: بعد ما المحرر (WebView) يظهر، أي نداء على Compose بيستنى التطبيق يبقى idle
 * والـWebView ما بيوصلش للحالة دي، فالاختبار كان بيفضل معلّق. عشان كده بعد فتح
 * المحرر بنستخدم UiAutomation (إطار أندرويد نفسه، مش Compose) عشان نقرأ اللي
 * على الشاشة فعلًا.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class EditExistingNoteTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("notes")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<ComponentActivity>()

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

        assertTrue(
            "المحرر فتح لكن نص الملاحظة مش ظاهر على الشاشة. اللي على الشاشة: " +
                screenText.replace('\n', '|').take(800),
            screenText.contains("عنوان فرعي") || screenText.contains("سطر أول")
        )

        val saved = runBlocking { repo.getNoteById(id) }
        assertTrue("الملاحظة اختفت بعد فتح المحرر", saved != null)
        assertEquals("المحتوى اتمسح بعد فتح المحرر", body, saved!!.content)
        assertEquals("العنوان اتغيّر لوحده", title, saved.title)
    }

    /** يقرأ كل النصوص الظاهرة على الشاشة عبر UiAutomation (بيغطي محتوى الـWebView). */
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

    private companion object {
        const val TAG = "NF_EDITOR_DUMP"
    }
}
