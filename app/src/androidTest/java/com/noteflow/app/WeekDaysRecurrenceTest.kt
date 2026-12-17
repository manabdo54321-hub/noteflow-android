package com.noteflow.app

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/**
 * البند ١٠ من فيديو عبدو: «المفروض أنا أحدد أسبوع كام يوم».
 *
 * السيناريو: مهام ← مهمة جديدة ← اختيار «كل أسبوع» ← لازم تظهر ٧ شرائح أيام
 * (سبت…جمعة) وفيهم يوم واحد مختار افتراضيًا ← نختار أيام تانية ← العدد يتحدّث
 * ← نحفظ ← الكارت في القايمة يعرض «كل أسبوع — N أيام: …» ← نفتح التعديل تاني
 * والاختيار يفضل زي ما هو (اتحفظ في القاعدة).
 *
 * البند ١٧ كمان: كل الأرقام الظاهرة لازم تكون لاتينية (0-9) مش عربية.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class WeekDaysRecurrenceTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("tasks")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun weeklyRecurrenceLetsYouPickWeekDaysAndKeepsThem() {
        hilt.inject()
        awaitTrue(25_000) { compose.tagExists("tasks_add") }

        val title = "مهمة أيام ${System.currentTimeMillis() % 100000}"
        compose.clickTag("tasks_add")
        awaitTrue(15_000) { compose.onAllNodesWithText("اسم المهمة").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("اسم المهمة").performTextInput(title)

        compose.clickTag("recurrence_WEEKLY")
        awaitTrue(15_000) { compose.tagExists("weekday_0") }

        val chips = (0..6).count { compose.tagExists("weekday_$it") }
        Log.e(TAG, "WEEKDAY_CHIPS=$chips")
        assertEquals("لازم ٧ شرائح أيام أسبوع", 7, chips)

        val before = countTexts()
        Log.e(TAG, "WEEKDAY_COUNT_BEFORE=$before")
        assertEquals("لازم يبان عدّاد واحد بس", 1, before.size)
        val startCount = firstNumber(before.first())

        compose.clickTag("weekday_3"); Thread.sleep(600)
        compose.clickTag("weekday_4"); Thread.sleep(600)
        compose.clickTag("weekday_6"); Thread.sleep(600)

        val after = countTexts()
        Log.e(TAG, "WEEKDAY_COUNT_AFTER=$after")
        val endCount = firstNumber(after.first())
        assertTrue("العدد لازم يزيد لما نختار أيام ($startCount -> $endCount)", endCount > startCount)
        assertFalse("العدّاد لازم يكون بأرقام لاتينية: ${after.first()}", hasArabicDigits(after.first()))

        captureScreenshotToLog("dialog")

        compose.onAllNodesWithText("حفظ")[0].performClick()

        awaitTrue(25_000) {
            compose.onAllNodesWithText("كل أسبوع —", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        val cardLine = compose.onAllNodesWithText("كل أسبوع —", substring = true)
            .fetchSemanticsNodes()
            .mapNotNull { node -> node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } }
        Log.e(TAG, "WEEKDAYS_CARD_LINE=$cardLine")
        assertTrue("كارت المهمة لازم يعرض الأيام المختارة: $cardLine", cardLine.isNotEmpty())
        assertFalse("سطر الكارت لازم يكون بأرقام لاتينية: $cardLine", cardLine.any { hasArabicDigits(it) })

        compose.semanticClickDesc("تعديل المهمة: $title")
        awaitTrue(20_000) { compose.tagExists("weekday_0") }
        val reopened = countTexts()
        Log.e(TAG, "WEEKDAY_COUNT_REOPENED=$reopened")
        assertEquals("العدد لازم يفضل زي ما هو بعد إعادة الفتح", endCount, firstNumber(reopened.first()))

        captureScreenshotToLog("reopened")
    }

    private fun countTexts(): List<String> =
        compose.onAllNodesWithText("أيام في الأسبوع", substring = true)
            .fetchSemanticsNodes()
            .mapNotNull { node -> node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } }

    private fun firstNumber(text: String): Int =
        Regex("(\\d+)").find(text)?.groupValues?.get(1)?.toInt() ?: -1

    private fun hasArabicDigits(text: String): Boolean = text.any { it in '\u0660'..'\u0669' }

    private fun captureScreenshotToLog(label: String) {
        val shot = runCatching {
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        }.getOrNull()
        if (shot == null) {
            Log.e(TAG, "SHOT_FAILED $label")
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
        Log.e(TAG, "SHOT_BEGIN $label " + shot.width + "x" + shot.height + " parts=" + total)
        for (i in 0 until total) {
            Log.e(TAG, "SHOT_PART " + (i + 1) + "/" + total + " " +
                encoded.substring(i * chunk, minOf(encoded.length, (i + 1) * chunk)))
        }
        Log.e(TAG, "SHOT_END $label")
    }

    private companion object {
        const val TAG = "NF_WEEKDAYS"
    }
}
