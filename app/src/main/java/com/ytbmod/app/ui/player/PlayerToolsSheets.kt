package com.ytbmod.app.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ytbmod.app.data.FormatUtils
import com.ytbmod.app.data.SubtitleOption
import com.ytbmod.app.data.UserSettings
import com.ytbmod.app.data.VideoChapter
import com.ytbmod.app.data.VideoDetails
import com.ytbmod.app.data.VideoItem
import com.ytbmod.app.player.SleepTimerState
import com.ytbmod.app.ui.theme.VancedColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    timerState: SleepTimerState,
    onSelectMinutes: (Int) -> Unit,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Bedtime, null, tint = VancedColors.Red, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Hẹn giờ tắt ngủ (Giảm âm êm 10s cuối)",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (timerState.isActive) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (timerState.stopAtEndOfVideo) {
                        "Đang hẹn: Dừng sau khi hết video hiện tại"
                    } else {
                        "Còn lại: ${FormatUtils.formatDurationMs(timerState.remainingMs)}"
                    },
                    color = Color(0xFF4ADE80),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            val options = listOf(
                10 to "10 phút",
                15 to "15 phút",
                30 to "30 phút",
                45 to "45 phút",
                60 to "60 phút",
                90 to "90 phút",
                -1 to "Hết video hiện tại",
                0 to "Tắt hẹn giờ"
            )

            options.forEach { (minutes, label) ->
                val isCancel = minutes == 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onSelectMinutes(minutes)
                            onDismiss()
                        }
                        .padding(vertical = 12.dp, horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        color = if (isCancel) VancedColors.Red else Color.White,
                        fontSize = 15.sp,
                        fontWeight = if (isCancel) FontWeight.Bold else FontWeight.Medium
                    )
                    if (minutes == -1 && timerState.stopAtEndOfVideo) {
                        Icon(Icons.Default.Check, null, tint = VancedColors.Red, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioEnhancementSheet(
    settings: UserSettings,
    sponsorCount: Int,
    onSetVolumeBoost: (Int) -> Unit,
    onSetSkipSilence: (Boolean) -> Unit,
    onSetSponsorBlock: (Boolean) -> Unit,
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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Âm thanh & Chặn quảng cáo tài trợ",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            // 1. Volume Boost slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = VancedColors.Red, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tăng âm lượng giọng nói (Boost)",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = if (settings.volumeBoostPercent == 0) "Tắt" else "+${settings.volumeBoostPercent}%",
                        color = if (settings.volumeBoostPercent > 0) VancedColors.Red else VancedColors.TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Khuếch đại rõ giọng nói cho video thu nhỏ tiếng khi đeo tai nghe ngoài đường.",
                    color = VancedColors.TextSecondary,
                    fontSize = 11.sp
                )
                Slider(
                    value = settings.volumeBoostPercent.toFloat(),
                    onValueChange = { onSetVolumeBoost((it / 5f).roundToInt() * 5) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = VancedColors.Red,
                        activeTrackColor = VancedColors.Red,
                        inactiveTrackColor = VancedColors.Elevated
                    )
                )
            }

            HorizontalDivider(color = VancedColors.Divider)

            // 2. Skip Silence
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.GraphicEq, null, tint = VancedColors.Red, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Bỏ qua khoảng lặng (Skip Silence)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Tự cắt các đoạn im lặng khi nghe podcast, tin tức, sách nói.",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
                Switch(
                    checked = settings.skipSilenceEnabled,
                    onCheckedChange = onSetSkipSilence,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VancedColors.Red)
                )
            }

            HorizontalDivider(color = VancedColors.Divider)

            // 3. SponsorBlock
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Shield, null, tint = Color(0xFF22C55E), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "SponsorBlock" + if (sponsorCount > 0) " ($sponsorCount đoạn)" else "",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Tự nhảy qua quảng cáo tài trợ, kêu gọi đăng ký và intro dài trong video.",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
                Switch(
                    checked = settings.sponsorBlockEnabled,
                    onCheckedChange = onSetSponsorBlock,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF22C55E))
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitlePickerSheet(
    subtitles: List<SubtitleOption>,
    activeSubtitle: SubtitleOption?,
    onSelect: (SubtitleOption?) -> Unit,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ClosedCaption, null, tint = VancedColors.Red, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Phụ đề (CC)",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Option: Off
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        onSelect(null)
                        onDismiss()
                    }
                    .padding(vertical = 11.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tắt phụ đề",
                    color = if (activeSubtitle == null) VancedColors.Red else Color.White,
                    fontSize = 15.sp,
                    fontWeight = if (activeSubtitle == null) FontWeight.Bold else FontWeight.Normal
                )
                if (activeSubtitle == null) {
                    Icon(Icons.Default.Check, null, tint = VancedColors.Red, modifier = Modifier.size(18.dp))
                }
            }

            if (subtitles.isEmpty()) {
                Text(
                    text = "Video này không có phụ đề khả dụng.",
                    color = VancedColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    itemsIndexed(subtitles) { _, sub ->
                        val selected = activeSubtitle?.url == sub.url
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onSelect(sub)
                                    onDismiss()
                                }
                                .padding(vertical = 11.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = sub.label,
                                color = if (selected) VancedColors.Red else Color.White,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                            if (selected) {
                                Icon(Icons.Default.Check, null, tint = VancedColors.Red, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    queue: List<VideoItem>,
    autoPlayNext: Boolean,
    onToggleAutoPlay: (Boolean) -> Unit,
    onPlayAtIndex: (Int) -> Unit,
    onRemoveUrl: (String) -> Unit,
    onClearQueue: () -> Unit,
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
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, null, tint = VancedColors.Red, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hàng đợi phát (${queue.size})",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (queue.isNotEmpty()) {
                    TextButton(onClick = onClearQueue) {
                        Text("Xóa hết", color = VancedColors.Red, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tự động phát bài tiếp theo (kể cả khi tắt màn hình)",
                    color = VancedColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = autoPlayNext,
                    onCheckedChange = onToggleAutoPlay,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VancedColors.Red)
                )
            }

            HorizontalDivider(color = VancedColors.Divider)

            if (queue.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Hàng đợi trống. Bấm \"+ Đợi\" ở danh sách Video tiếp theo để thêm bài!",
                        color = VancedColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    itemsIndexed(queue, key = { idx, it -> "${idx}_${it.url}" }) { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onPlayAtIndex(index)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}.",
                                color = VancedColors.Red,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.width(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.uploaderName,
                                    color = VancedColors.TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                            IconButton(onClick = { onRemoveUrl(item.url) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Close, "Xóa", tint = VancedColors.TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineDownloadSheet(
    details: VideoDetails,
    onDownloadAudio: () -> Unit,
    onDownloadVideo: () -> Unit,
    onDismiss: () -> Unit
) {
    val hasMuxedVideo = details.streamOptions.any { !it.isAudioOnly && it.audioUrl == null }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VancedColors.Surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Download, null, tint = VancedColors.Red, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Tải về máy nghe Offline (0% 4G)",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VancedColors.Card,
                border = BorderStroke(1.dp, VancedColors.Red),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onDownloadAudio()
                        onDismiss()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Headphones, null, tint = VancedColors.Red, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Tải Chỉ Audio (Khuyên dùng · Siêu nhẹ)",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Chỉ ~1 MB/phút, tải siêu nhanh qua Wi-Fi, nghe tắt màn hình & tua +20s không cần mạng.",
                            color = VancedColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (hasMuxedVideo) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VancedColors.Card,
                    border = BorderStroke(0.8.dp, VancedColors.Divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDownloadVideo()
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Videocam, null, tint = Color.White, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Tải Video (Có hình + tiếng)",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Xem lại đầy đủ hình ảnh kể cả khi bật chế độ máy bay.",
                                color = VancedColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChaptersBottomSheet(
    chapters: List<VideoChapter>,
    currentPositionMs: Long,
    onSelectChapter: (VideoChapter) -> Unit,
    onDismiss: () -> Unit
) {
    val curSec = (currentPositionMs / 1000L).toInt()
    val activeIdx = chapters.indexOfLast { it.startSeconds <= curSec }.coerceAtLeast(0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VancedColors.Surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.ListAlt, null, tint = VancedColors.Red, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Mục lục chương (${chapters.size})",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = VancedColors.Divider)

            LazyColumn(
                modifier = Modifier.height(340.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                itemsIndexed(chapters) { index, ch ->
                    val isCurrent = index == activeIdx
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isCurrent) VancedColors.Red.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable {
                                onSelectChapter(ch)
                                onDismiss()
                            }
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (isCurrent) VancedColors.Red else VancedColors.Elevated,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = FormatUtils.formatDuration(ch.startSeconds.toLong()),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = ch.title,
                            color = if (isCurrent) Color.White else VancedColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
