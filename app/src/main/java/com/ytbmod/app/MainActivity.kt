package com.ytbmod.app

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ytbmod.app.ui.MainTab
import com.ytbmod.app.ui.MainViewModel
import com.ytbmod.app.ui.components.MiniPlayerBar
import com.ytbmod.app.ui.player.VancedPlayerScreen
import com.ytbmod.app.ui.screens.ChannelScreen
import com.ytbmod.app.ui.screens.HomeScreen
import com.ytbmod.app.ui.screens.LibraryScreen
import com.ytbmod.app.ui.screens.PlaylistScreen
import com.ytbmod.app.ui.screens.SettingsScreen
import com.ytbmod.app.ui.screens.SubscriptionsScreen
import com.ytbmod.app.ui.theme.VancedColors
import com.ytbmod.app.ui.theme.YtbModTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var isInPipModeState by mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Notification control permission result */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNotificationPermissionIfNeeded()
        handleIntent(intent)

        setContent {
            YtbModTheme {
                YtbModRoot(
                    viewModel = viewModel,
                    isInPipMode = isInPipModeState,
                    onEnterPip = { enterVideoPipMode() },
                    onFullscreenChanged = { full -> applyFullscreenMode(full) }
                )
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val dev = event.device
        val isExternal = com.ytbmod.app.player.RemoteKeyBus.isExternalHardwareDevice(dev)
        val devName = dev?.name.orEmpty()
        if (viewModel.onHardwareKeyEvent(event.keyCode, event.action, event.repeatCount, isExternal, devName)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (ev.isFromSource(InputDevice.SOURCE_MOUSE) || ev.isFromSource(InputDevice.SOURCE_TOUCHPAD)) {
            viewModel.reportNonKeyRemoteGesture()
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun onStart() {
        super.onStart()
        viewModel.playbackManager.setUiForeground(visible = true, inPipMode = isInPipModeState)
    }

    override fun onPause() {
        viewModel.saveCurrentProgressNow()
        super.onPause()
    }

    override fun onStop() {
        viewModel.saveCurrentProgressNow()
        viewModel.playbackManager.setUiForeground(visible = false, inPipMode = isInPipModeState)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                viewModel.handleIncomingTextOrUrl(sharedText)
            }
            Intent.ACTION_VIEW -> {
                val uriStr = intent.dataString
                viewModel.handleIncomingTextOrUrl(uriStr)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun enterVideoPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Nếu đang xem video mở rộng (không phải chế độ chỉ âm thanh), tự động thu nhỏ sang PiP khi bấm Home
        val st = viewModel.playbackState.value
        if (viewModel.isPlayerExpanded.value && st.isPlaying && !st.isAudioOnly) {
            enterVideoPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeState = isInPictureInPictureMode
        viewModel.playbackManager.setUiForeground(visible = true, inPipMode = isInPictureInPictureMode)
    }

    private fun applyFullscreenMode(fullscreen: Boolean) {
        requestedOrientation = if (fullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                if (fullscreen) {
                    controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    controller.systemBarsBehavior =
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                } else {
                    controller.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                }
            }
        }
    }
}

@Composable
private fun YtbModRoot(
    viewModel: MainViewModel,
    isInPipMode: Boolean,
    onEnterPip: () -> Unit,
    onFullscreenChanged: (Boolean) -> Unit
) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val feedVideos by viewModel.feedVideos.collectAsState()
    val isLoadingFeed by viewModel.isLoadingFeed.collectAsState()
    val feedError by viewModel.feedError.collectAsState()

    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchSuggestions by viewModel.searchSuggestions.collectAsState()
    val searchHistory by viewModel.searchHistory.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val hasSubmittedSearch by viewModel.hasSubmittedSearch.collectAsState()

    val isPlayerExpanded by viewModel.isPlayerExpanded.collectAsState()
    val isFullscreen by viewModel.isFullscreen.collectAsState()
    val isLoadingVideo by viewModel.isLoadingVideo.collectAsState()
    val videoError by viewModel.videoError.collectAsState()
    val commentsPage by viewModel.commentsPage.collectAsState()
    val isLoadingComments by viewModel.isLoadingComments.collectAsState()
    val currentDislikeCount by viewModel.currentDislikeCount.collectAsState()

    val settings by viewModel.settings.collectAsState()
    val watchHistory by viewModel.watchHistory.collectAsState()
    val subscriptions by viewModel.subscriptions.collectAsState()
    val subscriptionVideos by viewModel.subscriptionVideos.collectAsState()
    val isLoadingSubFeed by viewModel.isLoadingSubFeed.collectAsState()
    val openedChannel by viewModel.openedChannel.collectAsState()
    val isChannelOpen by viewModel.isChannelOpen.collectAsState()
    val isLoadingChannel by viewModel.isLoadingChannel.collectAsState()
    val channelError by viewModel.channelError.collectAsState()
    val openedPlaylist by viewModel.openedPlaylist.collectAsState()
    val isPlaylistOpen by viewModel.isPlaylistOpen.collectAsState()
    val isLoadingPlaylist by viewModel.isLoadingPlaylist.collectAsState()
    val playlistError by viewModel.playlistError.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val videoProgressMap by viewModel.videoProgressMap.collectAsState()
    val offlineItems by viewModel.offlineItems.collectAsState()
    val activeDownloads by viewModel.activeDownloads.collectAsState()
    val playQueue by viewModel.playQueue.collectAsState()
    val previousTracks by viewModel.previousTracks.collectAsState()
    val activePlaylistTitle by viewModel.activePlaylistTitle.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val sleepTimerState by viewModel.sleepTimerState.collectAsState()
    val sponsorSegments by viewModel.sponsorSegments.collectAsState()
    val headsetLogs by viewModel.headsetLogs.collectAsState()
    val remoteLearningTarget by viewModel.remoteLearningTarget.collectAsState()
    val remoteLastSignal by viewModel.remoteLastSignal.collectAsState()
    val mediaCacheMb by viewModel.mediaCacheMb.collectAsState()
    val appUpdateState by viewModel.appUpdateState.collectAsState()
    val updateBannerDismissed by viewModel.updateBannerDismissed.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val seekToast by viewModel.seekToast.collectAsState()
    val activityContext = androidx.compose.ui.platform.LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(isFullscreen) {
        onFullscreenChanged(isFullscreen)
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    LaunchedEffect(seekToast) {
        val notice = seekToast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(notice.second)
    }

    // Handle Back Navigation smoothly like YouTube Vanced
    BackHandler(enabled = isFullscreen || isPlayerExpanded || isPlaylistOpen || isChannelOpen || isSearchActive) {
        when {
            isFullscreen -> viewModel.setFullscreen(false)
            isPlayerExpanded -> viewModel.minimizePlayer()
            isPlaylistOpen -> viewModel.closeRemotePlaylist()
            isChannelOpen -> viewModel.closeChannel()
            isSearchActive -> viewModel.closeSearch()
        }
    }

    val isSubscribed = remember(playbackState.currentVideo, subscriptions) {
        val chUrl = playbackState.currentVideo?.uploaderUrl.orEmpty()
        chUrl.isNotBlank() && subscriptions.any { it.url == chUrl }
    }

    val isOpenedChannelSubscribed = remember(openedChannel, subscriptions) {
        val chUrl = openedChannel?.url.orEmpty()
        chUrl.isNotBlank() && subscriptions.any { it.url == chUrl }
    }

    // Full-screen / Expanded Player Layer
    if (isPlayerExpanded || isInPipMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VancedColors.Black)
                .then(if (!isFullscreen && !isInPipMode) Modifier.statusBarsPadding() else Modifier)
        ) {
            VancedPlayerScreen(
                player = viewModel.playbackManager.mediaPlayer,
                playbackState = playbackState,
                settings = settings,
                sleepTimerState = sleepTimerState,
                sponsorSegments = sponsorSegments,
                playQueue = playQueue,
                hasPreviousTrack = previousTracks.isNotEmpty(),
                activePlaylistTitle = activePlaylistTitle,
                activeDownloads = activeDownloads,
                isLoadingVideo = isLoadingVideo,
                videoError = videoError,
                isFullscreen = isFullscreen,
                isInPipMode = isInPipMode,
                isSubscribed = isSubscribed,
                commentsPage = commentsPage,
                isLoadingComments = isLoadingComments,
                dislikeCount = currentDislikeCount,
                playlists = playlists,
                videoProgressMap = videoProgressMap,
                onMinimize = { viewModel.minimizePlayer() },
                onToggleFullscreen = { viewModel.setFullscreen(!isFullscreen) },
                onEnterPip = onEnterPip,
                onToggleAudioVideo = { viewModel.toggleAudioVideoMode() },
                onTogglePlayPause = { viewModel.playbackManager.togglePlayPause() },
                onSeekTo = { viewModel.playbackManager.seekTo(it) },
                onSeekBySeconds = { viewModel.playbackManager.seekBySeconds(it) },
                onAdjustSeekStep = { viewModel.adjustSeekStep(it) },
                onSetSeekStep = { viewModel.setSeekStepSeconds(it) },
                onSetHeadsetMode = { viewModel.setHeadsetMode(it) },
                onSwitchQuality = { viewModel.switchQuality(it) },
                onSelectSubtitle = { viewModel.selectSubtitle(it) },
                onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                onSetTemporarySpeed = { viewModel.playbackManager.setTemporarySpeed(it) },
                onSetSleepTimerMinutes = { viewModel.setSleepTimerMinutes(it) },
                onSetVolumeBoost = { viewModel.setVolumeBoostPercent(it) },
                onSetSkipSilence = { viewModel.setSkipSilenceEnabled(it) },
                onSetSponsorBlock = { viewModel.setSponsorBlockEnabled(it) },
                onSetAutoPlayNext = { viewModel.setAutoPlayNext(it) },
                onSetRepeatOne = { viewModel.setRepeatOne(it) },
                onDownloadCurrent = { audioOnly -> viewModel.downloadCurrentVideo(audioOnly) },
                onAddToQueue = { viewModel.addToQueue(it) },
                onRemoveFromQueue = { viewModel.removeFromQueue(it) },
                onPlayFromQueue = { viewModel.playFromQueue(it) },
                onPlayPreviousTrack = { viewModel.playPreviousTrack() },
                onPlayNextTrack = { viewModel.playNextNow() },
                onClearQueue = { viewModel.clearQueue() },
                onOpenChannel = { url, name, avatar -> viewModel.openChannel(url, name, avatar) },
                onToggleSubscribe = { viewModel.toggleSubscribeCurrentChannel() },
                onToggleVideoInPlaylist = { plId, vid -> viewModel.toggleVideoInPlaylist(plId, vid) },
                onOpenRelatedVideo = { url -> viewModel.openRelatedOrOffline(url) },
                onRetry = {
                    val url = playbackState.currentVideo?.url
                    if (!url.isNullOrBlank()) viewModel.openVideo(url)
                }
            )
            SnackbarHost(hostState = snackbarHostState)
        }
        return
    }

    // Main Scaffold with MiniPlayer + Vanced Bottom Navigation
    Scaffold(
        containerColor = VancedColors.Black,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (playbackState.currentVideo != null) {
                    MiniPlayerBar(
                        playbackState = playbackState,
                        seekStepSeconds = settings.seekStepSeconds,
                        onExpand = { viewModel.expandPlayer() },
                        onTogglePlayPause = { viewModel.playbackManager.togglePlayPause() },
                        onSeekForward = { viewModel.playbackManager.seekBySeconds(settings.seekStepSeconds) },
                        onClose = { viewModel.closePlayer() }
                    )
                }
                NavigationBar(
                    containerColor = VancedColors.Black,
                    contentColor = Color.White
                ) {
                    val tabs = listOf(
                        MainTab.HOME to Icons.Default.Home,
                        MainTab.SUBSCRIPTIONS to Icons.Default.Subscriptions,
                        MainTab.LIBRARY to Icons.Default.VideoLibrary,
                        MainTab.SETTINGS to Icons.Default.Headphones
                    )
                    tabs.forEach { (tab, icon) ->
                        val selected = selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = { Icon(imageVector = icon, contentDescription = tab.label) },
                            label = { Text(text = tab.label, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Color.White,
                                unselectedIconColor = VancedColors.TextSecondary,
                                unselectedTextColor = VancedColors.TextSecondary,
                                indicatorColor = VancedColors.Elevated
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VancedColors.Black)
                .statusBarsPadding()
                .padding(innerPadding)
        ) {
            if (isPlaylistOpen) {
                PlaylistScreen(
                    playlist = openedPlaylist,
                    isLoading = isLoadingPlaylist,
                    error = playlistError,
                    videoProgressMap = videoProgressMap,
                    onBack = { viewModel.closeRemotePlaylist() },
                    onRetry = { viewModel.reloadOpenedPlaylist() },
                    onPlayAll = { shuffle ->
                        val pl = openedPlaylist
                        if (pl != null) {
                            viewModel.playVideoList(pl.name, pl.videos, 0, shuffle)
                        }
                    },
                    onPlayFromIndex = { idx ->
                        val pl = openedPlaylist
                        if (pl != null) {
                            viewModel.playVideoList(pl.name, pl.videos, idx, false)
                        }
                    },
                    onAddAllToQueue = {
                        val pl = openedPlaylist
                        if (pl != null) {
                            viewModel.addListToQueue(pl.videos, pl.name)
                        }
                    },
                    onSaveToLibrary = { viewModel.saveOpenedPlaylistToLibrary() },
                    onOpenChannel = { url, name, avatar -> viewModel.openChannel(url, name, avatar) },
                    onAddVideoToQueue = { viewModel.addToQueue(it) }
                )
            } else if (isChannelOpen) {
                ChannelScreen(
                    channel = openedChannel,
                    isLoading = isLoadingChannel,
                    error = channelError,
                    isSubscribed = isOpenedChannelSubscribed,
                    videoProgressMap = videoProgressMap,
                    onBack = { viewModel.closeChannel() },
                    onRetry = { viewModel.reloadOpenedChannel() },
                    onToggleSubscribe = { viewModel.toggleSubscribeOpenedChannel() },
                    onOpenVideo = { viewModel.openVideo(it) },
                    onPlayAllChannelVideos = { vids, chName ->
                        viewModel.playVideoList(chName, vids, 0, false)
                    },
                    onOpenPlaylist = { pl ->
                        viewModel.openRemotePlaylist(pl.url, pl.name, pl.thumbnailUrl)
                    },
                    onPlayPlaylistImmediately = { pl ->
                        viewModel.playRemotePlaylistImmediately(pl.url, pl.name, false)
                    },
                    onAddToQueue = { viewModel.addToQueue(it) }
                )
            } else when (selectedTab) {
                MainTab.HOME -> HomeScreen(
                    selectedCategory = selectedCategory,
                    feedVideos = feedVideos,
                    isLoadingFeed = isLoadingFeed,
                    feedError = feedError,
                    isSearchActive = isSearchActive,
                    searchQuery = searchQuery,
                    searchSuggestions = searchSuggestions,
                    searchHistory = searchHistory,
                    searchResults = searchResults,
                    videoProgressMap = videoProgressMap,
                    isSearching = isSearching,
                    hasSubmittedSearch = hasSubmittedSearch,
                    appUpdateState = appUpdateState,
                    updateBannerDismissed = updateBannerDismissed,
                    onSelectCategory = { viewModel.loadHomeCategory(it) },
                    onRefresh = { viewModel.loadHomeCategory(selectedCategory) },
                    onOpenSearch = { viewModel.openSearch() },
                    onCloseSearch = { viewModel.closeSearch() },
                    onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
                    onSubmitSearch = { viewModel.submitSearch(it) },
                    onRemoveSearchHistory = { viewModel.removeSearchHistory(it) },
                    onOpenVideo = { viewModel.openVideo(it) },
                    onTriggerUpdate = { viewModel.downloadAndInstallUpdate(activityContext) },
                    onDismissUpdateBanner = { viewModel.dismissUpdateBanner() }
                )

                MainTab.SUBSCRIPTIONS -> SubscriptionsScreen(
                    subscriptions = subscriptions,
                    videos = subscriptionVideos,
                    videoProgressMap = videoProgressMap,
                    isLoading = isLoadingSubFeed,
                    onRefresh = { viewModel.refreshSubscriptionsFeed() },
                    onOpenChannel = { ch -> viewModel.openChannel(ch.url, ch.name, ch.avatarUrl) },
                    onOpenVideo = { viewModel.openVideo(it) }
                )

                MainTab.LIBRARY -> LibraryScreen(
                    watchHistory = watchHistory,
                    playlists = playlists,
                    offlineItems = offlineItems,
                    activeDownloads = activeDownloads,
                    videoProgressMap = videoProgressMap,
                    onOpenVideo = { viewModel.openVideo(it) },
                    onPlayPlaylist = { title, vids, startIdx, shuffle ->
                        viewModel.playVideoList(title, vids, startIdx, shuffle)
                    },
                    onOpenOfflineItem = { viewModel.openOfflineItem(it) },
                    onPlayAllOffline = { viewModel.playAllOfflineItems() },
                    onDeleteOfflineItem = { viewModel.deleteOfflineItem(it) },
                    onCancelDownload = { viewModel.cancelDownload(it) },
                    onCreatePlaylist = { viewModel.createPlaylist(it) },
                    onClearHistory = { viewModel.clearWatchHistory() }
                )

                MainTab.SETTINGS -> {
                    LaunchedEffect(Unit) { viewModel.refreshCacheSize() }
                    SettingsScreen(
                        settings = settings,
                        headsetLogs = headsetLogs,
                        remoteLearningTarget = remoteLearningTarget,
                        remoteLastSignal = remoteLastSignal,
                        mediaCacheMb = mediaCacheMb,
                        appUpdateState = appUpdateState,
                        onCheckForUpdate = { viewModel.checkForUpdateManual() },
                        onDownloadOrInstallUpdate = { viewModel.downloadAndInstallUpdate(activityContext) },
                        onCancelUpdateDownload = { viewModel.cancelUpdateDownload() },
                        onSetSeekStep = { viewModel.setSeekStepSeconds(it) },
                        onAdjustSeekStep = { viewModel.adjustSeekStep(it) },
                        onSetHeadsetMode = { viewModel.setHeadsetMode(it) },
                        onSetMultiTapWindowMs = { viewModel.setMultiTapWindowMs(it) },
                        onSetBeepOnSeek = { viewModel.setBeepOnSeek(it) },
                        onSetAudioFirstDefault = { viewModel.setAudioFirstDefault(it) },
                        onSetDataSaver4G = { viewModel.setDataSaver4G(it) },
                        onSetLowBitrateAudio4G = { viewModel.setLowBitrateAudio4G(it) },
                        onSetSponsorBlock = { viewModel.setSponsorBlockEnabled(it) },
                        onSetSkipSilence = { viewModel.setSkipSilenceEnabled(it) },
                        onSetVolumeBoost = { viewModel.setVolumeBoostPercent(it) },
                        onSetAutoPlayNext = { viewModel.setAutoPlayNext(it) },
                        onStartLearningRemoteKey = { viewModel.startLearningRemoteKey(it) },
                        onCancelLearningRemoteKey = { viewModel.cancelLearningRemoteKey() },
                        onClearRemoteKey = { viewModel.clearRemoteKey(it) },
                        onSetRemoteVolumeSeekScreenOff = { viewModel.setRemoteVolumeSeekScreenOff(it) },
                        onSetRemoteOnlyExternalDevice = { viewModel.setRemoteOnlyExternalDevice(it) },
                        onSetRemoteScreenOffDoubleTap = { viewModel.setRemoteScreenOffDoubleTap(it) },
                        onSetHideLiveStreamsOnHome = { viewModel.setHideLiveStreamsOnHome(it) },
                        onSetHideSportsOnHome = { viewModel.setHideSportsOnHome(it) },
                        onSetHideShortsOnHome = { viewModel.setHideShortsOnHome(it) },
                        onSetShowDislikeCount = { viewModel.setShowDislikeCount(it) },
                        onClearMediaCache = { viewModel.clearMediaCache() },
                        onClearLogs = { viewModel.clearHeadsetLogs() }
                    )
                }
            }
        }
    }
}
