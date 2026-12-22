package com.ytbmod.app.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.media.AudioManager
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ThumbDownOffAlt
import androidx.compose.material.icons.filled.ThumbUpOffAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.ytbmod.app.data.CommentItem
import com.ytbmod.app.data.CommentsPage
import com.ytbmod.app.data.DownloadTaskState
import com.ytbmod.app.data.FormatUtils
import com.ytbmod.app.data.HeadsetMode
import com.ytbmod.app.data.SavedPlaylist
import com.ytbmod.app.data.SponsorSegment
import com.ytbmod.app.data.SubtitleOption
import com.ytbmod.app.data.UserSettings
import com.ytbmod.app.data.VideoDetails
import com.ytbmod.app.data.VideoItem
import com.ytbmod.app.data.VideoStreamOption
import com.ytbmod.app.player.PlaybackUiState
import com.ytbmod.app.player.SleepTimerState
import com.ytbmod.app.ui.components.ChannelAvatar
import com.ytbmod.app.ui.components.CompactVideoRow
import com.ytbmod.app.ui.components.computeWatchedFraction
import com.ytbmod.app.ui.theme.VancedColors
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class FullscreenSwipeType {
    NONE,
    SEEK,
    BRIGHTNESS,
    VOLUME
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@Composable
fun VideoSurfaceBox(
    player: Player?,
    playbackState: PlaybackUiState,
    settings: UserSettings,
    sleepTimerState: SleepTimerState,
    sponsorSegments: List<SponsorSegment>,
    isFullscreen: Boolean,
    isInPipMode: Boolean,
    onMinimize: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBySeconds: (Int) -> Unit,
    onSetTemporarySpeed: (Float) -> Unit,
    onToggleAudioVideo: () -> Unit,
    onOpenSubtitleSheet: () -> Unit,
    onOpenQualitySheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var controlsVisible by remember { mutableStateOf(true) }
    var isTouchLocked by remember { mutableStateOf(false) }
    var showUnlockPill by remember { mutableStateOf(false) }
    var doubleTapIndicator by remember { mutableStateOf<String?>(null) }
    var isHolding3x by remember { mutableStateOf(false) }
    var speedBeforeHold by remember { mutableFloatStateOf(1.0f) }

    // UC Browser-style Fullscreen Swipe States (Seek / Brightness / Volume)
    var activeSwipeType by remember { mutableStateOf(FullscreenSwipeType.NONE) }
    var swipeHudVisible by remember { mutableStateOf(false) }
    var swipeHudType by remember { mutableStateOf(FullscreenSwipeType.NONE) }
    var swipeStartPosMs by remember { mutableStateOf(0L) }
    var swipeTargetPosMs by remember { mutableStateOf(0L) }
    var swipeDeltaSec by remember { mutableStateOf(0) }
    var swipeAccumX by remember { mutableFloatStateOf(0f) }
    var swipeAccumY by remember { mutableFloatStateOf(0f) }
    var swipeStartBrightness by remember { mutableFloatStateOf(0.5f) }
    var swipeDisplayBrightness by remember { mutableFloatStateOf(0.5f) }
    var swipeStartVolumeFraction by remember { mutableFloatStateOf(0.5f) }
    var swipeDisplayVolume by remember { mutableFloatStateOf(0.5f) }

    val latestSpeed by rememberUpdatedState(playbackState.playbackSpeed)
    val latestSetTempSpeed by rememberUpdatedState(onSetTemporarySpeed)
    val latestPositionMs by rememberUpdatedState(playbackState.currentPositionMs)
    val latestDurationMs by rememberUpdatedState(playbackState.durationMs)
    val latestOnSeekTo by rememberUpdatedState(onSeekTo)

    // Đảm bảo nếu rời màn hình / xoay màn hình khi đang nhấn giữ -> tự trả tốc độ cũ
    DisposableEffect(Unit) {
        onDispose {
            if (isHolding3x) {
                isHolding3x = false
                latestSetTempSpeed(speedBeforeHold)
            }
        }
    }

    LaunchedEffect(isFullscreen) {
        if (!isFullscreen) {
            isTouchLocked = false
            showUnlockPill = false
        }
    }

    LaunchedEffect(showUnlockPill) {
        if (showUnlockPill) {
            delay(2500L)
            showUnlockPill = false
        }
    }

    LaunchedEffect(controlsVisible, playbackState.isPlaying) {
        if (controlsVisible && playbackState.isPlaying) {
            delay(3200L)
            controlsVisible = false
        }
    }

    LaunchedEffect(doubleTapIndicator) {
        if (doubleTapIndicator != null) {
            delay(750L)
            doubleTapIndicator = null
        }
    }

    LaunchedEffect(swipeHudVisible, activeSwipeType) {
        if (swipeHudVisible && activeSwipeType == FullscreenSwipeType.NONE) {
            delay(500L)
            swipeHudVisible = false
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(settings.seekStepSeconds, isInPipMode, isTouchLocked) {
                detectTapGestures(
                    onTap = {
                        if (isInPipMode) return@detectTapGestures
                        if (isTouchLocked) {
                            showUnlockPill = !showUnlockPill
                        } else {
                            controlsVisible = !controlsVisible
                        }
                    },
                    onDoubleTap = { offset ->
                        if (isInPipMode || isTouchLocked) return@detectTapGestures
                        val step = settings.seekStepSeconds
                        if (offset.x < size.width / 2f) {
                            onSeekBySeconds(-step)
                            doubleTapIndicator = "-${step} giây"
                        } else {
                            onSeekBySeconds(step)
                            doubleTapIndicator = "+${step} giây"
                        }
                    },
                    onLongPress = {
                        if (!isInPipMode && !isTouchLocked && !isHolding3x && activeSwipeType == FullscreenSwipeType.NONE) {
                            speedBeforeHold = latestSpeed
                            isHolding3x = true
                            controlsVisible = false
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestSetTempSpeed(3.0f)
                        }
                    },
                    onPress = {
                        try {
                            tryAwaitRelease()
                        } finally {
                            if (isHolding3x) {
                                isHolding3x = false
                                latestSetTempSpeed(speedBeforeHold)
                            }
                        }
                    }
                )
            }
            .then(
                if (isFullscreen && !isInPipMode && !isTouchLocked) {
                    Modifier.pointerInput(isFullscreen) {
                        var startX = 0f
                        detectDragGestures(
                            onDragStart = { offset ->
                                if (isHolding3x) return@detectDragGestures
                                startX = offset.x
                                activeSwipeType = FullscreenSwipeType.NONE
                                swipeAccumX = 0f
                                swipeAccumY = 0f
                                swipeStartPosMs = latestPositionMs
                                swipeTargetPosMs = latestPositionMs
                                swipeDeltaSec = 0

                                val activity = context.findActivity()
                                val currentBright = activity?.window?.attributes?.screenBrightness ?: -1f
                                swipeStartBrightness = if (currentBright in 0f..1f) currentBright else 0.5f
                                swipeDisplayBrightness = swipeStartBrightness

                                val audioMgr = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                val maxVol = (audioMgr?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
                                val curVol = audioMgr?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVol / 2)
                                swipeStartVolumeFraction = (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
                                swipeDisplayVolume = swipeStartVolumeFraction
                            },
                            onDrag = { change, dragAmount ->
                                if (isHolding3x) return@detectDragGestures
                                change.consume()
                                swipeAccumX += dragAmount.x
                                swipeAccumY += dragAmount.y

                                // Khóa trục cử chỉ ngay khi bắt đầu vuốt (giống UC Browser)
                                if (activeSwipeType == FullscreenSwipeType.NONE) {
                                    if (abs(swipeAccumX) > 12f || abs(swipeAccumY) > 12f) {
                                        controlsVisible = false
                                        activeSwipeType = if (abs(swipeAccumX) >= abs(swipeAccumY)) {
                                            FullscreenSwipeType.SEEK
                                        } else if (startX < size.width / 2f) {
                                            FullscreenSwipeType.BRIGHTNESS
                                        } else {
                                            FullscreenSwipeType.VOLUME
                                        }
                                        swipeHudType = activeSwipeType
                                        swipeHudVisible = true
                                    }
                                }

                                when (activeSwipeType) {
                                    FullscreenSwipeType.SEEK -> {
                                        val widthPx = size.width.coerceAtLeast(1).toFloat()
                                        // Kéo hết chiều ngang màn hình tương đương 120 giây (cực dễ canh từng giây)
                                        val deltaSec = ((swipeAccumX / widthPx) * 120f).roundToInt()
                                        val dur = latestDurationMs
                                        val rawTarget = swipeStartPosMs + deltaSec * 1000L
                                        val clampedTarget = if (dur > 0L) {
                                            rawTarget.coerceIn(0L, dur)
                                        } else {
                                            rawTarget.coerceAtLeast(0L)
                                        }
                                        swipeTargetPosMs = clampedTarget
                                        swipeDeltaSec = ((clampedTarget - swipeStartPosMs) / 1000L).toInt()
                                    }

                                    FullscreenSwipeType.BRIGHTNESS -> {
                                        val heightPx = (size.height.coerceAtLeast(1) * 0.72f)
                                        val deltaFraction = -swipeAccumY / heightPx
                                        val newBright = (swipeStartBrightness + deltaFraction).coerceIn(0.01f, 1.0f)
                                        swipeDisplayBrightness = newBright
                                        val activity = context.findActivity()
                                        activity?.window?.let { win ->
                                            val lp = win.attributes
                                            lp.screenBrightness = newBright
                                            win.attributes = lp
                                        }
                                    }

                                    FullscreenSwipeType.VOLUME -> {
                                        val heightPx = (size.height.coerceAtLeast(1) * 0.72f)
                                        val deltaFraction = -swipeAccumY / heightPx
                                        val newVolFraction = (swipeStartVolumeFraction + deltaFraction).coerceIn(0f, 1f)
                                        swipeDisplayVolume = newVolFraction
                                        val audioMgr = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                        if (audioMgr != null) {
                                            val maxVol = audioMgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                            val targetVol = (newVolFraction * maxVol).roundToInt().coerceIn(0, maxVol)
                                            audioMgr.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                        }
                                    }

                                    FullscreenSwipeType.NONE -> Unit
                                }
                            },
                            onDragEnd = {
                                if (activeSwipeType == FullscreenSwipeType.SEEK) {
                                    latestOnSeekTo(swipeTargetPosMs)
                                }
                                activeSwipeType = FullscreenSwipeType.NONE
                            },
                            onDragCancel = {
                                activeSwipeType = FullscreenSwipeType.NONE
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        // ExoPlayer Video Surface
        if (!playbackState.isAudioOnly) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        keepScreenOn = true
                        subtitleView?.setStyle(
                            CaptionStyleCompat(
                                android.graphics.Color.WHITE,
                                android.graphics.Color.argb(185, 0, 0, 0),
                                android.graphics.Color.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                                android.graphics.Color.BLACK,
                                null
                            )
                        )
                        this.player = player
                    }
                },
                update = { view ->
                    if (view.player != player) {
                        view.player = player
                    }
                    view.keepScreenOn = playbackState.isPlaying
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Audio-Only Fast Mode preview with live deep-buffer indicator
            val bufferedAheadSec = ((playbackState.bufferedPositionMs - playbackState.currentPositionMs) / 1000L)
                .coerceAtLeast(0L)
            Box(modifier = Modifier.fillMaxSize()) {
                val thumb = playbackState.currentVideo?.thumbnailUrl.orEmpty()
                if (thumb.isNotBlank()) {
                    AsyncImage(
                        model = thumb,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        alpha = 0.34f
                    )
                }
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = null,
                        tint = VancedColors.Red,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Chế độ Nghe Audio Siêu Tốc",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (bufferedAheadSec > 0) {
                            "Đã tải trước: +${FormatUtils.formatDuration(bufferedAheadSec)} · Sẵn sàng tắt màn hình"
                        } else {
                            "Đang tải trước 5–10 phút · Sẵn sàng tắt màn hình"
                        },
                        color = Color(0xFF4ADE80),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = Color.Black.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.clickable(onClick = onToggleAudioVideo)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Chuyển sang Xem Video",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Buffering spinner
        if (playbackState.isBuffering && !isInPipMode) {
            CircularProgressIndicator(
                color = VancedColors.Red,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(38.dp)
            )
        }

        // Hold-to-3x pill indicator at top center (giống Facebook / YouTube)
        AnimatedVisibility(
            visible = isHolding3x && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, VancedColors.Red)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = null,
                        tint = VancedColors.Red,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tốc độ 3x",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // UC Browser-style Fullscreen Swipe HUD (Seek / Brightness / Volume)
        AnimatedVisibility(
            visible = swipeHudVisible && isFullscreen && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.80f),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f))
            ) {
                when (swipeHudType) {
                    FullscreenSwipeType.SEEK -> {
                        val sign = if (swipeDeltaSec >= 0) "+" else "-"
                        val absSec = abs(swipeDeltaSec)
                        val deltaLabel = "${sign}${FormatUtils.formatDuration(absSec.toLong())}"
                        val targetFraction = if (playbackState.durationMs > 0L) {
                            (swipeTargetPosMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        Column(
                            modifier = Modifier
                                .width(210.dp)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${FormatUtils.formatDurationMs(swipeTargetPosMs)} / ${FormatUtils.formatDurationMs(playbackState.durationMs)}",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = deltaLabel,
                                color = if (swipeDeltaSec >= 0) Color(0xFF4ADE80) else Color(0xFFF87171),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(targetFraction)
                                        .height(4.dp)
                                        .background(VancedColors.Red)
                                )
                            }
                        }
                    }

                    FullscreenSwipeType.BRIGHTNESS -> {
                        val pct = (swipeDisplayBrightness * 100f).roundToInt().coerceIn(1, 100)
                        Column(
                            modifier = Modifier
                                .width(170.dp)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Brightness6,
                                contentDescription = null,
                                tint = Color(0xFFFACC15),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Độ sáng $pct%",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.White.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(swipeDisplayBrightness.coerceIn(0f, 1f))
                                        .height(5.dp)
                                        .background(Color(0xFFFACC15))
                                )
                            }
                        }
                    }

                    FullscreenSwipeType.VOLUME -> {
                        val pct = (swipeDisplayVolume * 100f).roundToInt().coerceIn(0, 100)
                        Column(
                            modifier = Modifier
                                .width(170.dp)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (pct == 0) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Âm lượng $pct%",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.White.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(swipeDisplayVolume.coerceIn(0f, 1f))
                                        .height(5.dp)
                                        .background(VancedColors.Red)
                                )
                            }
                        }
                    }

                    FullscreenSwipeType.NONE -> Unit
                }
            }
        }

        // Double-tap seek indicator
        AnimatedVisibility(
            visible = doubleTapIndicator != null && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = doubleTapIndicator.orEmpty(),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Nút mở khóa cảm ứng khi đang bật Khóa màn hình (Screen Lock) ở chế độ Toàn màn hình
        AnimatedVisibility(
            visible = isTouchLocked && showUnlockPill && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Black.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                modifier = Modifier.clickable {
                    isTouchLocked = false
                    showUnlockPill = false
                    controlsVisible = true
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.LockOpen, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Chạm để mở khóa màn hình", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Controls Overlay (hidden in PiP mode or when touch locked)
        AnimatedVisibility(
            visible = controlsVisible && !isInPipMode && !isTouchLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.65f),
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.75f)
                            )
                        )
                    )
            ) {
                // Top Row: Minimize + Quality/Speed Settings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            if (isFullscreen) onToggleFullscreen() else onMinimize()
                        }) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Thu nhỏ",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        if (sleepTimerState.isActive) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.8.dp, VancedColors.Red)
                            ) {
                                Text(
                                    text = if (sleepTimerState.stopAtEndOfVideo) {
                                        "🌙 Hết bài"
                                    } else {
                                        "🌙 ${FormatUtils.formatDurationMs(sleepTimerState.remainingMs)}"
                                    },
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Nút Khóa cảm ứng chống bấm nhầm khi xem Toàn màn hình (giống Vanced)
                        if (isFullscreen) {
                            IconButton(
                                onClick = {
                                    isTouchLocked = true
                                    controlsVisible = false
                                    showUnlockPill = true
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Khóa màn hình cảm ứng",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        // Nút bật/chọn phụ đề CC
                        if (playbackState.currentVideo?.subtitles?.isNotEmpty() == true) {
                            IconButton(
                                onClick = onOpenSubtitleSheet,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ClosedCaption,
                                    contentDescription = "Phụ đề",
                                    tint = if (playbackState.activeSubtitle != null) VancedColors.Red else Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        val badge = playbackState.activeStreamOption?.let {
                            if (it.isAudioOnly) "Âm thanh" else it.label
                        } ?: "Auto"
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .clickable(onClick = onOpenQualitySheet)
                                .padding(end = 4.dp)
                        ) {
                            Text(
                                text = "$badge · ${playbackState.playbackSpeed}x",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(onClick = onOpenQualitySheet) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Chất lượng & Tốc độ",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Center Row: -Xs | Play/Pause | +Xs
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSeekBySeconds(-settings.seekStepSeconds) }
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastRewind,
                            contentDescription = "Tua lùi",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "-${settings.seekStepSeconds}s",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Phát/Tạm dừng",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSeekBySeconds(settings.seekStepSeconds) }
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = "Tua tiến",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "+${settings.seekStepSeconds}s",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Bottom Row: Time + YouTube Red Scrubber + Fullscreen
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    var isDragging by remember { mutableStateOf(false) }
                    var sliderPos by remember { mutableFloatStateOf(0f) }

                    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
                    val displayFraction = if (isDragging) {
                        sliderPos
                    } else {
                        (playbackState.currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    }
                    val bufferedFraction = (playbackState.bufferedPositionMs.toFloat() / durationMs.toFloat())
                        .coerceIn(0f, 1f)
                    val bufferedAheadSec = ((playbackState.bufferedPositionMs - playbackState.currentPositionMs) / 1000L)
                        .coerceAtLeast(0L)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${FormatUtils.formatDurationMs((displayFraction * durationMs).toLong())} / ${FormatUtils.formatDurationMs(playbackState.durationMs)}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            if (bufferedAheadSec >= 5) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Đệm +${FormatUtils.formatDuration(bufferedAheadSec)}",
                                    color = Color(0xFF4ADE80),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = "Toàn màn hình",
                                tint = Color.White
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        // Vệt đệm tải trước (Buffered bar) chuẩn YouTube
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(bufferedFraction)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.55f))
                        )
                        // Vệt SponsorBlock (xanh lá = tài trợ, vàng = tự quảng bá/intro)
                        if (settings.sponsorBlockEnabled && sponsorSegments.isNotEmpty() && durationMs > 1_000L) {
                            androidx.compose.foundation.Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                            ) {
                                sponsorSegments.forEach { seg ->
                                    val startX = (seg.startMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) * size.width
                                    val endX = (seg.endMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) * size.width
                                    val segColor = if (seg.category == "sponsor") Color(0xFF22C55E) else Color(0xFFFACC15)
                                    drawRect(
                                        color = segColor,
                                        topLeft = androidx.compose.ui.geometry.Offset(startX, 0f),
                                        size = androidx.compose.ui.geometry.Size((endX - startX).coerceAtLeast(4f), size.height)
                                    )
                                }
                            }
                        }
                        Slider(
                            value = displayFraction,
                            onValueChange = { frac ->
                                isDragging = true
                                sliderPos = frac
                            },
                            onValueChangeFinished = {
                                isDragging = false
                                onSeekTo((sliderPos * durationMs).toLong())
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = VancedColors.Red,
                                activeTrackColor = VancedColors.Red,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VancedPlayerScreen(
    player: Player?,
    playbackState: PlaybackUiState,
    settings: UserSettings,
    sleepTimerState: SleepTimerState,
    sponsorSegments: List<SponsorSegment>,
    playQueue: List<VideoItem>,
    hasPreviousTrack: Boolean,
    activePlaylistTitle: String?,
    activeDownloads: Map<String, DownloadTaskState>,
    isLoadingVideo: Boolean,
    videoError: String?,
    isFullscreen: Boolean,
    isInPipMode: Boolean,
    isSubscribed: Boolean,
    commentsPage: CommentsPage?,
    isLoadingComments: Boolean,
    dislikeCount: Long,
    playlists: List<SavedPlaylist>,
    videoProgressMap: Map<String, Long>,
    onMinimize: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleAudioVideo: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBySeconds: (Int) -> Unit,
    onAdjustSeekStep: (Int) -> Unit,
    onSetSeekStep: (Int) -> Unit,
    onSetHeadsetMode: (HeadsetMode) -> Unit,
    onSwitchQuality: (VideoStreamOption) -> Unit,
    onSelectSubtitle: (SubtitleOption?) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetTemporarySpeed: (Float) -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onSetVolumeBoost: (Int) -> Unit,
    onSetSkipSilence: (Boolean) -> Unit,
    onSetSponsorBlock: (Boolean) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    onSetRepeatOne: (Boolean) -> Unit,
    onDownloadCurrent: (Boolean) -> Unit,
    onAddToQueue: (VideoItem) -> Unit,
    onRemoveFromQueue: (String) -> Unit,
    onPlayFromQueue: (Int) -> Unit,
    onPlayPreviousTrack: () -> Unit,
    onPlayNextTrack: () -> Unit,
    onClearQueue: () -> Unit,
    onOpenChannel: (url: String, name: String, avatar: String) -> Unit,
    onToggleSubscribe: () -> Unit,
    onToggleVideoInPlaylist: (String, VideoItem) -> Unit,
    onOpenRelatedVideo: (String) -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current

    var showDescriptionSheet by remember { mutableStateOf(false) }
    var showCommentsSheet by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showPlaylistSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showAudioBoostSheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showDownloadSheet by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showSeekPanel by remember { mutableStateOf(true) }

    // Nếu đang ở chế độ Fullscreen hoặc Picture-in-Picture -> chỉ hiển thị khung video sạch đẹp
    if (isFullscreen || isInPipMode) {
        VideoSurfaceBox(
            player = player,
            playbackState = playbackState,
            settings = settings,
            sleepTimerState = sleepTimerState,
            sponsorSegments = sponsorSegments,
            isFullscreen = isFullscreen,
            isInPipMode = isInPipMode,
            onMinimize = onMinimize,
            onToggleFullscreen = onToggleFullscreen,
            onTogglePlayPause = onTogglePlayPause,
            onSeekTo = onSeekTo,
            onSeekBySeconds = onSeekBySeconds,
            onSetTemporarySpeed = onSetTemporarySpeed,
            onToggleAudioVideo = onToggleAudioVideo,
            onOpenSubtitleSheet = { showSubtitleSheet = true },
            onOpenQualitySheet = { showQualitySheet = true },
            modifier = Modifier.fillMaxSize()
        )
        if (showQualitySheet && playbackState.currentVideo != null) {
            QualityAndSpeedSheet(
                details = playbackState.currentVideo,
                activeOption = playbackState.activeStreamOption,
                currentSpeed = playbackState.playbackSpeed,
                onSelectOption = {
                    onSwitchQuality(it)
                    showQualitySheet = false
                },
                onSelectSpeed = onSetPlaybackSpeed,
                onDismiss = { showQualitySheet = false }
            )
        }
        if (showSubtitleSheet && playbackState.currentVideo != null) {
            SubtitlePickerSheet(
                subtitles = playbackState.currentVideo.subtitles,
                activeSubtitle = playbackState.activeSubtitle,
                onSelect = onSelectSubtitle,
                onDismiss = { showSubtitleSheet = false }
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VancedColors.Black)
    ) {
        // 1. Sticky 16:9 Video Player Top
        VideoSurfaceBox(
            player = player,
            playbackState = playbackState,
            settings = settings,
            sleepTimerState = sleepTimerState,
            sponsorSegments = sponsorSegments,
            isFullscreen = false,
            isInPipMode = false,
            onMinimize = onMinimize,
            onToggleFullscreen = onToggleFullscreen,
            onTogglePlayPause = onTogglePlayPause,
            onSeekTo = onSeekTo,
            onSeekBySeconds = onSeekBySeconds,
            onSetTemporarySpeed = onSetTemporarySpeed,
            onToggleAudioVideo = onToggleAudioVideo,
            onOpenSubtitleSheet = { showSubtitleSheet = true },
            onOpenQualitySheet = { showQualitySheet = true },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        )

        // 2. Scrollable Vanced Info + Controls + Comments + Related Videos (0% Ads)
        if (isLoadingVideo && playbackState.currentVideo == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = VancedColors.Red)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Đang trích xuất video không quảng cáo...",
                        color = VancedColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else if (videoError != null && playbackState.currentVideo == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = videoError,
                        color = VancedColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(onClick = onRetry) {
                        Text("Thử lại", color = VancedColors.Red, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            val details = playbackState.currentVideo ?: return@Column

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // Title + Views + Like/Dislike (giống hệt ảnh mẫu Vanced)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDescriptionSheet = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = details.title,
                                color = VancedColors.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 24.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Xem mô tả",
                                tint = VancedColors.TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val statsText = buildList {
                                val v = FormatUtils.formatViewsVi(details.viewCount)
                                if (v.isNotBlank()) add(v)
                                if (details.uploadDateText.isNotBlank()) add(details.uploadDateText)
                            }.joinToString(" · ")

                            Text(
                                text = statsText,
                                color = VancedColors.TextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ThumbUpOffAlt,
                                        contentDescription = "Thích",
                                        tint = VancedColors.TextPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    if (details.likeCount >= 0) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = FormatUtils.formatCountVi(details.likeCount),
                                            color = VancedColors.TextPrimary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ThumbDownOffAlt,
                                        contentDescription = "Không thích",
                                        tint = VancedColors.TextPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    if (settings.showDislikeCount && dislikeCount >= 0L) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = FormatUtils.formatCountVi(dislikeCount),
                                            color = VancedColors.TextSecondary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Hiện tên Chương đang nghe (nếu video có mục lục Chapters)
                        if (details.chapters.isNotEmpty()) {
                            val curSec = (playbackState.currentPositionMs / 1000L).toInt()
                            val curChap = details.chapters.lastOrNull { it.startSeconds <= curSec }
                                ?: details.chapters.first()
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(VancedColors.Card)
                                    .clickable { showChaptersSheet = true }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ListAlt,
                                    contentDescription = null,
                                    tint = VancedColors.Red,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "${FormatUtils.formatDuration(curChap.startSeconds.toLong())} · ${curChap.title}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }
                }

                // 5-button Vanced Action Row (tiếng Việt như ảnh mẫu)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top
                    ) {
                        VancedActionButton(
                            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                            label = "Danh sách\nphát",
                            onClick = { showPlaylistSheet = true },
                            modifier = Modifier.weight(1f)
                        )
                        VancedActionButton(
                            icon = if (playbackState.isAudioOnly) Icons.Default.Videocam else Icons.Default.Headphones,
                            label = if (playbackState.isAudioOnly) "Xem Video" else "Chỉ Audio",
                            highlighted = playbackState.isAudioOnly,
                            onClick = onToggleAudioVideo,
                            modifier = Modifier.weight(1f)
                        )
                        VancedActionButton(
                            icon = Icons.Default.Tune,
                            label = "Tua +${settings.seekStepSeconds}s",
                            highlighted = showSeekPanel,
                            onClick = { showSeekPanel = !showSeekPanel },
                            modifier = Modifier.weight(1f)
                        )
                        VancedActionButton(
                            icon = Icons.Default.PictureInPictureAlt,
                            label = "Cửa sổ bật\nlên",
                            onClick = onEnterPip,
                            modifier = Modifier.weight(1f)
                        )
                        VancedActionButton(
                            icon = Icons.Default.Share,
                            label = "Chia sẻ",
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, details.title)
                                    putExtra(Intent.EXTRA_TEXT, details.url)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Chia sẻ video"))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Dải chip tiện ích v2.0 cuộn ngang (Tải Offline · Hẹn giờ · Tăng âm · Hàng đợi · Lặp · CC)
                item {
                    val dlState = activeDownloads.values.firstOrNull { it.videoId == details.videoId }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!details.isOffline && !details.isLive) {
                            ToolPillChip(
                                icon = Icons.Default.Download,
                                label = if (dlState != null) {
                                    "Đang tải ${(dlState.progress * 100).roundToInt()}%"
                                } else {
                                    "Tải Offline"
                                },
                                active = dlState != null,
                                onClick = { showDownloadSheet = true }
                            )
                        }
                        ToolPillChip(
                            icon = Icons.Default.Bedtime,
                            label = when {
                                sleepTimerState.stopAtEndOfVideo -> "Ngủ: Hết bài"
                                sleepTimerState.isActive -> "Ngủ: ${FormatUtils.formatDurationMs(sleepTimerState.remainingMs)}"
                                else -> "Hẹn giờ ngủ"
                            },
                            active = sleepTimerState.isActive,
                            onClick = { showSleepTimerSheet = true }
                        )
                        ToolPillChip(
                            icon = Icons.Default.GraphicEq,
                            label = when {
                                settings.volumeBoostPercent > 0 && settings.skipSilenceEnabled ->
                                    "Boost +${settings.volumeBoostPercent}% · Cắt lặng"
                                settings.volumeBoostPercent > 0 ->
                                    "Tăng âm +${settings.volumeBoostPercent}%"
                                settings.skipSilenceEnabled -> "Cắt khoảng lặng"
                                else -> "Âm thanh"
                            },
                            active = settings.volumeBoostPercent > 0 || settings.skipSilenceEnabled,
                            onClick = { showAudioBoostSheet = true }
                        )
                        ToolPillChip(
                            icon = Icons.AutoMirrored.Filled.QueueMusic,
                            label = if (playQueue.isNotEmpty()) "Hàng đợi (${playQueue.size})" else "Hàng đợi",
                            active = playQueue.isNotEmpty(),
                            onClick = { showQueueSheet = true }
                        )
                        ToolPillChip(
                            icon = Icons.Default.RepeatOne,
                            label = if (settings.repeatOne) "Đang lặp 1 bài" else "Lặp lại",
                            active = settings.repeatOne,
                            onClick = { onSetRepeatOne(!settings.repeatOne) }
                        )
                        if (details.chapters.isNotEmpty()) {
                            ToolPillChip(
                                icon = Icons.AutoMirrored.Filled.ListAlt,
                                label = "Chương (${details.chapters.size})",
                                active = false,
                                onClick = { showChaptersSheet = true }
                            )
                        }
                        if (details.subtitles.isNotEmpty()) {
                            ToolPillChip(
                                icon = Icons.Default.ClosedCaption,
                                label = playbackState.activeSubtitle?.languageCode?.uppercase() ?: "Phụ đề",
                                active = playbackState.activeSubtitle != null,
                                onClick = { showSubtitleSheet = true }
                            )
                        }
                    }
                }

                // Thanh điều khiển Danh sách phát đang phát (Bài trước / Mở Hàng đợi / Bài tiếp)
                if (playQueue.isNotEmpty() || hasPreviousTrack || !activePlaylistTitle.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VancedColors.Card,
                            border = BorderStroke(0.8.dp, VancedColors.Red.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .clickable { showQueueSheet = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = null,
                                    tint = VancedColors.Red,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activePlaylistTitle?.ifBlank { null } ?: "Hàng đợi phát",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val nextTitle = playQueue.firstOrNull()?.title
                                    Text(
                                        text = if (!nextTitle.isNullOrBlank()) {
                                            "Tiếp (${playQueue.size}): $nextTitle"
                                        } else {
                                            "Đang ở bài cuối danh sách"
                                        },
                                        color = VancedColors.TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = onPlayPreviousTrack,
                                    enabled = hasPreviousTrack,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipPrevious,
                                        contentDescription = "Bài trước",
                                        tint = if (hasPreviousTrack) Color.White else VancedColors.TextMuted
                                    )
                                }
                                IconButton(
                                    onClick = onPlayNextTrack,
                                    enabled = playQueue.isNotEmpty() || settings.autoPlayNext,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = "Bài tiếp theo",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Seek Step & 1-Button Bluetooth Headset Control Panel
                if (showSeekPanel) {
                    item {
                        HeadsetQuickControlCard(
                            settings = settings,
                            onSeekBackward = { onSeekBySeconds(-settings.seekStepSeconds) },
                            onSeekForward = { onSeekBySeconds(settings.seekStepSeconds) },
                            onAdjustStep = onAdjustSeekStep,
                            onSetStep = onSetSeekStep,
                            onSetMode = onSetHeadsetMode
                        )
                    }
                }

                // Channel Row with thin top/bottom dividers (giống ảnh mẫu Vanced)
                item {
                    HorizontalDivider(color = VancedColors.Divider, thickness = 0.8.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = details.uploaderUrl.isNotBlank()) {
                                onOpenChannel(
                                    details.uploaderUrl,
                                    details.uploaderName,
                                    details.uploaderAvatarUrl
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelAvatar(
                            avatarUrl = details.uploaderAvatarUrl,
                            name = details.uploaderName,
                            sizeDp = 38
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = details.uploaderName,
                                color = VancedColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subText = FormatUtils.formatSubscribersVi(details.subscriberCount)
                            if (subText.isNotBlank()) {
                                Text(
                                    text = subText,
                                    color = VancedColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        TextButton(onClick = onToggleSubscribe) {
                            Text(
                                text = if (isSubscribed) "ĐÃ ĐĂNG KÝ" else "ĐĂNG KÝ",
                                color = if (isSubscribed) VancedColors.TextSecondary else VancedColors.Red,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    HorizontalDivider(color = VancedColors.Divider, thickness = 0.8.dp)
                }

                // Comments Preview Box (giống hệt ảnh mẫu Vanced)
                item {
                    CommentsPreviewCard(
                        commentsPage = commentsPage,
                        isLoading = isLoadingComments,
                        onClick = { showCommentsSheet = true }
                    )
                    HorizontalDivider(color = VancedColors.Divider, thickness = 0.8.dp)
                }

                // Related Videos Header (100% sạch, không có banner quảng cáo Lazada!)
                if (details.relatedVideos.isNotEmpty()) {
                    item {
                        Text(
                            text = "Video tiếp theo",
                            color = VancedColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    items(details.relatedVideos, key = { it.url }) { rel ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactVideoRow(
                                video = rel,
                                watchedFraction = computeWatchedFraction(rel, videoProgressMap),
                                onClick = { onOpenRelatedVideo(rel.url) },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onAddToQueue(rel) },
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = "Thêm vào hàng đợi",
                                    tint = VancedColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheets
    val currentDetails = playbackState.currentVideo
    if (showDescriptionSheet && currentDetails != null) {
        ModalBottomSheet(
            onDismissRequest = { showDescriptionSheet = false },
            containerColor = VancedColors.Surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                item {
                    Text(
                        text = "Nội dung mô tả",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = currentDetails.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = VancedColors.Divider)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = currentDetails.description.ifBlank { "Không có mô tả." },
                        color = VancedColors.TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        }
    }

    if (showCommentsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCommentsSheet = false },
            containerColor = VancedColors.Surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            CommentsSheetContent(commentsPage = commentsPage, isLoading = isLoadingComments)
        }
    }

    if (showQualitySheet && currentDetails != null) {
        QualityAndSpeedSheet(
            details = currentDetails,
            activeOption = playbackState.activeStreamOption,
            currentSpeed = playbackState.playbackSpeed,
            onSelectOption = {
                onSwitchQuality(it)
                showQualitySheet = false
            },
            onSelectSpeed = onSetPlaybackSpeed,
            onDismiss = { showQualitySheet = false }
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerSheet(
            timerState = sleepTimerState,
            onSelectMinutes = onSetSleepTimerMinutes,
            onDismiss = { showSleepTimerSheet = false }
        )
    }

    if (showAudioBoostSheet) {
        AudioEnhancementSheet(
            settings = settings,
            sponsorCount = sponsorSegments.size,
            onSetVolumeBoost = onSetVolumeBoost,
            onSetSkipSilence = onSetSkipSilence,
            onSetSponsorBlock = onSetSponsorBlock,
            onDismiss = { showAudioBoostSheet = false }
        )
    }

    if (showSubtitleSheet && currentDetails != null) {
        SubtitlePickerSheet(
            subtitles = currentDetails.subtitles,
            activeSubtitle = playbackState.activeSubtitle,
            onSelect = onSelectSubtitle,
            onDismiss = { showSubtitleSheet = false }
        )
    }

    if (showQueueSheet) {
        QueueBottomSheet(
            queue = playQueue,
            autoPlayNext = settings.autoPlayNext,
            onToggleAutoPlay = onSetAutoPlayNext,
            onPlayAtIndex = onPlayFromQueue,
            onRemoveUrl = onRemoveFromQueue,
            onClearQueue = onClearQueue,
            onDismiss = { showQueueSheet = false }
        )
    }

    if (showDownloadSheet && currentDetails != null) {
        OfflineDownloadSheet(
            details = currentDetails,
            onDownloadAudio = { onDownloadCurrent(true) },
            onDownloadVideo = { onDownloadCurrent(false) },
            onDismiss = { showDownloadSheet = false }
        )
    }

    if (showChaptersSheet && currentDetails != null && currentDetails.chapters.isNotEmpty()) {
        ChaptersBottomSheet(
            chapters = currentDetails.chapters,
            currentPositionMs = playbackState.currentPositionMs,
            onSelectChapter = { ch -> onSeekTo(ch.startSeconds * 1000L) },
            onDismiss = { showChaptersSheet = false }
        )
    }

    if (showPlaylistSheet && currentDetails != null) {
        val currentAsItem = VideoItem(
            url = currentDetails.url,
            title = currentDetails.title,
            uploaderName = currentDetails.uploaderName,
            uploaderUrl = currentDetails.uploaderUrl,
            uploaderAvatarUrl = currentDetails.uploaderAvatarUrl,
            thumbnailUrl = currentDetails.thumbnailUrl,
            durationSeconds = currentDetails.durationSeconds,
            viewCount = currentDetails.viewCount,
            uploadDateText = currentDetails.uploadDateText,
            isLive = currentDetails.isLive
        )
        ModalBottomSheet(
            onDismissRequest = { showPlaylistSheet = false },
            containerColor = VancedColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Lưu vào danh sách phát",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                playlists.forEach { pl ->
                    val exists = pl.videos.any { it.url == currentDetails.url }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleVideoInPlaylist(pl.id, currentAsItem) }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = pl.name,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${pl.videos.size} video",
                                color = VancedColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Icon(
                            imageVector = if (exists) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = null,
                            tint = if (exists) VancedColors.Red else VancedColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolPillChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (active) VancedColors.Red.copy(alpha = 0.22f) else VancedColors.Card,
        border = BorderStroke(0.8.dp, if (active) VancedColors.Red else VancedColors.Divider),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) VancedColors.Red else Color.White,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun VancedActionButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) VancedColors.Red else VancedColors.TextPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            color = if (highlighted) VancedColors.Red else VancedColors.TextPrimary,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun HeadsetQuickControlCard(
    settings: UserSettings,
    onSeekBackward: () -> Unit,
    onSeekForward: () -> Unit,
    onAdjustStep: (Int) -> Unit,
    onSetStep: (Int) -> Unit,
    onSetMode: (HeadsetMode) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(VancedColors.Card)
            .border(0.8.dp, VancedColors.Divider, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        // Row 1: Step adjust -5s | 20s | +5s & Instant Seek test
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = null,
                    tint = VancedColors.Red,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Tai nghe 1 nút · Tua ±${settings.seekStepSeconds}s",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StepCircleBtn(icon = Icons.Default.Remove, contentDesc = "Giảm 5s") {
                    onAdjustStep(-5)
                }
                Text(
                    text = "${settings.seekStepSeconds}s",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                StepCircleBtn(icon = Icons.Default.Add, contentDesc = "Tăng 5s") {
                    onAdjustStep(+5)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Row 2: Quick preset chips (5s, 10s, 15s, 20s, 30s, 45s, 60s)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(5, 10, 15, 20, 30, 45, 60).forEach { sec ->
                val selected = settings.seekStepSeconds == sec
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) VancedColors.Red else VancedColors.Elevated,
                    modifier = Modifier.clickable { onSetStep(sec) }
                ) {
                    Text(
                        text = "${sec}s",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Row 3: 1-Button Mode Switch + Manual Quick Seek Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val singleSelected = settings.headsetMode == HeadsetMode.SINGLE_TAP_SEEK
            val multiSelected = settings.headsetMode == HeadsetMode.MULTI_TAP

            ModePill(
                text = "1 bấm = Tua +${settings.seekStepSeconds}s",
                selected = singleSelected,
                onClick = { onSetMode(HeadsetMode.SINGLE_TAP_SEEK) },
                modifier = Modifier.weight(1f)
            )
            ModePill(
                text = "2 bấm = Tua +${settings.seekStepSeconds}s",
                selected = multiSelected,
                onClick = { onSetMode(HeadsetMode.MULTI_TAP) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = VancedColors.Elevated,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onSeekBackward)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FastRewind,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tua -${settings.seekStepSeconds}s", color = Color.White, fontSize = 12.sp)
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = VancedColors.Elevated,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onSeekForward)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tua +${settings.seekStepSeconds}s", color = Color.White, fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepCircleBtn(icon: ImageVector, contentDesc: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(VancedColors.Elevated)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ModePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) VancedColors.Red.copy(alpha = 0.2f) else VancedColors.Elevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) VancedColors.Red else Color.Transparent
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else VancedColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun CommentsPreviewCard(
    commentsPage: CommentsPage?,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Bình luận",
                    color = VancedColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val count = commentsPage?.totalCount ?: 0
                if (count > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = FormatUtils.formatCountVi(count.toLong()),
                        color = VancedColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.UnfoldMore,
                contentDescription = "Mở bình luận",
                tint = VancedColors.TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            isLoading -> {
                Text(
                    text = "Đang tải bình luận...",
                    color = VancedColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
            commentsPage == null || commentsPage.items.isEmpty() -> {
                Text(
                    text = "Chưa có bình luận hoặc bình luận bị tắt.",
                    color = VancedColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
            else -> {
                val first = commentsPage.items.first()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChannelAvatar(
                        avatarUrl = first.authorAvatarUrl,
                        name = first.author,
                        sizeDp = 26
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = first.text,
                        color = VancedColors.TextPrimary,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentsSheetContent(
    commentsPage: CommentsPage?,
    isLoading: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Bình luận (${commentsPage?.totalCount ?: 0})",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = VancedColors.Divider)

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = VancedColors.Red)
            }
        } else if (commentsPage == null || commentsPage.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Không có bình luận nào.", color = VancedColors.TextSecondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                items(commentsPage.items) { comment ->
                    CommentRow(comment)
                }
            }
        }
    }
}

@Composable
private fun CommentRow(comment: CommentItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        ChannelAvatar(
            avatarUrl = comment.authorAvatarUrl,
            name = comment.author,
            sizeDp = 30
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = comment.author,
                    color = VancedColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (comment.uploadDateText.isNotBlank()) {
                    Text(
                        text = " · ${comment.uploadDateText}",
                        color = VancedColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = comment.text,
                color = VancedColors.TextPrimary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            if (comment.likeCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ThumbUpOffAlt,
                        contentDescription = null,
                        tint = VancedColors.TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = FormatUtils.formatCountVi(comment.likeCount.toLong()),
                        color = VancedColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QualityAndSpeedSheet(
    details: VideoDetails,
    activeOption: VideoStreamOption?,
    currentSpeed: Float,
    onSelectOption: (VideoStreamOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VancedColors.Surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Tốc độ phát",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f).forEach { spd ->
                    val selected = kotlin.math.abs(currentSpeed - spd) < 0.05f
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) VancedColors.Red else VancedColors.Elevated,
                        modifier = Modifier.clickable { onSelectSpeed(spd) }
                    ) {
                        Text(
                            text = "${spd}x",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = VancedColors.Divider)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Chất lượng video",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            details.streamOptions.forEach { opt ->
                val isSelected = activeOption?.label == opt.label
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectOption(opt) }
                        .padding(vertical = 11.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = opt.label,
                        color = if (isSelected) VancedColors.Red else Color.White,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = VancedColors.Red,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
