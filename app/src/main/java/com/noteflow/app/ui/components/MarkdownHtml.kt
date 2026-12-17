package com.noteflow.app.ui.components

/**
 * محوّل Markdown → HTML لوضع المعاينة.
 *
 * بيشتغل على الجافا/الكوتلن بس (مفيش JS ولا مكتبات خارجية)، والمخرَج بيتحط جوه
 * قالب `assets/markdown/markdown.html` اللي فيه الـ CSS. أي HTML خام في الملاحظة
 * بيتعمله escape، فمفيش سكربتات ولا وسوم بتتفسّر.
 */
object MarkdownHtml {

    private val fence = Regex("""^\s*(```|~~~)\s*([\w+-]*)""")
    private val heading = Regex("""^\s{0,3}(#{1,6})\s+(.*)$""")
    private val hr = Regex("""^\s{0,3}([-*_])\s*(?:\1\s*){2,}$""")
    private val calloutHead = Regex("""^\s*>\s*\[!([A-Za-z]+)][+-]?\s*(.*)$""")
    private val quoteLine = Regex("""^\s*>\s?(.*)$""")
    private val taskItem = Regex("""^\s*[-*+]\s+\[([ xX])]\s+(.*)$""")
    private val bulletItem = Regex("""^\s*[-*+]\s+(.*)$""")
    private val orderedItem = Regex("""^\s*\d+[.)]\s+(.*)$""")
    private val tableSep = Regex("""^\s*\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)*\|?\s*$""")

    private val calloutTypes = setOf(
        "note", "abstract", "info", "todo", "tip", "success",
        "warning", "question", "example", "failure", "danger", "bug", "quote"
    )

