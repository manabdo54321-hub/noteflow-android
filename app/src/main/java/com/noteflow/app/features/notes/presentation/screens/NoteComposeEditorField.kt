package com.noteflow.app.features.notes.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val EditorBackground = Color(0xFF131313)
private val EditorTextColor = Color(0xFFE6E1E5)
private val EditorPlaceholderColor = Color(0x66C8C5CD)
private val EditorCursorColor = Color(0xFF8A70FF)

/**
 * محرر الملاحظة في وضع التعديل.
 *
 * قبل كده كان WebView + CodeMirror، وكان بيطلع أبيض أو فاضي على الأجهزة.
 * دلوقتي بقى حقل نص عادي من Compose: بيعرض النص الحالي، بيسمح بالكتابة مباشرة،
 * وبيحفظ عن طريق نفس مسار الحفظ التلقائي اللي كان موجود.
 *
 * - اتجاه النص من اليمين (RTL) والمحاذاة لليمين عشان العربي، والأرقام بتتعرض صح جواه.
 * - المؤشر وموضع الكتابة مش بيتنقلوا لما الأب يعيد تمرير نفس النص (حفظ تلقائي).
 * - شريط التنسيق بيبعت أوامر (bold/italic/...) وبتتنفذ على النص المحدد، ولو مفيش
 *   تحديد بتدرج العلامة في مكان المؤشر.
 */
@Composable
fun NoteComposeEditor(
    text: String,
    onValueChange: (TextFieldValue) -> Unit,
    onCommandHandler: ((String) -> Unit) -> Unit = {},
    modifier: Modifier = Modifier,
    resetKey: Int = 0,
    fontSizeSp: Float = 15f,
    placeholder: String = "اكتب أفكارك هنا…"
) {
    var field by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    var lastExternalText by remember { mutableStateOf(text) }
    val latestField by rememberUpdatedState(field)
    val latestOnValueChange by rememberUpdatedState(onValueChange)

    // نص جاي من برّه (فتح ملاحظة، قالب، إلغاء مسح): بنستبدل المحتوى بس لو مختلف فعلاً.
    LaunchedEffect(text) {
        if (text != lastExternalText) {
            lastExternalText = text
            if (text != field.text) {
                field = TextFieldValue(text, TextRange(text.length))
            }
        }
    }

    // إعادة ضبط صريحة (مثلاً المستخدم رفض مسح الملاحظة): نرجّع النص الأصلي.
    LaunchedEffect(resetKey) {
        if (resetKey > 0 && field.text != text) {
            field = TextFieldValue(text, TextRange(text.length))
        }
    }

    // أوامر شريط التنسيق بتتنفذ على النص الحالي.
    LaunchedEffect(Unit) {
        onCommandHandler { command ->
            val next = applyMarkdownCommand(latestField, command)
            if (next.text != latestField.text || next.selection != latestField.selection) {
                field = next
                latestOnValueChange(next)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(EditorBackground)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (field.text.isEmpty()) {
            Text(
                text = placeholder,
                color = EditorPlaceholderColor,
                fontSize = fontSizeSp.sp,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth()
            )
        }
        BasicTextField(
            value = field,
            onValueChange = { newValue ->
                field = newValue
                onValueChange(newValue)
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp).testTag("note_editor_input"),
            textStyle = TextStyle(
                color = EditorTextColor,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.7f).sp,
                textDirection = TextDirection.Rtl,
                textAlign = TextAlign.Right
            ),
            cursorBrush = SolidColor(EditorCursorColor),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
    }
}

/**
 * تنفيذ أوامر التنسيق على النص. بيرجّع قيمة جديدة للنص والتحديد.
 * لو في تحديد بيلفّه بالعلامة، ولو مفيش تحديد بيدرج العلامة في مكان المؤشر.
 */
fun applyMarkdownCommand(value: TextFieldValue, command: String): TextFieldValue {
    val text = value.text
    val start = value.selection.min.coerceIn(0, text.length)
    val end = value.selection.max.coerceIn(0, text.length)
    val selected = text.substring(start, end)

    fun wrap(marker: String): TextFieldValue {
        return if (start == end) {
            val insert = marker + marker
            val newText = text.substring(0, start) + insert + text.substring(end)
            TextFieldValue(newText, TextRange(start + marker.length))
        } else {
            val newText = text.substring(0, start) + marker + selected + marker + text.substring(end)
            TextFieldValue(newText, TextRange(start + marker.length, end + marker.length))
        }
    }

    fun prefixLines(prefix: String): TextFieldValue {
        if (start == end) {
            val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
            val newText = text.substring(0, lineStart) + prefix + text.substring(lineStart)
            return TextFieldValue(newText, TextRange(start + prefix.length))
        }
        val blockStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val block = text.substring(blockStart, end)
        val prefixed = block.split('\n').joinToString("\n") { if (it.startsWith(prefix)) it else prefix + it }
        val newText = text.substring(0, blockStart) + prefixed + text.substring(end)
        return TextFieldValue(newText, TextRange(blockStart, blockStart + prefixed.length))
    }

    return when (command.trim().lowercase()) {
        "bold", "b", "عريض" -> wrap("**")
        "italic", "i", "مائل" -> wrap("*")
        "strike", "strikethrough", "~~" -> wrap("~~")
        "code", "inlinecode", "`" -> wrap("`")
        "h1", "heading", "عنوان" -> prefixLines("# ")
        "h2" -> prefixLines("## ")
        "h3" -> prefixLines("### ")
        "bullet", "ul", "list", "نقطة" -> prefixLines("- ")
        "number", "ol", "numbered" -> prefixLines("1. ")
        "todo", "check", "checklist" -> prefixLines("- [ ] ")
        "quote", "اقتباس" -> prefixLines("> ")
        else -> value
    }
}
