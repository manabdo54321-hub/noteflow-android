package com.noteflow.app.features.timer.presentation.screens

import com.noteflow.app.core.format.NfFormat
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.testTag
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

// الديالوجات والـ bottom sheets الخاصة بشاشة التايمر
@Composable
internal fun TimerTimePickerDialog(initialHours: Int, initialMinutes: Int, onConfirm: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    var hours by remember { mutableStateOf(initialHours) }
    var minutes by remember { mutableStateOf(initialMinutes) }
    AlertDialog(onDismissRequest = onDismiss, containerColor = SurfaceColor,
        title = { Text("اختار الوقت", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("اسحب لأعلى أو لأسفل", fontSize = 12.sp, color = OnSurfaceVariant, textAlign = TextAlign.Center)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TimeScrollPicker(hours, 23, "ساعة") { hours = it }
                    Text(":", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                    TimeScrollPicker(minutes, 59, "دقيقة") { minutes = it }
                }
                Text("الوقت: " + NfFormat.format("%02d:%02d", hours, minutes), fontSize = 13.sp, color = PrimaryColor)
            }
        },
        confirmButton = { TextButton(onClick = { if (hours > 0 || minutes > 0) onConfirm(hours, minutes) }) { Text("تأكيد", color = PrimaryColor, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء", color = OnSurfaceVariant) } }
    )
}

@Composable
internal fun TimeScrollPicker(value: Int, maxValue: Int, label: String, onValueChange: (Int) -> Unit) {
    var dragAccumulator by remember { mutableStateOf(0f) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 10.sp, color = OutlineVariant, letterSpacing = 1.sp)
        Box(modifier = Modifier.size(72.dp, 120.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceHigh)
            .pointerInput(value) {
                detectVerticalDragGestures(onDragEnd = { dragAccumulator = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dragAccumulator += dragAmount
                        val steps = (dragAccumulator / 25).toInt()
                        if (steps != 0) { val newVal = (value - steps).coerceIn(0, maxValue); onValueChange(newVal); dragAccumulator -= steps * 25f }
                    })
            }, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(NfFormat.format("%02d", (value - 1).coerceAtLeast(0)), fontSize = 18.sp, color = OutlineVariant)
                Text(NfFormat.format("%02d", value), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                Text(NfFormat.format("%02d", (value + 1).coerceAtMost(maxValue)), fontSize = 18.sp, color = OutlineVariant)
            }
        }
    }
}

@Composable
internal fun TimerTaskPickerDialog(
    tasks: List<com.noteflow.app.features.tasks.domain.model.Task>,
    selectedTaskId: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit,
    onCreateTask: (String) -> Unit = {}
) {
    var newTaskTitle by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, containerColor = SurfaceColor,
        title = { Text("اختار مهمة", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newTaskTitle,
                            onValueChange = { newTaskTitle = it },
                            singleLine = true,
                            placeholder = { Text("مهمة جديدة…", color = OnSurfaceVariant, fontSize = 13.sp) },
                            modifier = Modifier.weight(1f).testTag("timer_new_task_field")
                        )
                        IconButton(
                            onClick = {
                                val title = newTaskTitle.trim()
                                if (title.isNotEmpty()) {
                                    onCreateTask(title)
                                    newTaskTitle = ""
                                }
                            },
                            modifier = Modifier.testTag("timer_new_task_add")
                        ) { Icon(Icons.Default.Add, contentDescription = "أضف مهمة", tint = PrimaryColor) }
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onSelect(null) }.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotInterested, contentDescription = null, tint = OutlineVariant, modifier = Modifier.size(18.dp))
                        Text("بلاش مهمة", color = OnSurfaceVariant, fontSize = 14.sp)
                    }
                }
                items(tasks) { task ->
                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        .background(if (selectedTaskId == task.id) PrimaryColor.copy(alpha = 0.1f) else Color.Transparent)
                        .clickable { onSelect(task.id) }.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null,
                            tint = if (selectedTaskId == task.id) PrimaryColor else OutlineVariant, modifier = Modifier.size(18.dp))
                        Text(task.title, color = if (selectedTaskId == task.id) PrimaryColor else Color.White,
                            fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }, confirmButton = {})
}

