package com.ytbmod.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.ytbmod.app.data.RemotePlaylistDetails
import com.ytbmod.app.data.VideoItem
import com.ytbmod.app.ui.components.CompactVideoRow
import com.ytbmod.app.ui.components.computeWatchedFraction
import com.ytbmod.app.ui.theme.VancedColors

@Composable
fun PlaylistScreen(
    playlist: RemotePlaylistDetails?,
    isLoading: Boolean,
    error: String?,
    videoProgressMap: Map<String, Long>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlayAll: (shuffle: Boolean) -> Unit,
    onPlayFromIndex: (index: Int) -> Unit,
    onAddAllToQueue: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onOpenChannel: (url: String, name: String, avatar: String) -> Unit,
    onAddVideoToQueue: (VideoItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VancedColors.Black)
    ) {
        // Top AppBar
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
                    text = playlist?.name.orEmpty().ifBlank { "Danh sách phát" },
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
                    contentDescription = "Tải lại",
                    tint = Color.White
                )
            }
        }

        HorizontalDivider(color = VancedColors.Divider, thickness = 0.6.dp)

        when {
            isLoading && (playlist == null || playlist.videos.isEmpty()) -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = VancedColors.Red)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Đang tải danh sách phát...",
                            color = VancedColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            error != null && (playlist == null || playlist.videos.isEmpty()) -> {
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

            playlist != null -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // Header Card chuẩn YouTube Vanced
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(VancedColors.Surface)
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(136.dp)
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
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 22.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (playlist.uploaderName.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = playlist.uploaderName,
                                            color = VancedColors.TextSecondary,
                                            fontSize = 13.sp,
                                            modifier = Modifier.clickable(enabled = playlist.uploaderUrl.isNotBlank()) {
                                                onOpenChannel(
                                                    playlist.uploaderUrl,
                                                    playlist.uploaderName,
                                                    playlist.uploaderAvatarUrl
                                                )
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val countText = if (playlist.streamCount > 0) {
                                        "${playlist.videos.size} / ${playlist.streamCount} video"
                                    } else {
                                        "${playlist.videos.size} video"
                                    }
                                    Text(
                                        text = countText,
                                        color = VancedColors.TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Play All + Shuffle buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = Color.White,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = playlist.videos.isNotEmpty()) {
                                            onPlayAll(false)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Phát tất cả",
                                            color = Color.Black,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = VancedColors.Elevated,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = playlist.videos.isNotEmpty()) {
                                            onPlayAll(true)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shuffle,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Trộn bài",
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Secondary action row: + Hàng đợi & Lưu về Thư viện
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = VancedColors.Card,
                                    border = BorderStroke(0.8.dp, VancedColors.Divider),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = playlist.videos.isNotEmpty(), onClick = onAddAllToQueue)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Thêm vào Hàng đợi", color = Color.White, fontSize = 12.sp)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = VancedColors.Card,
                                    border = BorderStroke(0.8.dp, VancedColors.Divider),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = playlist.videos.isNotEmpty(), onClick = onSaveToLibrary)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Lưu về Thư viện", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = VancedColors.Divider, thickness = 0.8.dp)
                    }

                    if (playlist.videos.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Danh sách phát này không có video công khai nào.",
                                    color = VancedColors.TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        itemsIndexed(playlist.videos, key = { idx, v -> "${idx}_${v.url}" }) { index, vid ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    color = VancedColors.TextMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(28.dp)
                                )
                                CompactVideoRow(
                                    video = vid,
                                    watchedFraction = computeWatchedFraction(vid, videoProgressMap),
                                    onClick = { onPlayFromIndex(index) },
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onAddVideoToQueue(vid) },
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
    }
}
