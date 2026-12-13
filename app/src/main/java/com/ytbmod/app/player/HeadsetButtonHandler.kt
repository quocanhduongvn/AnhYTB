package com.ytbmod.app.player

import android.view.KeyEvent
import com.ytbmod.app.data.HeadsetMode
import com.ytbmod.app.data.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HeadsetEventLog(
    val timestamp: String,
    val keyName: String,
    val actionTaken: String
)

object HeadsetEventBus {
    private val _logs = MutableStateFlow<List<HeadsetEventLog>>(emptyList())
    val logs: StateFlow<List<HeadsetEventLog>> = _logs.asStateFlow()

    private val _lastSeekToast = MutableStateFlow<Pair<Long, String>?>(null)
    val lastSeekToast: StateFlow<Pair<Long, String>?> = _lastSeekToast.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun record(keyName: String, actionTaken: String) {
        val entry = HeadsetEventLog(
            timestamp = timeFormat.format(Date()),
            keyName = keyName,
            actionTaken = actionTaken
        )
        _logs.value = (listOf(entry) + _logs.value).take(30)
    }

    fun emitSeekNotice(message: String) {
        _lastSeekToast.value = System.currentTimeMillis() to message
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }
}

interface HeadsetActionDelegate {
    fun isPlaying(): Boolean
    fun onPlay()
    fun onTogglePlayPause()
    fun onSeekForward(seconds: Int)
    fun onSeekBackward(seconds: Int)
    fun onBeep(forward: Boolean)
}

/**
 * Bộ xử lý sự kiện nút tai nghe Bluetooth 1 nút (hoạt động ổn định cả khi tắt màn hình).
 * Thuần Kotlin + Coroutines để dễ kiểm thử đơn vị (Unit Test).
 */
class HeadsetButtonHandler(
    private val scope: CoroutineScope,
    private val settingsProvider: () -> UserSettings,
    private val delegate: HeadsetActionDelegate,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val logger: (keyName: String, actionTaken: String) -> Unit = { k, a ->
        HeadsetEventBus.record(k, a)
    }
) {
    private var tapCount = 0
    private var pendingTapJob: Job? = null
    private var lastEventTimeMs = 0L

    companion object {
        private const val DUPLICATE_DEBOUNCE_MS = 60L

        fun keyCodeLabel(keyCode: Int): String = when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "MEDIA_PLAY_PAUSE (85)"
            KeyEvent.KEYCODE_MEDIA_PLAY -> "MEDIA_PLAY (126)"
            KeyEvent.KEYCODE_MEDIA_PAUSE -> "MEDIA_PAUSE (127)"
            KeyEvent.KEYCODE_HEADSETHOOK -> "HEADSETHOOK (79)"
            KeyEvent.KEYCODE_MEDIA_NEXT -> "MEDIA_NEXT (87)"
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> "MEDIA_PREVIOUS (88)"
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> "FAST_FORWARD (90)"
            KeyEvent.KEYCODE_MEDIA_REWIND -> "REWIND (89)"
            else -> "KEYCODE_$keyCode"
        }
    }

    /**
     * Trả về `true` nếu sự kiện đã được chặn và xử lý (không cho hệ thống tự pause/play mặc định).
     */
    fun handleKeyEvent(keyCode: Int, action: Int, repeatCount: Int = 0): Boolean {
        val isSupported = isSupportedMediaKey(keyCode)
        if (!isSupported) return false

        // Chặn cả ACTION_UP của các phím đã kiểm soát để hệ thống không xử lý lặp
        if (action != KeyEvent.ACTION_DOWN) return true
        if (repeatCount > 0) return true

        val now = clockMs()
        if (now - lastEventTimeMs < DUPLICATE_DEBOUNCE_MS) {
            return true
        }
        lastEventTimeMs = now

        val settings = settingsProvider()
        val step = settings.seekStepSeconds.coerceIn(5, 120)
        val keyLabel = keyCodeLabel(keyCode)

        // Các phím Next / Prev / FF / RW luôn tua theo bước cài đặt
        when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                triggerSeekForward(step, settings.beepOnSeek, keyLabel)
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                triggerSeekBackward(step, settings.beepOnSeek, keyLabel)
                return true
            }
        }

        // Phím tai nghe 1 nút (PLAY_PAUSE / PLAY / PAUSE / HEADSETHOOK)
        return when (settings.headsetMode) {
            HeadsetMode.SINGLE_TAP_SEEK -> {
                if (delegate.isPlaying()) {
                    triggerSeekForward(step, settings.beepOnSeek, keyLabel)
                } else {
                    delegate.onPlay()
                    logger(keyLabel, "Phát tiếp (video đang dừng)")
                }
                true
            }

            HeadsetMode.MULTI_TAP -> {
                handleMultiTap(keyLabel, settings)
                true
            }

            HeadsetMode.NORMAL -> {
                delegate.onTogglePlayPause()
                logger(keyLabel, "Phát / Tạm dừng (chế độ mặc định)")
                true
            }
        }
    }

    private fun handleMultiTap(keyLabel: String, settings: UserSettings) {
        tapCount += 1
        pendingTapJob?.cancel()

        val step = settings.seekStepSeconds.coerceIn(5, 120)

        // Đạt 3 lần bấm -> thực thi tua lùi ngay lập tức không cần chờ thêm
        if (tapCount >= 3) {
            tapCount = 0
            triggerSeekBackward(step, settings.beepOnSeek, "$keyLabel ×3")
            return
        }

        val currentCount = tapCount
        pendingTapJob = scope.launch {
            delay(settings.multiTapWindowMs.coerceIn(250L, 900L))
            val finalizedCount = tapCount
            tapCount = 0
            when (finalizedCount) {
                1 -> {
                    delegate.onTogglePlayPause()
                    logger("$keyLabel ×1", "Phát / Tạm dừng")
                }
                2 -> {
                    triggerSeekForward(step, settings.beepOnSeek, "$keyLabel ×2")
                }
                else -> {
                    if (currentCount >= 3) {
                        triggerSeekBackward(step, settings.beepOnSeek, "$keyLabel ×3")
                    }
                }
            }
        }
    }

    private fun triggerSeekForward(stepSeconds: Int, beep: Boolean, keyLabel: String) {
        delegate.onSeekForward(stepSeconds)
        if (beep) delegate.onBeep(forward = true)
        logger(keyLabel, "Tua tiến +${stepSeconds}s")
    }

    private fun triggerSeekBackward(stepSeconds: Int, beep: Boolean, keyLabel: String) {
        delegate.onSeekBackward(stepSeconds)
        if (beep) delegate.onBeep(forward = false)
        logger(keyLabel, "Tua lùi -${stepSeconds}s")
    }

    fun reset() {
        pendingTapJob?.cancel()
        pendingTapJob = null
        tapCount = 0
    }

    private fun isSupportedMediaKey(keyCode: Int): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        KeyEvent.KEYCODE_MEDIA_PLAY,
        KeyEvent.KEYCODE_MEDIA_PAUSE,
        KeyEvent.KEYCODE_HEADSETHOOK,
        KeyEvent.KEYCODE_MEDIA_NEXT,
        KeyEvent.KEYCODE_MEDIA_PREVIOUS,
        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
        KeyEvent.KEYCODE_MEDIA_REWIND -> true
        else -> false
    }
}
