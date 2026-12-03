package com.noteflow.app.features.canvas.domain

/**
 * ألوان كروت اللوحة.
 *
 * خمسة ألوان بس عن قصد: أكتر من كده بيحوّل الخريطة لفوضى، وأقل بيمنع التمييز.
 * كل لون له نسخة غامقة للخلفية ونسخة فاتحة للحدود، عشان يبان على الثيم الغامق.
 */
object CanvasPalette {

    data class CardColor(val key: String, val background: Long, val accent: Long)

    val colors: List<CardColor> = listOf(
        CardColor("violet", 0xFF2A2440, 0xFF8A70FF),
        CardColor("blue", 0xFF1E2A3A, 0xFF6FA8FF),
        CardColor("teal", 0xFF1B2E2B, 0xFF4FD1B5),
        CardColor("amber", 0xFF33291A, 0xFFFFB74D),
        CardColor("rose", 0xFF33202A, 0xFFFF7A9A)
    )

    /** اللون الافتراضي لكارت جديد، بيتنوّع بالترتيب عشان الخريطة تبان حيّة من أول لحظة. */
    fun forIndex(index: Int): CardColor = colors[((index % colors.size) + colors.size) % colors.size]

    fun byKey(key: String?): CardColor? = colors.firstOrNull { it.key == key }

    fun keyForIndex(index: Int): String = forIndex(index).key
}
