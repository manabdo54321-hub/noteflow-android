package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
 * وأي حفظ بعدها كان بيمسح المحتوى. السيناريو: ملاحظة فيها نص ← افتحها من قائمة الملاحظات ←
 * عدّل العنوان ← سيب الحفظ التلقائي يشتغل ← اتأكد إن النص لسه في القاعدة.
 *
 * الشاشة الرئيسية في NoteFlow هي شاشة الكتابة السريعة ومفيش فيها قائمة ملاحظات،
 * فالتست بيبدأ من راوت "notes" (نفس الراوت اللي الدرج بيفتحه) زي باقي الاختبارات.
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
        val id = runBlocking { repo.saveNote(Note(title = "ملاحظة التجربة", content = body)) }

        // القائمة بتقرأ من الـFlow، فالمفروض الملاحظة تظهر من غير أي تحديث يدوي.
        compose.awaitOrDump("قائمة الملاحظات", 30_000) {
            compose.onAllNodesWithText("ملاحظة التجربة").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("ملاحظة التجربة")[0].performClick()

        // وقت كفاية عشان الفيديو يبين المحرر وهو بيتحمّل والمحتوى ظاهر.
        compose.awaitOrDump("المحرر", 25_000) { compose.tagExists("tb_bold") }
        Thread.sleep(8_000)

        compose.onAllNodesWithText("ملاحظة التجربة")[0].performTextInput(" معدّلة")
        Thread.sleep(6_000)

        val saved = runBlocking { repo.getNoteById(id) }
        assertTrue("الملاحظة اختفت", saved != null)
        assertEquals("المحتوى اتمسح بعد التعديل", body, saved!!.content)
        assertTrue("العنوان ما اتغيرش", saved.title.contains("معدّلة"))
    }
}
