package com.noteflow.app.features.timer.presentation.screens

import com.noteflow.app.core.format.NfFormat
import androidx.compose.ui.platform.testTag
import android.app.NotificationManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.features.tasks.presentation.TaskViewModel
import com.noteflow.app.features.timer.presentation.TimerViewModel
import com.noteflow.app.core.sound.WhiteNoiseType
import com.noteflow.app.core.sound.TimerBellType

private val BgColor = Color(0xFF0D0D0D)
private val SurfaceColor = Color(0xFF1C1B1B)
private val SurfaceHigh = Color(0xFF2A2A2A)
private val PrimaryColor = Color(0xFFCABEFF)
private val AccentColor = Color(0xFF8A70FF)
private val TertiaryColor = Color(0xFF75D1FF)
private val OnSurface = Color(0xFFE5E2E1)
private val OnSurfaceVariant = Color(0xFFC8C5CD)
private val OutlineVariant = Color(0xFF47464C)

private val motivationalMessages = listOf(
    "أنت أقرب مما تعتقد ✨",
    "التركيز هو أقوى سلاح لديك",
    "كل دقيقة تركيز تبني مستقبلك",
    "الإنجاز يبدأ بخطوة واحدة",
    "أنت تصنع التاريخ الآن",
    "العظماء لا يتوقفون 🔥",
    "ركّز، أنجز، انتصر"
)

private val whiteNoiseSounds = listOf(
    "🌧" to "مطر", "🌊" to "أمواج البحر", "🌲" to "غابة هادئة",
    "☕" to "كافيه", "🌀" to "ضوضاء بيضاء", "🔥" to "نار المدفأة", "🎵" to "موسيقى هادئة"
)

// مكونات شاشة التايمر — اتفصلت من TimerScreen عشان كل Composable يفضل تحت 150 سطر
@Composable
internal fun StrictModeItem(icon: ImageVector, title: String, subtitle: String, isAvailable: Boolean, isEnabled: Boolean, onToggle: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
        .background(if (isEnabled) PrimaryColor.copy(alpha = 0.08f) else SurfaceHigh)
        .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null,
                tint = if (!isAvailable) OutlineVariant else if (isEnabled) PrimaryColor else OnSurfaceVariant,
                modifier = Modifier.size(22.dp))
            Column {
                Text(title, fontSize = 14.sp, color = if (!isAvailable) OutlineVariant else OnSurface)
                Text(subtitle, fontSize = 11.sp, color = if (subtitle.startsWith("⚠️")) Color(0xFFFF6B6B).copy(alpha = 0.8f) else OnSurfaceVariant)
            }
        }
        if (isAvailable) {
            Switch(checked = isEnabled, onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF1C0062), checkedTrackColor = PrimaryColor,
                    uncheckedThumbColor = OnSurfaceVariant, uncheckedTrackColor = OutlineVariant.copy(alpha = 0.3f)))
        }
    }
}

@Composable
internal fun TimerTopBar(onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(SurfaceHigh).clickable { onBack() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(22.dp))
        }
        Text("NoteFlow", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
        Spacer(modifier = Modifier.size(36.dp))
    }
}

