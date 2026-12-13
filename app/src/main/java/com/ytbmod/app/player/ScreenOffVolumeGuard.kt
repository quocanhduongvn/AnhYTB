package com.ytbmod.app.player

/**
 * Bộ lọc chống vòng lặp khi bắt nút Chụp ảnh / Volume ở màn hình khóa (Xiaomi MIUI/HyperOS).
 * Giải quyết triệt để lỗi hệ thống gửi broadcast/observer trễ cho lệnh setStreamVolume() của chính app.
 */
class ScreenOffVolumeGuard(
    private val restoreEchoWindowMs: Long = 900L,
    private val minSeekIntervalMs: Long = 650L,
    private val doubleTapWindowMs: Long = 550L
) {
    sealed class Decision {
        data object Ignore : Decision()
        data class TriggerSeek(
            val isVolumeUp: Boolean,
            val restoreToVolume: Int
        ) : Decision()
    }

    var lastKnownVolume: Int = -1
        private set

    private var pendingRestoreTargetVol: Int = -1
    private var ignoreUntilMs: Long = 0L
    private var lastTriggerMs: Long = 0L
    private var lastDoubleTapTimeMs: Long = 0L
    private var lastDoubleTapDir: Int = 0

    @Synchronized
    fun syncBaseline(currentVolume: Int) {
        lastKnownVolume = currentVolume
        pendingRestoreTargetVol = -1
        lastDoubleTapTimeMs = 0L
        lastDoubleTapDir = 0
    }

    @Synchronized
    fun markSelfVolumeAdjust(targetVolume: Int, nowMs: Long) {
        pendingRestoreTargetVol = targetVolume
        lastKnownVolume = targetVolume
        ignoreUntilMs = nowMs + restoreEchoWindowMs
    }

    @Synchronized
    fun onVolumeObserved(
        newVol: Int,
        maxVol: Int,
        nowMs: Long,
        doubleTapRequired: Boolean
    ): Decision {
        if (newVol < 0) return Decision.Ignore

        // 1. Nếu đây chính là phản hồi (echo) của lệnh setStreamVolume() do app vừa gọi -> chặn ngay dù trễ bao lâu!
        if (pendingRestoreTargetVol >= 0 && newVol == pendingRestoreTargetVol) {
            pendingRestoreTargetVol = -1
            lastKnownVolume = newVol
            return Decision.Ignore
        }

        // 2. Trong cửa sổ đang chờ hệ thống ổn định sau khi app tự khôi phục âm lượng -> bỏ qua
        if (nowMs < ignoreUntilMs) {
            return Decision.Ignore
        }

        // Chưa có mốc ban đầu -> ghi mốc và thoát
        if (lastKnownVolume < 0) {
            lastKnownVolume = newVol
            return Decision.Ignore
        }

        // 3. Không có thay đổi thật so với mốc chuẩn -> bỏ qua (chặn ContentObserver + Broadcast bắn trùng!)
        if (newVol == lastKnownVolume) {
            return Decision.Ignore
        }

        // 4. Cooldown chống dội phím (đảm bảo 1 bấm chỉ tua ĐÚNG 1 LẦN)
        if (!doubleTapRequired && (nowMs - lastTriggerMs < minSeekIntervalMs)) {
            // Vẫn trả âm lượng về mốc cũ nhưng không tua thêm
            return Decision.Ignore
        }

        val prevVol = lastKnownVolume
        val isVolumeUp = newVol > prevVol
        val direction = if (isVolumeUp) 1 else -1

        if (doubleTapRequired) {
            val isSecondTap = (nowMs - lastDoubleTapTimeMs <= doubleTapWindowMs) &&
                (direction == lastDoubleTapDir)
            if (!isSecondTap) {
                lastDoubleTapTimeMs = nowMs
                lastDoubleTapDir = direction
                lastKnownVolume = newVol
                return Decision.Ignore
            }
            lastDoubleTapTimeMs = 0L
            lastDoubleTapDir = 0
            val restoreVol = (prevVol - direction).coerceIn(0, maxVol.coerceAtLeast(1))
            pendingRestoreTargetVol = restoreVol
            lastKnownVolume = restoreVol
            ignoreUntilMs = nowMs + restoreEchoWindowMs
            lastTriggerMs = nowMs
            return Decision.TriggerSeek(isVolumeUp = isVolumeUp, restoreToVolume = restoreVol)
        } else {
            val restoreVol = prevVol.coerceIn(0, maxVol.coerceAtLeast(1))
            pendingRestoreTargetVol = restoreVol
            lastKnownVolume = restoreVol
            ignoreUntilMs = nowMs + restoreEchoWindowMs
            lastTriggerMs = nowMs
            return Decision.TriggerSeek(isVolumeUp = isVolumeUp, restoreToVolume = restoreVol)
        }
    }
}
