package com.ytbmod.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.ytbmod.app.BuildConfig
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
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@Serializable
data class RemoteVersionInfo(
    val versionCode: Int = 0,
    val versionName: String = "",
    val apkUrl: String = "",
    val changelog: String = ""
)

sealed class AppUpdateState {
    data object Idle : AppUpdateState()
    data object Checking : AppUpdateState()
    data class UpToDate(val currentVersion: String) : AppUpdateState()
    data class UpdateAvailable(val info: RemoteVersionInfo) : AppUpdateState()
    data class Downloading(
        val info: RemoteVersionInfo,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateState()
    data class ReadyToInstall(val info: RemoteVersionInfo, val apkFilePath: String) : AppUpdateState()
    data class Error(val message: String) : AppUpdateState()
}

class AppUpdateManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    private val _bannerDismissed = MutableStateFlow(false)
    val bannerDismissed: StateFlow<Boolean> = _bannerDismissed.asStateFlow()

    private val quickClient by lazy {
        OkHttpDownloader.okHttpClient.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    suspend fun checkForUpdate(silent: Boolean = false): AppUpdateState = withContext(Dispatchers.IO) {
        if (_state.value is AppUpdateState.Downloading) return@withContext _state.value

        if (!silent) {
            _state.value = AppUpdateState.Checking
        }

        val result = runCatching {
            val url = "$VERSION_JSON_URL?t=${System.currentTimeMillis()}"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "AnhYTB-Updater/${BuildConfig.VERSION_NAME}")
                .header("Cache-Control", "no-cache")
                .build()

            quickClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Không kết nối được GitHub (HTTP ${resp.code})")
                }
                val raw = resp.body?.string().orEmpty()
                parseVersionJson(raw)
                    ?: throw IllegalStateException("Dữ liệu phiên bản không hợp lệ")
            }
        }

        result.fold(
            onSuccess = { remote ->
                if (isNewerVersion(remote.versionCode, BuildConfig.VERSION_CODE) && remote.apkUrl.isNotBlank()) {
                    _bannerDismissed.value = false
                    val available = AppUpdateState.UpdateAvailable(remote)
                    _state.value = available
                    available
                } else {
                    val upToDate = AppUpdateState.UpToDate(BuildConfig.VERSION_NAME)
                    if (!silent || _state.value !is AppUpdateState.Idle) {
                        _state.value = upToDate
                    }
                    upToDate
                }
            },
            onFailure = { err ->
                val errorState = AppUpdateState.Error(err.message ?: "Không thể kiểm tra cập nhật")
                if (!silent) {
                    _state.value = errorState
                }
                errorState
            }
        )
    }

    fun startDownloadUpdate(info: RemoteVersionInfo, onReadyToInstall: (File) -> Unit) {
        if (downloadJob?.isActive == true) return
        downloadJob = scope.launch {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updatesDir, "AnhYTB-v${info.versionName.ifBlank { "latest" }}.apk")
            val tempFile = File(updatesDir, "${targetFile.name}.part")

            // Xóa các bản APK cũ trong thư mục tạm để không chiếm dung lượng máy
            updatesDir.listFiles()?.forEach { f ->
                if (f != targetFile && f != tempFile) runCatching { f.delete() }
            }

            _state.value = AppUpdateState.Downloading(info, 0f, 0L, -1L)

            try {
                val req = Request.Builder()
                    .url(info.apkUrl)
                    .header("User-Agent", "AnhYTB-Updater/${BuildConfig.VERSION_NAME}")
                    .build()

                OkHttpDownloader.okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Lỗi tải file APK (HTTP ${resp.code})")
                    }
                    val body = resp.body ?: throw IllegalStateException("File APK rỗng")
                    val total = body.contentLength()

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buf = ByteArray(32 * 1024)
                            var downloaded = 0L
                            var lastEmit = 0L
                            while (isActive) {
                                val read = input.read(buf)
                                if (read == -1) break
                                output.write(buf, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmit >= 180L) {
                                    lastEmit = now
                                    val prog = if (total > 0L) {
                                        (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                    _state.value = AppUpdateState.Downloading(info, prog, downloaded, total)
                                }
                            }
                            if (!isActive) throw CancellationException("Đã hủy tải cập nhật")
                            output.flush()
                        }
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                _state.value = AppUpdateState.ReadyToInstall(info, targetFile.absolutePath)
                withContext(Dispatchers.Main) {
                    onReadyToInstall(targetFile)
                }
            } catch (_: CancellationException) {
                runCatching { tempFile.delete() }
                _state.value = AppUpdateState.UpdateAvailable(info)
            } catch (t: Throwable) {
                runCatching { tempFile.delete() }
                _state.value = AppUpdateState.Error(t.message ?: "Lỗi khi tải bản cập nhật")
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    fun dismissBanner() {
        _bannerDismissed.value = true
    }

    /**
     * Mở trình cài đặt APK của hệ thống. Trả về false nếu cần người dùng bật quyền "Cài đặt ứng dụng không xác định" trước.
     */
    fun launchApkInstaller(activityContext: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !activityContext.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${activityContext.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { activityContext.startActivity(permIntent) }
            return false
        }

        val contentUri = FileProvider.getUriForFile(
            activityContext,
            "${activityContext.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        activityContext.startActivity(installIntent)
        return true
    }

    companion object {
        const val VERSION_JSON_URL =
            "https://raw.githubusercontent.com/quocanhduongvn/AnhYTB/main/releases/version.json"

        private val parserJson = Json { ignoreUnknownKeys = true }

        fun parseVersionJson(raw: String): RemoteVersionInfo? {
            if (raw.isBlank()) return null
            return runCatching {
                parserJson.decodeFromString<RemoteVersionInfo>(raw)
            }.getOrNull()
        }

        fun isNewerVersion(remoteVersionCode: Int, currentVersionCode: Int): Boolean {
            return remoteVersionCode > currentVersionCode
        }
    }
}
