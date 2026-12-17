package com.noteflow.app.features.timer.presentation.screens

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
@Composable
fun TimerScreen(
    onBack: () -> Unit = {},
    timerViewModel: TimerViewModel = hiltViewModel(),
    taskViewModel: TaskViewModel = hiltViewModel()
) {
    val timeLeft by timerViewModel.timeLeft.collectAsState()
    val isRunning by timerViewModel.isRunning.collectAsState()
    val isWorkSession by timerViewModel.isWorkSession.collectAsState()
    val completedSessions by timerViewModel.completedSessions.collectAsState()
    val sessionFinished by timerViewModel.sessionFinished.collectAsState()
    val tasks by taskViewModel.tasks.collectAsState()
    val context = LocalContext.current

    var selectedTaskId by remember { mutableStateOf<Long?>(null) }
    var showTaskPicker by remember { mutableStateOf(false) }
    var showStopConfirm by remember { mutableStateOf(false) }
    var showSkipConfirm by remember { mutableStateOf(false) }
    var showNoiseSheet by remember { mutableStateOf(false) }
    var showTimerModeSheet by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showStrictModeSheet by remember { mutableStateOf(false) }
    val selectedNoise by timerViewModel.whiteNoiseType.collectAsState()
    var isCountingUp by remember { mutableStateOf(false) }
    var countUpSeconds by remember { mutableStateOf(0L) }
    var selectedHours by remember { mutableStateOf(0) }
    var selectedMinutes by remember { mutableStateOf(25) }
    var strictFlipPhone by remember { mutableStateOf(false) }
    var strictDnd by remember { mutableStateOf(false) }
    var strictNoExit by remember { mutableStateOf(false) }
    var showFlipWarning by remember { mutableStateOf(false) }
    var isPhoneFaceDown by remember { mutableStateOf(false) }

    val selectedTaskName = tasks.find { it.id == selectedTaskId }?.title
    val customDuration by timerViewModel.customDuration.collectAsState()
    val timerConfig by timerViewModel.config.collectAsState()
    val totalDuration = if (isCountingUp) (countUpSeconds * 1000L).coerceAtLeast(1L)
        else if (isWorkSession) customDuration
        else com.noteflow.app.features.timer.domain.TimerPlanner.durationMs(false, completedSessions, timerConfig)
    val progress = if (isCountingUp) {
        val target = (selectedHours * 3600L + selectedMinutes * 60L).coerceAtLeast(1L)
        (countUpSeconds.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    } else timeLeft.toFloat() / totalDuration.toFloat()
    val minutes = if (isCountingUp) countUpSeconds / 60 else (timeLeft / 1000) / 60
    val seconds = if (isCountingUp) countUpSeconds % 60 else (timeLeft / 1000) % 60
    val motivationalMsg = remember(completedSessions) { motivationalMessages[completedSessions % motivationalMessages.size] }
    var showExitConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = strictNoExit && isRunning) {
        showExitConfirm = true
    }

    // Accelerometer للـ flip detection
    DisposableEffect(strictFlipPhone, isRunning) {
        if (!strictFlipPhone || !isRunning) return@DisposableEffect onDispose {}
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val z = event.values[2]
                val faceDown = z < -5f
                if (isPhoneFaceDown && !faceDown) {
                    showFlipWarning = true
                    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 100, 300), -1))
                }
                isPhoneFaceDown = faceDown
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    // DND
    LaunchedEffect(strictDnd, isRunning) {
        if (strictDnd && isRunning) {
            try {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.isNotificationPolicyAccessGranted) {
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
                }
            } catch (e: Exception) {}
        } else if (!isRunning) {
            try {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.isNotificationPolicyAccessGranted) {
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                }
            } catch (e: Exception) {}
        }
    }

    LaunchedEffect(isRunning, isCountingUp) {
        if (isRunning && isCountingUp) {
            while (isRunning) {
                kotlinx.coroutines.delay(1000)
                countUpSeconds++
                val target = selectedHours * 3600L + selectedMinutes * 60L
                if (target > 0 && countUpSeconds >= target) { timerViewModel.pause(); break }
            }
        }
    }

    LaunchedEffect(sessionFinished) {
        if (sessionFinished) timerViewModel.acknowledgeFinished()
    }

    Box(modifier = Modifier.fillMaxSize().background(BgColor)) {
        Column(modifier = Modifier.fillMaxSize()) {
            TimerTopBar(onBack = onBack)
            TimerTaskSelector(selectedTaskName, isRunning) { showTaskPicker = true }
            Spacer(modifier = Modifier.height(12.dp))
            TimerCircleDisplay(minutes, seconds, progress, isWorkSession, completedSessions, isRunning, isCountingUp, longBreakEvery = timerConfig.longBreakEvery) { if (!isRunning) showTimePicker = true }
            Spacer(modifier = Modifier.height(8.dp))
            TimerMotivationText(motivationalMsg, isWorkSession)
            if (strictFlipPhone && isRunning && !isPhoneFaceDown) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("📱 اقلب هاتفك للتركيز!", fontSize = 13.sp, color = Color(0xFFFF6B6B),
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            Spacer(modifier = Modifier.height(20.dp))
            TimerMainControls(isRunning, isWorkSession, timeLeft, customDuration, countUpSeconds,
                onStart = { timerViewModel.setTask(selectedTaskId); timerViewModel.start() },
                onPause = { timerViewModel.pause() },
                onStop = { showStopConfirm = true },
                onSkip = { showSkipConfirm = true })
            val recentSessions by timerViewModel.recentSessions.collectAsState()
            Spacer(modifier = Modifier.height(12.dp))
            TimerWorkLog(recentSessions, tasks)
            Spacer(modifier = Modifier.weight(1f))
            TimerBottomToolbar(selectedNoise, isCountingUp, strictFlipPhone || strictDnd || strictNoExit,
                { showNoiseSheet = true }, { showTimerModeSheet = true }, { showStrictModeSheet = true })
        }

        TimerStrictDialogs(
            showFlipWarning = showFlipWarning,
            onDismissFlipWarning = { showFlipWarning = false },
            onPauseFromWarning = { timerViewModel.pause(); showFlipWarning = false },
            showExitConfirm = showExitConfirm,
            onDismissExitConfirm = { showExitConfirm = false },
            onExit = { showExitConfirm = false; onBack() }
        )
        if (showTaskPicker) TimerTaskPickerDialog(
            tasks.filter { !it.isCompleted },
            selectedTaskId,
            { selectedTaskId = it; showTaskPicker = false },
            { showTaskPicker = false },
            onCreateTask = { title ->
                taskViewModel.saveTask(title)
                showTaskPicker = false
            }
        )
        if (showStopConfirm) TimerConfirmDialog("إيقاف الجلسة؟", "هل أنت متأكد؟ سيتم إلغاء التقدم", "إيقاف", "تابع التركيز", { timerViewModel.reset(); countUpSeconds = 0; showStopConfirm = false }, { showStopConfirm = false })
        if (showSkipConfirm) TimerConfirmDialog("تخطي الجلسة؟", "هل أنت متأكد من التخطي؟", "تخطي", "إلغاء", { timerViewModel.skipSession(); countUpSeconds = 0; showSkipConfirm = false }, { showSkipConfirm = false })
        if (showNoiseSheet) TimerNoiseBottomSheet(selectedNoise, { timerViewModel.setWhiteNoise(it); showNoiseSheet = false }, { showNoiseSheet = false })
        if (showTimerModeSheet) TimerModeBottomSheet(isCountingUp, { isCountingUp = it; countUpSeconds = 0; showTimerModeSheet = false }, { showTimerModeSheet = false }, timerConfig, { timerViewModel.updateConfig(it) })
        if (showTimePicker) TimerTimePickerDialog(selectedHours, selectedMinutes, { h, m -> selectedHours = h; selectedMinutes = m; timerViewModel.setCustomDuration(h, m); showTimePicker = false }, { showTimePicker = false })
        if (showStrictModeSheet) StrictModeSheet(
            flipPhone = strictFlipPhone, dnd = strictDnd, noExit = strictNoExit,
            onFlipChange = { strictFlipPhone = it }, onDndChange = { strictDnd = it }, onNoExitChange = { strictNoExit = it },
            onDismiss = { showStrictModeSheet = false }
        )
    }
}
