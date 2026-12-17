package com.noteflow.app.features.settings.presentation.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.core.settings.AppSettings
import com.noteflow.app.features.ai.data.AiKeyHolder
import com.noteflow.app.features.settings.presentation.SettingsViewModel
import com.noteflow.app.features.timer.data.TimerSettingsStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * شاشة الإعدادات.
 *
 * الشاشة اتقسمت ١٧ ديسمبر: الأقسام في `SettingsSections.kt` والديالوجات في `SettingsDialogs.kt`،
 * عشان مفيش Composable يعدّي ١٥٠ سطر (VerifyError على Android 11).
 * الحالة والـ launchers بيفضلوا هنا، والأقسام بتاخد القيم والـ callbacks بس.
 */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val counts by viewModel.counts.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val message by viewModel.message.collectAsState()
    var showImportConfirm by remember { mutableStateOf(false) }
    var showVaultConfirm by remember { mutableStateOf(false) }
    var aiKeyInput by remember { mutableStateOf("") }
    var aiKeySaved by remember { mutableStateOf(AiKeyHolder.has()) }
    val editorFontSp by AppSettings.fontSp.collectAsState()
    val timerStore = remember { TimerSettingsStore(context) }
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
        SettingsHeader()

        SettingsSectionTitle("البيانات")
        SettingsDataSection(
            counts = counts,
            busy = busy,
            onExport = { exportLauncher.launch(suggestedName) },
            onImport = { showImportConfirm = true },
            onVault = { showVaultConfirm = true }
        )

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionTitle("الكتابة")
        SettingsWritingSection(fontSp = editorFontSp, onClick = { showFontDialog = true })

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionTitle("التركيز")
        SettingsFocusSection(
            workMin = timerConfig.workMin,
            shortBreakMin = timerConfig.shortBreakMin,
            onWorkClick = { showWorkDialog = true },
            onBreakClick = { showBreakDialog = true }
        )

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionTitle("المساعد الذكي")
        SettingsAiSection(
            aiKeyInput = aiKeyInput,
            aiKeySaved = aiKeySaved,
            onInput = { aiKeyInput = it },
            onSave = {
                AiKeyHolder.save(aiKeyInput)
                aiKeyInput = ""
                aiKeySaved = AiKeyHolder.has()
            },
            onClear = {
                AiKeyHolder.clear()
                aiKeySaved = false
                aiKeyInput = ""
            }
        )

        if (message != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(message ?: "", color = PrimaryColor, fontSize = 13.sp)
            TextButton(onClick = { viewModel.clearMessage() }) {
                Text("مسح", color = TextSecondary, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        SettingsSectionTitle("التطبيق")
        SettingsAppSection()

        Spacer(modifier = Modifier.height(28.dp))
        Text(
            "NoteFlow · البيانات محفوظة على جهازك بس",
            fontSize = 11.sp,
            color = TextSecondary.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(40.dp))
    }

    SettingsDialogsHost(
        showVaultConfirm = showVaultConfirm,
        onVaultDismiss = { showVaultConfirm = false },
        onVaultPick = {
            showVaultConfirm = false
            vaultLauncher.launch(null)
        },
        showFontDialog = showFontDialog,
        fontSp = editorFontSp,
        onFontDismiss = { showFontDialog = false },
        onFontPick = { choice ->
            AppSettings.setFontSp(choice)
            showFontDialog = false
        },
        showWorkDialog = showWorkDialog,
        workMin = timerConfig.workMin,
        onWorkDismiss = { showWorkDialog = false },
        onWorkPick = { minutes ->
            timerStore.save(timerConfig.copy(workMin = minutes))
            timerConfig = timerStore.load()
            showWorkDialog = false
        },
        showBreakDialog = showBreakDialog,
        shortBreakMin = timerConfig.shortBreakMin,
        onBreakDismiss = { showBreakDialog = false },
        onBreakPick = { minutes ->
            timerStore.save(timerConfig.copy(shortBreakMin = minutes))
            timerConfig = timerStore.load()
            showBreakDialog = false
        },
        showImportConfirm = showImportConfirm,
        onImportDismiss = { showImportConfirm = false },
        onImportPick = {
            showImportConfirm = false
            importLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
        }
    )
}
