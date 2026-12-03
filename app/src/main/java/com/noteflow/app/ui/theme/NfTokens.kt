package com.noteflow.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

/** ألوان الحالات المشتركة: القيم نفسها اللي كانت مكررة في الشاشات، فمفيش تغيير في الشكل. */
object NfStatus {
    val Success = Color(0xFF4CAF50)
    val Warning = Color(0xFFFFB347)
    val Error = Color(0xFFFF6B6B)
}

/**
 * سلم العناوين المقترح (H1/H2/H3). متعرّف هنا بس ومش متطبّق على الشاشات لسه:
 * تطبيقه بيغيّر الشكل فمستني قرار عبدو بعد صور قبل/بعد.
 */
object NfHeading {
    val H1 = 28.sp
    val H2 = 22.sp
    val H3 = 18.sp
}
