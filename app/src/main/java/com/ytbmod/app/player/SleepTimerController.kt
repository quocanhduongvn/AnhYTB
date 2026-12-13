package com.ytbmod.app.player

import com.ytbmod.app.data.SponsorSegment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SleepTimerState(
    val isActive: Boolean = false,
    val remainingMs: Long = 0L,
    val stopAtEndOfVideo: Boolean = false
)

object PlaybackEventBus {
    private val _sleepTimerState = MutableStateFlow(SleepTimerState())
    val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState.asStateFlow()

    private val _sponsorSegments = MutableStateFlow<List<SponsorSegment>>(emptyList())
    val sponsorSegments: StateFlow<List<SponsorSegment>> = _sponsorSegments.asStateFlow()

    private val _trackEnded = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val trackEnded: SharedFlow<String> = _trackEnded.asSharedFlow()

    fun updateSleepTimer(state: SleepTimerState) {
        _sleepTimerState.value = state
    }

    fun updateSponsorSegments(segments: List<SponsorSegment>) {
        _sponsorSegments.value = segments
    }

    fun notifyTrackEnded(videoId: String) {
        _trackEnded.tryEmit(videoId)
    }
}

class SleepTimerController(
    private val scope: CoroutineScope,
    private val onSetVolume: (Float) -> Unit,
    private val onExpired: () -> Unit
) {
    private var timerJob: Job? = null
    private var endTimeMs: Long = 0L

    var stopAtEndOfVideo: Boolean = false
        private set

    fun startMinutes(minutes: Int) {
        cancel(restoreVolume = true)
        if (minutes <= 0) return
        stopAtEndOfVideo = false
        val totalMs = minutes * 60_000L
        endTimeMs = System.currentTimeMillis() + totalMs
        PlaybackEventBus.updateSleepTimer(
            SleepTimerState(isActive = true, remainingMs = totalMs, stopAtEndOfVideo = false)
        )

        timerJob = scope.launch {
            while (isActive) {
                val remaining = (endTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
                PlaybackEventBus.updateSleepTimer(
                    SleepTimerState(isActive = true, remainingMs = remaining, stopAtEndOfVideo = false)
                )

                // Giảm dần âm lượng êm dịu (Fade-out) trong 10 giây cuối trước khi tắt ngủ
                if (remaining in 1L..10_000L) {
                    val vol = (0.05f + 0.95f * (remaining.toFloat() / 10_000f)).coerceIn(0.05f, 1.0f)
                    onSetVolume(vol)
                }

                if (remaining <= 0L) {
                    PlaybackEventBus.updateSleepTimer(SleepTimerState())
                    onExpired()
                    onSetVolume(1.0f)
                    break
                }
                delay(500L)
            }
        }
    }

    fun setStopAtEndOfVideo() {
        cancel(restoreVolume = true)
        stopAtEndOfVideo = true
        PlaybackEventBus.updateSleepTimer(
            SleepTimerState(isActive = true, remainingMs = 0L, stopAtEndOfVideo = true)
        )
    }

    fun consumeStopAtEndOfVideo(): Boolean {
        if (!stopAtEndOfVideo) return false
        stopAtEndOfVideo = false
        PlaybackEventBus.updateSleepTimer(SleepTimerState())
        return true
    }

    fun cancel(restoreVolume: Boolean = true) {
        timerJob?.cancel()
        timerJob = null
        endTimeMs = 0L
        stopAtEndOfVideo = false
        if (restoreVolume) onSetVolume(1.0f)
        PlaybackEventBus.updateSleepTimer(SleepTimerState())
    }
}
