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
        target.tag = url
        if (url.isBlank()) {
            target.setImageDrawable(null)
            return
        }
        cache.get(url)?.let {
            target.setImageBitmap(it)
            return
        }
        target.setImageDrawable(null)
        thread {
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    instanceFollowRedirects = true
                }
                val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) } ?: return@thread
                cache.put(url, bmp)
                target.post {
                    if (target.tag == url) target.setImageBitmap(bmp)
                }
            } catch (_: Exception) {
            }
        }
    }
}
