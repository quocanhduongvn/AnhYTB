package com.ytbmod.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.ytbmod.app.data.DownloadTaskState
import com.ytbmod.app.data.OfflineMediaItem
import com.ytbmod.app.data.SavedPlaylist
import com.ytbmod.app.data.VideoItem
import com.ytbmod.app.ui.components.CompactVideoRow
import com.ytbmod.app.ui.components.computeWatchedFraction
import com.ytbmod.app.ui.theme.VancedColors

@Composable
fun LibraryScreen(
    watchHistory: List<VideoItem>,
    playlists: List<SavedPlaylist>,
    offlineItems: List<OfflineMediaItem>,
    activeDownloads: Map<String, DownloadTaskState>,
    videoProgressMap: Map<String, Long>,
    onOpenVideo: (String) -> Unit,
    onPlayPlaylist: (title: String, videos: List<VideoItem>, startIndex: Int, shuffle: Boolean) -> Unit,
    onOpenOfflineItem: (OfflineMediaItem) -> Unit,
    onPlayAllOffline: () -> Unit,
    onDeleteOfflineItem: (OfflineMediaItem) -> Unit,
    onCancelDownload: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    val openedPlaylist = playlists.firstOrNull { it.id == selectedPlaylistId }
    if (openedPlaylist != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(VancedColors.Black)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedPlaylistId = null }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = Color.White
                    )
                }
                Column {
                    Text(
                        text = openedPlaylist.name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${openedPlaylist.videos.size} video",
                        color = VancedColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            HorizontalDivider(color = VancedColors.Divider)

            if (openedPlaylist.videos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Danh sách phát đang trống.", color = VancedColors.TextSecondary)
                }
            } else {
                // Nút Phát tất cả & Trộn bài cho Danh sách phát trong Thư viện
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onPlayPlaylist(openedPlaylist.name, openedPlaylist.videos, 0, false)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Phát tất cả", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = VancedColors.Elevated,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onPlayPlaylist(openedPlaylist.name, openedPlaylist.videos, 0, true)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Shuffle, null, tint = Color.White, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Trộn bài", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                HorizontalDivider(color = VancedColors.Divider)

                LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                    itemsIndexed(openedPlaylist.videos, key = { idx, v -> "${idx}_${v.url}" }) { idx, vid ->
                        CompactVideoRow(
                            video = vid,
                            watchedFraction = computeWatchedFraction(vid, videoProgressMap),
                            onClick = {
                                onPlayPlaylist(openedPlaylist.name, openedPlaylist.videos, idx, false)
                            }
                        )
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(VancedColors.Black),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            Text(
                text = "Thư viện",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }

        // Offline Downloads Section (0% 4G)
        item {
            val totalMb = offlineItems.sumOf { it.fileSizeBytes } / (1024f * 1024f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DownloadDone,
                        contentDescription = null,
                        tint = Color(0xFF4ADE80),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Tải xuống Offline (${offlineItems.size})",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (offlineItems.isNotEmpty()) {
                            Text(
                                text = "Nghe không cần 4G · %.1f MB".format(totalMb),
                                color = VancedColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                if (offlineItems.isNotEmpty()) {
                    Surface(
                        color = VancedColors.Red,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable(onClick = onPlayAllOffline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Phát hết", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Active downloads progress bars
            activeDownloads.values.forEach { dl ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(VancedColors.Card)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Đang tải: ${dl.title}",
                            color = Color.White,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onCancelDownload(dl.videoId) },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(Icons.Default.Close, "Hủy tải", tint = VancedColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { dl.progress },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = VancedColors.Red,
                        trackColor = VancedColors.Divider
                    )
                }
            }

            if (offlineItems.isEmpty() && activeDownloads.isEmpty()) {
                Text(
                    text = "Chưa có bài Offline nào. Bấm \"Tải Offline\" trong trình phát khi có Wi-Fi để nghe ngoài đường không tốn 4G.",
                    color = VancedColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        items(offlineItems, key = { it.filePath }) { item ->
            val mb = item.fileSizeBytes / (1024f * 1024f)
            val savedMs = videoProgressMap[item.videoId] ?: 0L
            val frac = if (item.durationSeconds > 0L && savedMs >= 5_000L) {
                (savedMs.toFloat() / (item.durationSeconds * 1000f)).coerceIn(0f, 1f)
            } else 0f

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenOfflineItem(item) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(106.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(VancedColors.Card)
                ) {
                    if (item.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    if (frac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.28f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(3.dp)
                                    .background(VancedColors.Red)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${item.qualityLabel} · %.1f MB".format(mb),
                        color = Color(0xFF4ADE80),
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = { onDeleteOfflineItem(item) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Xóa file offline",
                        tint = VancedColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = VancedColors.Divider)
        }

        // Watch History Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Video đã xem gần đây",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (watchHistory.isNotEmpty()) {
                    IconButton(onClick = onClearHistory) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Xóa lịch sử",
                            tint = VancedColors.TextSecondary
                        )
                    }
                }
            }

            if (watchHistory.isEmpty()) {
                Text(
                    text = "Chưa có video nào trong lịch sử xem.",
                    color = VancedColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    watchHistory.take(15).forEach { vid ->
                        val frac = computeWatchedFraction(vid, videoProgressMap)
                        Column(
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onOpenVideo(vid.url) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VancedColors.Card)
                            ) {
                                AsyncImage(
                                    model = vid.thumbnailUrl,
                                    contentDescription = vid.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                                if (frac > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .background(Color.White.copy(alpha = 0.28f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(frac)
                                                .height(3.dp)
                                                .background(VancedColors.Red)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = vid.title,
                                color = Color.White,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp
                            )
                            Text(
                                text = vid.uploaderName,
                                color = VancedColors.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = VancedColors.Divider)
        }

        // Playlists Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Danh sách phát",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = { showCreateDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = VancedColors.Red,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tạo mới", color = VancedColors.Red, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(playlists, key = { it.id }) { pl ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedPlaylistId = pl.id }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 72.dp, height = 46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(VancedColors.Card),
                    contentAlignment = Alignment.Center
                ) {
                    val cover = pl.videos.firstOrNull()?.thumbnailUrl.orEmpty()
                    if (cover.isNotBlank()) {
                        AsyncImage(
                            model = cover,
                            contentDescription = pl.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                            contentDescription = null,
                            tint = VancedColors.TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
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
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = VancedColors.Surface,
            title = { Text("Tạo danh sách phát mới", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("Ví dụ: Podcast nghe tối", color = VancedColors.TextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = VancedColors.Red,
                        unfocusedBorderColor = VancedColors.Divider
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreatePlaylist(newPlaylistName)
                            newPlaylistName = ""
                            showCreateDialog = false
                        }
                    }
                ) {
                    Text("Tạo", color = VancedColors.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Hủy", color = VancedColors.TextSecondary)
                }
            }
        )
    }
}
