package com.noteflow.app.features.notes.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.noteflow.app.core.format.MarkdownPlain
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import com.noteflow.app.ui.components.ObsidianToolbar as SharedObsidianToolbar
import com.noteflow.app.ui.components.MarkdownVisualTransformation as MdTransformation
import com.noteflow.app.ui.components.handleEnterKey
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.intl.Locale
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.features.notes.domain.DailyNoteDates
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.notes.presentation.NoteViewModel
import com.noteflow.app.ui.components.buildMarkdownAnnotated
import com.noteflow.app.features.tags.presentation.TagViewModel
import com.noteflow.app.features.tags.presentation.TagSuggestionDropdown
import com.noteflow.app.features.tags.presentation.extractCurrentTagPrefix
import androidx.hilt.navigation.compose.hiltViewModel as tagHiltViewModel

private val BgColor = Color(0xFF131313)
private val SurfaceColor = Color(0xFF1C1B1B)
private val SurfaceHigh = Color(0xFF2A2A2A)
private val PrimaryColor = Color(0xFFCABEFF)
private val AccentColor = Color(0xFF8A70FF)
private val OnSurfaceVariant = Color(0xFFC8C5CD)
private val OutlineVariant = Color(0xFF47464C)
private val ErrorColor = com.noteflow.app.ui.theme.NfStatus.Error

@OptIn(ExperimentalMaterial3Api::class)
// مكونات شاشة تفاصيل الملاحظة — اتفصلت من NoteDetailScreen
@Composable
internal fun NoteDetailTopBar(
    noteId: Long,
    isEditMode: Boolean,
    onBack: () -> Unit,
    onToggleEdit: () -> Unit,
    onShowDelete: () -> Unit,
    onExportPdf: () -> Unit = {},
    onArchive: () -> Unit = {},
    isPreviewMode: Boolean = false,
    onTogglePreview: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp).statusBarsPadding(),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = OnSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (noteId != 0L) {
                Text("آخر تعديل الآن", fontSize = 11.sp, color = OnSurfaceVariant.copy(alpha = 0.6f))
            }
            Box(
                modifier = Modifier.clip(RoundedCornerShape(20.dp))
                    .background(if (isEditMode) Brush.horizontalGradient(listOf(AccentColor, PrimaryColor)) else Brush.horizontalGradient(listOf(SurfaceHigh, SurfaceHigh)))
                    .clickable { onToggleEdit() }.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (isEditMode) Icons.Default.CloudDone else Icons.Default.Edit, contentDescription = null,
                        tint = if (isEditMode) Color(0xFF1C0062) else OnSurfaceVariant, modifier = Modifier.size(14.dp))
                    Text(if (isEditMode) "تم" else "تعديل", fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        color = if (isEditMode) Color(0xFF1C0062) else OnSurfaceVariant)
                }
            }
            if (noteId != 0L && !isEditMode) {
                IconButton(
                    onClick = onTogglePreview,
                    modifier = Modifier.testTag("md_preview_toggle")
                ) {
                    Icon(
                        if (isPreviewMode) Icons.Default.EditNote else Icons.Default.Visibility,
                        contentDescription = if (isPreviewMode) "وضع التعديل" else "وضع المعاينة",
                        tint = if (isPreviewMode) PrimaryColor else OnSurfaceVariant
                    )
                }
            }
            if (noteId != 0L) {
                IconButton(onClick = onExportPdf) {
                    Icon(Icons.Default.Share, contentDescription = "تصدير PDF", tint = OnSurfaceVariant)
                }
            }
            // ⋮ بقى قائمة خيارات حقيقية بدل ما يفتح حوار الحذف على طول.
            Box {
                var menuOpen by remember { mutableStateOf(false) }
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "خيارات الملاحظة", tint = OnSurfaceVariant)
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("تصدير PDF", color = Color.White) },
                        onClick = { menuOpen = false; onExportPdf() }
                    )
                    DropdownMenuItem(
                        text = { Text("أرشفة الملاحظة", color = Color.White) },
                        onClick = { menuOpen = false; onArchive() }
                    )
                    DropdownMenuItem(
                        text = { Text("حذف الملاحظة", color = ErrorColor) },
                        onClick = { menuOpen = false; onShowDelete() }
                    )
                }
            }
        }
    }
}

