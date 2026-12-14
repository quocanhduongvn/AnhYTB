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
 * Phá cơ chế bóp băng thông (throttling) của YouTube CDN (googlevideo.com) bằng kỹ thuật Range-Chunking
 * (tương tự NewPipe / YouTube Vanced): tự động chia request dài thành các mảnh 2 MB để YouTube xả tối đa băng thông!
 */
@OptIn(UnstableApi::class)
class YoutubeChunkedDataSource(
    private val upstream: DataSource,
    private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES
) : DataSource {

    companion object {
        const val DEFAULT_CHUNK_SIZE_BYTES: Long = 2L * 1024L * 1024L // 2 MB mỗi mảnh
    }

    private var originalSpec: DataSpec? = null
    private var currentPosition: Long = 0L
    private var remainingTotalBytes: Long = C.LENGTH_UNSET.toLong()
    private var chunkRemainingBytes: Long = 0L
    private var isChunkingActive: Boolean = false
    private var isUpstreamOpen: Boolean = false

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    @Throws(IOException::class)
    override fun open(dataSpec: DataSpec): Long {
        originalSpec = dataSpec
        val host = dataSpec.uri.host.orEmpty()
        val isYoutubeCdn = host.contains("googlevideo.com", ignoreCase = true)

        // Chỉ áp dụng range-chunking cho luồng Progressive trên googlevideo.com
        if (!isYoutubeCdn || (dataSpec.length != C.LENGTH_UNSET.toLong() && dataSpec.length <= chunkSizeBytes)) {
            isChunkingActive = false
            val opened = upstream.open(dataSpec)
            isUpstreamOpen = true
            return opened
        }

        isChunkingActive = true
        currentPosition = dataSpec.position
        remainingTotalBytes = dataSpec.length

        val firstChunkLength = computeNextChunkLength()
        val firstSpec = dataSpec.buildUpon()
            .setPosition(currentPosition)
            .setLength(firstChunkLength)
            .build()

        val upstreamLen = upstream.open(firstSpec)
        isUpstreamOpen = true

        // Kiểm tra Content-Range header từ phản hồi HTTP để biết chính xác tổng kích thước file
        val totalFileSize = extractTotalLengthFromHeaders(upstream.responseHeaders)
        if (remainingTotalBytes == C.LENGTH_UNSET.toLong()) {
            remainingTotalBytes = if (totalFileSize > 0L) {
                (totalFileSize - currentPosition).coerceAtLeast(0L)
            } else {
                C.LENGTH_UNSET.toLong()
            }
        }

        chunkRemainingBytes = if (upstreamLen != C.LENGTH_UNSET.toLong()) {
            upstreamLen
        } else {
            firstChunkLength
        }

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
            if (remainingTotalBytes != C.LENGTH_UNSET.toLong()) {
                remainingTotalBytes = (remainingTotalBytes - bytesRead).coerceAtLeast(0L)
            }
            if (chunkRemainingBytes > 0L) {
                chunkRemainingBytes = (chunkRemainingBytes - bytesRead).coerceAtLeast(0L)
            }
            return bytesRead
        }

        // Hết mảnh hiện tại -> đóng và mở mảnh 2 MB kế tiếp nếu vẫn còn dữ liệu
        if (remainingTotalBytes == 0L) {
            return C.RESULT_END_OF_INPUT
        }

        closeUpstreamQuietly()
        val spec = originalSpec ?: return C.RESULT_END_OF_INPUT
        val nextChunkLength = computeNextChunkLength()
        if (nextChunkLength == 0L) return C.RESULT_END_OF_INPUT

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
        chunkRemainingBytes = if (openedLen != C.LENGTH_UNSET.toLong()) openedLen else nextChunkLength

        val nextRead = upstream.read(buffer, offset, length)
        if (nextRead == C.RESULT_END_OF_INPUT) {
            remainingTotalBytes = 0L
            return C.RESULT_END_OF_INPUT
        }
        currentPosition += nextRead
        if (remainingTotalBytes != C.LENGTH_UNSET.toLong()) {
            remainingTotalBytes = (remainingTotalBytes - nextRead).coerceAtLeast(0L)
        }
        if (chunkRemainingBytes > 0L) {
            chunkRemainingBytes = (chunkRemainingBytes - nextRead).coerceAtLeast(0L)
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

    private fun computeNextChunkLength(): Long {
        return if (remainingTotalBytes != C.LENGTH_UNSET.toLong()) {
            min(chunkSizeBytes, remainingTotalBytes)
        } else {
            chunkSizeBytes
        }
    }

    private fun extractTotalLengthFromHeaders(headers: Map<String, List<String>>): Long {
        val contentRange = headers.entries.firstOrNull {
            it.key.equals("Content-Range", ignoreCase = true)
        }?.value?.firstOrNull() ?: return -1L

        // Format: "bytes 0-2097151/15432100"
        val slashIdx = contentRange.lastIndexOf('/')
        if (slashIdx <= 0 || slashIdx >= contentRange.length - 1) return -1L
        return contentRange.substring(slashIdx + 1).trim().toLongOrNull() ?: -1L
    }

    private fun closeUpstreamQuietly() {
        if (isUpstreamOpen) {
            isUpstreamOpen = false
            runCatching { upstream.close() }
        }
    }

    class Factory(
        private val upstreamFactory: DataSource.Factory,
        private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource {
            return YoutubeChunkedDataSource(upstreamFactory.createDataSource(), chunkSizeBytes)
        }
    }
}
