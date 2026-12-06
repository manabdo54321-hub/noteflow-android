package com.noteflow.app.features.settings.presentation.screens

import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.testTag
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.BuildConfig
import com.noteflow.app.features.settings.presentation.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BgColor = Color(0xFF131313)
private val SurfaceColor = Color(0xFF1C1B1B)
private val SurfaceHigh = Color(0xFF2A2A2A)
private val PrimaryColor = Color(0xFFCABEFF)
private val AccentColor = Color(0xFF8A70FF)
private val OnSurfaceVariant = Color(0xFFC8C5CD)
private val TextSecondary = Color(0xFF999999)

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val counts by viewModel.counts.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val message by viewModel.message.collectAsState()
    var showImportConfirm by remember { mutableStateOf(false) }
    var showVaultConfirm by remember { mutableStateOf(false) }
    var aiKeyInput by remember { mutableStateOf("") }
    var aiKeySaved by remember { mutableStateOf(com.noteflow.app.features.ai.data.AiKeyHolder.has()) }
    val editorFontSp by com.noteflow.app.core.settings.AppSettings.fontSp.collectAsState()
    val timerStore = remember { com.noteflow.app.features.timer.data.TimerSettingsStore(context) }
    var timerConfig by remember { mutableStateOf(timerStore.load()) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showWorkDialog by remember { mutableStateOf(false) }
    var showBreakDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.export(context.contentResolver, uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.import(context.contentResolver, uri)
    }

    val vaultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) viewModel.importVault(context.contentResolver, uri)
    }

    val suggestedName = remember {
        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        "noteflow-backup-$stamp.zip"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColor)
            .testTag("settings_screen")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text("الإعدادات", fontWeight = FontWeight.Bold, fontSize = com.noteflow.app.ui.theme.NfHeading.H1, color = Color.White)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "بياناتك على الجهاز. خُد نسخة احتياطية بانتظام.",
            fontSize = 13.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(24.dp))

        SettingsSectionTitle("البيانات")
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Storage, contentDescription = null, tint = PrimaryColor)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("المحتوى الحالي", color = Color.White, fontSize = 15.sp)
                    Text(
                        "${counts.notes} ملاحظة · ${counts.tasks} مهمة · ${counts.goals} هدف",
                        color = OnSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Default.Upload,
                title = "تصدير نسخة احتياطية",
                subtitle = "zip فيه كل الملاحظات بصيغة Markdown",
                enabled = !busy,
                onClick = { exportLauncher.launch(suggestedName) }
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Default.Download,
                title = "استيراد من نسخة احتياطية",
                subtitle = "بيضيف اللي مش موجود، ومش بيمسح حاجة",
                enabled = !busy,
                onClick = { showImportConfirm = true }
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Default.CreateNewFolder,
                title = "استيراد مجلد Obsidian",
                subtitle = "كل ملفات .md في المجلد، مع التاجات",
                enabled = !busy,
                onClick = { showVaultConfirm = true }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionTitle("الكتابة")
        SettingsCard {
            SettingsRow(
                icon = Icons.Default.FormatSize,
                title = "حجم خط المحرر",
                subtitle = "الحالي: " + com.noteflow.app.core.settings.AppSettings.fontLabel(editorFontSp) +
                    " (" + editorFontSp.toInt() + " نقطة)",
                enabled = true,
                onClick = { showFontDialog = true }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionTitle("التركيز")
        SettingsCard {
            SettingsRow(
                icon = Icons.Default.Timer,
                title = "مدة جلسة العمل",
                subtitle = timerConfig.workMin.toString() + " دقيقة",
                enabled = true,
                onClick = { showWorkDialog = true }
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Default.Coffee,
                title = "مدة الراحة القصيرة",
                subtitle = timerConfig.shortBreakMin.toString() + " دقيقة",
                enabled = true,
                onClick = { showBreakDialog = true }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionTitle("المساعد الذكي")
        SettingsCard {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    if (aiKeySaved) "المفتاح متسجل — المساعد شغال."
                    else "مفيش مفتاح. المساعد محتاج مفتاح عشان يشتغل.",
                    color = if (aiKeySaved) PrimaryColor else OnSurfaceVariant,
                    fontSize = 13.sp
                )
                if (aiKeySaved) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        if (com.noteflow.app.features.ai.data.AiKeyHolder.isEncrypted())
                            "المفتاح متخزن مشفّر على الجهاز."
                        else "المفتاح متخزن على الجهاز.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = aiKeyInput,
                    onValueChange = { aiKeyInput = it },
                    label = { Text("مفتاح المساعد") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().testTag("ai_key_field"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = PrimaryColor,
                        unfocusedBorderColor = SurfaceHigh
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            com.noteflow.app.features.ai.data.AiKeyHolder.save(aiKeyInput)
                            aiKeyInput = ""
                            aiKeySaved = com.noteflow.app.features.ai.data.AiKeyHolder.has()
                        },
                        enabled = aiKeyInput.isNotBlank(),
                        modifier = Modifier.testTag("ai_key_save")
                    ) { Text("حفظ المفتاح") }
                    TextButton(
                        onClick = {
                            com.noteflow.app.features.ai.data.AiKeyHolder.clear()
                            aiKeySaved = false
                            aiKeyInput = ""
                        },
                        modifier = Modifier.testTag("ai_key_clear")
                    ) { Text("مسح", color = TextSecondary) }
                }
            }
        }

        if (message != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(message ?: "", color = PrimaryColor, fontSize = 13.sp)
            TextButton(onClick = { viewModel.clearMessage() }) {
                Text("مسح", color = TextSecondary, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionTitle("التطبيق")
        SettingsCard {
            SettingsRow(
                icon = Icons.Default.Info,
                title = "الإصدار",
                subtitle = BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")",
                enabled = false,
                onClick = {}
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Default.DarkMode,
                title = "السمة",
                subtitle = "فضاء مظلم (السمة الوحيدة المتاحة حالياً)",
                enabled = false,
                onClick = {}
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Default.CloudOff,
                title = "المزامنة السحابية",
                subtitle = "مش متاحة بعد. النسخة الاحتياطية هي الحل الحالي",
                enabled = false,
                onClick = {}
            )
        }

        Spacer(modifier = Modifier.height(28.dp))
        Text(
            "NoteFlow · البيانات محفوظة على جهازك بس",
            fontSize = 11.sp,
            color = TextSecondary.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(40.dp))
    }

    if (showVaultConfirm) {
        AlertDialog(
            onDismissRequest = { showVaultConfirm = false },
            containerColor = SurfaceHigh,
            title = { Text("استيراد مجلد Obsidian؟", color = Color.White) },
            text = {
                Text(
                    "اختار مجلد الـ vault. هيتقرا كل ملف .md جواه (والمجلدات اللي تحته)، " +
                        "والتاجات اللي في أول الملف بتتحول لـ #tag. مفيش ملاحظة موجودة هتتغير.",
                    color = OnSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showVaultConfirm = false
                    vaultLauncher.launch(null)
                }) { Text("اختار المجلد", color = PrimaryColor) }
            },
            dismissButton = {
                TextButton(onClick = { showVaultConfirm = false }) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }

    if (showFontDialog) {
        AlertDialog(
            onDismissRequest = { showFontDialog = false },
            containerColor = SurfaceHigh,
            title = { Text("حجم خط المحرر", color = Color.White) },
            text = {
                Column {
                    com.noteflow.app.core.settings.AppSettings.FONT_CHOICES.forEach { choice ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    com.noteflow.app.core.settings.AppSettings.setFontSp(choice)
                                    showFontDialog = false
                                }
                                .padding(vertical = 10.dp)
                                .testTag("font_choice_" + choice.toInt()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = choice == editorFontSp,
                                onClick = {
                                    com.noteflow.app.core.settings.AppSettings.setFontSp(choice)
                                    showFontDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                com.noteflow.app.core.settings.AppSettings.fontLabel(choice) +
                                    " — " + choice.toInt() + " نقطة",
                                color = Color.White
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFontDialog = false }) { Text("تم", color = PrimaryColor) }
            }
        )
    }

    if (showWorkDialog) {
        AlertDialog(
            onDismissRequest = { showWorkDialog = false },
            containerColor = SurfaceHigh,
            title = { Text("مدة جلسة العمل", color = Color.White) },
            text = {
                Column {
                    listOf(15, 25, 50).forEach { minutes ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = timerConfig.copy(workMin = minutes)
                                    timerStore.save(next)
                                    timerConfig = timerStore.load()
                                    showWorkDialog = false
                                }
                                .padding(vertical = 10.dp)
                                .testTag("work_min_" + minutes),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = timerConfig.workMin == minutes,
                                onClick = {
                                    val next = timerConfig.copy(workMin = minutes)
                                    timerStore.save(next)
                                    timerConfig = timerStore.load()
                                    showWorkDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(minutes.toString() + " دقيقة", color = Color.White)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWorkDialog = false }) { Text("تم", color = PrimaryColor) }
            }
        )
    }

    if (showBreakDialog) {
        AlertDialog(
            onDismissRequest = { showBreakDialog = false },
            containerColor = SurfaceHigh,
            title = { Text("مدة الراحة القصيرة", color = Color.White) },
            text = {
                Column {
                    listOf(5, 10, 15).forEach { minutes ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = timerConfig.copy(shortBreakMin = minutes)
                                    timerStore.save(next)
                                    timerConfig = timerStore.load()
                                    showBreakDialog = false
                                }
                                .padding(vertical = 10.dp)
                                .testTag("break_min_" + minutes),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = timerConfig.shortBreakMin == minutes,
                                onClick = {
                                    val next = timerConfig.copy(shortBreakMin = minutes)
                                    timerStore.save(next)
                                    timerConfig = timerStore.load()
                                    showBreakDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(minutes.toString() + " دقيقة", color = Color.White)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBreakDialog = false }) { Text("تم", color = PrimaryColor) }
            }
        )
    }

    if (showImportConfirm) {
        AlertDialog(
            onDismissRequest = { showImportConfirm = false },
            containerColor = SurfaceHigh,
            title = { Text("استيراد نسخة احتياطية؟", color = Color.White) },
            text = {
                Text(
                    "هيتضاف كل محتوى موجود في الملف ومش موجود عندك. المحتوى الحالي مش هيتغير ولا يتمسح.",
                    color = OnSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showImportConfirm = false
                    importLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                }) { Text("اختار الملف", color = PrimaryColor) }
            },
            dismissButton = {
                TextButton(onClick = { showImportConfirm = false }) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text,
        fontSize = 11.sp,
        letterSpacing = 2.sp,
        color = PrimaryColor,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceColor, RoundedCornerShape(16.dp)),
        content = content
    )
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(SurfaceHigh)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (enabled) AccentColor else TextSecondary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = if (enabled) Color.White else OnSurfaceVariant,
                fontSize = 15.sp
            )
            Text(subtitle, color = TextSecondary, fontSize = 12.sp)
        }
        if (enabled) {
            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = TextSecondary)
        }
    }
}
