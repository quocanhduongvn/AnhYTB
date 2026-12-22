package com.ytbmod.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ytbmod.app.data.ChannelDetails
import com.ytbmod.app.data.FormatUtils
import com.ytbmod.app.data.RemotePlaylistItem
import com.ytbmod.app.data.VideoItem
import com.ytbmod.app.ui.components.ChannelAvatar
import com.ytbmod.app.ui.components.CompactVideoRow
import com.ytbmod.app.ui.components.computeWatchedFraction
import com.ytbmod.app.ui.theme.VancedColors

@Composable
fun ChannelScreen(
    channel: ChannelDetails?,
    isLoading: Boolean,
    error: String?,
    isSubscribed: Boolean,
    videoProgressMap: Map<String, Long>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onPlayAllChannelVideos: (List<VideoItem>, String) -> Unit,
    onOpenPlaylist: (RemotePlaylistItem) -> Unit,
    onPlayPlaylistImmediately: (RemotePlaylistItem) -> Unit,
    onAddToQueue: (VideoItem) -> Unit
) {
    var expandDescription by remember { mutableStateOf(false) }
    var selectedTab by remember(channel?.url) { mutableIntStateOf(0) } // 0 = Video, 1 = Danh sách phát

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VancedColors.Black)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = Color.White
                    )
                }
                Text(
                    text = channel?.name.orEmpty().ifBlank { "Kênh YouTube" },
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRetry) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Tải lại kênh",
                    tint = Color.White
                )
            }
        }

        HorizontalDivider(color = VancedColors.Divider, thickness = 0.6.dp)

        when {
            isLoading && (channel == null || (channel.videos.isEmpty() && channel.playlists.isEmpty())) -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = VancedColors.Red)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Đang tải video & danh sách phát của kênh...",
                            color = VancedColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            error != null && (channel == null || (channel.videos.isEmpty() && channel.playlists.isEmpty())) -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = error,
                            color = VancedColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(onClick = onRetry) {
                            Text("Thử lại", color = VancedColors.Red, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            channel != null -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // Banner
                    if (channel.bannerUrl.isNotBlank()) {
                        item {
                            AsyncImage(
                                model = channel.bannerUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .background(VancedColors.Card)
                            )
                        }
                    }

                    // Channel Header
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ChannelAvatar(
                                    avatarUrl = channel.avatarUrl,
                                    name = channel.name,
                                    sizeDp = 58
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = channel.name,
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subText = FormatUtils.formatSubscribersVi(channel.subscriberCount)
                                    if (subText.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = subText,
                                            color = VancedColors.TextSecondary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }

                            if (channel.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = channel.description,
                                    color = VancedColors.TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    maxLines = if (expandDescription) 20 else 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { expandDescription = !expandDescription }
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSubscribed) VancedColors.Elevated else Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onToggleSubscribe)
                            ) {
                                Text(
                                    text = if (isSubscribed) "ĐÃ ĐĂNG KÝ" else "ĐĂNG KÝ KÊNH",
                                    color = if (isSubscribed) Color.White else Color.Black,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }

                        // Channel Tabs: VIDEO | DANH SÁCH PHÁT (chuẩn YouTube Vanced)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(VancedColors.Black)
                        ) {
                            ChannelTabButton(
                                title = "VIDEO (${channel.videos.size})",
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                modifier = Modifier.weight(1f)
                            )
                            ChannelTabButton(
                                title = "DANH SÁCH PHÁT (${channel.playlists.size})",
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(color = VancedColors.Divider, thickness = 0.8.dp)
                    }

                    if (selectedTab == 0) {
                        // TAB 0: VIDEOS
                        if (channel.videos.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Video mới nhất",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        color = VancedColors.Elevated,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.clickable {
                                            onPlayAllChannelVideos(channel.videos, channel.name)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Phát tất cả", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            items(channel.videos, key = { it.url }) { vid ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CompactVideoRow(
                                        video = vid,
                                        watchedFraction = computeWatchedFraction(vid, videoProgressMap),
                                        onClick = { onOpenVideo(vid.url) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onAddToQueue(vid) },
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
                        } else {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Kênh chưa có video công khai nào.",
                                        color = VancedColors.TextSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    } else {
                        // TAB 1: CHANNEL PLAYLISTS
                        if (channel.playlists.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Kênh này không có danh sách phát công khai nào.",
                                        color = VancedColors.TextSecondary,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            items(channel.playlists, key = { it.url }) { pl ->
                                ChannelPlaylistRow(
                                    playlist = pl,
                                    onOpen = { onOpenPlaylist(pl) },
                                    onPlayNow = { onPlayPlaylistImmediately(pl) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelTabButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = if (selected) Color.White else VancedColors.TextSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(if (selected) Color.White else Color.Transparent)
        )
    }
}

@Composable
private fun ChannelPlaylistRow(
    playlist: RemotePlaylistItem,
    onOpen: () -> Unit,
    onPlayNow: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 16:9 Thumbnail with YouTube-style right-side stream count overlay
        Box(
            modifier = Modifier
                .width(152.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(VancedColors.Card)
        ) {
            if (playlist.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = playlist.thumbnailUrl,
                    contentDescription = playlist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(52.dp)
                    .background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (playlist.streamCount > 0) {
                        Text(
                            text = playlist.streamCount.toString(),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                color = VancedColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (playlist.streamCount > 0) "${playlist.streamCount} video" else "Danh sách phát",
                color = VancedColors.TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = VancedColors.Elevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.clickable(onClick = onPlayNow)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = VancedColors.Red,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Phát tất cả",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
