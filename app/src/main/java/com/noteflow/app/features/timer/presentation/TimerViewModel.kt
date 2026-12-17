package com.noteflow.app.features.timer.presentation

import android.content.Context
import android.media.RingtoneManager
import com.noteflow.app.core.sound.SoundManager
import com.noteflow.app.core.timer.TimerService
import com.noteflow.app.core.timer.TimerStateStore
import com.noteflow.app.core.sound.TimerBellType
import com.noteflow.app.core.sound.WhiteNoiseType
import android.os.CountDownTimer
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noteflow.app.features.timer.data.local.SessionEntity
import com.noteflow.app.features.timer.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import com.noteflow.app.features.timer.data.TimerSettingsStore
import com.noteflow.app.features.timer.domain.TimerConfig
import com.noteflow.app.features.timer.domain.TimerPlanner
import javax.inject.Inject

@HiltViewModel
class TimerViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val soundManager: SoundManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    companion object {
        const val WORK_DURATION = 25 * 60 * 1000L
        const val BREAK_DURATION = 5 * 60 * 1000L
        const val LONG_BREAK_DURATION = 15 * 60 * 1000L
    }

    private val settingsStore = TimerSettingsStore(context)
    private val _config = MutableStateFlow(settingsStore.load())
    val config: StateFlow<TimerConfig> = _config

    private val _timeLeft = MutableStateFlow(_config.value.workMs)
    val timeLeft: StateFlow<Long> = _timeLeft

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning

    private val _isWorkSession = MutableStateFlow(true)
    val isWorkSession: StateFlow<Boolean> = _isWorkSession

    private val _completedSessions = MutableStateFlow(0)
    val completedSessions: StateFlow<Int> = _completedSessions

    /** آخر الجلسات المحفوظة — عشان الشاشة تقول «اشتغلت على إيه». */
    val recentSessions: StateFlow<List<SessionEntity>> = sessionRepository.getAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _sessionFinished = MutableStateFlow(false)
    val sessionFinished: StateFlow<Boolean> = _sessionFinished

    private val _customDuration = MutableStateFlow(_config.value.workMs)
    val customDuration: StateFlow<Long> = _customDuration

    private var countDownTimer: CountDownTimer? = null
    private var sessionStartTime: Long = 0L
    private var currentTaskId: Long? = null

    init {
        restoreRunningSession()
    }

    fun setTask(taskId: Long?) { currentTaskId = taskId }

    /** بيحفظ الإعدادات، ولو التايمر واقف بيطبّقها على الجلسة الحالية. */
    fun updateConfig(newConfig: TimerConfig) {
        val c = newConfig.coerced()
        _config.value = c
        settingsStore.save(c)
        _customDuration.value = c.workMs
        if (!_isRunning.value) _timeLeft.value = nextDurationMs()
    }

    private fun nextDurationMs(): Long =
        TimerPlanner.durationMs(_isWorkSession.value, _completedSessions.value, _config.value)
        .let { if (_isWorkSession.value) _customDuration.value else it }

    private val _bellType = MutableStateFlow(TimerBellType.DEFAULT)
    val bellType: StateFlow<TimerBellType> = _bellType
    private val _whiteNoiseType = MutableStateFlow(WhiteNoiseType.NONE)
    val whiteNoiseType: StateFlow<WhiteNoiseType> = _whiteNoiseType
    fun setBellType(type: TimerBellType) { _bellType.value = type }
    fun setWhiteNoise(type: WhiteNoiseType) { _whiteNoiseType.value = type; soundManager.playWhiteNoise(type) }
    fun stopWhiteNoise() { soundManager.stopWhiteNoise() }

    fun setCustomDuration(hours: Int, minutes: Int) {
        val duration = (hours * 3600L + minutes * 60L) * 1000L
        if (duration > 0) {
            _customDuration.value = duration
            _timeLeft.value = duration
            val c = _config.value.copy(workMin = (duration / 60_000L).toInt().coerceAtLeast(1)).coerced()
            _config.value = c
            settingsStore.save(c)
        }
    }

    fun start() {
        if (_isRunning.value) return
        _isRunning.value = true
        _sessionFinished.value = false
        sessionStartTime = System.currentTimeMillis()
        val total = _timeLeft.value
        val endAt = sessionStartTime + total
        startCountdown(endAt)
        // خدمة أمامية: التايمر يكمّل لو الشاشة قفلت أو التطبيق راح للخلفية
        TimerService.start(context, endAt, total, _isWorkSession.value)
    }

    fun pause() {
        countDownTimer?.cancel()
        _isRunning.value = false
        TimerService.stop(context)
    }

    fun reset() {
        countDownTimer?.cancel()
        _isRunning.value = false
        TimerService.stop(context)
        _sessionFinished.value = false
        _timeLeft.value = nextDurationMs()
    }

    fun skipSession() {
        countDownTimer?.cancel()
        _isRunning.value = false
        TimerService.stop(context)
        _sessionFinished.value = false
        if (_isWorkSession.value) _completedSessions.value++
        _isWorkSession.value = !_isWorkSession.value
        _timeLeft.value = nextDurationMs()
    }

    fun acknowledgeFinished() {
        _sessionFinished.value = false
    }

    /**
     * بترجع الجلسة اللي كانت شغالة قبل ما النظام يقفل التطبيق.
     * الخدمة هي اللي بتحفظ الحالة، فهنا بنقراها ونكمّل من نفس نقطة الوقت.
     */
    private fun restoreRunningSession() {
        val saved = TimerStateStore.load(context) ?: return
        val remaining = saved.endAt - System.currentTimeMillis()
        if (remaining <= 0L) {
            TimerStateStore.clear(context)
            return
        }
        _isWorkSession.value = saved.isWork
        if (saved.isWork && saved.totalMs > 0L) _customDuration.value = saved.totalMs
        _timeLeft.value = remaining
        _isRunning.value = true
        sessionStartTime = System.currentTimeMillis() - (saved.totalMs - remaining).coerceAtLeast(0L)
        startCountdown(saved.endAt)
        // الخدمة كمان بترجع، عشان الإشعار يظهر تاني لو النظام كان قتلها
        TimerService.start(context, saved.endAt, saved.totalMs, saved.isWork)
    }

    private fun startCountdown(endAt: Long) {
        countDownTimer?.cancel()
        val millisInFuture = (endAt - System.currentTimeMillis()).coerceAtLeast(0L)
        if (millisInFuture <= 0L) return
        countDownTimer = object : CountDownTimer(millisInFuture, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                _timeLeft.value = millisUntilFinished
            }
            override fun onFinish() {
                _isRunning.value = false
                _timeLeft.value = 0
                _sessionFinished.value = true
                playAlarmAndVibrate()
                TimerService.stop(context)
                onSessionFinished()
            }
        }.start()
    }

    private fun playAlarmAndVibrate() {
        viewModelScope.launch {
            try { soundManager.playTimerBell(_bellType.value) } catch (e: Exception) { }
            try {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500), -1))
            } catch (e: Exception) { }
        }
    }
    private fun onSessionFinished() {
        viewModelScope.launch {
            sessionRepository.saveSession(
                SessionEntity(
                    taskId = currentTaskId,
                    startTime = sessionStartTime,
                    endTime = System.currentTimeMillis(),
                    durationMinutes = if (_isWorkSession.value) (_customDuration.value / 60000).toInt()
                        else TimerPlanner.minutes(false, _completedSessions.value, _config.value),
                    isWorkSession = _isWorkSession.value
                )
            )
        }
        if (_isWorkSession.value) _completedSessions.value++
        _isWorkSession.value = !_isWorkSession.value
        _timeLeft.value = nextDurationMs()
        if (_config.value.autoStartNext) {
            _sessionFinished.value = false
            start()
        }
    }

    override fun onCleared() {
        super.onCleared()
        countDownTimer?.cancel()
    }
}