@Composable
internal fun NoteDetailStatsBar(content: String, updatedAt: Long, isEditMode: Boolean = true, onToggleMode: () -> Unit = {}) {
    val wordCount = MarkdownPlain.wordCount(content)
    val charCount = MarkdownPlain.charCount(content)
    val timeAgo = remember(updatedAt) {
        val diff = System.currentTimeMillis() - updatedAt
        when {
            diff < 60_000 -> "الآن"
            diff < 3_600_000 -> "منذ ${diff / 60_000} دقيقة"
            diff < 86_400_000 -> "منذ ${diff / 3_600_000} ساعة"
            else -> "منذ ${diff / 86_400_000} يوم"
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$wordCount كلمة | $charCount حرف",
            fontSize = 10.sp,
            color = Color(0xFFC8C5CD),
            modifier = Modifier.testTag("note_counter")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("آخر تعديل: $timeAgo", fontSize = 10.sp, color = Color(0xFF47464C))
            Box(
                modifier = Modifier
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                    .background(if (isEditMode) Color(0xFF2A2A2A) else Color(0xFFCABEFF).copy(alpha = 0.2f))
                    .clickable { onToggleMode() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    if (isEditMode) "👁 معاينة" else "✏️ تعديل",
                    fontSize = 10.sp,
                    color = if (isEditMode) Color(0xFFC8C5CD) else Color(0xFFCABEFF)
                )
            }
        }
    }
}

@Composable
internal fun NoteDetailTitle(title: String, isEditMode: Boolean, onTitleChange: (String) -> Unit) {
    if (isEditMode) {
        BasicTextField(
            value = title, onValueChange = onTitleChange,
            textStyle = TextStyle(color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 40.sp, textAlign = TextAlign.Right),
            cursorBrush = SolidColor(PrimaryColor),
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            decorationBox = { inner ->
                if (title.isEmpty()) Text("العنوان", color = OnSurfaceVariant.copy(alpha = 0.5f), fontSize = 32.sp, fontWeight = FontWeight.Bold)
                inner()
            }
        )
    } else {
        Text(text = title.ifBlank { "بدون عنوان" }, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(vertical = 8.dp))
    }
}

