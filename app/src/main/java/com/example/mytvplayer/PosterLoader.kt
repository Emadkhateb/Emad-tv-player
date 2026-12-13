package com.example.mytvplayer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.widget.ImageView
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

object PosterLoader {
    private val cache = object : LruCache<String, Bitmap>(250) {}

    fun load(url: String, target: ImageView, onFail: (() -> Unit)? = null) {
        val clean = url.trim()
        target.tag = clean
        if (clean.isBlank()) {
            target.setImageDrawable(null)
            onFail?.invoke()
            return
        }
        cache.get(clean)?.let {
            target.setImageBitmap(it)
            return
        }
        target.setImageDrawable(null)
        thread {
            try {
                var currentUrl = clean
                var conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 12000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                if (conn.responseCode in 301..308) {
                    val next = conn.getHeaderField("Location")
                    if (!next.isNullOrBlank()) {
                        conn.disconnect()
                        currentUrl = next
                        conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 10000
                            readTimeout = 12000
                            setRequestProperty("User-Agent", "Mozilla/5.0")
                        }
                    }
                }
                val bytes = conn.inputStream.use { it.readBytes() }
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    ?: BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp == null) {
                    target.post { if (target.tag == clean) onFail?.invoke() }
                    return@thread
                }
                cache.put(clean, bmp)
                target.post {
                    if (target.tag == clean) target.setImageBitmap(bmp)
                }
            } catch (_: Exception) {
                target.post { if (target.tag == clean) onFail?.invoke() }
            }
        }
    }
}
