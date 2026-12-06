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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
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
import com.noteflow.app.features.notes.presentation.templates.MarkdownTemplates
import com.noteflow.app.features.notes.presentation.templates.TemplatesSheet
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
private val ErrorColor = Color(0xFFFF6B6B)

@OptIn(ExperimentalMaterial3Api::class)@Composable
fun NoteDetailScreen(
    noteId: Long = 0,
    onBack: () -> Unit,
    onNavigateToNote: (Long) -> Unit,
    onOpenDailyNoteDate: (String) -> Unit = {},
    onOpenTags: () -> Unit = {},
    viewModel: NoteViewModel = hiltViewModel()
) {
    val tagViewModel: TagViewModel = tagHiltViewModel()
    val suggestions by tagViewModel.suggestions.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val backlinks by viewModel.backlinks.collectAsState()
    val existing = remember(noteId, notes) { notes.find { it.id == noteId } }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var content by remember { mutableStateOf(TextFieldValue(existing?.content ?: "")) }
    var isEditMode by remember { mutableStateOf(noteId == 0L) }
    var isPreviewMode by remember { mutableStateOf(false) }
    var executeCommand by remember { mutableStateOf<((String) -> Unit)?>(null) }
    // مسح كل النص مش بيتحفظ لوحده فوق ملاحظة فيها محتوى: بنسأل الأول.
    var showEmptyClearDialog by remember { mutableStateOf(false) }
    var allowEmptySave by remember { mutableStateOf(false) }
    var editorResetKey by remember { mutableStateOf(0) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(existing) {
        if (!initialized && existing != null) {
            title = existing.title
            content = TextFieldValue(existing.content)
            initialized = true
        }
        if (noteId == 0L) initialized = true
    }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var showDailyDateDialog by remember { mutableStateOf(false) }
    val dailyDate = existing?.dailyDate
    val todayLabel = remember {
        java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale("ar")).format(java.util.Date())
    }
    var showSaved by remember { mutableStateOf(false) }
    val lastSavedAt by viewModel.lastSavedAt.collectAsState()
    // «تم الحفظ» بتيجي من الحفظ الحقيقي نفسه، مش من مؤقت.
    LaunchedEffect(lastSavedAt) {
        if (lastSavedAt != null) {
            showSaved = true
            kotlinx.coroutines.delay(2000)
            showSaved = false
        }
    }
    val error by viewModel.error.collectAsState()
    val exportMessage by viewModel.exportMessage.collectAsState()
    val context = LocalContext.current
    var showExportMessage by remember { mutableStateOf(false) }
    val exportPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPdf(
                uri = uri,
                resolver = context.contentResolver,
                title = title,
                content = content.text,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        }
    }
    LaunchedEffect(exportMessage) {
        if (exportMessage != null) {
            showExportMessage = true
            kotlinx.coroutines.delay(3500)
            showExportMessage = false
            viewModel.clearExportMessage()
        }
    }

    LaunchedEffect(title, content) {
        viewModel.triggerAutoSave(title, content.text, noteId)
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.flushAutoSave() }
    }
    LaunchedEffect(error) { if (error != null) viewModel.clearError() }
    LaunchedEffect(content.text) {
        val prefix = extractCurrentTagPrefix(content.text)
        tagViewModel.onSuggestionQuery(prefix ?: "")
    }
    LaunchedEffect(noteId, title) {
        if (noteId != 0L && title.isNotBlank()) viewModel.loadBacklinks(title, noteId)
    }

    val tags = remember(content) {
        Regex("#(\\w+)").findAll(content.text).map { it.groupValues[1] }.toList()
    }

    BackHandler(enabled = isEditMode) {
        viewModel.flushAutoSave()
        onBack()
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Column(modifier = Modifier.fillMaxSize().background(BgColor)) {
        NoteDetailTopBar(
            noteId = noteId,
            isEditMode = isEditMode,
            onBack = { viewModel.flushAutoSave(); onBack() },
            onToggleEdit = {
                if (isEditMode) viewModel.flushAutoSave()
                isEditMode = !isEditMode
                if (isEditMode) isPreviewMode = false
            },
            isPreviewMode = isPreviewMode,
            onTogglePreview = { isPreviewMode = !isPreviewMode },
            onShowDelete = { showDeleteDialog = true },
            onExportPdf = { exportPdfLauncher.launch(pdfFileName(title)) },
            onArchive = {
                if (existing != null) {
                    viewModel.flushAutoSave()
                    viewModel.archiveNote(existing)
                } else {
                    // ملاحظة جديدة لسه ماتسجلتش في القايمة: احفظ وأرشف بالـ id الحقيقي.
                    viewModel.saveAndArchive(title, content.text)
                }
                onBack()
            }
        )

        if (dailyDate != null) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                DailyNoteDateBar(
                    label = DailyNoteDates.labelOf(dailyDate),
                    onPrevious = { onOpenDailyNoteDate(DailyNoteDates.shift(dailyDate, -1)) },
                    onNext = { onOpenDailyNoteDate(DailyNoteDates.shift(dailyDate, 1)) },
                    onPickDate = { showDailyDateDialog = true }
                )
            }
        }
        if (showDailyDateDialog) {
            DailyNoteDateDialog(
                initialValue = dailyDate ?: DailyNoteDates.todayKey(),
                onConfirm = { key ->
                    showDailyDateDialog = false
                    if (key != dailyDate) onOpenDailyNoteDate(key)
                },
                onDismiss = { showDailyDateDialog = false }
            )
        }

        if (isPreviewMode && !isEditMode) {
            MarkdownPreviewWebView(
                content = content.text,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onWikiClick = { name -> notes.find { it.title == name }?.let { onNavigateToNote(it.id) } },
                onTagClick = { onOpenTags() }
            )
        } else LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
            if (showExportMessage && exportMessage != null) {
                item {
                    Text(
                        text = exportMessage.orEmpty(),
                        fontSize = 12.sp,
                        color = PrimaryColor,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    )
                }
            }
            item { NoteDetailTitle(title, isEditMode) { title = it } }
            item { NoteDetailStatsBar(content.text, existing?.updatedAt ?: System.currentTimeMillis(), isEditMode) { isEditMode = !isEditMode } }
            if (showSaved && isEditMode) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                            .background(Color(0xFF8A70FF).copy(alpha = 0.1f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CloudDone, contentDescription = null,
                            tint = Color(0xFF8A70FF), modifier = Modifier.size(12.dp))
                        Text("تم الحفظ تلقائياً", fontSize = 10.sp, color = Color(0xFF8A70FF))
                    }
                }
            }
            if (tags.isNotEmpty()) {
                item { NoteDetailTags(tags) }
            }
            item {
                Spacer(modifier = Modifier.height(8.dp))
                if (isEditMode) {
                    val editorFontSp by com.noteflow.app.core.settings.AppSettings.fontSp.collectAsState()
                    NoteComposeEditor(
                        text = content.text,
                        fontSizeSp = editorFontSp,
                        onValueChange = { newValue ->
                            val hadContent = content.text.isNotEmpty() || existing?.content?.isNotEmpty() == true
                            if (newValue.text.isEmpty() && hadContent && !allowEmptySave) {
                                // المستخدم مسح كل حاجة: منسجلش المسح غير لما يأكد.
                                showEmptyClearDialog = true
                            } else {
                                content = newValue
                            }
                        },
                        onCommandHandler = { cmd -> executeCommand = cmd },
                        resetKey = editorResetKey,
                        modifier = Modifier.fillMaxWidth().height(320.dp)
                    )
                } else {
                    ReadModeContent(content.text, notes, onNavigateToNote, onContentChange = { content = it })
                }
            }
            if (backlinks.isNotEmpty()) {
                item { NoteDetailBacklinksHeader(backlinks.size) }
                items(backlinks) { note -> NoteDetailBacklinkItem(note, onNavigateToNote) }
                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center) {
                        Text("+ رابط جديد", fontSize = 13.sp, color = OnSurfaceVariant, modifier = Modifier.clickable { })
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }

        if (isEditMode) {
            Row(
                modifier = Modifier.fillMaxWidth().background(SurfaceColor)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(SurfaceHigh)
                        .clickable { showTemplates = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Article,
                        contentDescription = null,
                        tint = PrimaryColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text("قوالب", fontSize = 12.sp, color = Color.White)
                }
            }
            TagSuggestionDropdown(
                query = content.text,
                suggestions = suggestions,
                selectedTags = emptyList(),
                onQueryChange = { newText ->
                    content = content.copy(text = newText,
                        selection = androidx.compose.ui.text.TextRange(newText.length))
                },
                onTagSelected = { tag -> tagViewModel.selectTag(tag.id); tagViewModel.onSuggestionQuery("") },
                onTagRemoved = {},
                modifier = Modifier.fillMaxWidth().background(SurfaceColor).padding(horizontal = 8.dp, vertical = 4.dp)
            )
            SharedObsidianToolbar(
                value = content,
                onValueChange = { content = it },
                onCommand = { cmd -> executeCommand?.invoke(cmd) },
                modifier = Modifier.navigationBarsPadding()
            )
        }
    }

    if (showEmptyClearDialog) {
        AlertDialog(
            onDismissRequest = {
                showEmptyClearDialog = false
                editorResetKey += 1
            },
            title = { Text("مسح الملاحظة؟") },
            text = { Text("لو كملت، نص الملاحظة هيتحفظ فاضي. تحب تكمل؟") },
            confirmButton = {
                TextButton(onClick = {
                    allowEmptySave = true
                    showEmptyClearDialog = false
                    content = TextFieldValue("")
                }) { Text("امسح واحفظ") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showEmptyClearDialog = false
                    editorResetKey += 1
                }) { Text("رجوع") }
            }
        )
    }

    if (showTemplates) {
        TemplatesSheet(
            onDismiss = { showTemplates = false },
            onInsert = { rendered ->
                val merged = MarkdownTemplates.appendTo(content.text, rendered)
                content = content.copy(text = merged, selection = TextRange(merged.length))
                executeCommand?.invoke(REPLACE_COMMAND_PREFIX + merged)
                showTemplates = false
            }
        )
    }

    if (showDeleteDialog) {
        NoteDetailDeleteDialog(
            title = title,
            onConfirm = { existing?.let { viewModel.deleteNote(it) }; showDeleteDialog = false; onBack() },
            onDismiss = { showDeleteDialog = false }
        )
    }
    } // end CompositionLocalProvider
}

/** اسم ملف PDF آمن من عنوان الملاحظة. */
private fun pdfFileName(title: String): String {
    val base = title.trim().ifBlank { "ملاحظة" }
    val safe = base.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(60)
    return "$safe.pdf"
}
