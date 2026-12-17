package com.noteflow.app.features.settings.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noteflow.app.BuildConfig
import com.noteflow.app.core.settings.AppSettings
import com.noteflow.app.features.ai.data.AiKeyHolder
import com.noteflow.app.features.backup.BackupCounts
import com.noteflow.app.ui.theme.NfHeading

internal val BgColor = Color(0xFF131313)
internal val SurfaceColor = Color(0xFF1C1B1B)
internal val SurfaceHigh = Color(0xFF2A2A2A)
internal val PrimaryColor = Color(0xFFCABEFF)
internal val AccentColor = Color(0xFF8A70FF)
internal val OnSurfaceVariant = Color(0xFFC8C5CD)
internal val TextSecondary = Color(0xFF999999)

@Composable
internal fun SettingsSectionTitle(text: String) {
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
internal fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceColor, RoundedCornerShape(16.dp)),
        content = content
    )
}

@Composable
internal fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(SurfaceHigh)
    )
}

@Composable
internal fun SettingsRow(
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

/** قسم «البيانات»: عدّاد المحتوى + تصدير/استيراد/استيراد Obsidian. */
@Composable
internal fun SettingsDataSection(
    counts: BackupCounts,
    busy: Boolean,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onVault: () -> Unit
) {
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
            onClick = onExport
        )
        SettingsDivider()
        SettingsRow(
            icon = Icons.Default.Download,
            title = "استيراد من نسخة احتياطية",
            subtitle = "بيضيف اللي مش موجود، ومش بيمسح حاجة",
            enabled = !busy,
            onClick = onImport
        )
        SettingsDivider()
        SettingsRow(
            icon = Icons.Default.CreateNewFolder,
            title = "استيراد مجلد Obsidian",
            subtitle = "كل ملفات .md في المجلد، مع التاجات",
            enabled = !busy,
            onClick = onVault
        )
    }
}

/** قسم «الكتابة»: حجم خط المحرر. */
@Composable
internal fun SettingsWritingSection(fontSp: Float, onClick: () -> Unit) {
    SettingsCard {
        SettingsRow(
            icon = Icons.Default.FormatSize,
            title = "حجم خط المحرر",
            subtitle = "الحالي: " + AppSettings.fontLabel(fontSp) + " (" + fontSp.toInt() + " نقطة)",
            enabled = true,
            onClick = onClick
        )
    }
}

/** قسم «التركيز»: مدة جلسة العمل والراحة القصيرة. */
@Composable
internal fun SettingsFocusSection(
    workMin: Int,
    shortBreakMin: Int,
    onWorkClick: () -> Unit,
    onBreakClick: () -> Unit
) {
    SettingsCard {
        SettingsRow(
            icon = Icons.Default.Timer,
            title = "مدة جلسة العمل",
            subtitle = workMin.toString() + " دقيقة",
            enabled = true,
            onClick = onWorkClick
        )
        SettingsDivider()
        SettingsRow(
            icon = Icons.Default.Coffee,
            title = "مدة الراحة القصيرة",
            subtitle = shortBreakMin.toString() + " دقيقة",
            enabled = true,
            onClick = onBreakClick
        )
    }
}

/** قسم «المساعد الذكي»: مفتاح Groq. */
@Composable
internal fun SettingsAiSection(
    aiKeyInput: String,
    aiKeySaved: Boolean,
    onInput: (String) -> Unit,
    onSave: () -> Unit,
    onClear: () -> Unit
) {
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
                    if (AiKeyHolder.isEncrypted()) "المفتاح متخزن مشفّر على الجهاز."
                    else "المفتاح متخزن على الجهاز.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = aiKeyInput,
                onValueChange = onInput,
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
                    onClick = onSave,
                    enabled = aiKeyInput.isNotBlank(),
                    modifier = Modifier.testTag("ai_key_save")
                ) { Text("حفظ المفتاح") }
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("ai_key_clear")
                ) { Text("مسح", color = TextSecondary) }
            }
        }
    }
}

/** قسم «التطبيق»: الإصدار والسمة والمزامنة (كلها معلومات للقراءة). */
@Composable
internal fun SettingsAppSection() {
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
}

/** ترويسة شاشة الإعدادات. */
@Composable
internal fun SettingsHeader() {
    Spacer(modifier = Modifier.height(24.dp))
    Text("الإعدادات", fontWeight = FontWeight.Bold, fontSize = NfHeading.H1, color = Color.White)
    Spacer(modifier = Modifier.height(4.dp))
    Text("بياناتك على الجهاز. خُد نسخة احتياطية بانتظام.", fontSize = 13.sp, color = TextSecondary)
    Spacer(modifier = Modifier.height(24.dp))
}
