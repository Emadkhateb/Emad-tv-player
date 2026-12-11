package com.example.mytvplayer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.widget.ImageView
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

object PosterLoader {
    private val cache = object : LruCache<String, Bitmap>(48) {}

    fun load(url: String, target: ImageView) {
        val clean = url.trim()
        target.tag = clean
        if (clean.isBlank()) {
            target.setImageDrawable(null)
            return
        }
        cache.get(clean)?.let {
            target.setImageBitmap(it)
            return
        }
        target.setImageDrawable(null)
        thread {
            try {
                val conn = (URL(clean).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                val bytes = conn.inputStream.use { it.readBytes() }
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    ?: BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: return@thread
                cache.put(clean, bmp)
                target.post {
                    if (target.tag == clean) target.setImageBitmap(bmp)
                }
            } catch (_: Exception) {
            }
        }
    }
}
