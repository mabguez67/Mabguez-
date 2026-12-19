package com.example.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

object M3uDownloader {

    val sharedClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    const val DEFAULT_USER_AGENT = "LeRoiDeLIPTV/1.0 (Android; IPTV Player)"

    suspend fun downloadPlaylistText(url: String, customUserAgent: String? = null): String =
        withContext(Dispatchers.IO) {
            val cleanUrl = url.trim()
            val ua = customUserAgent?.takeIf { it.isNotBlank() } ?: DEFAULT_USER_AGENT
            val request = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", ua)
                .header("Accept", "*/*")
                .build()

            sharedClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code}")
                }
                val body = response.body ?: throw IOException("Réponse vide")
                body.string()
            }
        }
}
