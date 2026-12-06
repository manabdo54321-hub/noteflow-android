package com.noteflow.app.core.format

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * تنسيق واحد لكل الأرقام والتواريخ في التطبيق (البند ١٧ من فيديو عبدو).
 *
 * القاعدة: أرقام لاتينية (0-9) في كل حاجة، وأسماء الشهور تفضل عربي.
 * السبب: أندرويد على لغة عربية بيطلّع أرقام عربية من `String.format` (لأنه بيتبع لغة الجهاز)
 * ومن `SimpleDateFormat(..., Locale("ar"))`، فكانت نفس الشاشة فيها «5 ديسمبر 2026»
 * وجنبها «٥ ديسمبر ٢٠٢٦»، والتايمر بيظهر «٢٥:٠٠».
 */
object NfFormat {

    /** عربي بأرقام لاتينية: أسماء الشهور تفضل عربي زي ما هي. */
    private val AR_LATN: Locale = Locale.forLanguageTag("ar-EG-u-nu-latn")

    private val ARABIC_INDIC = '\u0660'..'\u0669'
    private val EXTENDED_ARABIC_INDIC = '\u06F0'..'\u06F9'

    /** بيحوّل أي رقم عربي في النص لرقم لاتيني (شبكة أمان لو اللغة رجّعت أرقام عربية). */
    fun latinDigits(text: String): String {
        if (text.none { it in ARABIC_INDIC || it in EXTENDED_ARABIC_INDIC }) return text
        return buildString(text.length) {
            text.forEach { ch ->
                when (ch) {
                    in ARABIC_INDIC -> append('0' + (ch - '\u0660'))
                    in EXTENDED_ARABIC_INDIC -> append('0' + (ch - '\u06F0'))
                    else -> append(ch)
                }
            }
        }
    }

    /** تاريخ بنمط، بأرقام لاتينية. مثال: date("d MMMM yyyy") -> "5 ديسمبر 2026". */
    fun date(pattern: String, time: Long = System.currentTimeMillis()): String =
        latinDigits(SimpleDateFormat(pattern, AR_LATN).format(Date(time)))

    /** رقم صحيح بأرقام لاتينية. */
    fun number(value: Long): String = NumberFormat.getIntegerInstance(AR_LATN).format(value)

    /** بديل `"%02d".format(...)`: نفس الناتج بس بأرقام لاتينية مهما كانت لغة الجهاز. */
    fun format(pattern: String, vararg args: Any?): String =
        latinDigits(String.format(Locale.US, pattern, *args))
}
