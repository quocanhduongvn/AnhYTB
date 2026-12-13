package com.ytbmod.app.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

data class DownloadTaskState(
    val videoId: String,
    val title: String,
    val isAudioOnly: Boolean,
    val progress: Float, // 0f..1f
    val downloadedBytes: Long,
    val totalBytes: Long
)

class OfflineDownloadManager(
    private val context: Context,
    private val localRepo: LocalLibraryRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()

    private val _activeDownloads = MutableStateFlow<Map<String, DownloadTaskState>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, DownloadTaskState>> = _activeDownloads.asStateFlow()

    private fun offlineDir(): File {
        val dir = context.getExternalFilesDir("offline") ?: File(context.filesDir, "offline")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun startDownload(
        details: VideoDetails,
        audioOnly: Boolean,
        onFinished: (Result<OfflineMediaItem>) -> Unit
    ) {
        val key = "${details.videoId}_${if (audioOnly) "audio" else "video"}"
        if (jobs[key]?.isActive == true) return

        val streamUrl: String
        val qualityLabel: String
        val extension: String

        if (audioOnly) {
            val audioOpt = details.streamOptions.firstOrNull { it.isAudioOnly }
            streamUrl = audioOpt?.videoUrl ?: details.bestAudioUrl.orEmpty()
            qualityLabel = "Audio Offline"
            extension = "m4a"
        } else {
            // Chọn luồng video muxed (đã có sẵn tiếng) để phát offline độc lập 100%
            val muxedOpt = details.streamOptions
                .filter { !it.isAudioOnly && it.audioUrl == null }
                .maxByOrNull { it.height }
            if (muxedOpt == null) {
                onFinished(Result.failure(IllegalStateException("Video này chỉ hỗ trợ tải Audio Offline.")))
                return
            }
            streamUrl = muxedOpt.videoUrl
            qualityLabel = "Video ${muxedOpt.label}"
            extension = "mp4"
        }

        if (streamUrl.isBlank()) {
            onFinished(Result.failure(IllegalStateException("Không tìm thấy luồng để tải về.")))
            return
        }

        val job = scope.launch {
            val safeId = details.videoId.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val targetFile = File(offlineDir(), "${safeId}_${if (audioOnly) "audio" else "video"}.$extension")
            val tempFile = File(offlineDir(), "${targetFile.name}.part")

            updateTask(
                key,
                DownloadTaskState(
                    videoId = details.videoId,
                    title = details.title,
                    isAudioOnly = audioOnly,
                    progress = 0f,
                    downloadedBytes = 0L,
                    totalBytes = -1L
                )
            )

            try {
                val request = Request.Builder()
                    .url(streamUrl)
                    .header("User-Agent", OkHttpDownloader.USER_AGENT)
                    .build()

                OkHttpDownloader.okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Lỗi máy chủ (${response.code})")
                    }
                    val body = response.body ?: throw IllegalStateException("Dữ liệu rỗng")
                    val totalBytes = body.contentLength()

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(32 * 1024)
                            var downloaded = 0L
                            var lastEmitMs = 0L

                            while (isActive) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs >= 200L) {
                                    lastEmitMs = now
                                    val prog = if (totalBytes > 0L) {
                                        (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                    updateTask(
                                        key,
                                        DownloadTaskState(
                                            videoId = details.videoId,
                                            title = details.title,
                                            isAudioOnly = audioOnly,
                                            progress = prog,
                                            downloadedBytes = downloaded,
                                            totalBytes = totalBytes
                                        )
                                    )
                                }
                            }
                            if (!isActive) {
                                throw CancellationException("Đã hủy tải")
                            }
                            output.flush()
                        }
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                val offlineItem = OfflineMediaItem(
                    videoId = details.videoId,
                    url = details.url,
                    title = details.title,
                    uploaderName = details.uploaderName,
                    thumbnailUrl = details.thumbnailUrl,
                    durationSeconds = details.durationSeconds,
                    filePath = targetFile.absolutePath,
                    isAudioOnly = audioOnly,
                    qualityLabel = qualityLabel,
                    fileSizeBytes = targetFile.length(),
                    downloadedAtMs = System.currentTimeMillis()
                )
                localRepo.addOfflineItem(offlineItem)
                removeTask(key)
                onFinished(Result.success(offlineItem))
            } catch (e: CancellationException) {
                runCatching { tempFile.delete() }
                removeTask(key)
            } catch (t: Throwable) {
                runCatching { tempFile.delete() }
                removeTask(key)
                onFinished(Result.failure(t))
            } finally {
                jobs.remove(key)
            }
        }
        jobs[key] = job
    }

    fun cancelDownload(videoId: String) {
        jobs.keys.filter { it.startsWith("${videoId}_") }.forEach { k ->
            jobs.remove(k)?.cancel()
            removeTask(k)
        }
    }

    suspend fun deleteOfflineItem(item: OfflineMediaItem) {
        runCatching { File(item.filePath).delete() }
        localRepo.removeOfflineItem(item.filePath)
    }

    private fun updateTask(key: String, state: DownloadTaskState) {
        val next = _activeDownloads.value.toMutableMap()
        next[key] = state
        _activeDownloads.value = next
    }

    private fun removeTask(key: String) {
        val next = _activeDownloads.value.toMutableMap()
        next.remove(key)
        _activeDownloads.value = next
    }
}
