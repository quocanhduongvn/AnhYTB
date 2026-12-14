package com.ytbmod.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedPersonalizerTest {

    @Test
    fun filterVideos_removesLivestreamsSportsAndShorts() {
        val list = listOf(
            VideoItem(url = "https://youtube.com/watch?v=aaaaaaaaaaa", title = "Phân tích kinh tế thế giới 2026", uploaderName = "BNC Now", durationSeconds = 1200),
            VideoItem(url = "https://youtube.com/watch?v=bbbbbbbbbbb", title = "TRỰC TIẾP Tin nóng tối nay", uploaderName = "VTV", durationSeconds = -1, isLive = true),
            VideoItem(url = "https://youtube.com/watch?v=ccccccccccc", title = "Highlights Arsenal vs Chelsea Ngoại Hạng Anh", uploaderName = "K+ Sport", durationSeconds = 600),
            VideoItem(url = "https://youtube.com/shorts/ddddddddddd", title = "Mẹo hay 30 giây", uploaderName = "Tech", durationSeconds = 30),
            VideoItem(url = "https://youtube.com/watch?v=eeeeeeeeeee", title = "Bóng đá Việt Nam vòng loại World Cup", uploaderName = "FPT Bóng Đá", durationSeconds = 900),
            VideoItem(url = "https://youtube.com/watch?v=fffffffffff", title = "Podcast tư duy sâu tập 12", uploaderName = "Podcast VN", durationSeconds = 2400)
        )

        val clean = FeedPersonalizer.filterVideos(list, hideLive = true, hideSports = true, hideShorts = true)
        assertEquals(2, clean.size)
        assertEquals("Phân tích kinh tế thế giới 2026", clean[0].title)
        assertEquals("Podcast tư duy sâu tập 12", clean[1].title)
    }

    @Test
    fun buildPersonalizedForYouFeed_interleavesDeduplicatesAndPrioritizesUnwatched() {
        val src1 = listOf(
            VideoItem(url = "https://youtube.com/watch?v=11111111111", title = "Kênh A bài 1 (đã xem)", uploaderName = "A", durationSeconds = 600),
            VideoItem(url = "https://youtube.com/watch?v=22222222222", title = "Kênh A bài 2", uploaderName = "A", durationSeconds = 600)
        )
        val src2 = listOf(
            VideoItem(url = "https://youtube.com/watch?v=33333333333", title = "Chủ đề B bài 1", uploaderName = "B", durationSeconds = 900),
            VideoItem(url = "https://youtube.com/watch?v=22222222222", title = "Trùng bài A2", uploaderName = "A", durationSeconds = 600)
        )

        val result = FeedPersonalizer.buildPersonalizedForYouFeed(
            sources = listOf(src1, src2),
            watchedVideoIds = setOf("11111111111"),
            hideLive = true,
            hideSports = true,
            hideShorts = true
        )

        assertEquals(3, result.size)
        // Video chưa xem phải lên trước, video đã xem (11111111111) đẩy xuống cuối
        assertFalse(result[0].url.contains("11111111111"))
        assertFalse(result[1].url.contains("11111111111"))
        assertTrue(result[2].url.contains("11111111111"))
    }
}
