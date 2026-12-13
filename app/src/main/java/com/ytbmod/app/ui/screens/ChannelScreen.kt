package com.ytbmod.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    onAddToQueue: (VideoItem) -> Unit
) {
    var expandDescription by remember { mutableStateOf(false) }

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
            isLoading && (channel == null || channel.videos.isEmpty()) -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = VancedColors.Red)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Đang tải video của kênh...",
                            color = VancedColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            error != null && (channel == null || channel.videos.isEmpty()) -> {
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

                    // Channel Header (Avatar + Name + Subscribers + Subscribe Button)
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

                        HorizontalDivider(color = VancedColors.Divider, thickness = 0.8.dp)
                    }

                    // Videos Section Header
                    item {
                        Text(
                            text = "Video mới nhất (${channel.videos.size})",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }

                    if (channel.videos.isEmpty()) {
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
                    } else {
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
                    }
                }
            }
        }
    }
}