@Composable
internal fun TimerTaskSelector(selectedTaskName: String?, isRunning: Boolean, onShowPicker: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp), contentAlignment = Alignment.Center) {
        Row(modifier = Modifier.clip(RoundedCornerShape(50.dp)).background(SurfaceColor)
            .clickable(enabled = !isRunning) { onShowPicker() }.padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CheckCircle, contentDescription = null,
                tint = if (selectedTaskName != null) PrimaryColor else OutlineVariant, modifier = Modifier.size(16.dp))
            Text(selectedTaskName ?: "يرجى تحديد مهمة...", fontSize = 13.sp,
                color = if (selectedTaskName != null) OnSurface else OnSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!isRunning) Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = OutlineVariant, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
internal fun TimerCircleDisplay(minutes: Long, seconds: Long, progress: Float, isWorkSession: Boolean,
    completedSessions: Int, isRunning: Boolean, isCountingUp: Boolean, longBreakEvery: Int = 4, onTimePickerClick: () -> Unit) {
    val breatheScale by rememberInfiniteTransition(label = "breathe").animateFloat(
        initialValue = 1f, targetValue = if (isRunning) (if (isWorkSession) 1.02f else 1.04f) else 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = EaseInOut), RepeatMode.Reverse), label = "scale"
    )
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp), contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.size(260.dp).scale(breatheScale), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 10.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = androidx.compose.ui.geometry.Offset(strokeWidth / 2, strokeWidth / 2)
                val arcSize = androidx.compose.ui.geometry.Size(diameter, diameter)
                drawArc(color = SurfaceHigh, startAngle = -90f, sweepAngle = 360f, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
                drawArc(brush = Brush.linearGradient(listOf(if (isWorkSession) PrimaryColor else TertiaryColor, AccentColor)),
                    startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val displayHours = minutes / 60
                Box(modifier = Modifier.clickable { onTimePickerClick() }) {
                    if (displayHours > 0) Text(NfFormat.format("%02d:%02d:%02d", displayHours, minutes % 60, seconds), fontSize = 38.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    else Text(NfFormat.format("%02d:%02d", minutes, seconds), fontSize = 52.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Text(if (isWorkSession) "جلسة تركيز" else if (completedSessions % longBreakEvery == 0 && completedSessions > 0) "استراحة كبيرة 🌿" else "استراحة قصيرة 🌿",
                    fontSize = 11.sp, letterSpacing = 2.sp, color = OnSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(longBreakEvery) { index ->
                        Box(modifier = Modifier.size(if (index == completedSessions % longBreakEvery) 10.dp else 7.dp).clip(CircleShape)
                            .background(when { index < completedSessions % longBreakEvery -> PrimaryColor; index == completedSessions % longBreakEvery -> AccentColor; else -> SurfaceHigh }))
                    }
                }
                Text("الجلسة ${(completedSessions % longBreakEvery) + 1} من $longBreakEvery", fontSize = 10.sp, letterSpacing = 1.sp, color = OutlineVariant)
                if (!isRunning) Text("اضغط على الوقت لتغييره", fontSize = 10.sp, color = OutlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
internal fun TimerMotivationText(message: String, isWorkSession: Boolean) {
    if (!isWorkSession) {
        val breathAlpha by rememberInfiniteTransition(label = "breath").animateFloat(
            initialValue = 0.4f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4000), RepeatMode.Reverse), label = "alpha"
        )
        Text("تنفس بعمق...", fontSize = 13.sp, color = TertiaryColor.copy(alpha = breathAlpha),
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    } else {
        Text(message, fontSize = 13.sp, color = OnSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
internal fun TimerMainControls(isRunning: Boolean, isWorkSession: Boolean, timeLeft: Long, customDuration: Long, countUpSeconds: Long, onStart: () -> Unit, onPause: () -> Unit, onStop: () -> Unit, onSkip: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(modifier = Modifier.size(220.dp, 56.dp).clip(RoundedCornerShape(50.dp))
            .background(if (isRunning) SurfaceColor else Color.White)
            .testTag("timer_toggle")
            .clickable { if (isRunning) onPause() else onStart() }, contentAlignment = Alignment.Center) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null,
                    tint = if (isRunning) OnSurface else Color(0xFF131313), modifier = Modifier.size(22.dp))
                Text(if (isRunning) "إيقاف مؤقت" else if (timeLeft < customDuration || countUpSeconds > 0) "استئناف" else if (isWorkSession) "ابدأ التركيز" else "ابدأ الاستراحة",
                    fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (isRunning) OnSurface else Color(0xFF131313))
            }
        }
        if (isRunning) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.clip(RoundedCornerShape(50.dp)).background(SurfaceHigh).testTag("timer_stop").clickable { onStop() }.padding(horizontal = 24.dp, vertical = 10.dp)) {
                    Text("إيقاف", fontSize = 13.sp, color = Color(0xFFFF6B6B))
                }
                Box(modifier = Modifier.clip(RoundedCornerShape(50.dp)).background(SurfaceHigh).clickable { onSkip() }.padding(horizontal = 24.dp, vertical = 10.dp)) {
                    Text("تخطي ⏭", fontSize = 13.sp, color = OnSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun TimerBottomToolbar(selectedNoise: WhiteNoiseType, isCountingUp: Boolean, isStrictActive: Boolean,
    onNoiseClick: () -> Unit, onModeClick: () -> Unit, onStrictClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().background(SurfaceColor).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        TimerToolBtn(Icons.Default.MusicNote, selectedNoise.label, selectedNoise != WhiteNoiseType.NONE, onNoiseClick)
        TimerToolBtn(Icons.Default.Timer, if (isCountingUp) "تصاعدي" else "تنازلي", isCountingUp, onModeClick)
        TimerToolBtn(Icons.Default.SelfImprovement, "الوضع الصارم", isStrictActive, onStrictClick)
    }
}

@Composable
internal fun TimerToolBtn(icon: ImageVector, label: String, isActive: Boolean, onClick: () -> Unit) {
    Column(modifier = Modifier.clickable { onClick() }.padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = if (isActive) PrimaryColor else OnSurfaceVariant, modifier = Modifier.size(22.dp))
        Text(label, fontSize = 10.sp, color = if (isActive) PrimaryColor else OnSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun TimerStrictDialogs(
    showFlipWarning: Boolean,
    onDismissFlipWarning: () -> Unit,
    onPauseFromWarning: () -> Unit,
    showExitConfirm: Boolean,
    onDismissExitConfirm: () -> Unit,
    onExit: () -> Unit
) {
        if (showFlipWarning) {
            AlertDialog(onDismissRequest = onDismissFlipWarning, containerColor = SurfaceColor,
                title = { Text("⚠️ تحذير!", color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold) },
                text = { Text("لقد رفعت هاتفك! أعد قلبه للاستمرار في التركيز", color = OnSurfaceVariant) },
                confirmButton = { TextButton(onClick = onDismissFlipWarning) { Text("سأعود للتركيز", color = PrimaryColor) } },
                dismissButton = { TextButton(onClick = onPauseFromWarning) { Text("إيقاف", color = Color(0xFFFF6B6B)) } }
            )
        }
        if (showExitConfirm) {
            AlertDialog(onDismissRequest = onDismissExitConfirm, containerColor = SurfaceColor,
                title = { Text("⚠️ الوضع الصارم", color = Color.White, fontWeight = FontWeight.Bold) },
                text = { Text("أنت في وضع التركيز! هل تريد الخروج فعلاً؟", color = OnSurfaceVariant) },
                confirmButton = { TextButton(onClick = onExit) { Text("خروج", color = Color(0xFFFF6B6B)) } },
                dismissButton = { TextButton(onClick = onDismissExitConfirm) { Text("استمر في التركيز 💪", color = PrimaryColor) } }
            )
        }

}
