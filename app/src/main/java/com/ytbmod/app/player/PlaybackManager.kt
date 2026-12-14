package com.ytbmod.app.player

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.ytbmod.app.data.SubtitleOption
import com.ytbmod.app.data.VideoDetails
import com.ytbmod.app.data.VideoStreamOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val isConnected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val isAudioOnly: Boolean = false,
    val currentVideo: VideoDetails? = null,
    val activeStreamOption: VideoStreamOption? = null,
    val activeSubtitle: SubtitleOption? = null
)

class PlaybackManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controller: MediaController? = null
    private var progressTickerJob: Job? = null
    private var isUiVisible: Boolean = true

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    val mediaPlayer: Player?
        get() = controller

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateSnapshot()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            updateSnapshot()
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            updateSnapshot()
        }
    }

    suspend fun connect() {
        if (controller != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val mediaController = MediaController.Builder(context, token).buildAsync().await()
        controller = mediaController
        mediaController.addListener(playerListener)
        _state.value = _state.value.copy(isConnected = true)
        updateSnapshot()
        if (isUiVisible) {
            startProgressTicker()
        }
    }

    /**
     * Tắt hoàn toàn vòng lặp 400ms khi tắt màn hình / thu nhỏ app (9.000 lần wake CPU/giờ -> 0!)
     * và báo PlaybackService tự tắt/bật Video track (nếu không ở chế độ PiP).
     */
    fun setUiForeground(visible: Boolean, inPipMode: Boolean = false) {
        isUiVisible = visible || inPipMode
        if (isUiVisible) {
            updateSnapshot()
            startProgressTicker()
            sendVideoSurfaceActive(true)
        } else {
            stopProgressTicker()
            sendVideoSurfaceActive(false)
        }
    }

    private fun sendVideoSurfaceActive(active: Boolean) {
        val ctrl = controller ?: return
        val extras = Bundle().apply {
            putBoolean(PlaybackService.EXTRA_VIDEO_SURFACE_ACTIVE, active)
        }
        runCatching {
            ctrl.sendCustomCommand(
                SessionCommand(PlaybackService.ACTION_SET_VIDEO_SURFACE_ACTIVE, Bundle.EMPTY),
                extras
            )
        }
    }

    private fun startProgressTicker() {
        if (progressTickerJob?.isActive == true) return
        progressTickerJob = scope.launch {
            while (isActive) {
                if (controller != null && isUiVisible) {
                    updateSnapshot()
                }
                delay(500L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressTickerJob?.cancel()
        progressTickerJob = null
    }

    private fun updateSnapshot() {
        val p = controller ?: return
        _state.value = _state.value.copy(
            isConnected = true,
            isPlaying = p.isPlaying,
            isBuffering = p.playbackState == Player.STATE_BUFFERING,
            currentPositionMs = p.currentPosition.coerceAtLeast(0L),
            durationMs = p.duration.coerceAtLeast(0L),
            bufferedPositionMs = p.bufferedPosition.coerceAtLeast(0L),
            playbackSpeed = p.playbackParameters.speed
        )
    }

    suspend fun playVideo(
        details: VideoDetails,
        option: VideoStreamOption?,
        subtitle: SubtitleOption? = null,
        startPositionMs: Long = 0L,
        playbackSpeed: Float = 1.0f,
        autoPlay: Boolean = true
    ) {
        if (controller == null) connect()
        val ctrl = controller ?: return

        val chosen = option
            ?: details.streamOptions.firstOrNull { !it.isAudioOnly }
            ?: details.streamOptions.firstOrNull()

        val useHls = !details.isOffline && details.isLive && !details.hlsUrl.isNullOrBlank()
        val videoUrl = if (useHls) details.hlsUrl!! else chosen?.videoUrl.orEmpty()
        if (videoUrl.isBlank()) return

        val cacheKey = if (!details.isOffline && details.videoId.isNotBlank() && !useHls) {
            val tag = if (chosen?.isAudioOnly == true) "audio" else "${chosen?.height ?: 0}p"
            "${details.videoId}_$tag"
        } else {
            null
        }

        val extras = Bundle().apply {
            putString(PlaybackService.EXTRA_VIDEO_URL, videoUrl)
            putString(PlaybackService.EXTRA_AUDIO_URL, if (useHls || details.isOffline) null else chosen?.audioUrl)
            putString(PlaybackService.EXTRA_VIDEO_ID, details.videoId)
            putString(PlaybackService.EXTRA_CACHE_KEY, cacheKey)
            putBoolean(PlaybackService.EXTRA_IS_HLS, useHls)
            putBoolean(PlaybackService.EXTRA_IS_LOCAL_FILE, details.isOffline)
            putString(PlaybackService.EXTRA_SUBTITLE_URL, subtitle?.url)
            putString(PlaybackService.EXTRA_SUBTITLE_MIME, subtitle?.mimeType)
            putString(PlaybackService.EXTRA_SUBTITLE_LANG, subtitle?.languageCode)
            putString(PlaybackService.EXTRA_TITLE, details.title)
            putString(PlaybackService.EXTRA_ARTIST, details.uploaderName)
            putString(PlaybackService.EXTRA_ARTWORK_URL, details.thumbnailUrl)
            putLong(PlaybackService.EXTRA_START_POSITION_MS, startPositionMs)
            putFloat(PlaybackService.EXTRA_PLAYBACK_SPEED, playbackSpeed)
            putBoolean(PlaybackService.EXTRA_AUTO_PLAY, autoPlay)
        }

        _state.value = _state.value.copy(
            currentVideo = details,
            activeStreamOption = chosen,
            activeSubtitle = subtitle,
            isAudioOnly = chosen?.isAudioOnly == true,
            playbackSpeed = playbackSpeed
        )

        ctrl.sendCustomCommand(
            SessionCommand(PlaybackService.ACTION_LOAD_STREAM, Bundle.EMPTY),
            extras
        )
    }

    suspend fun switchStreamOption(option: VideoStreamOption) {
        val details = _state.value.currentVideo ?: return
        val currentPos = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
        val wasPlaying = controller?.playWhenReady ?: true
        val speed = _state.value.playbackSpeed
        playVideo(
            details = details,
            option = option,
            subtitle = _state.value.activeSubtitle,
            startPositionMs = currentPos,
            playbackSpeed = speed,
            autoPlay = wasPlaying
        )
    }

    suspend fun switchSubtitle(subtitle: SubtitleOption?) {
        val details = _state.value.currentVideo ?: return
        val option = _state.value.activeStreamOption ?: return
        val currentPos = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
        val wasPlaying = controller?.playWhenReady ?: true
        val speed = _state.value.playbackSpeed
        playVideo(
            details = details,
            option = option,
            subtitle = subtitle,
            startPositionMs = currentPos,
            playbackSpeed = speed,
            autoPlay = wasPlaying
        )
    }

    suspend fun setSleepTimer(minutes: Int) {
        if (controller == null) connect()
        val ctrl = controller ?: return
        val extras = Bundle().apply {
            putInt(PlaybackService.EXTRA_SLEEP_MINUTES, minutes)
        }
        ctrl.sendCustomCommand(
            SessionCommand(PlaybackService.ACTION_SET_SLEEP_TIMER, Bundle.EMPTY),
            extras
        )
    }

    fun togglePlayPause() {
        val p = controller ?: return
        if (p.isPlaying) p.pause() else p.play()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        updateSnapshot()
    }

    fun seekBySeconds(deltaSeconds: Int) {
        val p = controller ?: return
        val dur = p.duration
        val target = (p.currentPosition + deltaSeconds * 1000L).let { raw ->
            when {
                raw < 0L -> 0L
                dur > 0L && raw > dur -> (dur - 500L).coerceAtLeast(0L)
                else -> raw
            }
        }
        p.seekTo(target)
        updateSnapshot()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 4.0f)
        controller?.playbackParameters = PlaybackParameters(clamped)
        _state.value = _state.value.copy(playbackSpeed = clamped)
    }

    /**
     * Đổi tốc độ tạm thời (ví dụ nhấn giữ 3x), không lưu đè vào cài đặt vĩnh viễn.
     */
    fun setTemporarySpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 4.0f)
        controller?.playbackParameters = PlaybackParameters(clamped)
        _state.value = _state.value.copy(playbackSpeed = clamped)
    }

    fun stopAndClear() {
        controller?.stop()
        controller?.clearMediaItems()
        _state.value = _state.value.copy(
            currentVideo = null,
            activeStreamOption = null,
            isPlaying = false,
            currentPositionMs = 0L,
            durationMs = 0L
        )
    }

    fun release() {
        stopProgressTicker()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
    }
}
