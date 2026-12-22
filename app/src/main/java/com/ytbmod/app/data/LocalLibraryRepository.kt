package com.ytbmod.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.ytbDataStore: DataStore<Preferences> by preferencesDataStore(name = "ytbmod_store")

class LocalLibraryRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val SEEK_STEP_SECONDS = intPreferencesKey("seek_step_seconds")
        val HEADSET_MODE = stringPreferencesKey("headset_mode")
        val MULTI_TAP_WINDOW_MS = longPreferencesKey("multi_tap_window_ms")
        val BEEP_ON_SEEK = booleanPreferencesKey("beep_on_seek")
        val AUDIO_FIRST_DEFAULT = booleanPreferencesKey("audio_first_default")
        val DATA_SAVER_4G = booleanPreferencesKey("data_saver_4g")
        val LOW_BITRATE_AUDIO_4G = booleanPreferencesKey("low_bitrate_audio_4g")
        val SPONSOR_BLOCK = booleanPreferencesKey("sponsor_block_enabled")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence_enabled")
        val VOLUME_BOOST = intPreferencesKey("volume_boost_percent")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val REPEAT_ONE = booleanPreferencesKey("repeat_one")
        val REMOTE_SEEK_FWD_KEY = intPreferencesKey("remote_seek_fwd_key")
        val REMOTE_SEEK_BWD_KEY = intPreferencesKey("remote_seek_bwd_key")
        val REMOTE_PLAY_PAUSE_KEY = intPreferencesKey("remote_play_pause_key")
        val REMOTE_VOLUME_SCREEN_OFF = booleanPreferencesKey("remote_volume_screen_off")
        val REMOTE_ONLY_EXTERNAL = booleanPreferencesKey("remote_only_external")
        val REMOTE_SCREEN_OFF_DOUBLE_TAP = booleanPreferencesKey("remote_screen_off_double_tap")
        val HIDE_LIVE_HOME = booleanPreferencesKey("hide_live_home")
        val HIDE_SPORTS_HOME = booleanPreferencesKey("hide_sports_home")
        val HIDE_SHORTS_HOME = booleanPreferencesKey("hide_shorts_home")
        val SHOW_DISLIKE_COUNT = booleanPreferencesKey("show_dislike_count")
        val PREFERRED_QUALITY = intPreferencesKey("preferred_quality")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")

        val WATCH_HISTORY = stringPreferencesKey("watch_history_json")
        val SEARCH_HISTORY = stringPreferencesKey("search_history_json")
        val SUBSCRIPTIONS = stringPreferencesKey("subscriptions_json")
        val PLAYLISTS = stringPreferencesKey("playlists_json")
        val VIDEO_PROGRESS = stringPreferencesKey("video_progress_json")
        val OFFLINE_ITEMS = stringPreferencesKey("offline_items_json")
        val RECENT_RELATED_FEED = stringPreferencesKey("recent_related_feed_json")
        val CACHED_HOME_FEED = stringPreferencesKey("cached_home_feed_json")
    }

    val settingsFlow: Flow<UserSettings> = context.ytbDataStore.data.map { prefs ->
        val modeName = prefs[Keys.HEADSET_MODE] ?: HeadsetMode.SINGLE_TAP_SEEK.name
        val mode = runCatching { HeadsetMode.valueOf(modeName) }
            .getOrDefault(HeadsetMode.SINGLE_TAP_SEEK)
        UserSettings(
            seekStepSeconds = (prefs[Keys.SEEK_STEP_SECONDS] ?: 20).coerceIn(5, 120),
            headsetMode = mode,
            multiTapWindowMs = (prefs[Keys.MULTI_TAP_WINDOW_MS] ?: 450L).coerceIn(250L, 900L),
            beepOnSeek = prefs[Keys.BEEP_ON_SEEK] ?: true,
            audioFirstDefault = prefs[Keys.AUDIO_FIRST_DEFAULT] ?: true,
            dataSaver4G = prefs[Keys.DATA_SAVER_4G] ?: true,
            lowBitrateAudio4G = prefs[Keys.LOW_BITRATE_AUDIO_4G] ?: false,
            sponsorBlockEnabled = prefs[Keys.SPONSOR_BLOCK] ?: true,
            skipSilenceEnabled = prefs[Keys.SKIP_SILENCE] ?: false,
            volumeBoostPercent = (prefs[Keys.VOLUME_BOOST] ?: 0).coerceIn(0, 100),
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            repeatOne = prefs[Keys.REPEAT_ONE] ?: false,
            remoteSeekForwardKeyCode = prefs[Keys.REMOTE_SEEK_FWD_KEY] ?: -1,
            remoteSeekBackwardKeyCode = prefs[Keys.REMOTE_SEEK_BWD_KEY] ?: -1,
            remotePlayPauseKeyCode = prefs[Keys.REMOTE_PLAY_PAUSE_KEY] ?: -1,
            remoteVolumeSeekScreenOff = prefs[Keys.REMOTE_VOLUME_SCREEN_OFF] ?: true,
            remoteOnlyExternalDevice = prefs[Keys.REMOTE_ONLY_EXTERNAL] ?: false,
            remoteScreenOffDoubleTap = prefs[Keys.REMOTE_SCREEN_OFF_DOUBLE_TAP] ?: false,
            hideLiveStreamsOnHome = prefs[Keys.HIDE_LIVE_HOME] ?: true,
            hideSportsOnHome = prefs[Keys.HIDE_SPORTS_HOME] ?: true,
            hideShortsOnHome = prefs[Keys.HIDE_SHORTS_HOME] ?: true,
            showDislikeCount = prefs[Keys.SHOW_DISLIKE_COUNT] ?: true,
            preferredQualityHeight = prefs[Keys.PREFERRED_QUALITY] ?: 720,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f
        )
    }

    val watchHistoryFlow: Flow<List<VideoItem>> = context.ytbDataStore.data.map { prefs ->
        decodeList(prefs[Keys.WATCH_HISTORY])
    }

    val searchHistoryFlow: Flow<List<String>> = context.ytbDataStore.data.map { prefs ->
        decodeList(prefs[Keys.SEARCH_HISTORY])
    }

    val subscriptionsFlow: Flow<List<SubscribedChannel>> = context.ytbDataStore.data.map { prefs ->
        decodeList(prefs[Keys.SUBSCRIPTIONS])
    }

    val playlistsFlow: Flow<List<SavedPlaylist>> = context.ytbDataStore.data.map { prefs ->
        val stored = decodeList<SavedPlaylist>(prefs[Keys.PLAYLISTS])
        if (stored.isEmpty()) {
            listOf(
                SavedPlaylist(id = "watch_later", name = "Xem sau"),
                SavedPlaylist(id = "favorites", name = "Yêu thích")
            )
        } else {
            stored
        }
    }

    /**
     * Bản đồ lưu vị trí đã xem/nghe (videoId -> positionMs) cho tới 200 video gần nhất.
     */
    val videoProgressFlow: Flow<Map<String, Long>> = context.ytbDataStore.data.map { prefs ->
        decodeProgressMap(prefs[Keys.VIDEO_PROGRESS])
    }

    val offlineItemsFlow: Flow<List<OfflineMediaItem>> = context.ytbDataStore.data.map { prefs ->
        decodeList<OfflineMediaItem>(prefs[Keys.OFFLINE_ITEMS])
    }

    val recentRelatedFeedFlow: Flow<List<VideoItem>> = context.ytbDataStore.data.map { prefs ->
        decodeList<VideoItem>(prefs[Keys.RECENT_RELATED_FEED])
    }

    val cachedHomeFeedFlow: Flow<List<VideoItem>> = context.ytbDataStore.data.map { prefs ->
        decodeList<VideoItem>(prefs[Keys.CACHED_HOME_FEED])
    }

    suspend fun saveCachedHomeFeed(videos: List<VideoItem>) {
        if (videos.isEmpty()) return
        context.ytbDataStore.edit { prefs ->
            prefs[Keys.CACHED_HOME_FEED] = json.encodeToString(videos.take(40))
        }
    }

    suspend fun saveRecentRelatedVideos(videos: List<VideoItem>) {
        if (videos.isEmpty()) return
        context.ytbDataStore.edit { prefs ->
            val current = decodeList<VideoItem>(prefs[Keys.RECENT_RELATED_FEED]).toMutableList()
            val existingIds = current.map { YouTubeRepository.extractVideoId(it.url) }.toMutableSet()
            val fresh = videos.take(12).filter { v ->
                val id = YouTubeRepository.extractVideoId(v.url)
                existingIds.add(id)
            }
            val merged = (fresh + current).take(40)
            prefs[Keys.RECENT_RELATED_FEED] = json.encodeToString(merged)
        }
    }

    suspend fun addOfflineItem(item: OfflineMediaItem) {
        context.ytbDataStore.edit { prefs ->
            val current = decodeList<OfflineMediaItem>(prefs[Keys.OFFLINE_ITEMS]).toMutableList()
            current.removeAll { it.videoId == item.videoId && it.isAudioOnly == item.isAudioOnly }
            current.add(0, item)
            prefs[Keys.OFFLINE_ITEMS] = json.encodeToString(current)
        }
    }

    suspend fun removeOfflineItem(filePath: String) {
        context.ytbDataStore.edit { prefs ->
            val current = decodeList<OfflineMediaItem>(prefs[Keys.OFFLINE_ITEMS]).toMutableList()
            current.removeAll { it.filePath == filePath }
            prefs[Keys.OFFLINE_ITEMS] = json.encodeToString(current)
        }
    }

    suspend fun getSavedPositionMs(videoId: String): Long {
        if (videoId.isBlank()) return 0L
        return videoProgressFlow.first()[videoId] ?: 0L
    }

    suspend fun saveVideoProgress(videoId: String, positionMs: Long, durationMs: Long) {
        if (videoId.isBlank()) return
        val normalized = normalizeProgressForSave(positionMs, durationMs)
        context.ytbDataStore.edit { prefs ->
            val current = decodeProgressMap(prefs[Keys.VIDEO_PROGRESS]).toMutableMap()
            if (normalized <= 0L) {
                current.remove(videoId)
            } else {
                // Đưa key mới nhất xuống cuối LinkedHashMap để dễ cắt bớt key cũ nhất
                current.remove(videoId)
                current[videoId] = normalized
                while (current.size > 200) {
                    val oldestKey = current.keys.firstOrNull() ?: break
                    current.remove(oldestKey)
                }
            }
            prefs[Keys.VIDEO_PROGRESS] = json.encodeToString(current)
        }
    }

    suspend fun clearVideoProgress(videoId: String) {
        if (videoId.isBlank()) return
        context.ytbDataStore.edit { prefs ->
            val current = decodeProgressMap(prefs[Keys.VIDEO_PROGRESS]).toMutableMap()
            current.remove(videoId)
            prefs[Keys.VIDEO_PROGRESS] = json.encodeToString(current)
        }
    }

    suspend fun updateSeekStep(seconds: Int) {
        val clamped = seconds.coerceIn(5, 120)
        context.ytbDataStore.edit { it[Keys.SEEK_STEP_SECONDS] = clamped }
    }

    suspend fun adjustSeekStep(deltaSeconds: Int) {
        context.ytbDataStore.edit { prefs ->
            val current = prefs[Keys.SEEK_STEP_SECONDS] ?: 20
            prefs[Keys.SEEK_STEP_SECONDS] = (current + deltaSeconds).coerceIn(5, 120)
        }
    }

    suspend fun updateHeadsetMode(mode: HeadsetMode) {
        context.ytbDataStore.edit { it[Keys.HEADSET_MODE] = mode.name }
    }

    suspend fun updateMultiTapWindowMs(ms: Long) {
        context.ytbDataStore.edit { it[Keys.MULTI_TAP_WINDOW_MS] = ms.coerceIn(250L, 900L) }
    }

    suspend fun updateBeepOnSeek(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.BEEP_ON_SEEK] = enabled }
    }

    suspend fun updateAudioFirstDefault(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.AUDIO_FIRST_DEFAULT] = enabled }
    }

    suspend fun updateDataSaver4G(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.DATA_SAVER_4G] = enabled }
    }

    suspend fun updateLowBitrateAudio4G(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.LOW_BITRATE_AUDIO_4G] = enabled }
    }

    suspend fun updateSponsorBlockEnabled(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.SPONSOR_BLOCK] = enabled }
    }

    suspend fun updateSkipSilenceEnabled(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.SKIP_SILENCE] = enabled }
    }

    suspend fun updateVolumeBoostPercent(percent: Int) {
        context.ytbDataStore.edit { it[Keys.VOLUME_BOOST] = percent.coerceIn(0, 100) }
    }

    suspend fun updateAutoPlayNext(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun updateRepeatOne(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.REPEAT_ONE] = enabled }
    }

    suspend fun updateRemoteSeekForwardKey(keyCode: Int) {
        context.ytbDataStore.edit { it[Keys.REMOTE_SEEK_FWD_KEY] = keyCode }
    }

    suspend fun updateRemoteSeekBackwardKey(keyCode: Int) {
        context.ytbDataStore.edit { it[Keys.REMOTE_SEEK_BWD_KEY] = keyCode }
    }

    suspend fun updateRemotePlayPauseKey(keyCode: Int) {
        context.ytbDataStore.edit { it[Keys.REMOTE_PLAY_PAUSE_KEY] = keyCode }
    }

    suspend fun updateRemoteVolumeSeekScreenOff(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.REMOTE_VOLUME_SCREEN_OFF] = enabled }
    }

    suspend fun updateRemoteOnlyExternalDevice(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.REMOTE_ONLY_EXTERNAL] = enabled }
    }

    suspend fun updateRemoteScreenOffDoubleTap(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.REMOTE_SCREEN_OFF_DOUBLE_TAP] = enabled }
    }

    suspend fun updateHideLiveStreamsOnHome(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.HIDE_LIVE_HOME] = enabled }
    }

    suspend fun updateHideSportsOnHome(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.HIDE_SPORTS_HOME] = enabled }
    }

    suspend fun updateHideShortsOnHome(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.HIDE_SHORTS_HOME] = enabled }
    }

    suspend fun updateShowDislikeCount(enabled: Boolean) {
        context.ytbDataStore.edit { it[Keys.SHOW_DISLIKE_COUNT] = enabled }
    }

    suspend fun updatePreferredQuality(height: Int) {
        context.ytbDataStore.edit { it[Keys.PREFERRED_QUALITY] = height }
    }

    suspend fun updatePlaybackSpeed(speed: Float) {
        context.ytbDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 4.0f) }
    }

    suspend fun addToWatchHistory(video: VideoItem) {
        context.ytbDataStore.edit { prefs ->
            val current = decodeList<VideoItem>(prefs[Keys.WATCH_HISTORY]).toMutableList()
            current.removeAll { it.url == video.url }
            current.add(0, video)
            val trimmed = current.take(80)
            prefs[Keys.WATCH_HISTORY] = json.encodeToString(trimmed)
        }
    }

    suspend fun clearWatchHistory() {
        context.ytbDataStore.edit { it.remove(Keys.WATCH_HISTORY) }
    }

    suspend fun addSearchQuery(query: String) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return
        context.ytbDataStore.edit { prefs ->
            val current = decodeList<String>(prefs[Keys.SEARCH_HISTORY]).toMutableList()
            current.removeAll { it.equals(cleaned, ignoreCase = true) }
            current.add(0, cleaned)
            prefs[Keys.SEARCH_HISTORY] = json.encodeToString(current.take(25))
        }
    }

    suspend fun removeSearchQuery(query: String) {
        context.ytbDataStore.edit { prefs ->
            val current = decodeList<String>(prefs[Keys.SEARCH_HISTORY]).toMutableList()
            current.removeAll { it == query }
            prefs[Keys.SEARCH_HISTORY] = json.encodeToString(current)
        }
    }

    suspend fun toggleSubscription(channel: SubscribedChannel): Boolean {
        var nowSubscribed = false
        context.ytbDataStore.edit { prefs ->
            val current = decodeList<SubscribedChannel>(prefs[Keys.SUBSCRIPTIONS]).toMutableList()
            val exists = current.any { it.url == channel.url }
            if (exists) {
                current.removeAll { it.url == channel.url }
                nowSubscribed = false
            } else {
                current.add(0, channel)
                nowSubscribed = true
            }
            prefs[Keys.SUBSCRIPTIONS] = json.encodeToString(current)
        }
        return nowSubscribed
    }

    suspend fun createPlaylist(name: String) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        context.ytbDataStore.edit { prefs ->
            val current = ensureDefaultPlaylists(decodeList(prefs[Keys.PLAYLISTS])).toMutableList()
            current.add(SavedPlaylist(id = UUID.randomUUID().toString(), name = cleaned))
            prefs[Keys.PLAYLISTS] = json.encodeToString(current)
        }
    }

    suspend fun saveImportedPlaylist(name: String, videos: List<VideoItem>) {
        val cleaned = name.trim().ifBlank { "Danh sách phát đã lưu" }
        context.ytbDataStore.edit { prefs ->
            val current = ensureDefaultPlaylists(decodeList(prefs[Keys.PLAYLISTS])).toMutableList()
            val existingIdx = current.indexOfFirst { it.name.equals(cleaned, ignoreCase = true) }
            if (existingIdx >= 0) {
                current[existingIdx] = current[existingIdx].copy(videos = videos)
            } else {
                current.add(0, SavedPlaylist(id = UUID.randomUUID().toString(), name = cleaned, videos = videos))
            }
            prefs[Keys.PLAYLISTS] = json.encodeToString(current)
        }
    }

    suspend fun toggleVideoInPlaylist(playlistId: String, video: VideoItem): Boolean {
        var added = false
        context.ytbDataStore.edit { prefs ->
            val current = ensureDefaultPlaylists(decodeList(prefs[Keys.PLAYLISTS])).map { pl ->
                if (pl.id == playlistId) {
                    val vids = pl.videos.toMutableList()
                    if (vids.any { it.url == video.url }) {
                        vids.removeAll { it.url == video.url }
                        added = false
                    } else {
                        vids.add(0, video)
                        added = true
                    }
                    pl.copy(videos = vids)
                } else {
                    pl
                }
            }
            prefs[Keys.PLAYLISTS] = json.encodeToString(current)
        }
        return added
    }

    private fun ensureDefaultPlaylists(stored: List<SavedPlaylist>): List<SavedPlaylist> {
        return stored.ifEmpty {
            listOf(
                SavedPlaylist(id = "watch_later", name = "Xem sau"),
                SavedPlaylist(id = "favorites", name = "Yêu thích")
            )
        }
    }

    private inline fun <reified T> decodeList(raw: String?): List<T> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<T>>(raw) }.getOrDefault(emptyList())
    }

    private fun decodeProgressMap(raw: String?): LinkedHashMap<String, Long> {
        if (raw.isNullOrBlank()) return linkedMapOf()
        return runCatching {
            LinkedHashMap(json.decodeFromString<Map<String, Long>>(raw))
        }.getOrDefault(linkedMapOf())
    }

    companion object {
        /**
         * Chuẩn hóa vị trí lưu:
         * - Dưới 5 giây: chưa cần lưu (trả 0)
         * - Đã xem >= 96% hoặc còn < 10 giây là hết video: xem như đã xem xong -> reset về 0
         */
        fun normalizeProgressForSave(positionMs: Long, durationMs: Long): Long {
            if (positionMs < 5_000L) return 0L
            if (durationMs > 0L) {
                val remaining = durationMs - positionMs
                val ratio = positionMs.toDouble() / durationMs.toDouble()
                if (remaining <= 10_000L || ratio >= 0.96) {
                    return 0L
                }
            }
            return positionMs
        }

        /**
         * Tính vị trí khôi phục khi mở lại video (lùi nhẹ 2 giây để nghe liền câu nói).
         */
        fun computeResumePositionMs(savedPositionMs: Long, durationSeconds: Long): Long {
            if (savedPositionMs < 5_000L) return 0L
            val durationMs = if (durationSeconds > 0L) durationSeconds * 1000L else 0L
            if (durationMs > 0L && (durationMs - savedPositionMs <= 10_000L)) return 0L
            return (savedPositionMs - 2_000L).coerceAtLeast(0L)
        }
    }
}
