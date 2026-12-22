package com.ytbmod.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ytbmod.app.BuildConfig
import com.ytbmod.app.data.AppUpdateState
import com.ytbmod.app.data.HeadsetMode
import com.ytbmod.app.data.UserSettings
import com.ytbmod.app.player.HeadsetEventLog
import com.ytbmod.app.player.RemoteKeyBus
import com.ytbmod.app.player.RemoteLearnTarget
import com.ytbmod.app.ui.theme.VancedColors
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: UserSettings,
    headsetLogs: List<HeadsetEventLog>,
    remoteLearningTarget: RemoteLearnTarget,
    remoteLastSignal: String,
    mediaCacheMb: Float,
    appUpdateState: AppUpdateState,
    onCheckForUpdate: () -> Unit,
    onDownloadOrInstallUpdate: () -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onSetSeekStep: (Int) -> Unit,
    onAdjustSeekStep: (Int) -> Unit,
    onSetHeadsetMode: (HeadsetMode) -> Unit,
    onSetMultiTapWindowMs: (Long) -> Unit,
    onSetBeepOnSeek: (Boolean) -> Unit,
    onSetAudioFirstDefault: (Boolean) -> Unit,
    onSetDataSaver4G: (Boolean) -> Unit,
    onSetLowBitrateAudio4G: (Boolean) -> Unit,
    onSetSponsorBlock: (Boolean) -> Unit,
    onSetSkipSilence: (Boolean) -> Unit,
    onSetVolumeBoost: (Int) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    onStartLearningRemoteKey: (RemoteLearnTarget) -> Unit,
    onCancelLearningRemoteKey: () -> Unit,
    onClearRemoteKey: (RemoteLearnTarget) -> Unit,
    onSetRemoteVolumeSeekScreenOff: (Boolean) -> Unit,
    onSetRemoteOnlyExternalDevice: (Boolean) -> Unit,
    onSetRemoteScreenOffDoubleTap: (Boolean) -> Unit,
    onSetHideLiveStreamsOnHome: (Boolean) -> Unit,
    onSetHideSportsOnHome: (Boolean) -> Unit,
    onSetHideShortsOnHome: (Boolean) -> Unit,
    onSetShowDislikeCount: (Boolean) -> Unit,
    onClearMediaCache: () -> Unit,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current
    val connectedRemotes = RemoteKeyBus.getConnectedExternalRemoteNames(context)
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(VancedColors.Black),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = null,
                    tint = VancedColors.Red,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Cài đặt Tai nghe & Tua nhanh",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tối ưu cho tai nghe Bluetooth 1 nút khi tắt màn hình",
                        color = VancedColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // 00. In-App Updater (GitHub Auto-Update)
        item {
            SettingsCard(title = "Cập nhật AnhYTB trực tiếp trong app") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            tint = VancedColors.Red,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Phiên bản hiện tại: v${BuildConfig.VERSION_NAME}",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            val statusText = when (appUpdateState) {
                                is AppUpdateState.Idle -> "Bấm kiểm tra để cập nhật thẳng từ GitHub"
                                is AppUpdateState.Checking -> "Đang kiểm tra phiên bản mới..."
                                is AppUpdateState.UpToDate -> "Bạn đang dùng phiên bản mới nhất!"
                                is AppUpdateState.UpdateAvailable -> "Có bản mới v${appUpdateState.info.versionName}!"
                                is AppUpdateState.Downloading -> {
                                    val pct = (appUpdateState.progress * 100).roundToInt()
                                    val dlMb = appUpdateState.downloadedBytes / (1024f * 1024f)
                                    val totMb = if (appUpdateState.totalBytes > 0) appUpdateState.totalBytes / (1024f * 1024f) else 0f
                                    if (totMb > 0f) "Đang tải $pct% (%.1f / %.1f MB)...".format(dlMb, totMb)
                                    else "Đang tải $pct%..."
                                }
                                is AppUpdateState.ReadyToInstall -> "Đã tải xong v${appUpdateState.info.versionName} — sẵn sàng cài đè!"
                                is AppUpdateState.Error -> "Lỗi: ${appUpdateState.message}"
                            }
                            Text(
                                text = statusText,
                                color = when (appUpdateState) {
                                    is AppUpdateState.UpdateAvailable, is AppUpdateState.ReadyToInstall -> Color(0xFF4ADE80)
                                    is AppUpdateState.Error -> Color(0xFFF87171)
                                    else -> VancedColors.TextSecondary
                                },
                                fontSize = 12.sp
                            )
                        }
                    }

                    when (appUpdateState) {
                        is AppUpdateState.UpdateAvailable -> {
                            Surface(
                                color = VancedColors.Red,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.clickable(onClick = onDownloadOrInstallUpdate)
                            ) {
                                Text(
                                    text = "Cập nhật",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        is AppUpdateState.ReadyToInstall -> {
                            Surface(
                                color = Color(0xFF22C55E),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.clickable(onClick = onDownloadOrInstallUpdate)
                            ) {
                                Text(
                                    text = "Cài ngay",
                                    color = Color.Black,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        is AppUpdateState.Downloading -> {
                            TextButton(onClick = onCancelUpdateDownload) {
                                Text("Hủy", color = VancedColors.TextSecondary, fontWeight = FontWeight.Bold)
                            }
                        }
                        else -> {
                            TextButton(
                                onClick = onCheckForUpdate,
                                enabled = appUpdateState !is AppUpdateState.Checking
                            ) {
                                Text(
                                    text = if (appUpdateState is AppUpdateState.Checking) "Đang check..." else "Kiểm tra",
                                    color = VancedColors.Red,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (appUpdateState is AppUpdateState.UpdateAvailable && appUpdateState.info.changelog.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = appUpdateState.info.changelog,
                        color = VancedColors.TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black)
                            .padding(8.dp)
                    )
                }

                if (appUpdateState is AppUpdateState.Downloading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { appUpdateState.progress },
                        modifier = Modifier.fillMaxWidth().height(5.dp),
                        color = VancedColors.Red,
                        trackColor = VancedColors.Elevated
                    )
                }
            }
        }

        // 0. Audio-First Fast Playback & Deep Pre-Buffering (5-10 min)
        item {
            SettingsCard(title = "Nghe Audio Siêu Tốc & Tải Trước Sâu (5–10 phút)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = VancedColors.Red,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Mặc định mở bằng chế độ Chỉ Audio",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Mở phát chỉ ~0.5 giây, tự tải trước 5–10 phút để tua +${settings.seekStepSeconds}s liên tục không khựng. Vẫn chuyển sang Xem Video bằng 1 chạm.",
                                color = VancedColors.TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                    Switch(
                        checked = settings.audioFirstDefault,
                        onCheckedChange = onSetAudioFirstDefault,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = VancedColors.Red
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = VancedColors.Divider)
                Spacer(modifier = Modifier.height(8.dp))

                // Tự động tiết kiệm 4G
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tự động tiết kiệm 4G",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Wi-Fi đệm sâu 5–10 phút · 4G tự giảm đệm còn 2.5 phút (~2 MB) để tránh phí data khi đổi bài.",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.dataSaver4G,
                        onCheckedChange = onSetDataSaver4G,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = VancedColors.Red
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Audio siêu tiết kiệm trên 4G (~56kbps)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Audio siêu tiết kiệm trên 4G (~56kbps)",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Nghe tin tức, podcast 1 tiếng chỉ tốn ~25 MB (bằng 1/2 so với 128kbps).",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.lowBitrateAudio4G,
                        onCheckedChange = onSetLowBitrateAudio4G,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = VancedColors.Red
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = VancedColors.Divider)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bộ nhớ đệm đĩa: %.1f MB / 300 MB".format(mediaCacheMb),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Lưu đoạn audio đã tải để tua lùi tức thì và chống rớt mạng.",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    TextButton(onClick = onClearMediaCache) {
                        Text("Dọn cache", color = VancedColors.Red, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 0.3 Clean Home Feed Filters (Hide Live, Sports, Shorts + Return YouTube Dislike)
        item {
            SettingsCard(title = "Lọc Trang chủ sạch & Dành cho bạn") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ẩn đề xuất Livestream", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Không hiện các luồng phát trực tiếp ở Trang chủ và mục Dành cho bạn.",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.hideLiveStreamsOnHome,
                        onCheckedChange = onSetHideLiveStreamsOnHome,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VancedColors.Red)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ẩn đề xuất Thể thao / Bóng đá", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Loại bỏ tin thể thao, highlights bóng đá khỏi Trang chủ để tập trung đúng chủ đề bạn xem.",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.hideSportsOnHome,
                        onCheckedChange = onSetHideSportsOnHome,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VancedColors.Red)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ẩn video ngắn Shorts (< 60 giây)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Ưu tiên hiển thị video dài chất lượng phù hợp để nghe tắt màn hình.",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.hideShortsOnHome,
                        onCheckedChange = onSetHideShortsOnHome,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VancedColors.Red)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hiện số lượt Dislike (Return YouTube Dislike)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Hiển thị số lượt không thích giống YouTube Vanced.",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.showDislikeCount,
                        onCheckedChange = onSetShowDislikeCount,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VancedColors.Red)
                    )
                }
            }
        }

        // 0.5 Advanced v2.0 Features (SponsorBlock, Volume Boost, Skip Silence, Auto-Play)
        item {
            SettingsCard(title = "Tính năng nâng cao (SponsorBlock · Âm thanh · Tự chuyển bài)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SponsorBlock (Bỏ qua quảng cáo tài trợ)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Tự động nhảy qua đoạn YouTuber đọc quảng cáo, kêu gọi đăng ký và intro dài.",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.sponsorBlockEnabled,
                        onCheckedChange = onSetSponsorBlock,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF22C55E))
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = VancedColors.Divider)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tăng âm lượng giọng nói (Volume Boost)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (settings.volumeBoostPercent == 0) "Tắt" else "+${settings.volumeBoostPercent}%",
                        color = if (settings.volumeBoostPercent > 0) VancedColors.Red else VancedColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bỏ qua khoảng lặng (Skip Silence)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Cắt khoảng im lặng khi nghe tin tức, podcast, sách nói.",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.skipSilenceEnabled,
                        onCheckedChange = onSetSkipSilence,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VancedColors.Red)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tự động chuyển bài tiếp theo (Auto-Play)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Hết bài tự chuyển sang bài trong Hàng đợi hoặc Video tiếp theo (kể cả tắt màn hình).",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.autoPlayNext,
                        onCheckedChange = onSetAutoPlayNext,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VancedColors.Red)
                    )
                }
            }
        }

        // 1. Seek Step Configuration
        item {
            SettingsCard(title = "Thời gian tua mỗi lần bấm: ${settings.seekStepSeconds} giây") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = VancedColors.Elevated,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.clickable { onAdjustSeekStep(-5) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Remove, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Giảm 5s", color = Color.White, fontSize = 13.sp)
                        }
                    }

                    Text(
                        text = "+${settings.seekStepSeconds}s",
                        color = VancedColors.Red,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Surface(
                        color = VancedColors.Elevated,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.clickable { onAdjustSeekStep(+5) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tăng 5s", color = Color.White, fontSize = 13.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Slider(
                    value = settings.seekStepSeconds.toFloat(),
                    onValueChange = { onSetSeekStep(it.roundToInt()) },
                    valueRange = 5f..120f,
                    colors = SliderDefaults.colors(
                        thumbColor = VancedColors.Red,
                        activeTrackColor = VancedColors.Red,
                        inactiveTrackColor = VancedColors.Elevated
                    )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15, 20, 30, 45, 60, 90).forEach { sec ->
                        val selected = settings.seekStepSeconds == sec
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) VancedColors.Red else VancedColors.Elevated,
                            modifier = Modifier.clickable { onSetSeekStep(sec) }
                        ) {
                            Text(
                                text = "${sec}s",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. 1-Button Bluetooth Headset Mode
        item {
            SettingsCard(title = "Chế độ nút tai nghe Bluetooth 1 nút") {
                HeadsetModeOption(
                    title = "1 bấm = Tua tiến +${settings.seekStepSeconds}s ngay (Khuyên dùng)",
                    subtitle = "Khi đang phát và tắt màn hình, bấm 1 lần trên tai nghe sẽ tua +${settings.seekStepSeconds}s ngay mà không dừng video. Tránh lỗi tai nghe tự gọi lại số (Redial) khi bấm đúp.",
                    selected = settings.headsetMode == HeadsetMode.SINGLE_TAP_SEEK,
                    onClick = { onSetHeadsetMode(HeadsetMode.SINGLE_TAP_SEEK) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                HeadsetModeOption(
                    title = "Đa bấm trên 1 nút (1: Dừng/Phát · 2: +${settings.seekStepSeconds}s · 3: -${settings.seekStepSeconds}s)",
                    subtitle = "Bấm 1 lần để Phát/Tạm dừng, bấm nhanh 2 lần để tua tiến +${settings.seekStepSeconds}s, bấm nhanh 3 lần để tua lùi -${settings.seekStepSeconds}s.",
                    selected = settings.headsetMode == HeadsetMode.MULTI_TAP,
                    onClick = { onSetHeadsetMode(HeadsetMode.MULTI_TAP) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                HeadsetModeOption(
                    title = "Mặc định Android (Next/Prev = Tua ±${settings.seekStepSeconds}s)",
                    subtitle = "Nút Play/Pause chỉ dùng để Phát/Dừng. Nếu tai nghe có nút Next/Prev riêng thì sẽ tua ±${settings.seekStepSeconds}s.",
                    selected = settings.headsetMode == HeadsetMode.NORMAL,
                    onClick = { onSetHeadsetMode(HeadsetMode.NORMAL) }
                )

                if (settings.headsetMode == HeadsetMode.MULTI_TAP) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = VancedColors.Divider)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Thời gian chờ gom bấm đúp: ${settings.multiTapWindowMs} ms",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = settings.multiTapWindowMs.toFloat(),
                        onValueChange = { onSetMultiTapWindowMs((it / 50f).roundToInt() * 50L) },
                        valueRange = 250f..800f,
                        colors = SliderDefaults.colors(
                            thumbColor = VancedColors.Red,
                            activeTrackColor = VancedColors.Red,
                            inactiveTrackColor = VancedColors.Elevated
                        )
                    )
                }
            }
        }

        // 2.5 Bluetooth Remote Learner (TikTok / Shutter Remote)
        item {
            SettingsCard(title = "Remote Bluetooth & Nút Chụp Ảnh (Mở MH = Âm lượng · Tắt MH = Tua)") {
                // Trạng thái nhận diện Remote Bluetooth đang kết nối
                Text(
                    text = if (connectedRemotes.isNotEmpty()) {
                        "● Đã nhận Remote Bluetooth: ${connectedRemotes.joinToString(", ")}"
                    } else {
                        "● Mở màn hình: Tăng/giảm âm lượng bình thường · Tắt màn hình: Nút chụp ảnh / VOL+ tua +${settings.seekStepSeconds}s"
                    },
                    color = Color(0xFF4ADE80),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Công tắc chính: Tắt màn hình -> Nút Chụp ảnh / VOL+ tua +Xs, VOL- tua -Xs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.SettingsRemote,
                            contentDescription = null,
                            tint = VancedColors.Red,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Tắt màn hình: Nút Chụp ảnh / VOL+ = Tua +${settings.seekStepSeconds}s",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Mở màn hình vẫn tăng/giảm âm lượng bình thường. Khi tắt màn hình: bấm nút Chụp ảnh trên Remote (hoặc VOL+) sẽ tua +${settings.seekStepSeconds}s, VOL- tua -${settings.seekStepSeconds}s và giữ nguyên âm lượng.",
                                color = VancedColors.TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                    Switch(
                        checked = settings.remoteVolumeSeekScreenOff,
                        onCheckedChange = onSetRemoteVolumeSeekScreenOff,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = VancedColors.Red
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Công tắc phụ: Chỉ kích hoạt khi có Remote Bluetooth đang kết nối
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chỉ kích hoạt khi có Remote Bluetooth kết nối",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Tắt công tắc này (mặc định) để bấm nút Chụp ảnh Remote hay nút hông lúc tắt màn hình đều tua được 100%.",
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.remoteOnlyExternalDevice,
                        onCheckedChange = onSetRemoteOnlyExternalDevice,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF22C55E)
                        )
                    )
                }

                // Công tắc 3 (khi bật tắt màn hình): Tùy chọn Double-Tap để vẫn chỉnh được âm lượng bằng 1 bấm!
                if (settings.remoteVolumeSeekScreenOff) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tắt màn hình: Bấm nhanh 2 lần mới tua (1 lần = Âm lượng)",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Bật nếu bạn muốn bấm 1 lần vẫn tăng/giảm âm lượng lúc tắt màn hình, bấm đúp 2 lần nút chụp ảnh thì tua +${settings.seekStepSeconds}s.",
                                color = VancedColors.TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = settings.remoteScreenOffDoubleTap,
                            onCheckedChange = onSetRemoteScreenOffDoubleTap,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = VancedColors.Red
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = VancedColors.Divider)
                Spacer(modifier = Modifier.height(10.dp))

                if (remoteLearningTarget != RemoteLearnTarget.NONE) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VancedColors.Red.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, VancedColors.Red),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Đang học [${remoteLearningTarget.labelVi}]...\nHãy bấm 1 nút trên Remote Bluetooth!",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onCancelLearningRemoteKey) {
                                Text("Hủy", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                RemoteLearnRow(
                    actionTitle = "Tua tiến +${settings.seekStepSeconds}s",
                    assignedKeyName = RemoteKeyBus.formatKeyName(settings.remoteSeekForwardKeyCode),
                    hasAssigned = settings.remoteSeekForwardKeyCode > 0,
                    isLearningThis = remoteLearningTarget == RemoteLearnTarget.SEEK_FORWARD,
                    onLearn = { onStartLearningRemoteKey(RemoteLearnTarget.SEEK_FORWARD) },
                    onClear = { onClearRemoteKey(RemoteLearnTarget.SEEK_FORWARD) }
                )
                Spacer(modifier = Modifier.height(6.dp))
                RemoteLearnRow(
                    actionTitle = "Tua lùi -${settings.seekStepSeconds}s",
                    assignedKeyName = RemoteKeyBus.formatKeyName(settings.remoteSeekBackwardKeyCode),
                    hasAssigned = settings.remoteSeekBackwardKeyCode > 0,
                    isLearningThis = remoteLearningTarget == RemoteLearnTarget.SEEK_BACKWARD,
                    onLearn = { onStartLearningRemoteKey(RemoteLearnTarget.SEEK_BACKWARD) },
                    onClear = { onClearRemoteKey(RemoteLearnTarget.SEEK_BACKWARD) }
                )
                Spacer(modifier = Modifier.height(6.dp))
                RemoteLearnRow(
                    actionTitle = "Phát / Tạm dừng",
                    assignedKeyName = RemoteKeyBus.formatKeyName(settings.remotePlayPauseKeyCode),
                    hasAssigned = settings.remotePlayPauseKeyCode > 0,
                    isLearningThis = remoteLearningTarget == RemoteLearnTarget.PLAY_PAUSE,
                    onLearn = { onStartLearningRemoteKey(RemoteLearnTarget.PLAY_PAUSE) },
                    onClear = { onClearRemoteKey(RemoteLearnTarget.PLAY_PAUSE) }
                )

                if (remoteLastSignal.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = remoteLastSignal,
                        color = Color(0xFF4ADE80),
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black)
                            .padding(8.dp)
                    )
                }
            }
        }

        // 3. Sound Beep Feedback
        item {
            SettingsCard(title = "Phản hồi khi tắt màn hình") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = VancedColors.Red,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Phát tiếng \"tít\" nhẹ khi tua",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Giúp bạn biết tai nghe đã nhận lệnh tua mà không cần bật màn hình.",
                                color = VancedColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Switch(
                        checked = settings.beepOnSeek,
                        onCheckedChange = onSetBeepOnSeek,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = VancedColors.Red
                        )
                    )
                }
            }
        }

        // 4. Live Headset Button Diagnostic Tester
        item {
            SettingsCard(
                title = "Kiểm tra nút tai nghe Bluetooth (Realtime)",
                trailingAction = {
                    if (headsetLogs.isNotEmpty()) {
                        IconButton(onClick = onClearLogs, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Xóa nhật ký",
                                tint = VancedColors.TextSecondary
                            )
                        }
                    }
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.BluetoothAudio,
                        contentDescription = null,
                        tint = VancedColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hãy phát 1 video rồi bấm thử nút trên tai nghe Bluetooth (kể cả lúc tắt màn hình). Mã phím và hành động sẽ hiện bên dưới:",
                        color = VancedColors.TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (headsetLogs.isEmpty()) {
                    Text(
                        text = "Chưa ghi nhận tín hiệu nút tai nghe nào...",
                        color = VancedColors.TextMuted,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        headsetLogs.take(10).forEach { log ->
                            Text(
                                text = "[${log.timestamp}] ${log.keyName} → ${log.actionTaken}",
                                color = Color(0xFF4ADE80),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VancedColors.Card,
        border = BorderStroke(0.8.dp, VancedColors.Divider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                trailingAction?.invoke()
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun RemoteLearnRow(
    actionTitle: String,
    assignedKeyName: String,
    hasAssigned: Boolean,
    isLearningThis: Boolean,
    onLearn: () -> Unit,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(VancedColors.Elevated)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = actionTitle,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = assignedKeyName,
                color = if (hasAssigned) Color(0xFF4ADE80) else VancedColors.TextMuted,
                fontSize = 11.sp
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (hasAssigned) {
                IconButton(onClick = onClear, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, "Xóa", tint = VancedColors.TextSecondary, modifier = Modifier.size(16.dp))
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isLearningThis) VancedColors.Red else VancedColors.Card,
                border = BorderStroke(0.8.dp, if (isLearningThis) VancedColors.Red else VancedColors.Divider),
                modifier = Modifier.clickable(onClick = onLearn)
            ) {
                Text(
                    text = if (isLearningThis) "Bấm nút..." else "Học phím",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun HeadsetModeOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) VancedColors.Red.copy(alpha = 0.14f) else VancedColors.Elevated,
        border = BorderStroke(1.dp, if (selected) VancedColors.Red else Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (selected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) VancedColors.Red else VancedColors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = VancedColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
