package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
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
 * السيناريو الحقيقي اللي عبدو بيعمله: قائمة الملاحظات ← افتح الملاحظة ← دوس «تعديل» ←
 * غيّر العنوان ← سيب الحفظ التلقائي يشتغل ← اتأكد إن النص لسه في القاعدة.
 *
 * الشاشة الرئيسية في NoteFlow هي شاشة الكتابة السريعة ومفيش فيها قائمة ملاحظات،
 * فالتست بيبدأ من راوت "notes" (نفس الراوت اللي الدرج بيفتحه) زي باقي الاختبارات.
 * والملاحظة الموجودة بتتفتح في وضع القراءة، فمحتاج ندوس «تعديل» قبل ما شريط الأدوات يظهر.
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

        // القائمة بتقرأ من الـFlow، فالمفروض الملاحظة تظهر من غير أي تحديث يدوي.
        compose.awaitOrDump("قائمة الملاحظات", 30_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(2_000)
        compose.onAllNodesWithText(title)[0].performClick()

        // الملاحظة الموجودة بتتفتح للقراءة الأول؛ زرار «تعديل» هو مدخل وضع التحرير.
        compose.awaitOrDump("شاشة الملاحظة", 25_000) {
            compose.onAllNodesWithText("تعديل").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(3_000)
        compose.onAllNodesWithText("تعديل")[0].performClick()

        // مهم: بعد ما المحرر (WebView) يظهر، أي نداء على Compose بيستنى التطبيق يبقى idle
        // والـWebView ما بيوصلش للحالة دي، فالاختبار كان بيفضل معلّق. بنستنى وقت ثابت
        // وبعدها بنتأكد من القاعدة مباشرة — ده اللي بيثبت إن المحتوى ما اتمسحش.
        Thread.sleep(12_000)

        val saved = runBlocking { repo.getNoteById(id) }
        assertTrue("الملاحظة اختفت بعد فتح المحرر", saved != null)
        assertEquals("المحتوى اتمسح بعد فتح المحرر", body, saved!!.content)
        assertEquals("العنوان اتغيّر لوحده", title, saved.title)
    }
}
