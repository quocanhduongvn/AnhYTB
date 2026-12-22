package com.ytbmod.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ytbmod.app.YtbModApp
import com.ytbmod.app.data.AppUpdateState
import com.ytbmod.app.data.ChannelDetails
import com.ytbmod.app.data.CommentsPage
import com.ytbmod.app.data.DownloadTaskState
import com.ytbmod.app.data.FeedPersonalizer
import com.ytbmod.app.data.HeadsetMode
import com.ytbmod.app.data.OfflineMediaItem
import com.ytbmod.app.data.RemotePlaylistDetails
import com.ytbmod.app.data.SavedPlaylist
import com.ytbmod.app.data.SponsorSegment
import com.ytbmod.app.data.SubscribedChannel
import com.ytbmod.app.data.SubtitleOption
import com.ytbmod.app.data.UserSettings
import com.ytbmod.app.data.VideoDetails
import com.ytbmod.app.data.VideoItem
import com.ytbmod.app.data.VideoStreamOption
import com.ytbmod.app.data.YouTubeRepository
import com.ytbmod.app.player.HeadsetEventBus
import com.ytbmod.app.player.HeadsetEventLog
import com.ytbmod.app.player.PlaybackEventBus
import com.ytbmod.app.player.PlaybackManager
import com.ytbmod.app.player.PlaybackUiState
import com.ytbmod.app.player.RemoteKeyBus
import com.ytbmod.app.player.RemoteLearnTarget
import com.ytbmod.app.player.RemoteMatchedAction
import com.ytbmod.app.player.SleepTimerState
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class MainTab(val label: String) {
    HOME("Trang chủ"),
    SUBSCRIPTIONS("Đăng ký"),
    LIBRARY("Thư viện"),
    SETTINGS("Tai nghe")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as YtbModApp
    private val ytRepo = app.youTubeRepository
    private val localRepo = app.localLibraryRepository
    private val downloadManager = app.offlineDownloadManager
    val appUpdateManager = app.appUpdateManager
    val playbackManager = PlaybackManager(application)

    val settings: StateFlow<UserSettings> = localRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val watchHistory: StateFlow<List<VideoItem>> = localRepo.watchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val searchHistory: StateFlow<List<String>> = localRepo.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val subscriptions: StateFlow<List<SubscribedChannel>> = localRepo.subscriptionsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val playlists: StateFlow<List<SavedPlaylist>> = localRepo.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val videoProgressMap: StateFlow<Map<String, Long>> = localRepo.videoProgressFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val offlineItems: StateFlow<List<OfflineMediaItem>> = localRepo.offlineItemsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeDownloads: StateFlow<Map<String, DownloadTaskState>> = downloadManager.activeDownloads
    val appUpdateState: StateFlow<AppUpdateState> = appUpdateManager.state
    val updateBannerDismissed: StateFlow<Boolean> = appUpdateManager.bannerDismissed

    val playbackState: StateFlow<PlaybackUiState> = playbackManager.state
    val sleepTimerState: StateFlow<SleepTimerState> = PlaybackEventBus.sleepTimerState
    val sponsorSegments: StateFlow<List<SponsorSegment>> = PlaybackEventBus.sponsorSegments
    val headsetLogs: StateFlow<List<HeadsetEventLog>> = HeadsetEventBus.logs
    val seekToast: StateFlow<Pair<Long, String>?> = HeadsetEventBus.lastSeekToast
    val remoteLearningTarget: StateFlow<RemoteLearnTarget> = RemoteKeyBus.learningTarget
    val remoteLastSignal: StateFlow<String> = RemoteKeyBus.lastSignalInfo

    // Hàng đợi phát (Queue) & Ngữ cảnh Danh sách phát đang phát
    private val _playQueue = MutableStateFlow<List<VideoItem>>(emptyList())
    val playQueue: StateFlow<List<VideoItem>> = _playQueue.asStateFlow()

    private val _previousTracks = MutableStateFlow<List<VideoItem>>(emptyList())
    val previousTracks: StateFlow<List<VideoItem>> = _previousTracks.asStateFlow()

    private val _activePlaylistTitle = MutableStateFlow<String?>(null)
    val activePlaylistTitle: StateFlow<String?> = _activePlaylistTitle.asStateFlow()

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Dành cho bạn")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _feedVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    val feedVideos: StateFlow<List<VideoItem>> = _feedVideos.asStateFlow()

    private val _isLoadingFeed = MutableStateFlow(false)
    val isLoadingFeed: StateFlow<Boolean> = _isLoadingFeed.asStateFlow()

    private val _feedError = MutableStateFlow<String?>(null)
    val feedError: StateFlow<String?> = _feedError.asStateFlow()

    // Search
    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchSuggestions = MutableStateFlow<List<String>>(emptyList())
    val searchSuggestions: StateFlow<List<String>> = _searchSuggestions.asStateFlow()

    private val _searchResults = MutableStateFlow<List<VideoItem>>(emptyList())
    val searchResults: StateFlow<List<VideoItem>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _hasSubmittedSearch = MutableStateFlow(false)
    val hasSubmittedSearch: StateFlow<Boolean> = _hasSubmittedSearch.asStateFlow()

    // Player & Details
    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _isLoadingVideo = MutableStateFlow(false)
    val isLoadingVideo: StateFlow<Boolean> = _isLoadingVideo.asStateFlow()

    private val _videoError = MutableStateFlow<String?>(null)
    val videoError: StateFlow<String?> = _videoError.asStateFlow()

    private val _commentsPage = MutableStateFlow<CommentsPage?>(null)
    val commentsPage: StateFlow<CommentsPage?> = _commentsPage.asStateFlow()

    private val _isLoadingComments = MutableStateFlow(false)
    val isLoadingComments: StateFlow<Boolean> = _isLoadingComments.asStateFlow()

    private val _currentDislikeCount = MutableStateFlow(-1L)
    val currentDislikeCount: StateFlow<Long> = _currentDislikeCount.asStateFlow()

    // Subscription feed
    private val _subscriptionVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    val subscriptionVideos: StateFlow<List<VideoItem>> = _subscriptionVideos.asStateFlow()

    private val _isLoadingSubFeed = MutableStateFlow(false)
    val isLoadingSubFeed: StateFlow<Boolean> = _isLoadingSubFeed.asStateFlow()

    // Channel details page
    private val _openedChannel = MutableStateFlow<ChannelDetails?>(null)
    val openedChannel: StateFlow<ChannelDetails?> = _openedChannel.asStateFlow()

    private val _isChannelOpen = MutableStateFlow(false)
    val isChannelOpen: StateFlow<Boolean> = _isChannelOpen.asStateFlow()

    private val _isLoadingChannel = MutableStateFlow(false)
    val isLoadingChannel: StateFlow<Boolean> = _isLoadingChannel.asStateFlow()

    private val _channelError = MutableStateFlow<String?>(null)
    val channelError: StateFlow<String?> = _channelError.asStateFlow()

    // Remote YouTube Playlist details page
    private val _openedPlaylist = MutableStateFlow<RemotePlaylistDetails?>(null)
    val openedPlaylist: StateFlow<RemotePlaylistDetails?> = _openedPlaylist.asStateFlow()

    private val _isPlaylistOpen = MutableStateFlow(false)
    val isPlaylistOpen: StateFlow<Boolean> = _isPlaylistOpen.asStateFlow()

    private val _isLoadingPlaylist = MutableStateFlow(false)
    val isLoadingPlaylist: StateFlow<Boolean> = _isLoadingPlaylist.asStateFlow()

    private val _playlistError = MutableStateFlow<String?>(null)
    val playlistError: StateFlow<String?> = _playlistError.asStateFlow()

    // Snackbar message
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var suggestionJob: Job? = null
    private var loadVideoJob: Job? = null
    private var loadChannelJob: Job? = null
    private var loadPlaylistJob: Job? = null
    private var prefetchJob: Job? = null

    private val _mediaCacheMb = MutableStateFlow(0f)
    val mediaCacheMb: StateFlow<Float> = _mediaCacheMb.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { playbackManager.connect() }
        }
        viewModelScope.launch {
            PlaybackEventBus.trackEnded.collect {
                handleTrackEnded()
            }
        }
        refreshCacheSize()
        loadHomeCategory("Dành cho bạn")
        // Tự kiểm tra ngầm bản cập nhật mới sau 3.5 giây (không làm chậm lúc mở app)
        viewModelScope.launch {
            delay(3_500L)
            appUpdateManager.checkForUpdate(silent = true)
        }
    }

    fun checkForUpdateManual() {
        viewModelScope.launch {
            when (val st = appUpdateManager.checkForUpdate(silent = false)) {
                is AppUpdateState.UpdateAvailable -> showSnackbar("Có bản mới AnhYTB v${st.info.versionName}!")
                is AppUpdateState.UpToDate -> showSnackbar("Bạn đang dùng bản mới nhất (v${st.currentVersion})")
                is AppUpdateState.Error -> showSnackbar(st.message)
                else -> Unit
            }
        }
    }

    fun downloadAndInstallUpdate(activityContext: android.content.Context) {
        when (val st = appUpdateManager.state.value) {
            is AppUpdateState.UpdateAvailable -> {
                showSnackbar("Đang tải bản cập nhật v${st.info.versionName}...")
                appUpdateManager.startDownloadUpdate(st.info) { apkFile ->
                    val launched = appUpdateManager.launchApkInstaller(activityContext, apkFile)
                    if (!launched) {
                        showSnackbar("Hãy bật \"Cho phép từ nguồn này\" cho AnhYTB rồi bấm \"Cài đặt ngay\"!")
                    }
                }
            }
            is AppUpdateState.ReadyToInstall -> {
                val launched = appUpdateManager.launchApkInstaller(activityContext, File(st.apkFilePath))
                if (!launched) {
                    showSnackbar("Hãy bật \"Cho phép từ nguồn này\" cho AnhYTB rồi bấm \"Cài đặt ngay\"!")
                }
            }
            else -> checkForUpdateManual()
        }
    }

    fun cancelUpdateDownload() {
        appUpdateManager.cancelDownload()
        showSnackbar("Đã hủy tải bản cập nhật")
    }

    fun dismissUpdateBanner() {
        appUpdateManager.dismissBanner()
    }

    private fun currentVideoAsItem(): VideoItem? {
        val d = playbackState.value.currentVideo ?: return null
        return VideoItem(
            url = if (d.isOffline) d.streamOptions.firstOrNull()?.videoUrl.orEmpty().removePrefix("file://").ifBlank { d.url } else d.url,
            title = d.title,
            uploaderName = d.uploaderName,
            uploaderUrl = d.uploaderUrl,
            uploaderAvatarUrl = d.uploaderAvatarUrl,
            thumbnailUrl = d.thumbnailUrl,
            durationSeconds = d.durationSeconds,
            viewCount = d.viewCount,
            uploadDateText = d.uploadDateText,
            isLive = d.isLive
        )
    }

    private fun handleTrackEnded() {
        val queue = _playQueue.value
        if (queue.isNotEmpty()) {
            currentVideoAsItem()?.let { cur ->
                _previousTracks.value = (listOf(cur) + _previousTracks.value).take(50)
            }
            val next = queue.first()
            _playQueue.value = queue.drop(1)
            openVideoOrOffline(next.url)
            return
        }
        _activePlaylistTitle.value = null
        if (settings.value.autoPlayNext) {
            val current = playbackState.value.currentVideo ?: return
            if (current.isOffline) {
                val allOffline = offlineItems.value
                val idx = allOffline.indexOfFirst { it.videoId == current.videoId }
                val nextOffline = if (idx >= 0 && idx + 1 < allOffline.size) allOffline[idx + 1] else null
                if (nextOffline != null) {
                    openOfflineItem(nextOffline)
                }
            } else {
                val nextRelated = current.relatedVideos.firstOrNull { it.url != current.url }
                if (nextRelated != null) {
                    openVideo(nextRelated.url)
                }
            }
        }
    }

    fun playPreviousTrack() {
        val prevList = _previousTracks.value
        if (prevList.isEmpty()) {
            showSnackbar("Không có bài trước trong danh sách")
            return
        }
        val target = prevList.first()
        _previousTracks.value = prevList.drop(1)
        currentVideoAsItem()?.let { cur ->
            _playQueue.value = listOf(cur) + _playQueue.value
        }
        openVideoOrOffline(target.url)
    }

    private fun openVideoOrOffline(urlOrFilePath: String) {
        val offlineMatch = offlineItems.value.firstOrNull {
            it.url == urlOrFilePath || it.filePath == urlOrFilePath
        }
        if (offlineMatch != null && File(offlineMatch.filePath).exists()) {
            openOfflineItem(offlineMatch)
        } else {
            openVideo(urlOrFilePath)
        }
    }

    fun selectTab(tab: MainTab) {
        _isPlaylistOpen.value = false
        _isChannelOpen.value = false
        _selectedTab.value = tab
        if (tab == MainTab.SUBSCRIPTIONS && _subscriptionVideos.value.isEmpty()) {
            refreshSubscriptionsFeed()
        }
    }

    fun openRemotePlaylist(
        playlistUrl: String,
        fallbackName: String = "",
        fallbackThumb: String = ""
    ) {
        if (playlistUrl.isBlank()) {
            showSnackbar("Liên kết danh sách phát không hợp lệ.")
            return
        }
        loadPlaylistJob?.cancel()
        if (_isPlayerExpanded.value) {
            _isFullscreen.value = false
            _isPlayerExpanded.value = false
        }
        _isSearchActive.value = false
        _isPlaylistOpen.value = true
        _isLoadingPlaylist.value = true
        _playlistError.value = null
        _openedPlaylist.value = RemotePlaylistDetails(
            url = playlistUrl,
            name = fallbackName.ifBlank { "Danh sách phát" },
            thumbnailUrl = fallbackThumb
        )

        loadPlaylistJob = viewModelScope.launch {
            ytRepo.getPlaylistDetails(playlistUrl)
                .onSuccess { details ->
                    _openedPlaylist.value = details
                }
                .onFailure { err ->
                    _playlistError.value = err.message ?: "Không thể tải danh sách phát. Vui lòng thử lại."
                }
            _isLoadingPlaylist.value = false
        }
    }

    fun reloadOpenedPlaylist() {
        val pl = _openedPlaylist.value ?: return
        openRemotePlaylist(pl.url, pl.name, pl.thumbnailUrl)
    }

    fun closeRemotePlaylist() {
        _isPlaylistOpen.value = false
    }

    fun playRemotePlaylistImmediately(
        playlistUrl: String,
        fallbackName: String = "",
        shuffle: Boolean = false
    ) {
        if (playlistUrl.isBlank()) return
        showSnackbar("Đang tải danh sách phát ${fallbackName.take(24)}...")
        viewModelScope.launch {
            ytRepo.getPlaylistDetails(playlistUrl)
                .onSuccess { details ->
                    if (details.videos.isEmpty()) {
                        showSnackbar("Danh sách phát này đang trống.")
                    } else {
                        playVideoList(
                            playlistTitle = details.name,
                            videos = details.videos,
                            startIndex = 0,
                            shuffle = shuffle
                        )
                    }
                }
                .onFailure { err ->
                    showSnackbar("Không tải được danh sách phát: ${err.message}")
                }
        }
    }

    fun playVideoList(
        playlistTitle: String,
        videos: List<VideoItem>,
        startIndex: Int = 0,
        shuffle: Boolean = false
    ) {
        if (videos.isEmpty()) {
            showSnackbar("Danh sách phát đang trống.")
            return
        }
        val ordered = if (shuffle) videos.shuffled() else videos
        val idx = startIndex.coerceIn(0, ordered.lastIndex)
        val prev = ordered.take(idx).reversed()
        val current = ordered[idx]
        val upcoming = ordered.drop(idx + 1)

        _activePlaylistTitle.value = playlistTitle
        _previousTracks.value = prev
        _playQueue.value = upcoming
        showSnackbar(
            if (shuffle) "Đang trộn & phát \"$playlistTitle\" (${ordered.size} bài)"
            else "Đang phát \"$playlistTitle\" (bài ${idx + 1}/${ordered.size})"
        )
        openVideoOrOffline(current.url)
    }

    fun addListToQueue(videos: List<VideoItem>, listName: String) {
        if (videos.isEmpty()) return
        val current = _playQueue.value.toMutableList()
        val existingUrls = current.map { it.url }.toMutableSet()
        var addedCount = 0
        videos.forEach { v ->
            if (existingUrls.add(v.url)) {
                current.add(v)
                addedCount++
            }
        }
        _playQueue.value = current
        if (_activePlaylistTitle.value.isNullOrBlank()) {
            _activePlaylistTitle.value = listName
        }
        showSnackbar("Đã thêm $addedCount bài từ \"$listName\" vào Hàng đợi")
    }

    fun saveOpenedPlaylistToLibrary() {
        val pl = _openedPlaylist.value ?: return
        if (pl.videos.isEmpty()) {
            showSnackbar("Chưa có video nào để lưu.")
            return
        }
        viewModelScope.launch {
            localRepo.saveImportedPlaylist(pl.name, pl.videos)
            showSnackbar("Đã lưu \"${pl.name}\" (${pl.videos.size} bài) vào Thư viện!")
        }
    }

    fun openChannel(channelUrl: String, fallbackName: String = "", fallbackAvatar: String = "") {
        if (channelUrl.isBlank()) {
            showSnackbar("Không có liên kết kênh cho video này.")
            return
        }
        loadChannelJob?.cancel()
        // Thu nhỏ player thành Mini-Player để người dùng vẫn nghe tiếp trong lúc lướt kênh!
        if (_isPlayerExpanded.value) {
            _isFullscreen.value = false
            _isPlayerExpanded.value = false
        }
        _isSearchActive.value = false
        _isPlaylistOpen.value = false
        _isChannelOpen.value = true
        _isLoadingChannel.value = true
        _channelError.value = null
        _openedChannel.value = ChannelDetails(
            url = channelUrl,
            name = fallbackName,
            avatarUrl = fallbackAvatar
        )

        loadChannelJob = viewModelScope.launch {
            ytRepo.getChannelDetails(channelUrl)
                .onSuccess { details ->
                    _openedChannel.value = details
                }
                .onFailure { err ->
                    _channelError.value = err.message ?: "Không thể tải thông tin kênh. Vui lòng thử lại."
                }
            _isLoadingChannel.value = false
        }
    }

    fun reloadOpenedChannel() {
        val ch = _openedChannel.value ?: return
        openChannel(ch.url, ch.name, ch.avatarUrl)
    }

    fun closeChannel() {
        _isChannelOpen.value = false
    }

    fun toggleSubscribeOpenedChannel() {
        val ch = _openedChannel.value ?: return
        if (ch.url.isBlank()) return
        viewModelScope.launch {
            val added = localRepo.toggleSubscription(
                SubscribedChannel(
                    url = ch.url,
                    name = ch.name,
                    avatarUrl = ch.avatarUrl,
                    subscriberCount = ch.subscriberCount
                )
            )
            showSnackbar(if (added) "Đã đăng ký ${ch.name}" else "Đã hủy đăng ký ${ch.name}")
        }
    }

    fun loadHomeCategory(category: String) {
        _selectedCategory.value = category
        viewModelScope.launch {
            _feedError.value = null
            val st = localRepo.settingsFlow.first()

            if (category == "Dành cho bạn") {
                // 1. Hiện tức thì (< 0.1s) danh sách đã lưu trên máy để người dùng KHÔNG phải chờ xoay vòng!
                val instantCached = localRepo.cachedHomeFeedFlow.first().ifEmpty {
                    localRepo.recentRelatedFeedFlow.first()
                }
                val filteredInstant = FeedPersonalizer.filterVideos(
                    videos = instantCached,
                    hideLive = st.hideLiveStreamsOnHome,
                    hideSports = st.hideSportsOnHome,
                    hideShorts = st.hideShortsOnHome
                )
                if (filteredInstant.isNotEmpty()) {
                    _feedVideos.value = filteredInstant
                    _isLoadingFeed.value = false
                } else {
                    _isLoadingFeed.value = true
                }

                // 2. Làm mới ngầm có giới hạn thời gian (mỗi nguồn tối đa 4.5s -> không bao giờ bị treo!)
                val result = runCatching { buildForYouFeed(st) }
                result.onSuccess { videos ->
                    if (videos.isNotEmpty()) {
                        _feedVideos.value = videos
                        localRepo.saveCachedHomeFeed(videos)
                    }
                }.onFailure { err ->
                    if (_feedVideos.value.isEmpty()) {
                        _feedError.value = err.message ?: "Không thể tải danh sách đề xuất. Kiểm tra mạng và thử lại."
                    }
                }
                _isLoadingFeed.value = false
                return@launch
            }

            _isLoadingFeed.value = true
            val result = if (category == "Thịnh hành") {
                ytRepo.getTrendingVideos()
            } else {
                ytRepo.searchVideos(category)
            }
            result.onSuccess { videos ->
                _feedVideos.value = FeedPersonalizer.filterVideos(
                    videos = videos,
                    hideLive = st.hideLiveStreamsOnHome,
                    hideSports = st.hideSportsOnHome,
                    hideShorts = st.hideShortsOnHome
                )
            }.onFailure { err ->
                _feedError.value = err.message ?: "Không thể tải danh sách video. Kiểm tra mạng và thử lại."
            }
            _isLoadingFeed.value = false
        }
    }

    /**
     * Xây dựng Trang chủ "Dành cho bạn" hoàn toàn cục bộ, tốc độ cao:
     * Giới hạn tối đa 3 kênh ưu tiên + 1 chủ đề gần nhất, mỗi nguồn có timeout 4.5s
     * để 1 kênh chậm không bao giờ kéo chậm toàn bộ Trang chủ.
     */
    private suspend fun buildForYouFeed(st: UserSettings): List<VideoItem> = coroutineScope {
        val subs = localRepo.subscriptionsFlow.first()
        val history = localRepo.watchHistoryFlow.first()
        val searches = localRepo.searchHistoryFlow.first()
        val savedRelated = localRepo.recentRelatedFeedFlow.first()

        val watchedIds = history.map { YouTubeRepository.extractVideoId(it.url) }.toSet()

        val historyChannelUrls = history
            .mapNotNull { it.uploaderUrl.takeIf { u -> u.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }

        val targetChannelUrls = (subs.map { it.url } + historyChannelUrls)
            .distinct()
            .take(3)

        val channelTasks = targetChannelUrls.map { chUrl ->
            async {
                withTimeoutOrNull(4_500L) {
                    ytRepo.getChannelLatestVideos(chUrl).getOrDefault(emptyList()).take(6)
                }.orEmpty()
            }
        }

        val topicQueries = searches.take(1)
        val topicTasks = topicQueries.map { q ->
            async {
                withTimeoutOrNull(4_500L) {
                    ytRepo.searchVideos(q).getOrDefault(emptyList()).take(10)
                }.orEmpty()
            }
        }

        val dynamicSources = mutableListOf<List<VideoItem>>()
        if (savedRelated.isNotEmpty()) {
            dynamicSources.add(savedRelated)
        }
        dynamicSources.addAll(channelTasks.awaitAll())
        dynamicSources.addAll(topicTasks.awaitAll())

        var merged = FeedPersonalizer.buildPersonalizedForYouFeed(
            sources = dynamicSources,
            watchedVideoIds = watchedIds,
            hideLive = st.hideLiveStreamsOnHome,
            hideSports = st.hideSportsOnHome,
            hideShorts = st.hideShortsOnHome,
            limit = 50
        )

        if (merged.size < 8) {
            val fallbackNews = async {
                withTimeoutOrNull(5_000L) {
                    ytRepo.searchVideos("Tin tức phân tích thời sự podcast").getOrDefault(emptyList())
                }.orEmpty()
            }
            val fallbackTrending = async {
                withTimeoutOrNull(5_000L) {
                    ytRepo.getTrendingVideos().getOrDefault(emptyList())
                }.orEmpty()
            }
            merged = FeedPersonalizer.buildPersonalizedForYouFeed(
                sources = listOf(merged, fallbackNews.await(), fallbackTrending.await()),
                watchedVideoIds = watchedIds,
                hideLive = st.hideLiveStreamsOnHome,
                hideSports = st.hideSportsOnHome,
                hideShorts = st.hideShortsOnHome,
                limit = 50
            )
        }

        merged
    }

    fun openSearch() {
        _isSearchActive.value = true
        _hasSubmittedSearch.value = false
    }

    fun closeSearch() {
        _isSearchActive.value = false
        _searchQuery.value = ""
        _searchSuggestions.value = emptyList()
        _searchResults.value = emptyList()
        _hasSubmittedSearch.value = false
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        _hasSubmittedSearch.value = false
        suggestionJob?.cancel()
        if (query.isBlank()) {
            _searchSuggestions.value = emptyList()
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(220L)
            _searchSuggestions.value = ytRepo.getSearchSuggestions(query)
        }
    }

    fun submitSearch(rawQuery: String = _searchQuery.value) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return

        // Nếu người dùng dán trực tiếp link Danh sách phát hoặc Video YouTube -> mở ngay!
        val playlistUrl = YouTubeRepository.extractPlaylistUrl(trimmed)
        if (playlistUrl != null) {
            closeSearch()
            openRemotePlaylist(playlistUrl)
            return
        }
        val extractedUrl = YouTubeRepository.extractYouTubeUrl(trimmed)
        if (extractedUrl != null) {
            closeSearch()
            openVideo(extractedUrl)
            return
        }

        _searchQuery.value = trimmed
        _hasSubmittedSearch.value = true
        _searchSuggestions.value = emptyList()

        viewModelScope.launch {
            localRepo.addSearchQuery(trimmed)
            _isSearching.value = true
            ytRepo.searchVideos(trimmed)
                .onSuccess { _searchResults.value = it }
                .onFailure { showSnackbar("Lỗi tìm kiếm: ${it.message}") }
            _isSearching.value = false
        }
    }

    fun removeSearchHistory(query: String) {
        viewModelScope.launch { localRepo.removeSearchQuery(query) }
    }

    fun handleIncomingTextOrUrl(text: String?) {
        if (text.isNullOrBlank()) return
        val playlistUrl = YouTubeRepository.extractPlaylistUrl(text)
        if (playlistUrl != null) {
            openRemotePlaylist(playlistUrl)
            return
        }
        val url = YouTubeRepository.extractYouTubeUrl(text) ?: return
        openVideo(url)
    }

    fun openVideo(url: String, audioOnlyOverride: Boolean? = null, startFromBeginning: Boolean = false) {
        if (url.isBlank()) return
        saveCurrentProgressNow()
        loadVideoJob?.cancel()
        prefetchJob?.cancel()
        _isPlayerExpanded.value = true
        _isLoadingVideo.value = true
        _videoError.value = null
        _commentsPage.value = null
        _currentDislikeCount.value = -1L

        val preferAudio = audioOnlyOverride ?: settings.value.audioFirstDefault

        loadVideoJob = viewModelScope.launch {
            val result = ytRepo.getVideoDetails(url)
            result.onSuccess { details ->
                val prefHeight = settings.value.preferredQualityHeight
                val option = pickStreamOption(details, prefHeight, preferAudio)
                val resumePositionMs = if (!startFromBeginning && !details.isLive) {
                    val savedMs = localRepo.getSavedPositionMs(details.videoId)
                    com.ytbmod.app.data.LocalLibraryRepository.computeResumePositionMs(
                        savedPositionMs = savedMs,
                        durationSeconds = details.durationSeconds
                    )
                } else {
                    0L
                }
                playbackManager.playVideo(
                    details = details,
                    option = option,
                    startPositionMs = resumePositionMs,
                    playbackSpeed = settings.value.playbackSpeed,
                    autoPlay = true
                )
                if (resumePositionMs >= 5_000L) {
                    showSnackbar("Tiếp tục từ ${com.ytbmod.app.data.FormatUtils.formatDurationMs(resumePositionMs)}")
                }
                localRepo.addToWatchHistory(
                    VideoItem(
                        url = details.url,
                        title = details.title,
                        uploaderName = details.uploaderName,
                        uploaderUrl = details.uploaderUrl,
                        uploaderAvatarUrl = details.uploaderAvatarUrl,
                        thumbnailUrl = details.thumbnailUrl,
                        durationSeconds = details.durationSeconds,
                        viewCount = details.viewCount,
                        uploadDateText = details.uploadDateText,
                        isLive = details.isLive
                    )
                )
                loadComments(details.url)
                loadDislikeCount(details.videoId)

                // Lưu lại video liên quan cùng gu (đã lọc sạch Live/Thể thao/Shorts) để nuôi Trang chủ "Dành cho bạn"!
                val cleanRelated = FeedPersonalizer.filterVideos(
                    videos = details.relatedVideos,
                    hideLive = settings.value.hideLiveStreamsOnHome,
                    hideSports = settings.value.hideSportsOnHome,
                    hideShorts = settings.value.hideShortsOnHome
                )
                if (cleanRelated.isNotEmpty()) {
                    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        localRepo.saveRecentRelatedVideos(cleanRelated)
                    }
                }

                // Tự động nạp trước ngầm bài kế tiếp trong Hàng đợi (hoặc Video tiếp theo) khi dùng Wi-Fi
                val on4G = com.ytbmod.app.data.NetworkHelper.isOnCellularOrMetered(app)
                val shouldPrefetch = !(on4G && settings.value.dataSaver4G)
                val nextUrl = _playQueue.value.firstOrNull()?.url
                    ?: details.relatedVideos.firstOrNull()?.url
                if (shouldPrefetch && !nextUrl.isNullOrBlank() && nextUrl.startsWith("http")) {
                    prefetchJob = viewModelScope.launch {
                        delay(1500L)
                        ytRepo.prefetchVideoDetails(nextUrl)
                    }
                }
            }.onFailure { err ->
                _videoError.value = err.message ?: "Không thể tải video này. Vui lòng thử lại."
            }
            _isLoadingVideo.value = false
        }
    }

    private fun pickStreamOption(
        details: VideoDetails,
        preferredHeight: Int,
        audioOnly: Boolean
    ): VideoStreamOption? {
        if (audioOnly) {
            val useEco4G = settings.value.lowBitrateAudio4G &&
                com.ytbmod.app.data.NetworkHelper.isOnCellularOrMetered(app)
            if (useEco4G) {
                return details.streamOptions.firstOrNull { it.isAudioOnly && it.height == -1 }
                    ?: details.streamOptions.firstOrNull { it.isAudioOnly }
                    ?: details.streamOptions.firstOrNull()
            }
            return details.streamOptions.firstOrNull { it.isAudioOnly && it.height == 0 }
                ?: details.streamOptions.firstOrNull { it.isAudioOnly }
                ?: details.streamOptions.firstOrNull()
        }
        val videoOpts = details.streamOptions.filter { !it.isAudioOnly }
        return videoOpts.firstOrNull { it.height == preferredHeight }
            ?: videoOpts.minByOrNull { kotlin.math.abs(it.height - preferredHeight) }
            ?: details.streamOptions.firstOrNull()
    }

    private fun loadComments(videoUrl: String) {
        viewModelScope.launch {
            // Nhường 600ms đầu 100% băng thông cho ExoPlayer khởi phát Audio/Video siêu tốc!
            delay(600L)
            _isLoadingComments.value = true
            ytRepo.getComments(videoUrl)
                .onSuccess { _commentsPage.value = it }
                .onFailure { _commentsPage.value = CommentsPage(0, emptyList()) }
            _isLoadingComments.value = false
        }
    }

    private fun loadDislikeCount(videoId: String) {
        if (!settings.value.showDislikeCount || videoId.isBlank()) {
            _currentDislikeCount.value = -1L
            return
        }
        viewModelScope.launch {
            delay(800L)
            val dislikes = ytRepo.getDislikeCount(videoId)
            if (playbackState.value.currentVideo?.videoId == videoId) {
                _currentDislikeCount.value = dislikes
            }
        }
    }

    fun switchQuality(option: VideoStreamOption) {
        viewModelScope.launch {
            playbackManager.switchStreamOption(option)
            if (!option.isAudioOnly && option.height > 0) {
                localRepo.updatePreferredQuality(option.height)
            }
            showSnackbar("Đã chuyển sang ${option.label}")
        }
    }

    fun toggleAudioVideoMode() {
        val current = playbackState.value.currentVideo ?: return
        viewModelScope.launch {
            if (playbackState.value.isAudioOnly) {
                val videoOpt = pickStreamOption(
                    current,
                    settings.value.preferredQualityHeight,
                    audioOnly = false
                )
                if (videoOpt != null && !videoOpt.isAudioOnly) {
                    playbackManager.switchStreamOption(videoOpt)
                    showSnackbar("Đã chuyển sang xem Video (${videoOpt.label})")
                }
            } else {
                val audioOpt = current.streamOptions.firstOrNull { it.isAudioOnly }
                if (audioOpt != null) {
                    playbackManager.switchStreamOption(audioOpt)
                    showSnackbar("Đã chuyển sang Nghe Audio (tải trước 5–10 phút)")
                }
            }
        }
    }

    fun activateBackgroundAudioMode() {
        val current = playbackState.value.currentVideo ?: return
        val audioOpt = current.streamOptions.firstOrNull { it.isAudioOnly }
        viewModelScope.launch {
            if (audioOpt != null && !playbackState.value.isAudioOnly) {
                playbackManager.switchStreamOption(audioOpt)
            }
            showSnackbar("Đang nghe Audio (đệm sẵn 5–10p) — tắt màn hình ngay!")
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        playbackManager.setPlaybackSpeed(speed)
        viewModelScope.launch { localRepo.updatePlaybackSpeed(speed) }
    }

    fun minimizePlayer() {
        _isFullscreen.value = false
        _isPlayerExpanded.value = false
    }

    fun expandPlayer() {
        if (playbackState.value.currentVideo != null) {
            _isPlayerExpanded.value = true
        }
    }

    fun setFullscreen(enabled: Boolean) {
        _isFullscreen.value = enabled
    }

    fun saveCurrentProgressNow() {
        val st = playbackState.value
        val vid = st.currentVideo ?: return
        if (vid.isLive || vid.videoId.isBlank()) return
        val pos = st.currentPositionMs
        val dur = if (st.durationMs > 0L) st.durationMs else (vid.durationSeconds.coerceAtLeast(0L) * 1000L)
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            localRepo.saveVideoProgress(vid.videoId, pos, dur)
        }
    }

    fun closePlayer() {
        saveCurrentProgressNow()
        _isFullscreen.value = false
        _isPlayerExpanded.value = false
        playbackManager.stopAndClear()
    }

    // Settings & Headset controls
    fun setSeekStepSeconds(seconds: Int) {
        viewModelScope.launch {
            localRepo.updateSeekStep(seconds)
        }
    }

    fun adjustSeekStep(deltaSeconds: Int) {
        viewModelScope.launch {
            localRepo.adjustSeekStep(deltaSeconds)
        }
    }

    fun setHeadsetMode(mode: HeadsetMode) {
        viewModelScope.launch {
            localRepo.updateHeadsetMode(mode)
            val desc = when (mode) {
                HeadsetMode.SINGLE_TAP_SEEK -> "Tai nghe 1 nút: 1 bấm = Tua +${settings.value.seekStepSeconds}s"
                HeadsetMode.MULTI_TAP -> "Tai nghe 1 nút: Bấm 2 lần = Tua +${settings.value.seekStepSeconds}s"
                HeadsetMode.NORMAL -> "Tai nghe chế độ mặc định"
            }
            showSnackbar(desc)
        }
    }

    fun setMultiTapWindowMs(ms: Long) {
        viewModelScope.launch { localRepo.updateMultiTapWindowMs(ms) }
    }

    fun setBeepOnSeek(enabled: Boolean) {
        viewModelScope.launch { localRepo.updateBeepOnSeek(enabled) }
    }

    fun setAudioFirstDefault(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateAudioFirstDefault(enabled)
            showSnackbar(
                if (enabled) "Mặc định mở ở chế độ Nghe Audio siêu tốc"
                else "Mặc định mở ở chế độ Xem Video"
            )
        }
    }

    fun setDataSaver4G(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateDataSaver4G(enabled)
            showSnackbar(
                if (enabled) "Bật tiết kiệm 4G: Wi-Fi đệm 10p · 4G đệm 2.5p"
                else "Đã tắt giới hạn đệm 4G (luôn đệm sâu 5–10p)"
            )
        }
    }

    fun openOfflineItem(item: OfflineMediaItem) {
        val file = File(item.filePath)
        if (!file.exists()) {
            showSnackbar("File tải xuống không còn tồn tại.")
            viewModelScope.launch { downloadManager.deleteOfflineItem(item) }
            return
        }
        saveCurrentProgressNow()
        loadVideoJob?.cancel()
        prefetchJob?.cancel()
        _isPlayerExpanded.value = true
        _isLoadingVideo.value = false
        _videoError.value = null
        _commentsPage.value = null
        _currentDislikeCount.value = -1L

        val localUri = android.net.Uri.fromFile(file).toString()
        val opt = VideoStreamOption(
            label = "${item.qualityLabel} (Offline)",
            height = if (item.isAudioOnly) 0 else 720,
            videoUrl = localUri,
            audioUrl = null,
            isAudioOnly = item.isAudioOnly
        )
        val details = VideoDetails(
            url = item.url,
            videoId = item.videoId,
            title = item.title,
            description = "Đang phát từ bộ nhớ máy (Offline — 0% mạng 4G/Wi-Fi).",
            uploaderName = item.uploaderName,
            uploaderUrl = "",
            uploaderAvatarUrl = "",
            subscriberCount = -1L,
            viewCount = -1L,
            likeCount = -1L,
            uploadDateText = "Đã tải Offline",
            thumbnailUrl = item.thumbnailUrl,
            durationSeconds = item.durationSeconds,
            isLive = false,
            hlsUrl = null,
            bestAudioUrl = if (item.isAudioOnly) localUri else null,
            streamOptions = listOf(opt),
            subtitles = emptyList(),
            relatedVideos = offlineItems.value
                .filter { it.filePath != item.filePath }
                .map {
                    VideoItem(
                        url = it.filePath,
                        title = it.title,
                        uploaderName = "${it.uploaderName} · Offline",
                        thumbnailUrl = it.thumbnailUrl,
                        durationSeconds = it.durationSeconds
                    )
                },
            isOffline = true
        )

        viewModelScope.launch {
            val savedMs = localRepo.getSavedPositionMs(item.videoId)
            val resumeMs = com.ytbmod.app.data.LocalLibraryRepository.computeResumePositionMs(
                savedPositionMs = savedMs,
                durationSeconds = item.durationSeconds
            )
            playbackManager.playVideo(
                details = details,
                option = opt,
                startPositionMs = resumeMs,
                playbackSpeed = settings.value.playbackSpeed,
                autoPlay = true
            )
            if (resumeMs >= 5_000L) {
                showSnackbar("Offline · Tiếp tục từ ${com.ytbmod.app.data.FormatUtils.formatDurationMs(resumeMs)}")
            } else {
                showSnackbar("Đang phát Offline (không tốn 4G)")
            }
        }
    }

    fun playAllOfflineItems() {
        val list = offlineItems.value
        if (list.isEmpty()) return
        val rest = list.drop(1).map {
            VideoItem(
                url = it.filePath,
                title = it.title,
                uploaderName = "${it.uploaderName} · Offline",
                thumbnailUrl = it.thumbnailUrl,
                durationSeconds = it.durationSeconds
            )
        }
        _playQueue.value = rest
        openOfflineItem(list.first())
    }

    fun downloadCurrentVideo(audioOnly: Boolean) {
        val details = playbackState.value.currentVideo ?: return
        if (details.isOffline) {
            showSnackbar("Bài này đã ở sẵn trong bộ nhớ Offline rồi.")
            return
        }
        if (details.isLive) {
            showSnackbar("Không thể tải luồng trực tiếp (Live).")
            return
        }
        showSnackbar(if (audioOnly) "Đang tải Audio về máy..." else "Đang tải Video về máy...")
        downloadManager.startDownload(details, audioOnly) { result ->
            result.onSuccess { item ->
                val mb = item.fileSizeBytes / (1024f * 1024f)
                showSnackbar("Đã tải xong \"${item.title.take(24)}...\" (%.1f MB)".format(mb))
            }.onFailure { err ->
                showSnackbar("Lỗi tải: ${err.message}")
            }
        }
    }

    fun cancelDownload(videoId: String) {
        downloadManager.cancelDownload(videoId)
        showSnackbar("Đã hủy tải xuống")
    }

    fun deleteOfflineItem(item: OfflineMediaItem) {
        viewModelScope.launch {
            downloadManager.deleteOfflineItem(item)
            showSnackbar("Đã xóa file Offline")
        }
    }

    // Queue controls
    fun addToQueue(video: VideoItem) {
        val current = _playQueue.value.toMutableList()
        if (current.none { it.url == video.url }) {
            current.add(video)
            _playQueue.value = current
            showSnackbar("Đã thêm vào Hàng đợi (${current.size} bài)")
        } else {
            showSnackbar("Video đã có trong Hàng đợi")
        }
    }

    fun removeFromQueue(url: String) {
        _playQueue.value = _playQueue.value.filterNot { it.url == url }
    }

    fun playFromQueue(index: Int) {
        val current = _playQueue.value
        if (index !in current.indices) return
        val target = current[index]
        _playQueue.value = current.filterIndexed { i, _ -> i != index }
        openVideoOrOffline(target.url)
    }

    fun clearQueue() {
        _playQueue.value = emptyList()
        _previousTracks.value = emptyList()
        _activePlaylistTitle.value = null
        showSnackbar("Đã xóa Hàng đợi phát")
    }

    fun playNextNow() {
        handleTrackEnded()
    }

    // Subtitles & Sleep Timer
    fun selectSubtitle(subtitle: SubtitleOption?) {
        viewModelScope.launch {
            playbackManager.switchSubtitle(subtitle)
            showSnackbar(
                if (subtitle == null) "Đã tắt phụ đề"
                else "Phụ đề: ${subtitle.label}"
            )
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        viewModelScope.launch {
            playbackManager.setSleepTimer(minutes)
            val msg = when {
                minutes > 0 -> "Hẹn giờ tắt ngủ sau $minutes phút (có giảm âm êm dịu)"
                minutes == -1 -> "Hẹn giờ tắt ngủ sau khi hết video này"
                else -> "Đã tắt hẹn giờ ngủ"
            }
            showSnackbar(msg)
        }
    }

    // v2.0 Audio & Automation Settings
    fun setSponsorBlockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateSponsorBlockEnabled(enabled)
            showSnackbar(if (enabled) "Đã bật SponsorBlock (tự bỏ qua quảng cáo tài trợ)" else "Đã tắt SponsorBlock")
        }
    }

    fun setSkipSilenceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateSkipSilenceEnabled(enabled)
            showSnackbar(if (enabled) "Đã bật Bỏ qua khoảng lặng (Skip Silence)" else "Đã tắt Bỏ qua khoảng lặng")
        }
    }

    fun setVolumeBoostPercent(percent: Int) {
        viewModelScope.launch { localRepo.updateVolumeBoostPercent(percent) }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateAutoPlayNext(enabled)
            showSnackbar(if (enabled) "Đã bật Tự động phát bài tiếp theo" else "Đã tắt Tự động phát tiếp")
        }
    }

    fun setRepeatOne(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateRepeatOne(enabled)
            showSnackbar(if (enabled) "Đang bật Lặp lại 1 bài" else "Đã tắt Lặp lại")
        }
    }

    // Remote Bluetooth Key Learning
    fun startLearningRemoteKey(target: RemoteLearnTarget) {
        RemoteKeyBus.startLearning(target)
        RemoteKeyBus.reportSignal("Đang chờ tín hiệu từ Remote cho lệnh: ${target.labelVi}...")
    }

    fun cancelLearningRemoteKey() {
        RemoteKeyBus.cancelLearning()
    }

    fun clearRemoteKey(target: RemoteLearnTarget) {
        viewModelScope.launch {
            when (target) {
                RemoteLearnTarget.SEEK_FORWARD -> localRepo.updateRemoteSeekForwardKey(-1)
                RemoteLearnTarget.SEEK_BACKWARD -> localRepo.updateRemoteSeekBackwardKey(-1)
                RemoteLearnTarget.PLAY_PAUSE -> localRepo.updateRemotePlayPauseKey(-1)
                RemoteLearnTarget.NONE -> Unit
            }
            showSnackbar("Đã xóa nút ${target.labelVi}")
        }
    }

    fun setRemoteVolumeSeekScreenOff(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateRemoteVolumeSeekScreenOff(enabled)
            showSnackbar(
                if (enabled) "Đã bật: Nút Chụp ảnh / Volume trên Remote sẽ tua ±${settings.value.seekStepSeconds}s khi tắt màn hình"
                else "Đã tắt chế độ bắt nút Volume khi tắt màn hình"
            )
        }
    }

    fun setRemoteOnlyExternalDevice(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateRemoteOnlyExternalDevice(enabled)
            showSnackbar(
                if (enabled) "Tách riêng Remote Bluetooth — nút âm lượng trên thân máy hoạt động bình thường!"
                else "Cho phép nhận cả nút âm lượng trên thân điện thoại"
            )
        }
    }

    fun setRemoteScreenOffDoubleTap(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateRemoteScreenOffDoubleTap(enabled)
            showSnackbar(
                if (enabled) "Tắt màn hình: Bấm 1 lần = Âm lượng · Bấm nhanh 2 lần = Tua ±${settings.value.seekStepSeconds}s"
                else "Tắt màn hình: Bấm 1 lần nút Chụp ảnh trên Remote = Tua ngay"
            )
        }
    }

    fun setHideLiveStreamsOnHome(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateHideLiveStreamsOnHome(enabled)
            loadHomeCategory(_selectedCategory.value)
        }
    }

    fun setHideSportsOnHome(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateHideSportsOnHome(enabled)
            loadHomeCategory(_selectedCategory.value)
        }
    }

    fun setHideShortsOnHome(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateHideShortsOnHome(enabled)
            loadHomeCategory(_selectedCategory.value)
        }
    }

    fun setShowDislikeCount(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateShowDislikeCount(enabled)
            if (!enabled) _currentDislikeCount.value = -1L
        }
    }

    fun onHardwareKeyEvent(
        keyCode: Int,
        action: Int,
        repeatCount: Int,
        isExternalDevice: Boolean,
        deviceName: String
    ): Boolean {
        val learning = RemoteKeyBus.learningTarget.value
        if (learning != RemoteLearnTarget.NONE) {
            if (!RemoteKeyBus.isLearnableKey(keyCode)) return false
            if (action != android.view.KeyEvent.ACTION_DOWN) return true
            if (repeatCount > 0) return true

            val keyName = RemoteKeyBus.formatKeyName(keyCode)
            val screenOffCapable = RemoteKeyBus.isScreenOffSupportedKey(keyCode)
            val isVol = RemoteKeyBus.isVolumeKey(keyCode)
            val sourceTag = if (isExternalDevice) {
                "Remote Bluetooth (${deviceName.ifBlank { "External" }})"
            } else {
                "Nút trên thân điện thoại"
            }

            viewModelScope.launch {
                when (learning) {
                    RemoteLearnTarget.SEEK_FORWARD -> localRepo.updateRemoteSeekForwardKey(keyCode)
                    RemoteLearnTarget.SEEK_BACKWARD -> localRepo.updateRemoteSeekBackwardKey(keyCode)
                    RemoteLearnTarget.PLAY_PAUSE -> localRepo.updateRemotePlayPauseKey(keyCode)
                    RemoteLearnTarget.NONE -> Unit
                }
                if (isVol && !settings.value.remoteVolumeSeekScreenOff) {
                    localRepo.updateRemoteVolumeSeekScreenOff(true)
                }
            }

            val suffix = buildString {
                append("Nguồn: $sourceTag\n")
                if (isExternalDevice) {
                    append("✓ Đã tách biệt hoàn toàn với nút âm lượng trên thân máy!\n")
                }
                if (screenOffCapable) {
                    append("✓ Hỗ trợ cả khi TẮT màn hình!")
                } else {
                    append("• Hoạt động khi đang mở app")
                }
            }
            RemoteKeyBus.reportSignal("Đã học [$keyName] → ${learning.labelVi}\n$suffix")
            HeadsetEventBus.record("LEARN $keyName", "Gán lệnh: ${learning.labelVi} ($sourceTag)")
            RemoteKeyBus.cancelLearning()
            showSnackbar("Đã học phím $keyName từ $sourceTag")
            return true
        }

        // Khi MÀN HÌNH ĐANG MỞ: nút Volume (VOL+ / VOL-) LUÔN để tăng/giảm âm lượng bình thường!
        // Khi TẮT MÀN HÌNH: PlaybackService sẽ tự chuyển nút Chụp ảnh (VOL+) / VOL- thành tua ±Xs.
        if (RemoteKeyBus.isVolumeKey(keyCode)) {
            return false
        }

        if (settings.value.remoteOnlyExternalDevice && !isExternalDevice) {
            return false
        }

        val matched = RemoteKeyBus.matchLearnedAction(keyCode, settings.value)
        if (matched == RemoteMatchedAction.NONE) return false

        if (action != android.view.KeyEvent.ACTION_DOWN) return true
        if (repeatCount > 0) return true

        val step = settings.value.seekStepSeconds
        val keyName = RemoteKeyBus.formatKeyName(keyCode)
        when (matched) {
            RemoteMatchedAction.SEEK_FORWARD -> {
                playbackManager.seekBySeconds(step)
                HeadsetEventBus.record("REMOTE $keyName", "Tua tiến +${step}s")
                HeadsetEventBus.emitSeekNotice("Remote: Tua tiến +${step}s")
            }
            RemoteMatchedAction.SEEK_BACKWARD -> {
                playbackManager.seekBySeconds(-step)
                HeadsetEventBus.record("REMOTE $keyName", "Tua lùi -${step}s")
                HeadsetEventBus.emitSeekNotice("Remote: Tua lùi -${step}s")
            }
            RemoteMatchedAction.PLAY_PAUSE -> {
                playbackManager.togglePlayPause()
                HeadsetEventBus.record("REMOTE $keyName", "Phát / Tạm dừng")
            }
            RemoteMatchedAction.NONE -> Unit
        }
        return true
    }

    fun reportNonKeyRemoteGesture() {
        if (RemoteKeyBus.learningTarget.value != RemoteLearnTarget.NONE) {
            RemoteKeyBus.reportSignal(
                "Nút này trên remote giả lập vuốt cảm ứng (không gửi mã phím). Hãy thử bấm 2 nút tròn bên dưới (Quay phim / Chụp ảnh) để học lệnh!"
            )
        }
    }

    fun openRelatedOrOffline(url: String) {
        openVideoOrOffline(url)
    }

    fun setLowBitrateAudio4G(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.updateLowBitrateAudio4G(enabled)
            showSnackbar(
                if (enabled) "Audio 4G siêu nhẹ (~56kbps · ~25 MB/giờ)"
                else "Audio 4G chất lượng chuẩn (~128kbps · ~57 MB/giờ)"
            )
        }
    }

    fun refreshCacheSize() {
        val bytes = com.ytbmod.app.player.MediaCacheManager.getCacheSizeBytes(app)
        _mediaCacheMb.value = bytes / (1024f * 1024f)
    }

    fun clearMediaCache() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            com.ytbmod.app.player.MediaCacheManager.clearAllCache(app)
            refreshCacheSize()
        }
        showSnackbar("Đã dọn sạch bộ nhớ đệm Audio/Video")
    }

    fun clearHeadsetLogs() {
        HeadsetEventBus.clearLogs()
    }

    // Subscriptions & Playlists
    fun toggleSubscribeCurrentChannel() {
        val details = playbackState.value.currentVideo ?: return
        if (details.uploaderUrl.isBlank()) return
        viewModelScope.launch {
            val added = localRepo.toggleSubscription(
                SubscribedChannel(
                    url = details.uploaderUrl,
                    name = details.uploaderName,
                    avatarUrl = details.uploaderAvatarUrl,
                    subscriberCount = details.subscriberCount
                )
            )
            showSnackbar(if (added) "Đã đăng ký ${details.uploaderName}" else "Đã hủy đăng ký ${details.uploaderName}")
        }
    }

    fun refreshSubscriptionsFeed() {
        val subs = subscriptions.value
        if (subs.isEmpty()) {
            _subscriptionVideos.value = emptyList()
            return
        }
        viewModelScope.launch {
            _isLoadingSubFeed.value = true
            // Tải song song tối đa 8 kênh cùng lúc (nhanh gấp 5–8 lần so với tải tuần tự!)
            val aggregated = coroutineScope {
                subs.take(8).map { ch ->
                    async {
                        ytRepo.getChannelLatestVideos(ch.url)
                            .getOrDefault(emptyList())
                            .take(5)
                    }
                }.awaitAll().flatten()
            }
            _subscriptionVideos.value = aggregated
            _isLoadingSubFeed.value = false
        }
    }

    fun toggleVideoInPlaylist(playlistId: String, video: VideoItem) {
        viewModelScope.launch {
            val added = localRepo.toggleVideoInPlaylist(playlistId, video)
            showSnackbar(if (added) "Đã thêm vào danh sách phát" else "Đã xóa khỏi danh sách phát")
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            localRepo.createPlaylist(name)
            showSnackbar("Đã tạo danh sách phát \"$name\"")
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            localRepo.clearWatchHistory()
            showSnackbar("Đã xóa lịch sử xem")
        }
    }

    fun showSnackbar(msg: String) {
        _snackbarMessage.value = msg
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    override fun onCleared() {
        playbackManager.release()
        super.onCleared()
    }
}