@Composable
internal fun TimerConfirmDialog(title: String, message: String, confirmText: String, dismissText: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, containerColor = SurfaceColor,
        title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold) },
        text = { Text(message, color = OnSurfaceVariant) },
        confirmButton = { TextButton(onClick = onConfirm, modifier = Modifier.testTag("timer_confirm_ok")) { Text(confirmText, color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissText, color = PrimaryColor) } }
    )
}

@Composable
internal fun TimerNoiseBottomSheet(selectedNoise: WhiteNoiseType, onSelect: (WhiteNoiseType) -> Unit, onDismiss: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)).clickable { onDismiss() })
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
        .background(SurfaceColor).padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(OutlineVariant).align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(4.dp))
        Text("اختار صوت هادئ", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        // stop button handled by NONE type
        WhiteNoiseType.entries.forEach { type ->
            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .background(if (selectedNoise == type) PrimaryColor.copy(alpha = 0.15f) else SurfaceHigh)
                .border(if (selectedNoise == type) 1.dp else 0.dp, PrimaryColor.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                .clickable { onSelect(type) }.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(type.emoji, fontSize = 22.sp)
                Text(type.label, color = if (selectedNoise == type) PrimaryColor else OnSurface, fontSize = 14.sp,
                    fontWeight = if (selectedNoise == type) FontWeight.Bold else FontWeight.Normal)
                if (selectedNoise == type) { Spacer(modifier = Modifier.weight(1f)); Icon(Icons.Default.VolumeUp, contentDescription = null, tint = PrimaryColor, modifier = Modifier.size(16.dp)) }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
internal fun TimerModeBottomSheet(
    isCountingUp: Boolean, onSelectMode: (Boolean) -> Unit, onDismiss: () -> Unit,
    config: com.noteflow.app.features.timer.domain.TimerConfig = com.noteflow.app.features.timer.domain.TimerConfig(),
    onConfigChange: (com.noteflow.app.features.timer.domain.TimerConfig) -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)).clickable { onDismiss() })
    Column(modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
        .background(SurfaceColor).verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(modifier = Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(OutlineVariant).align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(4.dp))
        Text("وضع المؤقت", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        TimerModeOption(Icons.Default.HourglassBottom, "عد تنازلي", "${config.workMin} دقيقة ← 0", !isCountingUp) { onSelectMode(false) }
        TimerModeOption(Icons.Default.HourglassTop, "عد تصاعدي", "0 ← ∞ بلا حد", isCountingUp) { onSelectMode(true) }
        Spacer(modifier = Modifier.height(4.dp))
        Text("مدد الجلسات", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
        TimerStepperRow("تركيز", "دقيقة", config.workMin, 5, "timer_work") { onConfigChange(config.copy(workMin = it)) }
        TimerStepperRow("استراحة قصيرة", "دقيقة", config.shortBreakMin, 1, "timer_short") { onConfigChange(config.copy(shortBreakMin = it)) }
        TimerStepperRow("استراحة طويلة", "دقيقة", config.longBreakMin, 5, "timer_long") { onConfigChange(config.copy(longBreakMin = it)) }
        TimerStepperRow("استراحة طويلة كل", "جلسات", config.longBreakEvery, 1, "timer_every") { onConfigChange(config.copy(longBreakEvery = it)) }
        Row(modifier = Modifier.fillMaxWidth().testTag("timer_auto"), verticalAlignment = Alignment.CenterVertically) {
            Text("ابدأ الجلسة اللي بعدها تلقائيًا", fontSize = 13.sp, color = OnSurface, modifier = Modifier.weight(1f))
            Switch(checked = config.autoStartNext, onCheckedChange = { onConfigChange(config.copy(autoStartNext = it)) })
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
internal fun TimerModeOption(icon: ImageVector, title: String, subtitle: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .background(if (isSelected) PrimaryColor.copy(alpha = 0.12f) else SurfaceHigh)
        .border(if (isSelected) 1.dp else 0.dp, PrimaryColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
        .clickable { onClick() }.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(if (isSelected) PrimaryColor.copy(alpha = 0.2f) else OutlineVariant.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (isSelected) PrimaryColor else OnSurfaceVariant, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (isSelected) PrimaryColor else OnSurface)
            Text(subtitle, fontSize = 12.sp, color = OnSurfaceVariant)
        }
        if (isSelected) Icon(Icons.Default.Check, contentDescription = null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun StrictModeSheet(
    flipPhone: Boolean, dnd: Boolean, noExit: Boolean,
    onFlipChange: (Boolean) -> Unit, onDndChange: (Boolean) -> Unit, onNoExitChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val dndGranted = remember {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.isNotificationPolicyAccessGranted
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceColor,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("🧘 الوضع الصارم", color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("اختار ما يناسبك لتعزيز تركيزك", fontSize = 11.sp, color = OnSurfaceVariant, textAlign = TextAlign.Center)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StrictModeItem(
                    icon = Icons.Default.ScreenLockRotation,
                    title = "اقلب الهاتف 📱",
                    subtitle = if (flipPhone) "✅ فعّال — ضع الشاشة لأسفل للتركيز" else "ضع الشاشة لأسفل للتركيز",
                    isAvailable = true, isEnabled = flipPhone,
                    onToggle = { onFlipChange(it) }
                )
                if (!dndGranted) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFF6B6B).copy(alpha = 0.1f))
                            .clickable {
                                val intent = android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                                context.startActivity(intent)
                            }.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.NotificationsOff, contentDescription = null,
                            tint = Color(0xFFFF6B6B), modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("حظر الإشعارات", fontSize = 14.sp, color = OnSurface)
                            Text("اضغط لمنح الإذن من الإعدادات", fontSize = 11.sp, color = Color(0xFFFF6B6B))
                        }
                        Icon(Icons.Default.OpenInNew, contentDescription = null,
                            tint = Color(0xFFFF6B6B), modifier = Modifier.size(16.dp))
                    }
                } else {
                    StrictModeItem(
                        icon = Icons.Default.NotificationsOff,
                        title = "حظر الإشعارات 🔕",
                        subtitle = if (dnd) "✅ فعّال — وضع عدم الإزعاج" else "وضع عدم الإزعاج أثناء التركيز",
                        isAvailable = true, isEnabled = dnd,
                        onToggle = { onDndChange(it) }
                    )
                }
                StrictModeItem(
                    icon = Icons.Default.Block,
                    title = "منع الخروج 🚫",
                    subtitle = if (noExit) "✅ فعّال — تحذير عند محاولة الخروج" else "تحذير عند محاولة الخروج",
                    isAvailable = true, isEnabled = noExit,
                    onToggle = { onNoExitChange(it) }
                )
                StrictModeItem(
                    icon = Icons.Default.PhoneLocked,
                    title = "قفل الهاتف",
                    subtitle = "غير متاح حالياً",
                    isAvailable = false, isEnabled = false, onToggle = {}
                )
                StrictModeItem(
                    icon = Icons.Default.AppBlocking,
                    title = "حظر التطبيقات",
                    subtitle = "غير متاح حالياً",
                    isAvailable = false, isEnabled = false, onToggle = {}
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("تأكيد", color = PrimaryColor, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onFlipChange(false); onDndChange(false); onNoExitChange(false); onDismiss()
            }) { Text("إلغاء الكل", color = Color(0xFFFF6B6B)) }
        }
    )
}

@Composable
internal fun TimerStepperRow(label: String, unit: String, value: Int, step: Int, tag: String, onChange: (Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().testTag(tag), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, color = OnSurface, modifier = Modifier.weight(1f))
        IconButton(onClick = { onChange((value - step).coerceAtLeast(1)) }) {
            Icon(Icons.Default.Remove, contentDescription = "أقل", tint = PrimaryColor)
        }
        Text("$value $unit", fontSize = 13.sp, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.width(80.dp))
        IconButton(onClick = { onChange(value + step) }) {
            Icon(Icons.Default.Add, contentDescription = "أكتر", tint = PrimaryColor)
        }
    }
}


/**
 * «اشتغلت على إيه»: آخر جلسات الشغل بالاسم والمدة.
 */
@Composable
internal fun TimerWorkLog(
    sessions: List<com.noteflow.app.features.timer.data.local.SessionEntity>,
    tasks: List<com.noteflow.app.features.tasks.domain.model.Task>
) {
    val work = sessions.filter { it.isWorkSession }.take(3)
    if (work.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(14.dp)).background(SurfaceColor).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("اشتغلت على إيه", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
        work.forEach { session ->
            val name = tasks.find { it.id == session.taskId }?.title ?: "من غير مهمة"
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name, color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text("${session.durationMinutes} دقيقة", color = OnSurfaceVariant, fontSize = 12.sp)
            }
        }
    }
}
