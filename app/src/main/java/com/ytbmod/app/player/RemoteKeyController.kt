package com.ytbmod.app.player

import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.view.InputDevice
import android.view.KeyEvent
import com.ytbmod.app.data.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RemoteLearnTarget(val labelVi: String) {
    NONE(""),
    SEEK_FORWARD("Tua tiến"),
    SEEK_BACKWARD("Tua lùi"),
    PLAY_PAUSE("Phát / Tạm dừng")
}

enum class RemoteMatchedAction {
    NONE,
    SEEK_FORWARD,
    SEEK_BACKWARD,
    PLAY_PAUSE
}

object RemoteKeyBus {
    private val _learningTarget = MutableStateFlow(RemoteLearnTarget.NONE)
    val learningTarget: StateFlow<RemoteLearnTarget> = _learningTarget.asStateFlow()

    private val _lastSignalInfo = MutableStateFlow<String>("")
    val lastSignalInfo: StateFlow<String> = _lastSignalInfo.asStateFlow()

    fun startLearning(target: RemoteLearnTarget) {
        _learningTarget.value = target
    }

    fun cancelLearning() {
        _learningTarget.value = RemoteLearnTarget.NONE
    }

    fun reportSignal(info: String) {
        _lastSignalInfo.value = info
    }

    fun isLearnableKey(keyCode: Int): Boolean {
        return keyCode != KeyEvent.KEYCODE_BACK &&
            keyCode != KeyEvent.KEYCODE_HOME &&
            keyCode != KeyEvent.KEYCODE_POWER &&
            keyCode != KeyEvent.KEYCODE_APP_SWITCH &&
            keyCode != KeyEvent.KEYCODE_UNKNOWN
    }

    fun isScreenOffSupportedKey(keyCode: Int): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        KeyEvent.KEYCODE_MEDIA_PLAY,
        KeyEvent.KEYCODE_MEDIA_PAUSE,
        KeyEvent.KEYCODE_MEDIA_NEXT,
        KeyEvent.KEYCODE_MEDIA_PREVIOUS,
        KeyEvent.KEYCODE_HEADSETHOOK -> true
        else -> false
    }

    fun isVolumeKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN

    fun formatKeyName(keyCode: Int): String {
        if (keyCode <= 0) return "Chưa gán"
        val friendly = when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> "VOLUME_UP / Nút Chụp ảnh"
            KeyEvent.KEYCODE_VOLUME_DOWN -> "VOLUME_DOWN / Nút Giảm âm"
            KeyEvent.KEYCODE_ENTER -> "ENTER / Nút Giữa"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "Mũi tên PHẢI"
            KeyEvent.KEYCODE_DPAD_LEFT -> "Mũi tên TRÁI"
            KeyEvent.KEYCODE_DPAD_UP -> "Mũi tên LÊN"
            KeyEvent.KEYCODE_DPAD_DOWN -> "Mũi tên XUỐNG"
            KeyEvent.KEYCODE_CAMERA -> "CAMERA"
            KeyEvent.KEYCODE_SPACE -> "SPACE"
            KeyEvent.KEYCODE_PAGE_UP -> "PAGE_UP"
            KeyEvent.KEYCODE_PAGE_DOWN -> "PAGE_DOWN"
            KeyEvent.KEYCODE_MEDIA_NEXT -> "MEDIA_NEXT"
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> "MEDIA_PREVIOUS"
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "MEDIA_PLAY_PAUSE"
            KeyEvent.KEYCODE_HEADSETHOOK -> "HEADSETHOOK"
            else -> KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        }
        return "$friendly ($keyCode)"
    }

    fun matchLearnedAction(keyCode: Int, settings: UserSettings): RemoteMatchedAction {
        if (keyCode <= 0) return RemoteMatchedAction.NONE
        return when (keyCode) {
            settings.remoteSeekForwardKeyCode -> RemoteMatchedAction.SEEK_FORWARD
            settings.remoteSeekBackwardKeyCode -> RemoteMatchedAction.SEEK_BACKWARD
            settings.remotePlayPauseKeyCode -> RemoteMatchedAction.PLAY_PAUSE
            else -> RemoteMatchedAction.NONE
        }
    }

    /**
     * Kiểm tra xem sự kiện phím đến từ thiết bị ngoại vi Bluetooth (Remote/Bàn phím rời)
     * thay vì nút tăng/giảm âm lượng vật lý gắn trên thân điện thoại.
     */
    fun isExternalHardwareDevice(device: InputDevice?): Boolean {
        if (device == null) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            device.isExternal
        } else {
            !device.isVirtual && device.id > 0 &&
                (device.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD &&
                !device.name.contains("gpio", ignoreCase = true) &&
                !device.name.contains("pmic", ignoreCase = true) &&
                !device.name.contains("qpnp", ignoreCase = true)
        }
    }

    /**
     * Kiểm tra điện thoại có đang kết nối với Remote/thiết bị phím Bluetooth rời nào không.
     * Khi bạn tắt Remote Bluetooth, nút hông điện thoại tự trở lại tăng/giảm âm lượng bình thường!
     */
    fun hasConnectedExternalRemote(context: Context): Boolean {
        return runCatching {
            val im = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return false
            im.inputDeviceIds.any { id ->
                val dev = im.getInputDevice(id)
                dev != null && !dev.isVirtual && isExternalHardwareDevice(dev)
            }
        }.getOrDefault(false)
    }

    /**
     * Trả về tên các Remote/thiết bị HID ngoại vi đang kết nối (để hiển thị trạng thái).
     */
    fun getConnectedExternalRemoteNames(context: Context): List<String> {
        return runCatching {
            val im = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return emptyList()
            im.inputDeviceIds.toList().mapNotNull { id ->
                val dev = im.getInputDevice(id)
                if (dev != null && !dev.isVirtual && isExternalHardwareDevice(dev)) {
                    dev.name.ifBlank { "Bluetooth Remote" }
                } else null
            }.distinct()
        }.getOrDefault(emptyList())
    }
}
