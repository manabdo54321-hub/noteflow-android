package com.noteflow.app.ui.components

/**
 * تنقية Markdown لنص عادي — بتتستخدم في كارت الملاحظة جوه القايمة.
 *
 * الهدف إن الكارت يبان نص مفهوم بدل ما تطلع فيه العلامات (`##` و`**` و`- [ ]`)،
 * من غير أي WebView ومن غير أي تكلفة وقت التمرير.
 */
object MarkdownPlainText {

    private val imageWiki = Regex("""!\[\[([^]]+)]]""")
    private val wikiLink = Regex("""\[\[([^]|]+)(?:\|([^]]+))?]]""")
    private val mdLink = Regex("""!?\[([^]]*)]\(([^)]*)\)""")
    private val footnoteRef = Regex("""\[\^[^]]*]""")
    private val inlineCode = Regex("""`([^`]*)`""")
    private val boldStar = Regex("""\*\*(.+?)\*\*""")
    private val boldUnder = Regex("""__(.+?)__""")
    private val strike = Regex("""~~(.+?)~~""")
    private val highlight = Regex("""==(.+?)==""")
    private val italicStar = Regex("""\*(.+?)\*""")
    private val italicUnder = Regex("""(?<![A-Za-z0-9])_([^_]+)_(?![A-Za-z0-9])""")
    private val fence = Regex("""^\s*(```|~~~).*$""")
    private val heading = Regex("""^\s{0,3}#{1,6}\s+""")
    private val callout = Regex("""^\s*>\s*\[![^]]+]\s*[+-]?\s*""")
    private val quote = Regex("""^\s*>\s?""")
    private val taskOpen = Regex("""^\s*[-*+]\s+\[ ]\s+""")
    private val taskDone = Regex("""^\s*[-*+]\s+\[[xX]]\s+""")
    private val bullet = Regex("""^\s*[-*+]\s+""")
    private val horizontalRule = Regex("""^\s*([-*_])\s*(?:\1\s*){2,}$""")
    private val spaces = Regex("""\s+""")

    /** نص مختصر للكارت: علامات مشيّلة، سطر واحد، وبحد أقصى [maxChars] حرف. */
    fun preview(markdown: String, maxChars: Int = 120): String {
        val flat = toPlainText(markdown)
        if (flat.length <= maxChars) return flat
        val cut = flat.take(maxChars)
        val lastSpace = cut.lastIndexOf(' ')
        val body = if (lastSpace > maxChars / 2) cut.take(lastSpace) else cut
        return body.trimEnd() + "…"
    }

    /** نفس التنقية بدون تقصير. */
    fun toPlainText(markdown: String): String {
        if (markdown.isBlank()) return ""
        val out = StringBuilder()
        for (raw in markdown.lineSequence()) {
            if (fence.matches(raw) || horizontalRule.matches(raw)) continue
            var line = raw
            line = line.replace(callout, "")
            line = line.replace(heading, "")
            line = line.replace(quote, "")
            line = line.replace(taskDone, "☑ ")
            line = line.replace(taskOpen, "☐ ")
            line = line.replace(bullet, "• ")
            line = line.replace(imageWiki, "$1")
            line = line.replace(wikiLink) { m -> m.groupValues[2].ifBlank { m.groupValues[1] } }
            line = line.replace(mdLink, "$1")
            line = line.replace(footnoteRef, "")
            line = line.replace(inlineCode, "$1")
            line = line.replace(boldStar, "$1")
            line = line.replace(boldUnder, "$1")
            line = line.replace(strike, "$1")
            line = line.replace(highlight, "$1")
            line = line.replace(italicStar, "$1")
            line = line.replace(italicUnder, "$1")
            if (line.isBlank()) continue
            if (out.isNotEmpty()) out.append(' ')
            out.append(line.trim())
        }
        return spaces.replace(out.toString(), " ").trim()
    }
}
