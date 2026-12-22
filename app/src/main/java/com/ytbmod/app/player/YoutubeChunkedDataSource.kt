package com.ytbmod.app.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import java.io.IOException
import kotlin.math.min

/**
 * Phá cơ chế bóp băng thông (throttling) của YouTube CDN (googlevideo.com) bằng Range-Chunking an toàn:
 * - Mảnh đầu tiên nhẹ (256 KB) để bắt tiếng tức thì (~0.3s), các mảnh sau 2 MB để xả tối đa băng thông.
 * - Luôn cắt đúng theo tổng kích thước thật trong Content-Range (tránh lỗi 416 Range Not Satisfiable
 *   khi CacheDataSource mở fragment 5 MB trên file audio ngắn).
 */
@OptIn(UnstableApi::class)
class YoutubeChunkedDataSource(
    private val upstream: DataSource,
    private val firstChunkBytes: Long = FIRST_CHUNK_BYTES,
    private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES,
    private val hostExtractor: (Uri) -> String = { it.host.orEmpty() }
) : DataSource {

    companion object {
        const val FIRST_CHUNK_BYTES: Long = 256L * 1024L          // 256 KB cho nhịp khởi phát siêu nhanh
        const val DEFAULT_CHUNK_SIZE_BYTES: Long = 2L * 1024L * 1024L // 2 MB mỗi mảnh tiếp theo

        fun extractTotalLengthFromHeaders(headers: Map<String, List<String>>): Long {
            val contentRange = headers.entries.firstOrNull {
                it.key.equals("Content-Range", ignoreCase = true)
            }?.value?.firstOrNull() ?: return -1L

            val slashIdx = contentRange.lastIndexOf('/')
            if (slashIdx <= 0 || slashIdx >= contentRange.length - 1) return -1L
            return contentRange.substring(slashIdx + 1).trim().toLongOrNull() ?: -1L
        }

        fun computeClampedRemaining(
            requestedLength: Long,
            position: Long,
            totalFileSize: Long,
            upstreamOpenedLength: Long,
            firstChunkRequested: Long
        ): Long {
            if (totalFileSize > 0L) {
                val actualRemainingInFile = (totalFileSize - position).coerceAtLeast(0L)
                return if (requestedLength == C.LENGTH_UNSET.toLong()) {
                    actualRemainingInFile
                } else {
                    min(requestedLength, actualRemainingInFile)
                }
            }
            if (upstreamOpenedLength != C.LENGTH_UNSET.toLong() && upstreamOpenedLength < firstChunkRequested) {
                return upstreamOpenedLength
            }
            return requestedLength
        }

        fun computeChunkLength(remainingBytes: Long, isFirst: Boolean, firstChunkBytes: Long, chunkSizeBytes: Long): Long {
            val targetSize = if (isFirst) firstChunkBytes else chunkSizeBytes
            return if (remainingBytes != C.LENGTH_UNSET.toLong()) {
                min(targetSize, remainingBytes)
            } else {
                targetSize
            }
        }
    }

    private var originalSpec: DataSpec? = null
    private var currentPosition: Long = 0L
    private var remainingTotalBytes: Long = C.LENGTH_UNSET.toLong()
    private var lastRequestedChunkLength: Long = 0L
    private var currentChunkBytesRead: Long = 0L
    private var isChunkingActive: Boolean = false
    private var isUpstreamOpen: Boolean = false

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    @Throws(IOException::class)
    override fun open(dataSpec: DataSpec): Long {
        originalSpec = dataSpec
        val host = hostExtractor(dataSpec.uri)
        val isYoutubeCdn = host.contains("googlevideo.com", ignoreCase = true)

        if (!isYoutubeCdn || (dataSpec.length != C.LENGTH_UNSET.toLong() && dataSpec.length <= firstChunkBytes)) {
            isChunkingActive = false
            val opened = upstream.open(dataSpec)
            isUpstreamOpen = true
            return opened
        }

        isChunkingActive = true
        currentPosition = dataSpec.position
        remainingTotalBytes = dataSpec.length
        currentChunkBytesRead = 0L

        val firstLen = computeNextChunkLength(isFirst = true)
        lastRequestedChunkLength = firstLen
        val firstSpec = dataSpec.buildUpon()
            .setPosition(currentPosition)
            .setLength(firstLen)
            .build()

        val upstreamLen = upstream.open(firstSpec)
        isUpstreamOpen = true

        // Luôn đối chiếu tổng dung lượng thật từ Content-Range để KHÔNG BAO GIỜ yêu cầu vượt cuối file!
        val totalFileSize = extractTotalLengthFromHeaders(upstream.responseHeaders)
        remainingTotalBytes = computeClampedRemaining(
            requestedLength = remainingTotalBytes,
            position = currentPosition,
            totalFileSize = totalFileSize,
            upstreamOpenedLength = upstreamLen,
            firstChunkRequested = firstLen
        )

        return remainingTotalBytes
    }

    @Throws(IOException::class)
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (!isChunkingActive) {
            return upstream.read(buffer, offset, length)
        }
        if (remainingTotalBytes == 0L) {
            return C.RESULT_END_OF_INPUT
        }

        val bytesRead = upstream.read(buffer, offset, length)
        if (bytesRead != C.RESULT_END_OF_INPUT) {
            currentPosition += bytesRead
            currentChunkBytesRead += bytesRead
            if (remainingTotalBytes != C.LENGTH_UNSET.toLong()) {
                remainingTotalBytes = (remainingTotalBytes - bytesRead).coerceAtLeast(0L)
            }
            return bytesRead
        }

        // Nếu mảnh hiện tại kết thúc sớm hơn kích thước đã yêu cầu => đã chạm cuối file thật sự!
        if (remainingTotalBytes == 0L || currentChunkBytesRead < lastRequestedChunkLength) {
            remainingTotalBytes = 0L
            return C.RESULT_END_OF_INPUT
        }

        closeUpstreamQuietly()
        val spec = originalSpec ?: return C.RESULT_END_OF_INPUT
        val nextChunkLength = computeNextChunkLength(isFirst = false)
        if (nextChunkLength <= 0L) {
            remainingTotalBytes = 0L
            return C.RESULT_END_OF_INPUT
        }

        currentChunkBytesRead = 0L
        lastRequestedChunkLength = nextChunkLength
        val nextSpec = spec.buildUpon()
            .setPosition(currentPosition)
            .setLength(nextChunkLength)
            .build()

        val openedLen = upstream.open(nextSpec)
        isUpstreamOpen = true
        if (openedLen == 0L) {
            remainingTotalBytes = 0L
            return C.RESULT_END_OF_INPUT
        }

        val nextRead = upstream.read(buffer, offset, length)
        if (nextRead == C.RESULT_END_OF_INPUT) {
            remainingTotalBytes = 0L
            return C.RESULT_END_OF_INPUT
        }
        currentPosition += nextRead
        currentChunkBytesRead += nextRead
        if (remainingTotalBytes != C.LENGTH_UNSET.toLong()) {
            remainingTotalBytes = (remainingTotalBytes - nextRead).coerceAtLeast(0L)
        }
        return nextRead
    }

    override fun getUri(): Uri? = upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    @Throws(IOException::class)
    override fun close() {
        originalSpec = null
        isChunkingActive = false
        closeUpstreamQuietly()
    }

    private fun computeNextChunkLength(isFirst: Boolean): Long {
        return computeChunkLength(remainingTotalBytes, isFirst, firstChunkBytes, chunkSizeBytes)
    }

    private fun closeUpstreamQuietly() {
        if (isUpstreamOpen) {
            isUpstreamOpen = false
            runCatching { upstream.close() }
        }
    }

    class Factory(
        private val upstreamFactory: DataSource.Factory,
        private val firstChunkBytes: Long = FIRST_CHUNK_BYTES,
        private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource {
            return YoutubeChunkedDataSource(
                upstreamFactory.createDataSource(),
                firstChunkBytes,
                chunkSizeBytes
            )
        }
    }
}
