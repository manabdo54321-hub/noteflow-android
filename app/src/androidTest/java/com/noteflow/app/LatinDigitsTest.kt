package com.noteflow.app

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/**
 * البند ١٧ من فيديو عبدو: الأرقام كانت مخلوطة — التايمر بيظهر «٢٥:٠٠» بأرقام عربية
 * وجنبه عدّادات بأرقام لاتينية. القاعدة: أرقام لاتينية في كل حاجة.
 *
 * الدليل: شاشة التايمر بتبدأ على 25:00 — لازم النص ده موجود، ونص «٢٥:٠٠» مش موجود.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class LatinDigitsTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("timer")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun timerShowsLatinDigits() {
        hilt.inject()
        awaitTrue(25_000) { compose.tagExists("timer_toggle") }
        Thread.sleep(1_500)

        val latin = compose.onAllNodesWithText("25:00").fetchSemanticsNodes().size
        val arabic = compose.onAllNodesWithText("٢٥:٠٠").fetchSemanticsNodes().size
        Log.e(TAG, "TIMER_LATIN_2500=$latin")
        Log.e(TAG, "TIMER_ARABIC_2500=$arabic")
        assertTrue("التايمر لازم يعرض 25:00 بأرقام لاتينية", latin > 0)
        assertFalse("التايمر ميعرضش ٢٥:٠٠ بأرقام عربية", arabic > 0)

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
        const val TAG = "NF_DIGITS"
    }
}
