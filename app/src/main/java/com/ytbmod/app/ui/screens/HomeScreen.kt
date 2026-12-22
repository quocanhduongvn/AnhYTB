package com.ytbmod.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ytbmod.app.R
import com.ytbmod.app.data.AppUpdateState
import com.ytbmod.app.data.VideoItem
import com.ytbmod.app.ui.components.VancedVideoCard
import com.ytbmod.app.ui.components.computeWatchedFraction
import com.ytbmod.app.ui.theme.VancedColors

private val HOME_CATEGORIES = listOf(
    "Dành cho bạn",
    "Tin tức Việt Nam",
    "Phân tích thời sự",
    "Podcast",
    "Công nghệ",
    "Phim tài liệu",
    "Nhạc trẻ",
    "Thịnh hành"
)

@Composable
fun HomeScreen(
    selectedCategory: String,
    feedVideos: List<VideoItem>,
    isLoadingFeed: Boolean,
    feedError: String?,
    isSearchActive: Boolean,
    searchQuery: String,
    searchSuggestions: List<String>,
    searchHistory: List<String>,
    searchResults: List<VideoItem>,
    videoProgressMap: Map<String, Long>,
    isSearching: Boolean,
    hasSubmittedSearch: Boolean,
    appUpdateState: AppUpdateState,
    updateBannerDismissed: Boolean,
    onSelectCategory: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onRemoveSearchHistory: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onTriggerUpdate: () -> Unit,
    onDismissUpdateBanner: () -> Unit
) {
    if (isSearchActive) {
        SearchOverlayScreen(
            query = searchQuery,
            suggestions = searchSuggestions,
            history = searchHistory,
            results = searchResults,
            videoProgressMap = videoProgressMap,
            isSearching = isSearching,
            hasSubmitted = hasSubmittedSearch,
            onBack = onCloseSearch,
            onQueryChange = onSearchQueryChange,
            onSubmit = onSubmitSearch,
            onRemoveHistory = onRemoveSearchHistory,
            onOpenVideo = onOpenVideo
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VancedColors.Black)
    ) {
        // Top Vanced AppBar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_brand_logo),
                    contentDescription = "AnhYTB Logo",
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                            append("Anh")
                        }
                        withStyle(SpanStyle(color = VancedColors.Red, fontWeight = FontWeight.ExtraBold)) {
                            append("YTB")
                        }
                    },
                    fontSize = 21.sp,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.width(7.dp))
                Surface(
                    color = VancedColors.Elevated,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "AUDIO FAST",
                        color = VancedColors.TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Làm mới",
                        tint = Color.White
                    )
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Tìm kiếm YouTube",
                        tint = Color.White,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }

        // Category Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HOME_CATEGORIES.forEach { cat ->
                val selected = cat == selectedCategory
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) VancedColors.ChipSelected else VancedColors.ChipUnselected,
                    modifier = Modifier.clickable { onSelectCategory(cat) }
                ) {
                    Text(
                        text = cat,
                        color = if (selected) Color.Black else Color.White,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = VancedColors.Divider, thickness = 0.5.dp)

        // Banner cập nhật trực tiếp trong app (chỉ hiện khi GitHub có bản mới hơn!)
        if (!updateBannerDismissed && (appUpdateState is AppUpdateState.UpdateAvailable || appUpdateState is AppUpdateState.Downloading || appUpdateState is AppUpdateState.ReadyToInstall)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VancedColors.Red.copy(alpha = 0.16f))
                    .clickable(onClick = onTriggerUpdate)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = VancedColors.Red,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val titleText = when (appUpdateState) {
                            is AppUpdateState.UpdateAvailable -> "Có bản mới AnhYTB v${appUpdateState.info.versionName}"
                            is AppUpdateState.Downloading -> "Đang tải AnhYTB v${appUpdateState.info.versionName} (${(appUpdateState.progress * 100).toInt()}%)..."
                            is AppUpdateState.ReadyToInstall -> "Đã tải xong AnhYTB v${appUpdateState.info.versionName}!"
                            else -> ""
                        }
                        val subText = when (appUpdateState) {
                            is AppUpdateState.UpdateAvailable -> appUpdateState.info.changelog.ifBlank { "Chạm để cập nhật trực tiếp ngay trong app" }
                            is AppUpdateState.Downloading -> "Đang tải từ GitHub..."
                            is AppUpdateState.ReadyToInstall -> "Chạm để mở trình cài đặt ngay"
                            else -> ""
                        }
                        Text(
                            text = titleText,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subText,
                            color = VancedColors.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 2
                        )
                    }
                    if (appUpdateState !is AppUpdateState.Downloading) {
                        Surface(
                            color = VancedColors.Red,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.clickable(onClick = onTriggerUpdate)
                        ) {
                            Text(
                                text = if (appUpdateState is AppUpdateState.ReadyToInstall) "Cài ngay" else "Cập nhật",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        IconButton(onClick = onDismissUpdateBanner, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, "Ẩn", tint = VancedColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (appUpdateState is AppUpdateState.Downloading) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { appUpdateState.progress },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = VancedColors.Red,
                        trackColor = VancedColors.Divider
                    )
                }
            }
            HorizontalDivider(color = VancedColors.Divider, thickness = 0.5.dp)
        }

        // Feed List
        when {
            isLoadingFeed && feedVideos.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VancedColors.Red)
                }
            }
            feedError != null && feedVideos.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = feedError,
                            color = VancedColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(onClick = onRefresh) {
                            Text("Thử tải lại", color = VancedColors.Red, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 16.dp)
                ) {
                    items(feedVideos, key = { it.url }) { video ->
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
}

@Composable
private fun SearchOverlayScreen(
    query: String,
    suggestions: List<String>,
    history: List<String>,
    results: List<VideoItem>,
    videoProgressMap: Map<String, Long>,
    isSearching: Boolean,
    hasSubmitted: Boolean,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onOpenVideo: (String) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (!hasSubmitted) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VancedColors.Black)
    ) {
        // Search bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = Color.White
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(VancedColors.Elevated)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Tìm video hoặc dán link YouTube...",
                        color = VancedColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(VancedColors.Red),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit(query) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Xóa",
                        tint = Color.White
                    )
                }
            } else {
                IconButton(onClick = { onSubmit(query) }) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Tìm",
                        tint = Color.White
                    )
                }
            }
        }

        HorizontalDivider(color = VancedColors.Divider, thickness = 0.6.dp)

        when {
            isSearching -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VancedColors.Red)
                }
            }
            hasSubmitted -> {
                if (results.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Không tìm thấy video nào.", color = VancedColors.TextSecondary)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp)
                    ) {
                        items(results, key = { it.url }) { video ->
                            VancedVideoCard(
                                video = video,
                                watchedFraction = computeWatchedFraction(video, videoProgressMap),
                                onClick = { onOpenVideo(video.url) }
                            )
                        }
                    }
                }
            }
            suggestions.isNotEmpty() -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(suggestions) { sug ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSubmit(sug) }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = VancedColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(text = sug, color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
            }
            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(history) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSubmit(item) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = VancedColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = item,
                                color = Color.White,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onRemoveHistory(item) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Xóa lịch sử",
                                    tint = VancedColors.TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
