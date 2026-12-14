package com.ytbmod.app.data

import java.text.Normalizer

/**
 * Bộ lọc sạch Trang chủ và thuật toán đề xuất "Dành cho bạn" hoàn toàn cục bộ (không cần đăng nhập Google).
 */
object FeedPersonalizer {

    private val LIVE_KEYWORDS = listOf(
        "truc tiep", "livestream", "live stream", "dang phat truc tiep",
        "phat truc tiep", "live:", "[live]", "(live)", "🔴"
    )

    private val SPORTS_KEYWORDS = listOf(
        "bong da", "football", "soccer", "highlights", "highlight",
        "premier league", "ngoai hang anh", "champions league", "europa league",
        "la liga", "serie a", "bundesliga", "v-league", "vleague",
        "world cup", "euro 20", "asian cup", "aff cup", "asean cup", "sea games",
        "fifa", "uefa", "nba", "tennis", "cau long", "bong chuyen", "bong ro",
        "f1", "formula 1", "motogp", "ufc", "boxing", "mma", "bida", "billiards",
        "the thao", "sport", "sports", "k+ sport", "fpt bong da", "ban thang",
        "ty so", "ti so", "tran dau", "vong loai", "san co", "cau thu", "hlv ",
        "man united", "man city", "arsenal", "liverpool", "chelsea", "real madrid",
        "barcelona", "bayern", "psg", "messi", "ronaldo", "olympic"
    )

    fun normalizeForMatch(input: String): String {
        if (input.isBlank()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        val noMarks = decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return noMarks
            .replace('đ', 'd')
            .replace('Đ', 'd')
            .lowercase()
    }

    fun isLiveVideo(video: VideoItem): Boolean {
        if (video.isLive) return true
        if (video.url.contains("/live/", ignoreCase = true)) return true
        val normTitle = normalizeForMatch(video.title)
        return LIVE_KEYWORDS.any { normTitle.contains(it) }
    }

    fun isSportsVideo(video: VideoItem): Boolean {
        val combined = normalizeForMatch("${video.title} ${video.uploaderName}")
        return SPORTS_KEYWORDS.any { combined.contains(it) }
    }

    fun isShortVideo(video: VideoItem): Boolean {
        if (video.url.contains("/shorts/", ignoreCase = true)) return true
        return video.durationSeconds in 1L..60L
    }

    fun filterVideos(
        videos: List<VideoItem>,
        hideLive: Boolean,
        hideSports: Boolean,
        hideShorts: Boolean
    ): List<VideoItem> {
        return videos.filter { v ->
            if (hideLive && isLiveVideo(v)) return@filter false
            if (hideSports && isSportsVideo(v)) return@filter false
            if (hideShorts && isShortVideo(v)) return@filter false
            true
        }
    }

    /**
     * Trộn đều (round-robin interleave) video từ các nguồn cá nhân hóa:
     * Kênh đăng ký + Video liên quan từ lịch sử xem + Kênh hay xem + Chủ đề tìm kiếm.
     * Loại trùng theo videoId và đẩy các video chưa xem lên trước.
     */
    fun buildPersonalizedForYouFeed(
        sources: List<List<VideoItem>>,
        watchedVideoIds: Set<String>,
        hideLive: Boolean,
        hideSports: Boolean,
        hideShorts: Boolean,
        limit: Int = 50
    ): List<VideoItem> {
        val cleanedSources = sources.map { list ->
            filterVideos(list, hideLive, hideSports, hideShorts)
        }.filter { it.isNotEmpty() }

        val seenIds = LinkedHashSet<String>()
        val unwatched = mutableListOf<VideoItem>()
        val alreadyWatched = mutableListOf<VideoItem>()

        val maxLen = cleanedSources.maxOfOrNull { it.size } ?: 0
        for (i in 0 until maxLen) {
            for (src in cleanedSources) {
                if (i >= src.size) continue
                val item = src[i]
                if (item.url.isBlank()) continue
                val vidId = YouTubeRepository.extractVideoId(item.url)
                if (!seenIds.add(vidId)) continue
                if (vidId in watchedVideoIds) {
                    alreadyWatched.add(item)
                } else {
                    unwatched.add(item)
                }
            }
        }

        return (unwatched + alreadyWatched).take(limit)
    }
}
