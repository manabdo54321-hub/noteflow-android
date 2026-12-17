package com.noteflow.app.features.settings.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.noteflow.app.core.settings.AppSettings

/** تأكيد استيراد مجلد Obsidian قبل ما نفتح منتقي المجلدات. */
@Composable
internal fun VaultImportDialog(onDismiss: () -> Unit, onPick: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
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
            TextButton(onClick = onPick) { Text("اختار المجلد", color = PrimaryColor) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = TextSecondary) }
        }
    )
}

/** اختيار حجم خط المحرر. */
@Composable
internal fun FontSizeDialog(current: Float, onDismiss: () -> Unit, onPick: (Float) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        title = { Text("حجم خط المحرر", color = Color.White) },
        text = {
            Column {
                AppSettings.FONT_CHOICES.forEach { choice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(choice) }
                            .padding(vertical = 10.dp)
                            .testTag("font_choice_" + choice.toInt()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = choice == current, onClick = { onPick(choice) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            AppSettings.fontLabel(choice) + " — " + choice.toInt() + " نقطة",
                            color = Color.White
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("تم", color = PrimaryColor) }
        }
    )
}

/** اختيار مدة جلسة العمل. */
@Composable
internal fun WorkMinutesDialog(current: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        title = { Text("مدة جلسة العمل", color = Color.White) },
        text = {
            Column {
                listOf(15, 25, 50).forEach { minutes ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(minutes) }
                            .padding(vertical = 10.dp)
                            .testTag("work_min_" + minutes),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = current == minutes, onClick = { onPick(minutes) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(minutes.toString() + " دقيقة", color = Color.White)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("تم", color = PrimaryColor) }
        }
    )
}

/** اختيار مدة الراحة القصيرة. */
@Composable
internal fun BreakMinutesDialog(current: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        title = { Text("مدة الراحة القصيرة", color = Color.White) },
        text = {
            Column {
                listOf(5, 10, 15).forEach { minutes ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(minutes) }
                            .padding(vertical = 10.dp)
                            .testTag("break_min_" + minutes),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = current == minutes, onClick = { onPick(minutes) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(minutes.toString() + " دقيقة", color = Color.White)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("تم", color = PrimaryColor) }
        }
    )
}

/** تأكيد استيراد نسخة احتياطية. */
@Composable
internal fun ImportConfirmDialog(onDismiss: () -> Unit, onPick: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        title = { Text("استيراد نسخة احتياطية؟", color = Color.White) },
        text = {
            Text(
                "هيتضاف كل محتوى موجود في الملف ومش موجود عندك. المحتوى الحالي مش هيتغير ولا يتمسح.",
                color = OnSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onPick) { Text("اختار الملف", color = PrimaryColor) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = TextSecondary) }
        }
    )
}

/**
 * كل ديالوجات شاشة الإعدادات في مكان واحد.
 * الشاشة بتفتحها بالقيم والحالة اللي عندها، فمفيش Composable في الشاشة بيعدّي ١٥٠ سطر.
 */
@Composable
internal fun SettingsDialogsHost(
    showVaultConfirm: Boolean,
    onVaultDismiss: () -> Unit,
    onVaultPick: () -> Unit,
    showFontDialog: Boolean,
    fontSp: Float,
    onFontDismiss: () -> Unit,
    onFontPick: (Float) -> Unit,
    showWorkDialog: Boolean,
    workMin: Int,
    onWorkDismiss: () -> Unit,
    onWorkPick: (Int) -> Unit,
    showBreakDialog: Boolean,
    shortBreakMin: Int,
    onBreakDismiss: () -> Unit,
    onBreakPick: (Int) -> Unit,
    showImportConfirm: Boolean,
    onImportDismiss: () -> Unit,
    onImportPick: () -> Unit
) {
    if (showVaultConfirm) VaultImportDialog(onDismiss = onVaultDismiss, onPick = onVaultPick)
    if (showFontDialog) FontSizeDialog(current = fontSp, onDismiss = onFontDismiss, onPick = onFontPick)
    if (showWorkDialog) WorkMinutesDialog(current = workMin, onDismiss = onWorkDismiss, onPick = onWorkPick)
    if (showBreakDialog) BreakMinutesDialog(current = shortBreakMin, onDismiss = onBreakDismiss, onPick = onBreakPick)
    if (showImportConfirm) ImportConfirmDialog(onDismiss = onImportDismiss, onPick = onImportPick)
}
