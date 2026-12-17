package com.noteflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BgColor      = Color(0xFF1A1A1A)
private val SurfaceHigh  = Color(0xFF2A2A2A)
private val PrimaryColor = Color(0xFFCABEFF)
private val DividerColor = Color(0xFF3A3A3A)

/** أحجام الخط اللي الزرار بيعرضها (نفس مدى المحول ١٠–٤٨). */
private val FONT_SIZES = listOf(12, 14, 16, 18, 20, 24, 28, 32, 40, 48)

@Composable
fun ObsidianToolbar(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onCommand: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showHeadingMenu by remember { mutableStateOf(false) }
    var showSizeMenu by remember { mutableStateOf(false) }
    val history   = remember { ArrayDeque<TextFieldValue>() }
    val redoStack = remember { ArrayDeque<TextFieldValue>() }

    fun act(newVal: TextFieldValue) {
        history.addLast(value)
        if (history.size > 40) history.removeFirst()
        redoStack.clear()
        val safeStart = newVal.selection.start.coerceIn(0, newVal.text.length)
        val safeEnd   = newVal.selection.end.coerceIn(0, newVal.text.length)
        val safe = if (safeStart == newVal.selection.start && safeEnd == newVal.selection.end) {
            newVal
        } else {
            newVal.copy(selection = androidx.compose.ui.text.TextRange(safeStart, safeEnd))
        }
        onValueChange(safe)
    }

    fun cmd(command: String) {
        onCommand?.invoke(command)
    }

    fun actOrCmd(command: String, fallback: () -> TextFieldValue) {
        if (onCommand != null) cmd(command) else act(fallback())
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(BgColor)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Undo / Redo
        TBtn("↩", tint = PrimaryColor, tag = "undo", description = "تراجع") {
            if (onCommand != null) cmd("undo")
            else if (history.isNotEmpty()) { redoStack.addLast(value); onValueChange(history.removeLast()) }
        }
        TBtn("↪", tint = PrimaryColor, tag = "redo", description = "إعادة") {
            if (onCommand != null) cmd("redo")
            else if (redoStack.isNotEmpty()) { history.addLast(value); onValueChange(redoStack.removeLast()) }
        }
        TDiv()

        // Headings Dropdown
        Box {
            TBtn("H", tint = if (showHeadingMenu) Color(0xFFCABEFF) else PrimaryColor, tag = "heading", description = "عنوان") {
                showHeadingMenu = true
            }
            DropdownMenu(
                expanded = showHeadingMenu,
                onDismissRequest = { showHeadingMenu = false },
                modifier = Modifier.background(Color(0xFF2A2A2A))
            ) {
                listOf(
                    "H1" to Pair("h1", "# "),
                    "H2" to Pair("h2", "## "),
                    "H3" to Pair("h3", "### "),
                    "H4" to Pair("h4", "#### "),
                    "H5" to Pair("h5", "##### "),
                    "H6" to Pair("h6", "###### ")
                ).forEach { (label, data) ->
                    DropdownMenuItem(
                        text = { Text(label, color = PrimaryColor, fontWeight = FontWeight.Bold) },
                        onClick = {
                            actOrCmd(data.first) { tfLinePrefix(value, data.second) }
                            showHeadingMenu = false
                        }
                    )
                }
            }
        }
        TDiv()

        // Inline styles
        TBtn(icon = Icons.Default.FormatBold, tag = "bold", description = "عريض") { actOrCmd("bold")          { tfWrap(value, "**") } }
        TBtn(icon = Icons.Default.FormatItalic, tag = "italic", description = "مائل") { actOrCmd("italic")        { tfWrap(value, "*") } }
        TBtn("S̶", tag = "strike", description = "يتوسطه خط") { actOrCmd("strikethrough") { tfWrap(value, "~~") } }
        TBtn("==", tag = "highlight", description = "تظليل") { actOrCmd("highlight")     { tfWrap(value, "==") } }
        TBtn(icon = Icons.Default.Code, tag = "inlineCode", description = "كود") { actOrCmd("inlineCode")    { tfWrap(value, "`") } }
        TDiv()

        // حجم الخط والمحاذاة: بيتخزنوا HTML مسموح (span بحجم خط وdiv بمحاذاة)،
        // والمعاينة بتحوّلهم لـ class ثابت من غير أي style.
        Box {
            TBtn("A", tag = "fontsize", description = "حجم الخط") { showSizeMenu = true }
            DropdownMenu(
                expanded = showSizeMenu,
                onDismissRequest = { showSizeMenu = false },
                modifier = Modifier.background(Color(0xFF2A2A2A))
            ) {
                FONT_SIZES.forEach { px ->
                    DropdownMenuItem(
                        text = { Text("$px", color = Color.White) },
                        modifier = Modifier.testTag("font_size_$px"),
                        onClick = {
                            actOrCmd("fontsize:$px") {
                                tfWrap(value, "<span style=\"font-size:${px}px\">", "</span>")
                            }
                            showSizeMenu = false
                        }
                    )
                }
            }
        }
        TBtn(icon = Icons.Default.FormatAlignRight, tag = "align_right", description = "محاذاة يمين") { actOrCmd("align:right") { tfWrap(value, "<div style=\"text-align:right\">", "</div>") } }
        TBtn(icon = Icons.Default.FormatAlignCenter, tag = "align_center", description = "محاذاة وسط") { actOrCmd("align:center") { tfWrap(value, "<div style=\"text-align:center\">", "</div>") } }
        TBtn(icon = Icons.Default.FormatAlignLeft, tag = "align_left", description = "محاذاة يسار") { actOrCmd("align:left") { tfWrap(value, "<div style=\"text-align:left\">", "</div>") } }
        TDiv()

        // Lists
        TBtn("•", tag = "bullet", description = "قائمة نقط") { actOrCmd("bullet")   { tfToggleList(value, "- ") } }
        TBtn("1.", tag = "numbered", description = "قائمة مرقمة") { actOrCmd("numbered") { tfNumbered(value) } }
        TBtn("☐", tag = "checkbox", description = "مربع اختيار") { actOrCmd("checkbox") { tfToggleList(value, "- [ ] ") } }
        TDiv()

        // Block elements
        TBtn("❝", tag = "quote", description = "اقتباس") { actOrCmd("quote")     { tfLinePrefix(value, "> ") } }
        TBtn("```", tag = "codeblock", description = "بلوك كود") { actOrCmd("codeblock") { tfCodeBlock(value) } }
        TBtn("⊞", tag = "table", description = "جدول") { actOrCmd("table")     { tfTable(value) } }
        TBtn("—", tag = "hr", description = "فاصل") { actOrCmd("hr")        { tfCursor(value, "\n---\n") } }
        TDiv()

        // Callouts
        TBtn("!", tag = "callout", description = "كول أوت") { actOrCmd("callout") { tfCursor(value, "> [!INFO] ") } }
        TDiv()

        // Links & tags
        TBtn("[[", tag = "wikilink", description = "لينك داخلي") { actOrCmd("wikilink") { tfWikiLink(value) } }
        TBtn("![[", tag = "embed", description = "تضمين") { actOrCmd("embed")    { tfCursor(value, "![[]]") } }
        TBtn("[]()", tag = "link", description = "لينك") { actOrCmd("link")   { tfCursor(value, "[](url)") } }
        TBtn("#", tag = "tag", description = "تاج") { actOrCmd("tag")      { tfTag(value) } }
        TDiv()

        // Indent
        TBtn("→", tag = "indent", description = "مسافة بادئة") { actOrCmd("indent")   { tfLinePrefix(value, "  ") } }
        TBtn("←", tag = "unindent", description = "شيل المسافة البادئة") { actOrCmd("unindent") { tfRmPrefix(value, "  ") } }
    }
}

@Composable
private fun TBtn(
    label: String = "",
    icon: ImageVector? = null,
    tint: Color = PrimaryColor,
    tag: String = "",
    description: String = "",
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .testTag("tb_$tag")
            .clip(RoundedCornerShape(6.dp))
            .background(SurfaceHigh)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null)
            Icon(icon, description.ifBlank { null }, tint = tint, modifier = Modifier.size(16.dp))
        else
            Text(label, fontSize = 12.sp, color = tint, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TDiv() {
    Box(modifier = Modifier.width(1.dp).height(20.dp).background(DividerColor))
}