@Composable
internal fun NoteDetailTags(tags: List<String>) {
    Row(modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tags.take(5).forEach { tag ->
            Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(AccentColor.copy(alpha = 0.2f))
                .border(1.dp, AccentColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text("#$tag", fontSize = 12.sp, color = PrimaryColor, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
internal fun NoteDetailContentField(content: TextFieldValue, onContentChange: (TextFieldValue) -> Unit) {
    BasicTextField(
        value = content,
        onValueChange = { new ->
            val handled = if (new.text.length > content.text.length &&
                new.text.getOrNull(new.selection.end - 1) == '\n') {
                handleEnterKey(new)
            } else new
            onContentChange(handled)
        },
        textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 26.sp, textAlign = TextAlign.Right, textDirection = TextDirection.Content),
        cursorBrush = SolidColor(PrimaryColor),
        visualTransformation = MdTransformation(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp),
        decorationBox = { inner ->
            if (content.text.isEmpty()) Text("واصل أفكارك...", color = OnSurfaceVariant.copy(alpha = 0.4f), fontSize = 16.sp)
            inner()
        }
    )
}

@Composable
internal fun NoteDetailBacklinksHeader(count: Int) {
    Spacer(modifier = Modifier.height(32.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.AccountTree, contentDescription = null, tint = PrimaryColor, modifier = Modifier.size(16.dp))
        Text("بيشاور عليها ($count)", fontSize = 11.sp, letterSpacing = 2.sp, color = PrimaryColor, fontWeight = FontWeight.Bold)
    }
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
internal fun NoteDetailBacklinkItem(note: Note, onNavigateToNote: (Long) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(10.dp))
            .background(SurfaceColor).clickable { onNavigateToNote(note.id) }.padding(14.dp)
    ) {
        Text(note.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        if (note.content.isNotBlank()) {
            Text("مذكور في: \"${note.content.take(50)}...\"", fontSize = 12.sp, color = OnSurfaceVariant)
        }
    }
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
internal fun ReadModeContent(content: String, notes: List<Note>, onNavigateToNote: (Long) -> Unit, onContentChange: (TextFieldValue) -> Unit = {}) {
    if (content.isBlank()) {
        Text("لا يوجد محتوى", color = OnSurfaceVariant.copy(alpha = 0.5f), fontSize = 16.sp)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        content.split("\n").forEach { line ->
            when {
                line.startsWith("# ") -> Text(line.substring(2), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                line.startsWith("## ") -> Text(line.substring(3), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                line.startsWith("- [x] ") || line.startsWith("- [ ] ") -> {
                    val isDone = line.startsWith("- [x] ")
                    val taskText = line.removePrefix("- [x] ").removePrefix("- [ ] ")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.clickable {
                            val old = if (isDone) "- [x] $taskText" else "- [ ] $taskText"
                            val new = if (isDone) "- [ ] $taskText" else "- [x] $taskText"
                            onContentChange(TextFieldValue(content.replace(old, new)))
                        }
                    ) {
                        Box(
                            modifier = Modifier.size(18.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                                .background(if (isDone) PrimaryColor else Color.Transparent)
                                .then(if (!isDone) Modifier.border(1.dp, PrimaryColor.copy(0.5f), androidx.compose.foundation.shape.RoundedCornerShape(4.dp)) else Modifier),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDone) Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF131313), modifier = Modifier.size(12.dp))
                        }
                        Text(taskText, color = if (isDone) Color.White.copy(0.4f) else Color.White,
                            fontSize = 16.sp, lineHeight = 24.sp,
                            textDecoration = if (isDone) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)
                    }
                }
                line.startsWith("### ") -> Text(line.substring(4), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                line.startsWith("- ") || line.startsWith("• ") -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("•", color = PrimaryColor, fontSize = 16.sp)
                        Text(buildMarkdownAnnotated(line.substring(2)), color = Color.White, fontSize = 16.sp, lineHeight = 24.sp)
                    }
                }
                line.startsWith("---") -> Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(OutlineVariant.copy(alpha = 0.5f)))
                line.contains("==") && line.count { it == '=' } >= 4 -> {
                    Text(buildMarkdownAnnotated(line), color = Color.White, fontSize = 16.sp, lineHeight = 26.sp)
                }
                line.startsWith("> ") -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.width(3.dp).height(60.dp).background(AccentColor))
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)).background(SurfaceHigh).padding(12.dp)) {
                            Text(line.substring(2), color = OnSurfaceVariant, fontSize = 15.sp, fontStyle = FontStyle.Italic, lineHeight = 24.sp)
                        }
                    }
                }
                line.contains("[[") -> {
                    val annotated = buildAnnotatedString {
                        val regex = Regex("""\[\[(.+?)]]""")
                        var lastIndex = 0
                        regex.findAll(line).forEach { match ->
                            append(line.substring(lastIndex, match.range.first))
                            val linkTitle = match.groupValues[1]
                            val linkedNote = notes.find { it.title == linkTitle }
                            if (linkedNote != null) {
                                pushStringAnnotation("NOTE_LINK", linkedNote.id.toString())
                                withStyle(SpanStyle(color = PrimaryColor, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)) { append(linkTitle) }
                                pop()
                            } else {
                                withStyle(SpanStyle(color = ErrorColor)) { append(linkTitle) }
                            }
                            lastIndex = match.range.last + 1
                        }
                        if (lastIndex < line.length) append(line.substring(lastIndex))
                    }
                    androidx.compose.foundation.text.ClickableText(
                        text = annotated,
                        style = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 26.sp, textAlign = TextAlign.Right),
                        onClick = { offset -> annotated.getStringAnnotations("NOTE_LINK", offset, offset).firstOrNull()?.let { onNavigateToNote(it.item.toLong()) } }
                    )
                }
                line.contains("**") -> {
                    val annotated = buildAnnotatedString {
                        val parts = line.split("**")
                        parts.forEachIndexed { i, part ->
                            if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) { append(part) }
                            else withStyle(SpanStyle(color = Color.White)) { append(part) }
                        }
                    }
                    Text(annotated, fontSize = 16.sp, lineHeight = 26.sp)
                }
                line.isBlank() -> Spacer(modifier = Modifier.height(8.dp))
                else -> Text(line, color = Color.White, fontSize = 16.sp, lineHeight = 26.sp)
            }
        }
    }
}

/** شريط التنقّل بين أيام ملاحظة اليوم. */
@Composable
internal fun DailyNoteDateBar(
    label: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPickDate: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceColor)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            "‹",
            fontSize = 20.sp,
            color = PrimaryColor,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onPrevious() }.padding(horizontal = 10.dp, vertical = 2.dp)
        )
        Text(
            label,
            fontSize = 13.sp,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { onPickDate() }.padding(vertical = 4.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Text(
            "›",
            fontSize = 20.sp,
            color = PrimaryColor,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onNext() }.padding(horizontal = 10.dp, vertical = 2.dp)
        )
    }
}

/** حوار كتابة تاريخ للتنقّل — بيقبل 2026-12-03 أو 3/12/2026. */
@Composable
internal fun DailyNoteDateDialog(
    initialValue: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }
    val parsed = remember(text) { DailyNoteDates.parseInput(text) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceColor,
        title = { Text("تاريخ اليوم", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("مثال: 2026-12-03") },
                    isError = text.isNotBlank() && parsed == null
                )
                if (parsed != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(DailyNoteDates.labelOf(parsed), fontSize = 12.sp, color = PrimaryColor)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = parsed != null,
                onClick = { parsed?.let(onConfirm) }
            ) { Text("افتح", color = if (parsed != null) PrimaryColor else OnSurfaceVariant) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = OnSurfaceVariant) }
        }
    )
}
