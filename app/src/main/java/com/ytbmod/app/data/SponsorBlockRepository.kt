package com.ytbmod.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class SponsorBlockRepository {

    @Serializable
    private data class RawSegment(
        val segment: List<Double> = emptyList(),
        val category: String = "",
        val UUID: String = ""
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val cache = ConcurrentHashMap<String, List<SponsorSegment>>()

    private val quickClient by lazy {
        OkHttpDownloader.okHttpClient.newBuilder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    suspend fun getSegments(videoId: String): List<SponsorSegment> = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext emptyList()
        cache[videoId]?.let { return@withContext it }

        val result = runCatching {
            val categories = URLEncoder.encode(
                """["sponsor","selfpromo","interaction","intro"]""",
                "UTF-8"
            )
            val url = "https://sponsor.ajay.app/api/skipSegments?videoID=$videoId&categories=$categories"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "AnhYTB-Android/2.0")
                .build()

            quickClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                parseSegmentsJson(body)
            }
        }.getOrDefault(emptyList())

        cache[videoId] = result
        result
    }

    fun parseSegmentsJson(rawJson: String): List<SponsorSegment> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val raw = json.decodeFromString<List<RawSegment>>(rawJson)
            raw.mapNotNull { seg ->
                if (seg.segment.size < 2) return@mapNotNull null
                val startMs = (seg.segment[0] * 1000.0).toLong().coerceAtLeast(0L)
                val endMs = (seg.segment[1] * 1000.0).toLong()
                if (endMs - startMs < 1_000L) return@mapNotNull null
                SponsorSegment(
                    uuid = seg.UUID.ifBlank { "${startMs}_${endMs}" },
                    startMs = startMs,
                    endMs = endMs,
                    category = seg.category.ifBlank { "sponsor" }
                )
            }.sortedBy { it.startMs }
        }.getOrDefault(emptyList())
    }

    companion object {
        /**
         * Tìm đoạn SponsorBlock cần nhảy qua tại vị trí hiện tại.
         * Đảm bảo mỗi đoạn chỉ tự nhảy 1 lần (nếu người dùng chủ động tua ngược lại xem sẽ không bị nhảy lại).
         */
        fun findSegmentToSkip(
            positionMs: Long,
            segments: List<SponsorSegment>,
            alreadySkippedUuids: Set<String>
        ): SponsorSegment? {
            if (segments.isEmpty()) return null
            return segments.firstOrNull { seg ->
                seg.uuid !in alreadySkippedUuids &&
                    positionMs >= seg.startMs &&
                    positionMs < (seg.endMs - 600L)
            }
        }

        fun categoryLabelVi(category: String): String = when (category) {
            "sponsor" -> "quảng cáo tài trợ"
            "selfpromo" -> "tự quảng bá"
            "interaction" -> "nhắc đăng ký"
            "intro" -> "phần mở đầu dài"
            else -> "đoạn tài trợ"
        }
    }
}
