package com.ytbmod.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ytbmod.app.data.FormatUtils
import com.ytbmod.app.data.VideoItem
import com.ytbmod.app.data.YouTubeRepository
import com.ytbmod.app.player.PlaybackUiState
import com.ytbmod.app.ui.theme.VancedColors

fun computeWatchedFraction(video: VideoItem, progressMap: Map<String, Long>): Float {
    if (video.isLive || video.durationSeconds <= 0L) return 0f
    val vidId = YouTubeRepository.extractVideoId(video.url)
    val savedMs = progressMap[vidId] ?: return 0f
    if (savedMs < 5_000L) return 0f
    return (savedMs.toFloat() / (video.durationSeconds * 1000f)).coerceIn(0f, 1f)
}

@Composable
fun VancedVideoCard(
    video: VideoItem,
    onClick: () -> Unit,
    watchedFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(VancedColors.Black)
            .clickable(onClick = onClick)
            .padding(bottom = 14.dp)
    ) {
        // 16:9 Full-width thumbnail chuẩn YouTube Vanced
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(VancedColors.Card)
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            // Duration or LIVE badge
            val badgeText = when {
                video.isLive -> "TRỰC TIẾP"
                video.durationSeconds > 0 -> FormatUtils.formatDuration(video.durationSeconds)
                else -> ""
            }
            if (badgeText.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (video.isLive) VancedColors.LiveRed else Color.Black.copy(alpha = 0.82f)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (watchedFraction > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(watchedFraction)
                            .height(3.dp)
                            .background(VancedColors.Red)
                    )
                }
            }
        }

        // Metadata row (Channel avatar + Title + Subtitle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            ChannelAvatar(
                avatarUrl = video.uploaderAvatarUrl,
                name = video.uploaderName,
                sizeDp = 36
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    color = VancedColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                val metaParts = buildList {
                    if (video.uploaderName.isNotBlank()) add(video.uploaderName)
                    val views = FormatUtils.formatViewsVi(video.viewCount)
                    if (views.isNotBlank()) add(views)
                    if (video.uploadDateText.isNotBlank()) add(video.uploadDateText)
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    color = VancedColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CompactVideoRow(
    video: VideoItem,
    onClick: () -> Unit,
    watchedFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(152.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(VancedColors.Card)
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            val badgeText = when {
                video.isLive -> "TRỰC TIẾP"
                video.durationSeconds > 0 -> FormatUtils.formatDuration(video.durationSeconds)
                else -> ""
            }
            if (badgeText.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (video.isLive) VancedColors.LiveRed else Color.Black.copy(alpha = 0.85f)
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (watchedFraction > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(watchedFraction)
                            .height(3.dp)
                            .background(VancedColors.Red)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.title,
                color = VancedColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (video.uploaderName.isNotBlank()) {
                Text(
                    text = video.uploaderName,
                    color = VancedColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val meta = buildList {
                val views = FormatUtils.formatViewsVi(video.viewCount)
                if (views.isNotBlank()) add(views)
                if (video.uploadDateText.isNotBlank()) add(video.uploadDateText)
            }.joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    color = VancedColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ChannelAvatar(
    avatarUrl: String,
    name: String,
    sizeDp: Int = 38,
    modifier: Modifier = Modifier
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "Y"
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(0xFF334155)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (sizeDp * 0.42f).sp
        )
        if (avatarUrl.isNotBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackUiState,
    seekStepSeconds: Int,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekForward: () -> Unit,
    onClose: () -> Unit
) {
    val video = playbackState.currentVideo ?: return
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.currentPositionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VancedColors.Card)
            .clickable(onClick = onExpand)
    ) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp),
            color = VancedColors.Red,
            trackColor = VancedColors.Divider
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(78.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(VancedColors.Black)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    color = VancedColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = video.uploaderName + if (playbackState.isAudioOnly) " · Chỉ âm thanh" else "",
                    color = VancedColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Quick +Xs button on MiniPlayer
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(VancedColors.Elevated)
                    .clickable(onClick = onSeekForward)
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "+${seekStepSeconds}s",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Phát/Tạm dừng",
                    tint = Color.White
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Đóng",
                    tint = VancedColors.TextSecondary
                )
            }
        }
    }
}
