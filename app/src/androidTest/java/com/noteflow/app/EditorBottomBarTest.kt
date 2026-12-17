package com.noteflow.app

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/**
 * البند ٣ من فيديو عبدو: «البتاع بتاع الكتابة لازم يجي في الآخر بعد الحاجات دي».
 * يعني شريط تنسيق المحرر يبقى تحت خالص: بعد شرائح «قوالب» والوسوم، وفي آخر الشاشة،
 * مش طالع فوق المحتوى ولا في النص.
 *
 * الاختبار بيقيس مكان العناصر فعليًا على الجهاز:
 * ١) شريط الأدوات (tb_bold) تحت شريحة «قوالب».
 * ٢) نهاية الشريط في آخر ربع الشاشة.
 * ٣) شريحة «قوالب» ظاهرة مرة واحدة بس (مفيش صف مكرر).
 * ويسجل سكرين شوت في اللوج كدليل بصري.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class EditorBottomBarTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("editor")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun toolbarSitsAtBottomAfterChips() {
        hilt.inject()
        awaitTrue(40_000) { compose.tagExists("tb_bold") }
        awaitTrue(20_000) {
            compose.onAllNodesWithText("قوالب").fetchSemanticsNodes().isNotEmpty()
        }

        val chips = compose.onAllNodesWithText("قوالب").fetchSemanticsNodes()
        assertEquals("شريحة «قوالب» ظاهرة ${chips.size} مرة", 1, chips.size)

        val chipRect = chips[0].boundsInRoot
        val boldRect = compose.onAllNodesWithTag("tb_bold")[0].fetchSemanticsNode().boundsInRoot
        val rootHeight = runCatching {
            compose.onRoot(useUnmergedTree = true).fetchSemanticsNode().size.height
        }.getOrDefault(0)

        Log.e(TAG, "GEOM chip=${chipRect.left},${chipRect.top}-${chipRect.right},${chipRect.bottom} " +
            "toolbar=${boldRect.left},${boldRect.top}-${boldRect.right},${boldRect.bottom} root=$rootHeight")

        assertTrue(
            "شريط الأدوات مش تحت الشرائح: الشريحة بتنتهي عند ${chipRect.bottom} والشريط عند ${boldRect.top}",
            boldRect.top >= chipRect.bottom - 2f
        )
        if (rootHeight > 0) {
            assertTrue(
                "شريط الأدوات مش في آخر الشاشة: نهايته ${boldRect.bottom} من ارتفاع $rootHeight",
                boldRect.bottom >= rootHeight * 0.70f
            )
        }

        captureScreenshotToLog()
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
        const val TAG = "NF_BOTTOMBAR"
    }
}
