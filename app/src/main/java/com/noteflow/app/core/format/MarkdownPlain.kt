package com.noteflow.app.core.format

/**
 * البند ١٧: عدّاد الكلمات والحروف لازم يعدّ الكلام اللي المستخدم شايفه،
 * مش علامات الماركداون (# و ** و - و > و | ...). عبدو اشتكى إن العدّاد
 * بيعدّ الرموز كأنها كلام.
 *
 * الدالة دي بتشيل علامات التنسيق وترجّع النص الظاهر بس.
 */
object MarkdownPlain {

    private val fence = Regex("(?m)^\\s*```.*$")
    private val image = Regex("!\\[[^\\]]*\\]\\([^)]*\\)")
    private val link = Regex("\\[([^\\]]*)\\]\\([^)]*\\)")
    private val horizontalRule = Regex("(?m)^\\s{0,3}([-*_])(\\s*\\1){2,}\\s*$")
    private val tableSeparator = Regex("(?m)^\\s*\\|?[\\s:|-]*-[\\s:|-]*$")
    private val heading = Regex("(?m)^\\s{0,3}#{1,6}\\s*")
    private val quote = Regex("(?m)^\\s{0,3}>\\s?")
    private val listMarker = Regex("(?m)^\\s{0,3}([-*+]|\\d+[.)])\\s+")
    private val emphasis = Regex("[*_~`]{1,3}")
    private val pipe = Regex("\\|")
    private val spaces = Regex("\\s+")

    /** النص الظاهر للمستخدم بعد إزالة علامات التنسيق. */
    fun of(markdown: String): String {
        var text = markdown.replace("\r\n", "\n")
        text = fence.replace(text, "")
        text = image.replace(text, "")
        text = link.replace(text, "$1")
        text = horizontalRule.replace(text, "")
        text = tableSeparator.replace(text, "")
        text = heading.replace(text, "")
        text = quote.replace(text, "")
        text = listMarker.replace(text, "")
        text = emphasis.replace(text, "")
        text = pipe.replace(text, " ")
        text = spaces.replace(text, " ")
        return text.trim()
    }

    /** عدد الكلمات في النص الظاهر. */
    fun wordCount(markdown: String): Int {
        val plain = of(markdown)
        if (plain.isEmpty()) return 0
        return plain.split(Regex("\\s+")).count { it.isNotBlank() }
    }

    /** عدد الحروف في النص الظاهر (المسافات بين الكلمات محسوبة، وأطراف النص مش محسوبة). */
    fun charCount(markdown: String): Int = of(markdown).length
}
