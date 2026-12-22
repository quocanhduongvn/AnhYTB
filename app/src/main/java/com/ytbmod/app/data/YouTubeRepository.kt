package com.ytbmod.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Request
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.comments.CommentsInfo
import org.schabi.newpipe.extractor.comments.CommentsInfoItem
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

class YouTubeRepository {

    private data class CachedVideo(
        val fetchedAtMs: Long,
        val details: VideoDetails
    )

    @Serializable
    private data class RtdResponse(
        val dislikes: Long = -1L
    )

    private val detailsCache = ConcurrentHashMap<String, CachedVideo>()
    private val dislikeCache = ConcurrentHashMap<String, Long>()
    private val rtdJson = Json { ignoreUnknownKeys = true }

    private val rtdClient by lazy {
        OkHttpDownloader.okHttpClient.newBuilder()
            .connectTimeout(3, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(4, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    companion object {
        private const val CACHE_TTL_MS = 20 * 60 * 1000L // 20 phút
        private val initialized = AtomicBoolean(false)

        fun ensureInitialized() {
            if (initialized.compareAndSet(false, true)) {
                NewPipe.init(
                    OkHttpDownloader.instance,
                    Localization("vi", "VN"),
                    ContentCountry("VN")
                )
            }
        }

        private val YOUTUBE_URL_REGEX = Regex(
            "(https?://)?(www\\.|m\\.)?(youtube\\.com/(watch\\?v=|shorts/|live/)|youtu\\.be/)[\\w\\-?&=+%#/]+",
            RegexOption.IGNORE_CASE
        )

        private val YOUTUBE_PLAYLIST_URL_REGEX = Regex(
            "(https?://)?(www\\.|m\\.)?youtube\\.com/playlist\\?list=[\\w\\-?&=+%#/]+",
            RegexOption.IGNORE_CASE
        )

        private val VIDEO_ID_REGEX = Regex(
            "(?:v=|youtu\\.be/|shorts/|live/)([A-Za-z0-9_-]{11})"
        )

        fun extractPlaylistUrl(input: String): String? {
            val match = YOUTUBE_PLAYLIST_URL_REGEX.find(input.trim()) ?: return null
            val raw = match.value
            return if (raw.startsWith("http", ignoreCase = true)) raw else "https://$raw"
        }

        fun extractYouTubeUrl(input: String): String? {
            val match = YOUTUBE_URL_REGEX.find(input.trim()) ?: return null
            val raw = match.value
            return if (raw.startsWith("http", ignoreCase = true)) raw else "https://$raw"
        }

        fun extractVideoId(url: String): String {
            return VIDEO_ID_REGEX.find(url)?.groupValues?.getOrNull(1)
                ?: url.hashCode().toString()
        }
    }

    init {
        ensureInitialized()
    }

    suspend fun getTrendingVideos(): Result<List<VideoItem>> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInitialized()
            val yt = ServiceList.YouTube
            val kioskUrl = yt.kioskList.defaultKioskExtractor.url
            val kioskInfo = KioskInfo.getInfo(yt, kioskUrl)
            kioskInfo.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .map { it.toVideoItem() }
        }
    }

    suspend fun searchVideos(query: String): Result<List<VideoItem>> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInitialized()
            val yt = ServiceList.YouTube
            val qh = yt.searchQHFactory.fromQuery(query.trim(), listOf("videos"), "")
            val searchInfo = SearchInfo.getInfo(yt, qh)
            searchInfo.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .map { it.toVideoItem() }
        }
    }

    suspend fun getSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        runCatching {
            ensureInitialized()
            ServiceList.YouTube.suggestionExtractor.suggestionList(query.trim())
        }.getOrDefault(emptyList())
    }

    suspend fun prefetchVideoDetails(url: String) {
        if (url.isBlank()) return
        val vidKey = extractVideoId(url)
        val cached = detailsCache[vidKey]
        if (cached != null && System.currentTimeMillis() - cached.fetchedAtMs < CACHE_TTL_MS) {
            return
        }
        getVideoDetails(url)
    }

    suspend fun getVideoDetails(url: String, forceRefresh: Boolean = false): Result<VideoDetails> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureInitialized()
                val vidId = extractVideoId(url)
                if (!forceRefresh) {
                    val cached = detailsCache[vidId]
                    if (cached != null && System.currentTimeMillis() - cached.fetchedAtMs < CACHE_TTL_MS) {
                        return@runCatching cached.details
                    }
                }

                val info = StreamInfo.getInfo(ServiceList.YouTube, url)

                val isLive = info.streamType == StreamType.LIVE_STREAM ||
                    info.streamType == StreamType.AUDIO_LIVE_STREAM

                val validAudioStreams = info.audioStreams
                    .filter { it.isUrl && it.content.isNotBlank() }

                val fastAudio = validAudioStreams
                    .sortedWith(
                        compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                            it.format?.mimeType?.contains("mp4", ignoreCase = true) == true ||
                                it.format?.mimeType?.contains("m4a", ignoreCase = true) == true
                        }.thenBy {
                            kotlin.math.abs((if (it.averageBitrate > 0) it.averageBitrate else 128) - 128)
                        }
                    )
                    .firstOrNull()

                // Luồng Audio siêu tiết kiệm 4G (~48–64kbps: nghe 1 tiếng chỉ tốn ~25 MB!)
                val ecoAudio = validAudioStreams
                    .filter { it.averageBitrate in 32..80 }
                    .minByOrNull { kotlin.math.abs(it.averageBitrate - 56) }
                    ?: validAudioStreams.minByOrNull {
                        if (it.averageBitrate > 0) it.averageBitrate else 128
                    }

                val bestAudioUrl = fastAudio?.content
                val ecoAudioUrl = ecoAudio?.content

                val optionsMap = linkedMapOf<Int, VideoStreamOption>()

                // 1. Prefer video-only + bestAudio merging for crisp 720p/1080p
                if (!bestAudioUrl.isNullOrBlank()) {
                    val videoOnlyCandidates = info.videoOnlyStreams
                        .filter { it.isUrl && it.content.isNotBlank() && it.height > 0 }
                        .sortedWith(
                            compareByDescending<org.schabi.newpipe.extractor.stream.VideoStream> { it.height }
                                .thenByDescending {
                                    it.format?.mimeType?.contains("mp4", ignoreCase = true) == true
                                }
                                .thenByDescending { it.fps }
                        )
                    for (vs in videoOnlyCandidates) {
                        if (vs.height <= 1080 && !optionsMap.containsKey(vs.height)) {
                            optionsMap[vs.height] = VideoStreamOption(
                                label = "${vs.height}p",
                                height = vs.height,
                                videoUrl = vs.content,
                                audioUrl = bestAudioUrl,
                                isAudioOnly = false
                            )
                        }
                    }
                }

                // 2. Fallback / additional muxed streams (usually 360p/720p)
                val muxedCandidates = info.videoStreams
                    .filter { it.isUrl && it.content.isNotBlank() }
                    .sortedByDescending { it.height }
                for (vs in muxedCandidates) {
                    val h = if (vs.height > 0) vs.height else 360
                    if (!optionsMap.containsKey(h)) {
                        optionsMap[h] = VideoStreamOption(
                            label = "${h}p",
                            height = h,
                            videoUrl = vs.content,
                            audioUrl = null,
                            isAudioOnly = false
                        )
                    }
                }

                val sortedOptions = mutableListOf<VideoStreamOption>()

                // Đặt "Chỉ âm thanh" lên đầu danh sách lựa chọn
                if (!bestAudioUrl.isNullOrBlank()) {
                    sortedOptions.add(
                        VideoStreamOption(
                            label = "Chỉ âm thanh (Chuẩn ~128kbps)",
                            height = 0,
                            videoUrl = bestAudioUrl,
                            audioUrl = null,
                            isAudioOnly = true
                        )
                    )
                }
                if (!ecoAudioUrl.isNullOrBlank() && ecoAudioUrl != bestAudioUrl) {
                    sortedOptions.add(
                        VideoStreamOption(
                            label = "Chỉ âm thanh (Siêu tiết kiệm 4G ~56kbps)",
                            height = -1,
                            videoUrl = ecoAudioUrl,
                            audioUrl = null,
                            isAudioOnly = true
                        )
                    )
                }
                sortedOptions.addAll(optionsMap.values.sortedByDescending { it.height })

                val related = info.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .map { it.toVideoItem() }

                val subtitleMap = linkedMapOf<String, SubtitleOption>()
                val rawSubs = info.subtitles
                    .filter { it.isUrl && it.content.isNotBlank() }
                    .sortedWith(
                        compareBy<org.schabi.newpipe.extractor.stream.SubtitlesStream> { it.isAutoGenerated }
                            .thenBy {
                                when (it.format) {
                                    MediaFormat.VTT -> 0
                                    MediaFormat.TTML -> 1
                                    MediaFormat.SRT -> 2
                                    else -> 3
                                }
                            }
                    )
                for (sub in rawSubs) {
                    val mime = when (sub.format) {
                        MediaFormat.VTT -> "text/vtt"
                        MediaFormat.TTML -> "application/ttml+xml"
                        MediaFormat.SRT -> "application/x-subrip"
                        else -> continue
                    }
                    val langTag = sub.languageTag.orEmpty().ifBlank { "und" }
                    if (!subtitleMap.containsKey(langTag)) {
                        val baseName = sub.displayLanguageName.orEmpty().ifBlank { langTag }
                        val label = if (sub.isAutoGenerated) "$baseName (Tự động)" else baseName
                        subtitleMap[langTag] = SubtitleOption(
                            languageCode = langTag,
                            label = label,
                            url = sub.content,
                            mimeType = mime,
                            isAutoGenerated = sub.isAutoGenerated
                        )
                    }
                }
                val sortedSubtitles = subtitleMap.values.sortedWith(
                    compareBy<SubtitleOption> {
                        when {
                            it.languageCode.startsWith("vi", ignoreCase = true) -> 0
                            it.languageCode.startsWith("en", ignoreCase = true) -> 1
                            else -> 2
                        }
                    }.thenBy { it.isAutoGenerated }.thenBy { it.label }
                )

                val chapters = info.streamSegments
                    .filter { it.title.isNotBlank() && it.startTimeSeconds >= 0 }
                    .map { seg ->
                        VideoChapter(
                            title = seg.title.trim(),
                            startSeconds = seg.startTimeSeconds
                        )
                    }
                    .sortedBy { it.startSeconds }

                val details = VideoDetails(
                    url = info.url.ifBlank { url },
                    videoId = vidId,
                    title = info.name.orEmpty(),
                    description = info.description?.content.orEmpty(),
                    uploaderName = info.uploaderName.orEmpty(),
                    uploaderUrl = info.uploaderUrl.orEmpty(),
                    uploaderAvatarUrl = bestImageUrl(info.uploaderAvatars),
                    subscriberCount = info.uploaderSubscriberCount,
                    viewCount = info.viewCount,
                    likeCount = info.likeCount,
                    uploadDateText = info.textualUploadDate.orEmpty(),
                    thumbnailUrl = bestImageUrl(info.thumbnails),
                    durationSeconds = info.duration,
                    isLive = isLive,
                    hlsUrl = info.hlsUrl?.takeIf { it.isNotBlank() },
                    bestAudioUrl = bestAudioUrl,
                    streamOptions = sortedOptions,
                    subtitles = sortedSubtitles,
                    chapters = chapters,
                    relatedVideos = related
                )
                detailsCache[vidId] = CachedVideo(System.currentTimeMillis(), details)
                details
            }
        }

    suspend fun getDislikeCount(videoId: String): Long = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext -1L
        dislikeCache[videoId]?.let { return@withContext it }
        val count = runCatching {
            val req = Request.Builder()
                .url("https://returnyoutubedislikeapi.com/votes?videoId=$videoId")
                .header("User-Agent", "AnhYTB-Android/2.6")
                .build()
            rtdClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use -1L
                val body = resp.body?.string().orEmpty()
                rtdJson.decodeFromString<RtdResponse>(body).dislikes
            }
        }.getOrDefault(-1L)
        if (count >= 0L) dislikeCache[videoId] = count
        count
    }

    suspend fun getComments(url: String): Result<CommentsPage> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInitialized()
            val commentsInfo = CommentsInfo.getInfo(ServiceList.YouTube, url)
            val list = commentsInfo.relatedItems
                .filterIsInstance<CommentsInfoItem>()
                .map { c ->
                    CommentItem(
                        author = c.uploaderName.orEmpty().ifBlank { "Người dùng" },
                        authorAvatarUrl = bestImageUrl(c.uploaderAvatars),
                        text = c.commentText?.content.orEmpty(),
                        uploadDateText = c.textualUploadDate.orEmpty(),
                        likeCount = c.likeCount
                    )
                }
            CommentsPage(
                totalCount = if (commentsInfo.commentsCount >= 0) commentsInfo.commentsCount else list.size,
                items = list
            )
        }
    }

    suspend fun getChannelDetails(channelUrl: String): Result<ChannelDetails> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureInitialized()
                val yt = ServiceList.YouTube
                val channelInfo = ChannelInfo.getInfo(yt, channelUrl)
                val avatar = bestImageUrl(channelInfo.avatars)
                val banner = bestImageUrl(channelInfo.banners)

                val videosTab = channelInfo.tabs.firstOrNull { tab ->
                    tab.contentFilters.any { it.equals("videos", ignoreCase = true) }
                } ?: channelInfo.tabs.firstOrNull()

                val playlistsTab = channelInfo.tabs.firstOrNull { tab ->
                    tab.contentFilters.any { it.equals("playlists", ignoreCase = true) }
                }

                // Tải song song cả tab Video và tab Danh sách phát để mở kênh cực nhanh
                val (videos, playlists) = coroutineScope {
                    val videosDeferred = async {
                        if (videosTab != null) {
                            runCatching {
                                val tabInfo = ChannelTabInfo.getInfo(yt, videosTab)
                                tabInfo.relatedItems
                                    .filterIsInstance<StreamInfoItem>()
                                    .map { item ->
                                        item.toVideoItem(
                                            fallbackUploader = channelInfo.name.orEmpty(),
                                            fallbackAvatar = avatar
                                        )
                                    }
                            }.getOrDefault(emptyList())
                        } else emptyList()
                    }

                    val playlistsDeferred = async {
                        if (playlistsTab != null) {
                            runCatching {
                                val plTabInfo = ChannelTabInfo.getInfo(yt, playlistsTab)
                                val collected = mutableListOf<PlaylistInfoItem>()
                                collected.addAll(plTabInfo.relatedItems.filterIsInstance<PlaylistInfoItem>())
                                // Lấy thêm 1 trang nếu kênh có nhiều danh sách phát
                                var nextPage = plTabInfo.nextPage
                                var extraPages = 0
                                while (nextPage != null && extraPages < 2) {
                                    val more = runCatching {
                                        ChannelTabInfo.getMoreItems(yt, playlistsTab, nextPage)
                                    }.getOrNull() ?: break
                                    collected.addAll(more.items.filterIsInstance<PlaylistInfoItem>())
                                    nextPage = more.nextPage
                                    extraPages++
                                }
                                collected.mapNotNull { pl ->
                                    val plUrl = pl.url.orEmpty()
                                    if (plUrl.isBlank()) return@mapNotNull null
                                    RemotePlaylistItem(
                                        url = plUrl,
                                        name = pl.name.orEmpty().ifBlank { "Danh sách phát" },
                                        uploaderName = pl.uploaderName.orEmpty().ifBlank { channelInfo.name.orEmpty() },
                                        thumbnailUrl = bestImageUrl(pl.thumbnails),
                                        streamCount = pl.streamCount
                                    )
                                }.distinctBy { it.url }
                            }.getOrDefault(emptyList())
                        } else emptyList()
                    }

                    videosDeferred.await() to playlistsDeferred.await()
                }

                ChannelDetails(
                    url = channelInfo.url.ifBlank { channelUrl },
                    name = channelInfo.name.orEmpty(),
                    avatarUrl = avatar,
                    bannerUrl = banner,
                    subscriberCount = channelInfo.subscriberCount,
                    description = channelInfo.description.orEmpty(),
                    videos = videos,
                    playlists = playlists
                )
            }
        }

    suspend fun getPlaylistDetails(playlistUrl: String): Result<RemotePlaylistDetails> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureInitialized()
                val yt = ServiceList.YouTube
                val plInfo = PlaylistInfo.getInfo(yt, playlistUrl)
                val uploaderName = plInfo.uploaderName.orEmpty()
                val uploaderAvatar = bestImageUrl(plInfo.uploaderAvatars)

                val allItems = mutableListOf<StreamInfoItem>()
                allItems.addAll(plInfo.relatedItems.filterIsInstance<StreamInfoItem>())

                // Tự động nạp thêm trang cho playlist dài (tối đa ~200 video)
                var nextPage = plInfo.nextPage
                var pageLoads = 0
                while (nextPage != null && pageLoads < 3 && allItems.size < 200) {
                    val more = runCatching {
                        PlaylistInfo.getMoreItems(yt, playlistUrl, nextPage)
                    }.getOrNull() ?: break
                    allItems.addAll(more.items.filterIsInstance<StreamInfoItem>())
                    nextPage = more.nextPage
                    pageLoads++
                }

                val videos = allItems.mapNotNull { item ->
                    val u = item.url.orEmpty()
                    if (u.isBlank()) return@mapNotNull null
                    item.toVideoItem(
                        fallbackUploader = uploaderName,
                        fallbackAvatar = uploaderAvatar
                    )
                }.distinctBy { it.url }

                val cover = bestImageUrl(plInfo.thumbnails)
                    .ifBlank { videos.firstOrNull()?.thumbnailUrl.orEmpty() }

                RemotePlaylistDetails(
                    url = plInfo.url.ifBlank { playlistUrl },
                    name = plInfo.name.orEmpty().ifBlank { "Danh sách phát" },
                    uploaderName = uploaderName,
                    uploaderUrl = plInfo.uploaderUrl.orEmpty(),
                    uploaderAvatarUrl = uploaderAvatar,
                    thumbnailUrl = cover,
                    streamCount = if (plInfo.streamCount > 0) plInfo.streamCount else videos.size.toLong(),
                    videos = videos
                )
            }
        }

    suspend fun getChannelLatestVideos(channelUrl: String): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureInitialized()
                val yt = ServiceList.YouTube
                val channelInfo = ChannelInfo.getInfo(yt, channelUrl)
                val avatar = bestImageUrl(channelInfo.avatars)
                val videosTab = channelInfo.tabs.firstOrNull { tab ->
                    tab.contentFilters.any { it.equals("videos", ignoreCase = true) }
                } ?: channelInfo.tabs.firstOrNull()
                if (videosTab == null) return@runCatching emptyList()
                val tabInfo = ChannelTabInfo.getInfo(yt, videosTab)
                tabInfo.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .map { item ->
                        item.toVideoItem(
                            fallbackUploader = channelInfo.name.orEmpty(),
                            fallbackAvatar = avatar
                        )
                    }
            }
        }

    private fun StreamInfoItem.toVideoItem(
        fallbackUploader: String = "",
        fallbackAvatar: String = ""
    ): VideoItem {
        return VideoItem(
            url = this.url.orEmpty(),
            title = this.name.orEmpty(),
            uploaderName = this.uploaderName.orEmpty().ifBlank { fallbackUploader },
            uploaderUrl = this.uploaderUrl.orEmpty(),
            uploaderAvatarUrl = bestImageUrl(this.uploaderAvatars).ifBlank { fallbackAvatar },
            thumbnailUrl = bestImageUrl(this.thumbnails),
            durationSeconds = this.duration,
            viewCount = this.viewCount,
            uploadDateText = this.textualUploadDate.orEmpty(),
            isLive = this.streamType == StreamType.LIVE_STREAM
        )
    }

    private fun bestImageUrl(images: List<Image>?): String {
        if (images.isNullOrEmpty()) return ""
        return images.maxByOrNull { it.width * it.height }?.url
            ?: images.lastOrNull()?.url
            ?: ""
    }
}
