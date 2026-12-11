package com.example.mytvplayer

import android.net.Uri
import android.util.LruCache
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

object XtreamInfo {
    data class Meta(val plot: String, val rating: String, val year: String)

    private val cache = object : LruCache<String, Meta>(64) {}

    fun fetchMovie(m3uUrl: String, streamUrl: String, onDone: (Meta?) -> Unit) {
        val vodId = Regex("/(\\d+)\\.[a-zA-Z0-9]+$").find(streamUrl)?.groupValues?.get(1) ?: return onDone(null)
        val key = "m:$vodId"
        cache.get(key)?.let { return onDone(it) }
        val api = apiUrl(m3uUrl, "get_vod_info&vod_id=$vodId") ?: return onDone(null)

        thread {
            val meta = runCatching {
                val info = JSONObject(getText(api)).optJSONObject("info") ?: return@runCatching null
                Meta(
                    plot = info.optString("plot").ifBlank { info.optString("description") }.trim(),
                    rating = info.optString("rating").trim(),
                    year = info.optString("releasedate").take(4).trim()
                )
            }.getOrNull()
            if (meta != null) cache.put(key, meta)
            onDone(meta)
        }
    }

    private fun apiUrl(m3uUrl: String, action: String): String? {
        val uri = runCatching { Uri.parse(m3uUrl) }.getOrNull() ?: return null
        val host = uri.scheme?.let { "$it://${uri.authority}" } ?: return null
        val user = uri.getQueryParameter("username") ?: return null
        val pass = uri.getQueryParameter("password") ?: return null
        return "$host/player_api.php?username=${Uri.encode(user)}&password=${Uri.encode(pass)}&action=$action"
    }

    private fun getText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7000
            readTimeout = 7000
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        return conn.inputStream.bufferedReader().use { it.readText() }
    }
}
