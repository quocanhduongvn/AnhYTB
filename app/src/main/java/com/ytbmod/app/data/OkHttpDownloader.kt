package com.ytbmod.app.data

import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit

class OkHttpDownloader private constructor(
    private val client: OkHttpClient
) : Downloader() {

    override fun execute(request: Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val requestBody = dataToSend?.toRequestBody(null)

        val requestBuilder = okhttp3.Request.Builder()
            .method(httpMethod, requestBody)
            .url(url)
            .addHeader("User-Agent", USER_AGENT)

        for ((headerName, headerValueList) in headers) {
            if (headerValueList.size > 1) {
                requestBuilder.removeHeader(headerName)
                for (headerValue in headerValueList) {
                    requestBuilder.addHeader(headerName, headerValue)
                }
            } else if (headerValueList.size == 1) {
                requestBuilder.header(headerName, headerValueList[0])
            }
        }

        val response = client.newCall(requestBuilder.build()).execute()

        if (response.code == 429) {
            response.close()
            throw ReCaptchaException("reCaptcha Challenge requested", url)
        }

        val responseBodyToReturn = response.body?.string()
        val latestUrl = response.request.url.toString()

        return Response(
            response.code,
            response.message,
            response.headers.toMultimap(),
            responseBodyToReturn,
            latestUrl
        )
    }

    companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0"

        /**
         * Ưu tiên địa chỉ IPv4 trước IPv6 (vẫn giữ IPv6 làm dự phòng)
         * để tránh tình trạng 4G/Wi-Fi Việt Nam bị treo kết nối IPv6 3–5 giây tới YouTube/googlevideo.
         */
        private val ipv4FirstDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val all = Dns.SYSTEM.lookup(hostname)
                if (all.size <= 1) return all
                val v4 = all.filterIsInstance<Inet4Address>()
                val others = all.filter { it !is Inet4Address }
                return v4 + others
            }
        }

        private fun createHighSpeedDispatcher(): okhttp3.Dispatcher {
            return okhttp3.Dispatcher().apply {
                maxRequests = 64
                maxRequestsPerHost = 20
            }
        }

        /**
         * Client dành cho API / NewPipeExtractor / Comments / Thumbnail.
         */
        val okHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .dns(ipv4FirstDns)
                .dispatcher(createHighSpeedDispatcher())
                .connectionPool(okhttp3.ConnectionPool(16, 10, TimeUnit.MINUTES))
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }

        /**
         * Client chuyên dụng 100% băng thông cho ExoPlayer stream (không bị xếp hàng sau ảnh/bình luận).
         */
        val streamOkHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .dns(ipv4FirstDns)
                .dispatcher(createHighSpeedDispatcher())
                .connectionPool(okhttp3.ConnectionPool(12, 10, TimeUnit.MINUTES))
                .connectTimeout(7, TimeUnit.SECONDS)
                .readTimeout(18, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }

        val instance: OkHttpDownloader by lazy {
            OkHttpDownloader(okHttpClient)
        }
    }
}
