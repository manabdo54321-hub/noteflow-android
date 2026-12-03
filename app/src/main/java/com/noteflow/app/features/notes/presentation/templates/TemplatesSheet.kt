package com.noteflow.app.features.notes.presentation.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.features.templates.domain.TemplateCatalog
import com.noteflow.app.features.templates.domain.UserTemplate
import com.noteflow.app.features.templates.presentation.TemplatesViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SurfaceColor = Color(0xFF1C1B1B)
private val SurfaceHigh = Color(0xFF2A2A2A)
private val PrimaryColor = Color(0xFFCABEFF)
private val OnSurfaceVariant = Color(0xFFC8C5CD)

/**
 * شيت القوالب: قوالب المستخدم فوق، والجاهزة تحتها، وإدارة القوالب في نفس المكان
 * (زرار «إدارة» بيفتح وضع التعديل والإضافة والمسح).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesSheet(
    onDismiss: () -> Unit,
    onInsert: (String) -> Unit,
    viewModel: TemplatesViewModel = hiltViewModel()
) {
    val userTemplates by viewModel.templates.collectAsState()
    var managing by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<UserTemplate?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    val todayLabel = remember {
        SimpleDateFormat("d MMMM yyyy", Locale("ar")).format(Date())
    }
    val entries = TemplateCatalog.sheet(userTemplates)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceColor,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (managing) "إدارة القوالب" else "قوالب",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (managing) "أضف أو عدّل أو امسح قوالبك"
                        else "اختار قالب وهيتضاف آخر الملاحظة",
                        fontSize = 12.sp,
                        color = OnSurfaceVariant
                    )
                }
                IconButton(onClick = { managing = !managing }) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = if (managing) "رجوع للقوالب" else "إدارة القوالب",
                        tint = if (managing) PrimaryColor else OnSurfaceVariant
                    )
                }
                if (managing) {
                    IconButton(onClick = {
                        editing = null
                        showEditor = true
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "قالب جديد", tint = PrimaryColor)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            LazyColumn(modifier = Modifier.heightIn(max = 460.dp)) {
                if (!managing && userTemplates.isNotEmpty()) {
                    item {
                        Text(
                            "قوالبي",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
                items(entries) { entry ->
                    if (managing && !entry.isUser) {
                        // الجاهزة مش بتتعدل — بنعرضها في وضع العرض بس
                    } else {
                        TemplateRow(
                            title = entry.title,
                            description = entry.description,
                            isUser = entry.isUser,
                            managing = managing,
                            onOpen = {
                                if (managing) {
                                    editing = userTemplates.firstOrNull {
                                        TemplateCatalog.USER_ID_PREFIX + it.id == entry.id
                                    }
                                    showEditor = true
                                } else {
                                    onInsert(TemplateCatalog.render(entry.body, todayLabel))
                                }
                            },
                            onEdit = {
                                editing = userTemplates.firstOrNull {
                                    TemplateCatalog.USER_ID_PREFIX + it.id == entry.id
                                }
                                showEditor = true
                            },
                            onDelete = {
                                userTemplates.firstOrNull {
                                    TemplateCatalog.USER_ID_PREFIX + it.id == entry.id
                                }?.let { viewModel.delete(it.id) }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
                if (managing && userTemplates.isEmpty()) {
                    item {
                        Text(
                            "مفيش قوالب من عندك لسه — اضغط + واعمل أول قالب",
                            fontSize = 12.sp,
                            color = OnSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        TemplateEditorDialog(
            template = editing,
            onDismiss = {
                showEditor = false
                viewModel.clearError()
            },
            onSave = { name, body ->
                viewModel.save(editing?.id, name, body) { showEditor = false }
            }
        )
    }
}

@Composable
private fun TemplateRow(
    title: String,
    description: String,
    isUser: Boolean,
    managing: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceHigh.copy(alpha = 0.6f))
            .clickable { onOpen() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            Icons.Default.Article,
            contentDescription = null,
            tint = if (isUser) PrimaryColor else OnSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            if (description.isNotBlank()) {
                Text(description, fontSize = 11.sp, color = OnSurfaceVariant)
            }
        }
        if (managing && isUser) {
            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "مسح", tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun TemplateEditorDialog(
    template: UserTemplate?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(template?.name.orEmpty()) }
    var body by remember { mutableStateOf(template?.body.orEmpty()) }
    val nameError = TemplateCatalog.validateName(name)
    val bodyError = TemplateCatalog.validateBody(body)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        title = {
            Text(
                if (template == null) "قالب جديد" else "تعديل القالب",
                color = Color.White,
                fontSize = 16.sp
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم القالب") },
                    singleLine = true,
                    isError = name.isNotEmpty() && nameError != null,
                    colors = fieldColors()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("نص القالب") },
                    minLines = 4,
                    maxLines = 8,
                    isError = body.isNotEmpty() && bodyError != null,
                    colors = fieldColors()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "استخدم {{date}} وهيتحول لتاريخ اليوم",
                    fontSize = 11.sp,
                    color = OnSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (nameError == null && bodyError == null) onSave(name, body) },
                enabled = nameError == null && bodyError == null
            ) {
                Text("حفظ", color = if (nameError == null && bodyError == null) PrimaryColor else OnSurfaceVariant)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = OnSurfaceVariant) }
        }
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = PrimaryColor,
    unfocusedBorderColor = OnSurfaceVariant,
    focusedLabelColor = PrimaryColor,
    unfocusedLabelColor = OnSurfaceVariant,
    cursorColor = PrimaryColor
)