    fun toHtml(markdown: String): String {
        val lines = markdown.replace("\r\n", "\n").split("\n")
        val out = StringBuilder()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val isFence = line.trim().startsWith("```") || line.trim().startsWith("~~~")
            if (isFence) {
                val lang = fence.find(line)?.groupValues?.get(2)?.trim().orEmpty()
                val body = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```") && !lines[i].trim().startsWith("~~~")) {
                    if (body.isNotEmpty()) body.append('\n')
                    body.append(lines[i])
                    i++
                }
                i++ // تخطي علامة الإغلاق
                if (lang.equals("mermaid", ignoreCase = true)) {
                    out.append("""<pre class="mermaid">""").append(escape(body.toString())).append("</pre>\n")
                    continue
                }
                val cls = if (lang.isNotBlank()) """ class="language-${escape(lang)}"""" else ""
                out.append("<pre><code$cls>").append(escape(body.toString())).append("</code></pre>\n")
                continue
            }
            if (line.trim().startsWith("$$")) {
                val first = line.trim().removePrefix("$$")
                val tex = StringBuilder()
                if (first.contains("$$")) {
                    tex.append(first.substringBefore("$$"))
                    i++
                } else {
                    tex.append(first)
                    i++
                    while (i < lines.size && !lines[i].contains("$$")) {
                        tex.append('\n').append(lines[i])
                        i++
                    }
                    if (i < lines.size) {
                        tex.append('\n').append(lines[i].substringBefore("$$"))
                        i++
                    }
                }
                out.append("""<div class="math" data-display="1" data-tex="""")
                    .append(escape(tex.toString().trim())).append(""""></div>""").append('\n')
                continue
            }
            if (line.isBlank()) { i++; continue }
            if (hr.matches(line)) { out.append("<hr>\n"); i++; continue }

            val headingMatch = heading.find(line)
            if (headingMatch != null) {
                val level = headingMatch.groupValues[1].length
                out.append("<h$level>").append(inline(headingMatch.groupValues[2])).append("</h$level>\n")
                i++
                continue
            }

            if (calloutHead.matches(line)) {
                val m = calloutHead.find(line)!!
                val type = m.groupValues[1].lowercase().let { if (it in calloutTypes) it else "note" }
                val title = m.groupValues[2].ifBlank { m.groupValues[1] }
                val body = mutableListOf<String>()
                i++
                while (i < lines.size && quoteLine.matches(lines[i])) {
                    body.add(quoteLine.find(lines[i])!!.groupValues[1])
                    i++
                }
                out.append("""<div class="callout ${escape(type)}"><span class="title">""")
                    .append(inline(title)).append("</span>\n")
                out.append(toHtml(body.joinToString("\n")))
                out.append("</div>\n")
                continue
            }

            if (quoteLine.matches(line)) {
                val body = mutableListOf<String>()
                while (i < lines.size && quoteLine.matches(lines[i])) {
                    body.add(quoteLine.find(lines[i])!!.groupValues[1])
                    i++
                }
                out.append("<blockquote>\n").append(toHtml(body.joinToString("\n"))).append("</blockquote>\n")
                continue
            }

            if (isTableStart(lines, i)) {
                i = appendTable(lines, i, out)
                continue
            }

            if (taskItem.matches(line)) {
                out.append("<ul>\n")
                while (i < lines.size && taskItem.matches(lines[i])) {
                    val m = taskItem.find(lines[i])!!
                    val done = m.groupValues[1].equals("x", ignoreCase = true)
                    out.append("""<li class="task${if (done) " done" else ""}"><span class="box">""")
                        .append(if (done) "✓" else "").append("</span>")
                        .append(inline(m.groupValues[2])).append("</li>\n")
                    i++
                }
                out.append("</ul>\n")
                continue
            }

            if (bulletItem.matches(line)) {
                out.append("<ul>\n")
                while (i < lines.size && bulletItem.matches(lines[i]) && !taskItem.matches(lines[i])) {
                    out.append("<li>").append(inline(bulletItem.find(lines[i])!!.groupValues[1])).append("</li>\n")
                    i++
                }
                out.append("</ul>\n")
                continue
            }

            if (orderedItem.matches(line)) {
                out.append("<ol>\n")
                while (i < lines.size && orderedItem.matches(lines[i])) {
                    out.append("<li>").append(inline(orderedItem.find(lines[i])!!.groupValues[1])).append("</li>\n")
                    i++
                }
                out.append("</ol>\n")
                continue
            }

            val para = mutableListOf<String>()
            while (i < lines.size && lines[i].isNotBlank() &&
                !fence.matches(lines[i]) && !heading.matches(lines[i]) &&
                !hr.matches(lines[i]) && !quoteLine.matches(lines[i]) &&
                !taskItem.matches(lines[i]) && !bulletItem.matches(lines[i]) &&
                !orderedItem.matches(lines[i]) && !isTableStart(lines, i)
            ) {
                para.add(lines[i]); i++
            }
            if (para.isEmpty()) { i++ ; continue }
            out.append("<p>").append(inline(para.joinToString("\n"))).append("</p>\n")
        }
        return out.toString().trim()
    }

    private fun isTableStart(lines: List<String>, index: Int): Boolean {
        if (index + 1 >= lines.size) return false
        val head = lines[index]
        if (!head.contains('|')) return false
        return tableSep.matches(lines[index + 1]) && lines[index + 1].contains('-')
    }

    private fun appendTable(lines: List<String>, start: Int, out: StringBuilder): Int {
        fun cells(row: String): List<String> =
            row.trim().removePrefix("|").removeSuffix("|").split('|').map { it.trim() }

        out.append("<div class=\"tablewrap\">\n<table>\n<thead><tr>")
        cells(lines[start]).forEach { out.append("<th>").append(inline(it)).append("</th>") }
        out.append("</tr></thead>\n<tbody>\n")
        var i = start + 2
        while (i < lines.size && lines[i].contains('|') && lines[i].isNotBlank()) {
            out.append("<tr>")
            cells(lines[i]).forEach { out.append("<td>").append(inline(it)).append("</td>") }
            out.append("</tr>\n")
            i++
        }
        out.append("</tbody>\n</table>\n</div>\n")
        return i
    }

    /** أقل وأكبر حجم خط بنقبله في وسم span (نفس حدود شريط الأدوات). */
    private const val MIN_FONT_PX = 10
    private const val MAX_FONT_PX = 48

    // الوسوم المسموحة بتتقري حرفيًا وبأرقام إنجليزي بس؛ أي حاجة تانية بتفضل نص وبتتعمل لها escape.
    private val spanOpenTag = Regex("""^<span style="font-size:([0-9]{1,2})px">""")
    private val divOpenTag = Regex("""^<div style="text-align:(left|center|right|justify)">""")
    private val allowedCloseTag = Regex("""^</(span|div)>""")

    /**
     * بيستخرج وسوم التنسيق المسموحة بس (حجم الخط والمحاذاة) ويحوّلها لعلامات مؤقتة،
     * وبيسيب أي HTML تاني زي ما هو عشان يتعمله escape في الخطوة اللي بعده.
     *
     * المبدأ: مفيش نص من الملاحظة بيوصل للـ HTML النهائي. الوسم بيتفكك لقيمة (رقم أو كلمة من
     * مجموعة ثابتة) وبعدين بنعيد بناء الوسم من القيمة دي بـ class، فمفيش مكان لحقن attributes
     * تانية زي url() أو onerror.
     */
    private fun protectAllowedHtml(text: String, tokens: ArrayList<String>): String {
        val sb = StringBuilder(text.length)
        val stack = ArrayList<String>()
        var i = 0
        fun emit(html: String) {
            sb.append('\u0000').append('H').append(tokens.size).append('\u0000')
            tokens.add(html)
        }
        while (i < text.length) {
            val lt = text.indexOf('<', i)
            if (lt < 0) {
                sb.append(text, i, text.length)
                break
            }
            sb.append(text, i, lt)
            val rest = text.substring(lt)
            val span = spanOpenTag.find(rest)
            val div = divOpenTag.find(rest)
            val close = allowedCloseTag.find(rest)
            when {
                span != null -> {
                    val px = span.groupValues[1].toIntOrNull()
                    if (px != null && px in MIN_FONT_PX..MAX_FONT_PX) {
                        stack.add("span")
                        emit("<span class=\"fs-$px\">")
                        i = lt + span.value.length
                    } else {
                        sb.append('<')
                        i = lt + 1
                    }
                }
                div != null -> {
                    stack.add("div")
                    emit("<div class=\"ta-${div.groupValues[1]}\">")
                    i = lt + div.value.length
                }
                close != null && stack.isNotEmpty() && stack.last() == close.groupValues[1] -> {
                    val name = stack.removeAt(stack.size - 1)
                    emit("</$name>")
                    i = lt + close.value.length
                }
                else -> {
                    sb.append('<')
                    i = lt + 1
                }
            }
        }
        while (stack.isNotEmpty()) {
            val name = stack.removeAt(stack.size - 1)
            emit("</$name>")
        }
        return sb.toString()
    }

    /** العلامات اللي جوه السطر. */
    fun inline(text: String): String {
        val htmlTokens = ArrayList<String>()
        var s = escape(protectAllowedHtml(text, htmlTokens))
        val maths = ArrayList<String>()
        s = inlineMath.replace(s) { m ->
            maths.add("""<span class="math" data-tex="${m.groupValues[1]}"></span>""")
            "\u0000M${maths.size - 1}\u0000"
        }
        s = Regex("""`([^`]+)`""").replace(s, "<code>$1</code>")
        s = Regex("""!\[\[([^]]+)]]""").replace(s, "🖼 $1")
        s = Regex("""\[\[([^]|]+)(?:\|([^]]+))?]]""").replace(s) { m ->
            val id = m.groupValues[1]
            val label = m.groupValues[2].ifBlank { id }
            """<span class="wiki" data-wiki="$id">$label</span>"""
        }
        s = Regex("""\[([^]]*)]\(([^)]*)\)""").replace(s) { m ->
            val label = m.groupValues[1].ifBlank { m.groupValues[2] }
            """<a href="${m.groupValues[2]}">$label</a>"""
        }
        s = Regex("""\*\*(.+?)\*\*""").replace(s, "<strong>$1</strong>")
        s = Regex("""__(.+?)__""").replace(s, "<strong>$1</strong>")
        s = Regex("""~~(.+?)~~""").replace(s, "<del>$1</del>")
        s = Regex("""==(.+?)==""") .replace(s, "<mark>$1</mark>")
        s = Regex("""(?<![\w*])\*(?!\s)(.+?)(?<!\s)\*(?![\w*])""").replace(s, "<em>$1</em>")
        s = Regex("""(?<![\w_])_(?!\s)(.+?)(?<!\s)_(?![\w_])""").replace(s, "<em>$1</em>")
        s = Regex("""(?<![A-Za-z0-9_&])#([\p{L}\p{N}_/-]+)""").replace(s) { m ->
            val tag = m.groupValues[1]
            """<span class="tag" data-tag="$tag">#$tag</span>"""
        }
        s = Regex("\u0000M(\\d+)\u0000").replace(s) { m -> maths[m.groupValues[1].toInt()] }
        return Regex("\u0000H(\\d+)\u0000").replace(s) { m -> htmlTokens[m.groupValues[1].toInt()] }
    }

    private val inlineMath = Regex("""(?<![\\$\w])\$(?![\s$])([^$\n]+?)(?<![\s\\])\$(?![\d$\w])""")

    /** فيه رسم Mermaid؟ بيُستخدم عشان المكتبة الكبيرة تتحمّل بس لو لازمة. */
    fun hasDiagram(markdown: String): Boolean =
        Regex("""(?m)^\s*(```|~~~)\s*mermaid\b""", RegexOption.IGNORE_CASE).containsMatchIn(markdown)

    /** فيه معادلة؟ */
    fun hasMath(markdown: String): Boolean =
        markdown.contains("$$") || inlineMath.containsMatchIn(markdown)

    private fun escape(text: String): String = buildString(text.length) {
        for (ch in text) when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            else -> append(ch)
        }
    }
                           }

