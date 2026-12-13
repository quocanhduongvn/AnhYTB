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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ytbmod.app.data.SubscribedChannel
import com.ytbmod.app.data.VideoItem
import com.ytbmod.app.ui.components.ChannelAvatar
import com.ytbmod.app.ui.components.VancedVideoCard
import com.ytbmod.app.ui.components.computeWatchedFraction
import com.ytbmod.app.ui.theme.VancedColors

@Composable
fun SubscriptionsScreen(
    subscriptions: List<SubscribedChannel>,
    videos: List<VideoItem>,
    videoProgressMap: Map<String, Long>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onOpenChannel: (SubscribedChannel) -> Unit,
    onOpenVideo: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VancedColors.Black)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Kênh đăng ký",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Cập nhật",
                    tint = Color.White
                )
            }
        }

        if (subscriptions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Subscriptions,
                        contentDescription = null,
                        tint = VancedColors.TextMuted,
                        modifier = Modifier.height(52.dp).width(52.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Chưa có kênh đăng ký nào",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Bấm \"ĐĂNG KÝ\" khi xem bất kỳ video nào để lưu kênh ngay trên máy (không cần tài khoản Google).",
                        color = VancedColors.TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
            return
        }

        // Subscribed channels avatar rail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            subscriptions.forEach { ch ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(64.dp)
                        .clickable { onOpenChannel(ch) }
                ) {
                    ChannelAvatar(avatarUrl = ch.avatarUrl, name = ch.name, sizeDp = 50)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = ch.name,
                        color = VancedColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        HorizontalDivider(color = VancedColors.Divider, thickness = 0.6.dp)

        if (isLoading && videos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VancedColors.Red)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 6.dp, bottom = 16.dp)
            ) {
                items(videos, key = { it.url }) { video ->
                    VancedVideoCard(
                        video = video,
                        watchedFraction = computeWatchedFraction(video, videoProgressMap),
                        onClick = { onOpenVideo(video.url) }
                    )
                }
            }
        }
    }
}
