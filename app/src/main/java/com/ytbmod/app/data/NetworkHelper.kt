package com.ytbmod.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

object NetworkHelper {
    /**
     * Trả về true nếu máy đang dùng mạng di động 4G/5G (hoặc mạng giới hạn lưu lượng).
     */
    fun isOnCellularOrMetered(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            val isNotMetered = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            if (isWifi && isNotMetered) false else caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) || !isNotMetered
        }.getOrDefault(false)
    }
}
