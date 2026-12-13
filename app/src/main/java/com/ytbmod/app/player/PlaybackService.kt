package com.ytbmod.app.player

import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.source.SingleSampleMediaSource
import androidx.media3.exoplayer.upstream.DefaultAllocator
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.ytbmod.app.MainActivity
import com.ytbmod.app.R
import com.ytbmod.app.YtbModApp
import com.ytbmod.app.data.NetworkHelper
import com.ytbmod.app.data.SponsorBlockRepository
import com.ytbmod.app.data.SponsorSegment
import com.ytbmod.app.data.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    companion object {
        const val ACTION_SEEK_BACKWARD = "com.ytbmod.app.ACTION_SEEK_BACKWARD"
        const val ACTION_SEEK_FORWARD = "com.ytbmod.app.ACTION_SEEK_FORWARD"
        const val ACTION_LOAD_STREAM = "com.ytbmod.app.ACTION_LOAD_STREAM"
        const val ACTION_SET_SLEEP_TIMER = "com.ytbmod.app.ACTION_SET_SLEEP_TIMER"

        const val EXTRA_VIDEO_URL = "video_url"
        const val EXTRA_AUDIO_URL = "audio_url"
        const val EXTRA_VIDEO_ID = "video_id"
        const val EXTRA_CACHE_KEY = "cache_key"
        const val EXTRA_IS_HLS = "is_hls"
        const val EXTRA_IS_LOCAL_FILE = "is_local_file"
        const val EXTRA_SUBTITLE_URL = "subtitle_url"
        const val EXTRA_SUBTITLE_MIME = "subtitle_mime"
        const val EXTRA_SUBTITLE_LANG = "subtitle_lang"
        const val EXTRA_TITLE = "title"
        const val EXTRA_ARTIST = "artist"
        const val EXTRA_ARTWORK_URL = "artwork_url"
        const val EXTRA_START_POSITION_MS = "start_position_ms"
        const val EXTRA_PLAYBACK_SPEED = "playback_speed"
        const val EXTRA_AUTO_PLAY = "auto_play"

        // Sleep timer minutes: >0 = minutes, -1 = end of video, 0 = cancel
        const val EXTRA_SLEEP_MINUTES = "sleep_minutes"

        private const val WIFI_MIN_BUFFER_MS = 5 * 60 * 1000       // 5 phút
        private const val WIFI_MAX_BUFFER_MS = 10 * 60 * 1000      // 10 phút
        private const val CELLULAR_MAX_BUFFER_US = 150_000_000L    // 2.5 phút trên 4G
        private const val BUFFER_FOR_PLAYBACK_MS = 500             // 0.5 giây phát ngay
        private const val BUFFER_AFTER_REBUFFER_MS = 1_000         // 1.0 giây sau khi tua xa
        private const val BACK_BUFFER_MS = 2 * 60 * 1000           // Giữ sẵn 2 phút tua lùi
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var exoPlayer: ExoPlayer
    private lateinit var sessionPlayer: ForwardingPlayer
    private lateinit var mediaSession: MediaSession
    private lateinit var headsetHandler: HeadsetButtonHandler
    private lateinit var sleepTimerController: SleepTimerController
    private val beepFeedback = BeepFeedback()

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var attachedAudioSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    @Volatile
    private var currentSettings: UserSettings = UserSettings()

    @Volatile
    private var activeVideoId: String = ""

    @Volatile
    private var activeIsLive: Boolean = false

    @Volatile
    private var currentSponsorSegments: List<SponsorSegment> = emptyList()
    private val skippedSponsorUuids = mutableSetOf<String>()
    private var sponsorFetchJob: Job? = null

    // Bộ bắt nút Chụp ảnh / Volume của Remote Bluetooth khi tắt màn hình / ở màn hình khóa
    private var ignoreVolumeEventsUntilMs: Long = 0L
    private var lastKnownMusicVolume: Int = -1
    private var lastScreenOffVolEventMs: Long = 0L
    private var lastScreenOffVolDirection: Int = 0
    private var volumeReceiverRegistered: Boolean = false
    @Volatile
    private var screenOffPendingUnlock: Boolean = false
    private var volumeContentObserver: ContentObserver? = null

    private fun isScreenOffOrLocked(): Boolean {
        val powerMgr = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerMgr?.isInteractive == false) return true
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (km?.isKeyguardLocked == true) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1 && km?.isDeviceLocked == true) return true
        return screenOffPendingUnlock
    }

    private fun handleMusicVolumeChanged(newVol: Int, prevHint: Int) {
        val audioMgr = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val prevVol = if (prevHint >= 0) prevHint else lastKnownMusicVolume
        val now = System.currentTimeMillis()

        if (now < ignoreVolumeEventsUntilMs) {
            lastKnownMusicVolume = newVol
            return
        }

        val lockedOrOff = isScreenOffOrLocked()
        val remoteConnected = !currentSettings.remoteOnlyExternalDevice ||
            RemoteKeyBus.hasConnectedExternalRemote(applicationContext)

        if (!currentSettings.remoteVolumeSeekScreenOff || !remoteConnected || !lockedOrOff || !exoPlayer.isPlaying) {
            lastKnownMusicVolume = newVol
            return
        }

        if (newVol >= 0 && prevVol >= 0 && newVol != prevVol) {
            val isVolumeUp = newVol > prevVol
            val direction = if (isVolumeUp) 1 else -1

            if (currentSettings.remoteScreenOffDoubleTap) {
                val isQuickSecondTap = (now - lastScreenOffVolEventMs <= 550L) &&
                    (direction == lastScreenOffVolDirection)
                if (!isQuickSecondTap) {
                    lastScreenOffVolEventMs = now
                    lastScreenOffVolDirection = direction
                    lastKnownMusicVolume = newVol
                    return
                }
                lastScreenOffVolEventMs = 0L
                lastScreenOffVolDirection = 0
                val restoreVol = (prevVol - direction).coerceIn(
                    0,
                    audioMgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                )
                ignoreVolumeEventsUntilMs = now + 420L
                runCatching { audioMgr.setStreamVolume(AudioManager.STREAM_MUSIC, restoreVol, 0) }
                lastKnownMusicVolume = restoreVol
            } else {
                ignoreVolumeEventsUntilMs = now + 420L
                runCatching { audioMgr.setStreamVolume(AudioManager.STREAM_MUSIC, prevVol, 0) }
                lastKnownMusicVolume = prevVol
            }

            val virtualKey = if (isVolumeUp) KeyEvent.KEYCODE_VOLUME_UP else KeyEvent.KEYCODE_VOLUME_DOWN
            val matched = RemoteKeyBus.matchLearnedAction(virtualKey, currentSettings)
            val step = currentSettings.seekStepSeconds

            when (matched) {
                RemoteMatchedAction.SEEK_FORWARD -> {
                    seekByDeltaSeconds(step)
                    if (currentSettings.beepOnSeek) beepFeedback.playSeekTone(true)
                    HeadsetEventBus.record("REMOTE VOL_UP (Khóa MH)", "Tua tiến +${step}s")
                }
                RemoteMatchedAction.SEEK_BACKWARD -> {
                    seekByDeltaSeconds(-step)
                    if (currentSettings.beepOnSeek) beepFeedback.playSeekTone(false)
                    HeadsetEventBus.record("REMOTE VOL_DOWN (Khóa MH)", "Tua lùi -${step}s")
                }
                RemoteMatchedAction.PLAY_PAUSE -> {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    HeadsetEventBus.record("REMOTE (Khóa MH)", "Phát / Tạm dừng")
                }
                RemoteMatchedAction.NONE -> {
                    if (isVolumeUp) {
                        seekByDeltaSeconds(step)
                        if (currentSettings.beepOnSeek) beepFeedback.playSeekTone(true)
                        HeadsetEventBus.record("REMOTE Chụp ảnh (Khóa MH)", "Tua tiến +${step}s")
                    } else {
                        seekByDeltaSeconds(-step)
                        if (currentSettings.beepOnSeek) beepFeedback.playSeekTone(false)
                        HeadsetEventBus.record("REMOTE Giảm âm (Khóa MH)", "Tua lùi -${step}s")
                    }
                }
            }
        }
    }

    private val remoteVolumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return

            if (action == Intent.ACTION_SCREEN_OFF) {
                screenOffPendingUnlock = true
                ensureVolumeHeadroomIfScreenOff()
                return
            }

            if (action == Intent.ACTION_USER_PRESENT) {
                // Người dùng thật sự mở khóa điện thoại -> trả lại tăng/giảm âm lượng bình thường!
                screenOffPendingUnlock = false
                val audioMgr = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                lastKnownMusicVolume = audioMgr?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: lastKnownMusicVolume
                return
            }

            if (action == "android.media.VOLUME_CHANGED_ACTION") {
                val streamType = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
                if (streamType != AudioManager.STREAM_MUSIC) return
                val newVol = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1)
                val prevExtra = intent.getIntExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", -1)
                handleMusicVolumeChanged(newVol, prevExtra)
            }
        }
    }

    private val cacheDataSourceFactory by lazy {
        MediaCacheManager.buildCacheDataSourceFactory(applicationContext)
    }

    private val localDataSourceFactory by lazy {
        DefaultDataSource.Factory(applicationContext)
    }

    private inner class NetworkAwareLoadControl : DefaultLoadControl(
        DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE),
        WIFI_MIN_BUFFER_MS,
        WIFI_MAX_BUFFER_MS,
        BUFFER_FOR_PLAYBACK_MS,
        BUFFER_AFTER_REBUFFER_MS,
        C.LENGTH_UNSET,
        true,
        BACK_BUFFER_MS,
        true
    ) {
        override fun shouldContinueLoading(parameters: LoadControl.Parameters): Boolean {
            if (currentSettings.dataSaver4G && NetworkHelper.isOnCellularOrMetered(applicationContext)) {
                if (parameters.bufferedDurationUs >= CELLULAR_MAX_BUFFER_US) {
                    return false
                }
            }
            return super.shouldContinueLoading(parameters)
        }
    }

    private inner class SeekForwardingPlayer(player: Player) : ForwardingPlayer(player) {
        override fun getAvailableCommands(): Player.Commands {
            return super.getAvailableCommands().buildUpon()
                .remove(COMMAND_SEEK_TO_PREVIOUS)
                .remove(COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                .remove(COMMAND_SEEK_TO_NEXT)
                .remove(COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                .add(COMMAND_SEEK_BACK)
                .add(COMMAND_SEEK_FORWARD)
                .build()
        }

        override fun isCommandAvailable(command: Int): Boolean {
            return when (command) {
                COMMAND_SEEK_TO_PREVIOUS,
                COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                COMMAND_SEEK_TO_NEXT,
                COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> false
                COMMAND_SEEK_BACK,
                COMMAND_SEEK_FORWARD -> true
                else -> super.isCommandAvailable(command)
            }
        }

        override fun getSeekBackIncrement(): Long = currentSettings.seekStepSeconds * 1000L

        override fun getSeekForwardIncrement(): Long = currentSettings.seekStepSeconds * 1000L

        override fun seekBack() {
            val step = currentSettings.seekStepSeconds
            seekByDeltaSeconds(-step)
            if (currentSettings.beepOnSeek) beepFeedback.playSeekTone(false)
        }

        override fun seekForward() {
            val step = currentSettings.seekStepSeconds
            seekByDeltaSeconds(step)
            if (currentSettings.beepOnSeek) beepFeedback.playSeekTone(true)
        }
    }

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        exoPlayer = ExoPlayer.Builder(this)
            .setLoadControl(NetworkAwareLoadControl())
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        sessionPlayer = SeekForwardingPlayer(exoPlayer)

        sleepTimerController = SleepTimerController(
            scope = serviceScope,
            onSetVolume = { vol -> exoPlayer.volume = vol },
            onExpired = {
                persistCurrentPositionAsync()
                exoPlayer.pause()
                HeadsetEventBus.emitSeekNotice("Hẹn giờ ngủ: Đã tạm dừng phát")
            }
        )

        headsetHandler = HeadsetButtonHandler(
            scope = serviceScope,
            settingsProvider = { currentSettings },
            delegate = object : HeadsetActionDelegate {
                override fun isPlaying(): Boolean = exoPlayer.isPlaying || exoPlayer.playWhenReady

                override fun onPlay() {
                    exoPlayer.play()
                }

                override fun onTogglePlayPause() {
                    if (exoPlayer.isPlaying) {
                        exoPlayer.pause()
                    } else {
                        exoPlayer.play()
                    }
                }

                override fun onSeekForward(seconds: Int) {
                    seekByDeltaSeconds(seconds)
                }

                override fun onSeekBackward(seconds: Int) {
                    seekByDeltaSeconds(-seconds)
                }

                override fun onBeep(forward: Boolean) {
                    beepFeedback.playSeekTone(forward)
                }
            }
        )

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val buttons = buildCustomButtons(currentSettings.seekStepSeconds)
        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(MediaSessionCallbackImpl())
            .setCustomLayout(buttons)
            .build()

        observeUserSettings()
        attachPlayerMonitors()
        registerRemoteVolumeReceiver()
    }

    private fun registerRemoteVolumeReceiver() {
        if (volumeReceiverRegistered) return
        val audioMgr = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        lastKnownMusicVolume = audioMgr?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: -1
        val filter = IntentFilter().apply {
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                remoteVolumeReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            volumeReceiverRegistered = true
        }

        // ContentObserver dự phòng cho một số bản Xiaomi MIUI/HyperOS hạn chế VOLUME_CHANGED_ACTION
        if (volumeContentObserver == null) {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    val mgr = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
                    val cur = mgr.getStreamVolume(AudioManager.STREAM_MUSIC)
                    if (cur != lastKnownMusicVolume) {
                        handleMusicVolumeChanged(cur, lastKnownMusicVolume)
                    }
                }
            }
            runCatching {
                contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
                volumeContentObserver = observer
            }
        }
    }

    private fun observeUserSettings() {
        val repo = YtbModApp.instance.localLibraryRepository
        serviceScope.launch {
            repo.settingsFlow.collectLatest { settings ->
                val stepChanged = settings.seekStepSeconds != currentSettings.seekStepSeconds
                currentSettings = settings

                // Áp dụng Skip Silence realtime
                exoPlayer.skipSilenceEnabled = settings.skipSilenceEnabled

                // Áp dụng Volume Boost (LoudnessEnhancer) realtime
                applyVolumeBoost(settings.volumeBoostPercent)

                if (stepChanged && ::mediaSession.isInitialized) {
                    mediaSession.setCustomLayout(buildCustomButtons(settings.seekStepSeconds))
                }
            }
        }
    }

    private fun applyVolumeBoost(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        val sessionId = exoPlayer.audioSessionId
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return

        runCatching {
            if (loudnessEnhancer == null || attachedAudioSessionId != sessionId) {
                loudnessEnhancer?.release()
                loudnessEnhancer = LoudnessEnhancer(sessionId)
                attachedAudioSessionId = sessionId
            }
            loudnessEnhancer?.let { fx ->
                if (clamped == 0) {
                    fx.setTargetGain(0)
                    fx.enabled = false
                } else {
                    // 100% -> +1800 mB (~+18 dB), cực rõ khi nghe ngoài đường với tai nghe 1 bên
                    fx.setTargetGain(clamped * 18)
                    fx.enabled = true
                }
            }
        }
    }

    private fun ensureVolumeHeadroomIfScreenOff() {
        val audioMgr = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val remoteConnected = !currentSettings.remoteOnlyExternalDevice ||
            RemoteKeyBus.hasConnectedExternalRemote(applicationContext)
        if (!currentSettings.remoteVolumeSeekScreenOff || !remoteConnected || !exoPlayer.isPlaying) {
            return
        }
        val maxVol = audioMgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(2)
        var curVol = audioMgr.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (curVol >= maxVol) {
            ignoreVolumeEventsUntilMs = System.currentTimeMillis() + 350L
            curVol = maxVol - 1
            runCatching { audioMgr.setStreamVolume(AudioManager.STREAM_MUSIC, curVol, 0) }
        } else if (curVol <= 0) {
            ignoreVolumeEventsUntilMs = System.currentTimeMillis() + 350L
            curVol = 1
            runCatching { audioMgr.setStreamVolume(AudioManager.STREAM_MUSIC, curVol, 0) }
        }
        lastKnownMusicVolume = curVol
    }

    private fun attachPlayerMonitors() {
        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                applyVolumeBoost(currentSettings.volumeBoostPercent)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                persistCurrentPositionAsync()
                if (isPlaying && isScreenOffOrLocked()) {
                    ensureVolumeHeadroomIfScreenOff()
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK ||
                    reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT
                ) {
                    persistCurrentPositionAsync()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    val vid = activeVideoId
                    if (vid.isNotBlank()) {
                        serviceScope.launch(Dispatchers.IO) {
                            YtbModApp.instance.localLibraryRepository.clearVideoProgress(vid)
                        }
                    }

                    // 1. Hẹn giờ ngủ "Hết bài này"
                    if (sleepTimerController.consumeStopAtEndOfVideo()) {
                        exoPlayer.pause()
                        HeadsetEventBus.emitSeekNotice("Hẹn giờ ngủ: Đã dừng sau khi hết video")
                        return
                    }

                    // 2. Lặp lại 1 bài (Repeat One)
                    if (currentSettings.repeatOne) {
                        skippedSponsorUuids.clear()
                        exoPlayer.seekTo(0L)
                        exoPlayer.play()
                        return
                    }

                    // 3. Thông báo chuyển bài tiếp theo trong Hàng đợi / Auto-Play
                    PlaybackEventBus.notifyTrackEnded(vid)
                }
            }
        })

        // Lưu mốc tiến độ mỗi 5 giây khi đang phát
        serviceScope.launch {
            while (isActive) {
                delay(5_000L)
                if (exoPlayer.isPlaying) {
                    persistCurrentPositionAsync()
                }
            }
        }

        // Giám sát SponsorBlock mỗi 450ms khi đang phát (hoạt động cả lúc tắt màn hình!)
        serviceScope.launch {
            while (isActive) {
                delay(450L)
                if (exoPlayer.isPlaying && currentSettings.sponsorBlockEnabled && currentSponsorSegments.isNotEmpty()) {
                    val pos = exoPlayer.currentPosition
                    val hit = SponsorBlockRepository.findSegmentToSkip(
                        positionMs = pos,
                        segments = currentSponsorSegments,
                        alreadySkippedUuids = skippedSponsorUuids
                    )
                    if (hit != null) {
                        skippedSponsorUuids.add(hit.uuid)
                        exoPlayer.seekTo(hit.endMs)
                        if (currentSettings.beepOnSeek) beepFeedback.playSeekTone(true)
                        val skippedSec = ((hit.endMs - hit.startMs) / 1000L).coerceAtLeast(1L)
                        val label = SponsorBlockRepository.categoryLabelVi(hit.category)
                        HeadsetEventBus.emitSeekNotice("SponsorBlock: Bỏ qua $label (+${skippedSec}s)")
                    }
                }
            }
        }
    }

    private fun fetchSponsorBlockForVideo(videoId: String, isLive: Boolean) {
        sponsorFetchJob?.cancel()
        currentSponsorSegments = emptyList()
        skippedSponsorUuids.clear()
        PlaybackEventBus.updateSponsorSegments(emptyList())

        if (videoId.isBlank() || isLive || !currentSettings.sponsorBlockEnabled) return

        sponsorFetchJob = serviceScope.launch {
            val segments = YtbModApp.instance.sponsorBlockRepository.getSegments(videoId)
            if (activeVideoId == videoId) {
                currentSponsorSegments = segments
                PlaybackEventBus.updateSponsorSegments(segments)
            }
        }
    }

    private fun persistCurrentPositionAsync() {
        val vid = activeVideoId
        if (vid.isBlank() || activeIsLive) return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        serviceScope.launch(Dispatchers.IO) {
            runCatching {
                YtbModApp.instance.localLibraryRepository.saveVideoProgress(vid, pos, dur)
            }
        }
    }

    private fun persistCurrentPositionBlocking() {
        val vid = activeVideoId
        if (vid.isBlank() || activeIsLive) return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        runCatching {
            runBlocking(Dispatchers.IO) {
                withTimeoutOrNull(800L) {
                    YtbModApp.instance.localLibraryRepository.saveVideoProgress(vid, pos, dur)
                }
            }
        }
    }

    private fun buildCustomButtons(stepSeconds: Int): List<CommandButton> {
        val rewindBtn = CommandButton.Builder(CommandButton.ICON_REWIND)
            .setCustomIconResId(R.drawable.ic_notif_rewind)
            .setDisplayName("Tua lùi -${stepSeconds}s")
            .setSlots(CommandButton.SLOT_BACK)
            .setSessionCommand(SessionCommand(ACTION_SEEK_BACKWARD, Bundle.EMPTY))
            .build()

        val forwardBtn = CommandButton.Builder(CommandButton.ICON_FAST_FORWARD)
            .setCustomIconResId(R.drawable.ic_notif_forward)
            .setDisplayName("Tua tiến +${stepSeconds}s")
            .setSlots(CommandButton.SLOT_FORWARD)
            .setSessionCommand(SessionCommand(ACTION_SEEK_FORWARD, Bundle.EMPTY))
            .build()

        return ImmutableList.of(rewindBtn, forwardBtn)
    }

    private fun seekByDeltaSeconds(deltaSeconds: Int) {
        val duration = exoPlayer.duration
        val target = (exoPlayer.currentPosition + deltaSeconds * 1000L).let { raw ->
            when {
                raw < 0L -> 0L
                duration > 0L && raw > duration -> (duration - 500L).coerceAtLeast(0L)
                else -> raw
            }
        }
        exoPlayer.seekTo(target)
        val sign = if (deltaSeconds >= 0) "+" else ""
        HeadsetEventBus.emitSeekNotice("Đã tua ${sign}${deltaSeconds} giây")
    }

    private fun loadStreamFromExtras(extras: Bundle) {
        persistCurrentPositionAsync()

        val videoUrl = extras.getString(EXTRA_VIDEO_URL).orEmpty()
        if (videoUrl.isBlank()) return
        val audioUrl = extras.getString(EXTRA_AUDIO_URL)
        val videoId = extras.getString(EXTRA_VIDEO_ID).orEmpty()
        val cacheKey = extras.getString(EXTRA_CACHE_KEY)
        val isHls = extras.getBoolean(EXTRA_IS_HLS, false)
        val isLocalFile = extras.getBoolean(EXTRA_IS_LOCAL_FILE, false) || videoUrl.startsWith("file://")
        val subtitleUrl = extras.getString(EXTRA_SUBTITLE_URL)
        val subtitleMime = extras.getString(EXTRA_SUBTITLE_MIME)
        val subtitleLang = extras.getString(EXTRA_SUBTITLE_LANG)
        val title = extras.getString(EXTRA_TITLE).orEmpty()
        val artist = extras.getString(EXTRA_ARTIST).orEmpty()
        val artworkUrl = extras.getString(EXTRA_ARTWORK_URL).orEmpty()
        val startPositionMs = extras.getLong(EXTRA_START_POSITION_MS, 0L).coerceAtLeast(0L)
        val speed = extras.getFloat(EXTRA_PLAYBACK_SPEED, 1.0f).coerceIn(0.5f, 4.0f)
        val autoPlay = extras.getBoolean(EXTRA_AUTO_PLAY, true)

        val videoChanged = videoId != activeVideoId
        activeVideoId = videoId
        activeIsLive = isHls

        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .apply {
                if (artworkUrl.isNotBlank()) {
                    setArtworkUri(Uri.parse(artworkUrl))
                }
            }
            .build()

        val mainMediaItem = MediaItem.Builder()
            .setUri(videoUrl)
            .setMediaMetadata(metadata)
            .apply {
                if (!cacheKey.isNullOrBlank() && !isHls && !isLocalFile) {
                    setCustomCacheKey(cacheKey)
                }
            }
            .build()

        val sources = mutableListOf<MediaSource>()

        val primarySource: MediaSource = when {
            isLocalFile -> ProgressiveMediaSource.Factory(localDataSourceFactory)
                .createMediaSource(mainMediaItem)

            isHls -> HlsMediaSource.Factory(cacheDataSourceFactory)
                .createMediaSource(mainMediaItem)

            else -> ProgressiveMediaSource.Factory(cacheDataSourceFactory)
                .createMediaSource(mainMediaItem)
        }
        sources.add(primarySource)

        if (!isLocalFile && !isHls && !audioUrl.isNullOrBlank()) {
            val audioItem = MediaItem.Builder()
                .setUri(audioUrl)
                .setMediaMetadata(metadata)
                .apply {
                    if (!cacheKey.isNullOrBlank()) {
                        setCustomCacheKey("${cacheKey}_audio")
                    }
                }
                .build()
            sources.add(
                ProgressiveMediaSource.Factory(cacheDataSourceFactory).createMediaSource(audioItem)
            )
        }

        // Gắn luồng Phụ đề (CC / Subtitles) nếu người dùng đang bật
        if (!subtitleUrl.isNullOrBlank() && !subtitleMime.isNullOrBlank()) {
            val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitleUrl))
                .setMimeType(subtitleMime)
                .setLanguage(subtitleLang ?: "vi")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT or C.SELECTION_FLAG_FORCED)
                .build()
            val subSource = SingleSampleMediaSource.Factory(cacheDataSourceFactory)
                .createMediaSource(subConfig, C.TIME_UNSET)
            sources.add(subSource)
        }

        val finalSource: MediaSource = if (sources.size == 1) {
            sources.first()
        } else {
            MergingMediaSource(*sources.toTypedArray())
        }

        exoPlayer.setMediaSource(finalSource, startPositionMs)
        exoPlayer.playbackParameters = PlaybackParameters(speed)
        exoPlayer.skipSilenceEnabled = currentSettings.skipSilenceEnabled
        exoPlayer.prepare()
        exoPlayer.playWhenReady = autoPlay

        if (videoChanged) {
            fetchSponsorBlockForVideo(videoId, isHls)
        }
    }

    private inner class MediaSessionCallbackImpl : MediaSession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val baseResult = super.onConnect(session, controller)
            val sessionCommands = baseResult.availableSessionCommands.buildUpon()
                .add(SessionCommand(ACTION_SEEK_BACKWARD, Bundle.EMPTY))
                .add(SessionCommand(ACTION_SEEK_FORWARD, Bundle.EMPTY))
                .add(SessionCommand(ACTION_LOAD_STREAM, Bundle.EMPTY))
                .add(SessionCommand(ACTION_SET_SLEEP_TIMER, Bundle.EMPTY))
                .build()
            val playerCommands = baseResult.availablePlayerCommands.buildUpon()
                .remove(Player.COMMAND_SEEK_TO_PREVIOUS)
                .remove(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                .remove(Player.COMMAND_SEEK_TO_NEXT)
                .remove(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setAvailablePlayerCommands(playerCommands)
                .setCustomLayout(buildCustomButtons(currentSettings.seekStepSeconds))
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                ACTION_SEEK_FORWARD -> {
                    val step = currentSettings.seekStepSeconds
                    seekByDeltaSeconds(step)
                    if (currentSettings.beepOnSeek) beepFeedback.playSeekTone(true)
                }
                ACTION_SEEK_BACKWARD -> {
                    val step = currentSettings.seekStepSeconds
                    seekByDeltaSeconds(-step)
                    if (currentSettings.beepOnSeek) beepFeedback.playSeekTone(false)
                }
                ACTION_LOAD_STREAM -> {
                    loadStreamFromExtras(args)
                }
                ACTION_SET_SLEEP_TIMER -> {
                    val minutes = args.getInt(EXTRA_SLEEP_MINUTES, 0)
                    when {
                        minutes > 0 -> sleepTimerController.startMinutes(minutes)
                        minutes == -1 -> sleepTimerController.setStopAtEndOfVideo()
                        else -> sleepTimerController.cancel(restoreVolume = true)
                    }
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

        override fun onMediaButtonEvent(
            session: MediaSession,
            controllerInfo: MediaSession.ControllerInfo,
            intent: Intent
        ): Boolean {
            val keyEvent: KeyEvent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
            }

            if (keyEvent != null) {
                val handled = headsetHandler.handleKeyEvent(
                    keyCode = keyEvent.keyCode,
                    action = keyEvent.action,
                    repeatCount = keyEvent.repeatCount
                )
                if (handled) {
                    return true
                }
            }
            return super.onMediaButtonEvent(session, controllerInfo, intent)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistCurrentPositionBlocking()
        if (!exoPlayer.playWhenReady || exoPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        if (volumeReceiverRegistered) {
            runCatching { unregisterReceiver(remoteVolumeReceiver) }
            volumeReceiverRegistered = false
        }
        volumeContentObserver?.let { obs ->
            runCatching { contentResolver.unregisterContentObserver(obs) }
        }
        volumeContentObserver = null
        persistCurrentPositionBlocking()
        sleepTimerController.cancel(restoreVolume = false)
        sponsorFetchJob?.cancel()
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        headsetHandler.reset()
        beepFeedback.release()
        serviceScope.cancel()
        mediaSession.release()
        exoPlayer.release()
        super.onDestroy()
    }
}
