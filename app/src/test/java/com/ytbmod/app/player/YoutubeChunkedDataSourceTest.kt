package com.ytbmod.app.player

import androidx.media3.common.C
import org.junit.Assert.assertEquals
import org.junit.Test

class YoutubeChunkedDataSourceTest {

    @Test
    fun extractTotalLengthFromHeaders_parsesCaseInsensitiveContentRange() {
        val headers = mapOf("content-range" to listOf("bytes 0-262143/3145728"))
        assertEquals(3_145_728L, YoutubeChunkedDataSource.extractTotalLengthFromHeaders(headers))
        assertEquals(-1L, YoutubeChunkedDataSource.extractTotalLengthFromHeaders(emptyMap()))
    }

    @Test
    fun computeClampedRemaining_preventsHttp416WhenCacheFragmentExceedsFileSize() {
        // CacheDataSource asks for 5 MB fragment from offset 0 on a 3 MB audio file -> MUST clamp to 3 MB
        val clamped = YoutubeChunkedDataSource.computeClampedRemaining(
            requestedLength = 5_000_000L,
            position = 0L,
            totalFileSize = 3_000_000L,
            upstreamOpenedLength = 262_144L,
            firstChunkRequested = 262_144L
        )
        assertEquals(3_000_000L, clamped)

        // When requesting LENGTH_UNSET from offset 1_000_000 on 3 MB file -> remaining = 2_000_000
        val unsetClamped = YoutubeChunkedDataSource.computeClampedRemaining(
            requestedLength = C.LENGTH_UNSET.toLong(),
            position = 1_000_000L,
            totalFileSize = 3_000_000L,
            upstreamOpenedLength = 262_144L,
            firstChunkRequested = 262_144L
        )
        assertEquals(2_000_000L, unsetClamped)
    }

    @Test
    fun computeChunkLength_usesSmallFirstChunkThenLargeSubsequentChunks() {
        val first = YoutubeChunkedDataSource.computeChunkLength(
            remainingBytes = 10_000_000L,
            isFirst = true,
            firstChunkBytes = 256 * 1024L,
            chunkSizeBytes = 2 * 1024 * 1024L
        )
        assertEquals(256 * 1024L, first)

        val next = YoutubeChunkedDataSource.computeChunkLength(
            remainingBytes = 10_000_000L,
            isFirst = false,
            firstChunkBytes = 256 * 1024L,
            chunkSizeBytes = 2 * 1024 * 1024L
        )
        assertEquals(2 * 1024 * 1024L, next)

        val tail = YoutubeChunkedDataSource.computeChunkLength(
            remainingBytes = 100_000L,
            isFirst = false,
            firstChunkBytes = 256 * 1024L,
            chunkSizeBytes = 2 * 1024 * 1024L
        )
        assertEquals(100_000L, tail)
    }
}
