package com.example.mytvplayer

import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

object WallpaperArt {
    val keys = listOf("gold_smoke", "teal_gold", "royal_waves", "crimson_silk", "emerald_beam", "midnight_aurora")

        private val imageUrls = mapOf(
        "gold_smoke" to "https://unsplash.com",
        "teal_gold" to "https://unsplash.com",
        "royal_waves" to "https://unsplash.com",
        "crimson_silk" to "https://unsplash.com",
        "emerald_beam" to "https://unsplash.com",
        "midnight_aurora" to "https://unsplash.com"
    )



    private val bitmapCache = ConcurrentHashMap<String, Bitmap>()
    private val loadingKeys = ConcurrentHashMap.newKeySet<String>()

    private fun ensureLoaded(key: String, onReady: () -> Unit) {
        if (bitmapCache.containsKey(key)) return
        val urlStr = imageUrls[key] ?: return
        if (!loadingKeys.add(key)) return
        Thread {
            try {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    instanceFollowRedirects = true
                }
                if (conn.responseCode == 200) {
                    val bmp = BitmapFactory.decodeStream(conn.inputStream)
                    if (bmp != null) {
                        bitmapCache[key] = bmp
                        Handler(Looper.getMainLooper()).post { onReady() }
                    }
                }
            } catch (_: Exception) {
            } finally {
                loadingKeys.remove(key)
            }
        }.start()
    }

    fun drawable(key: String): Drawable = object : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        override fun draw(c: Canvas) {
            val w = bounds.width().toFloat().coerceAtLeast(1f)
            val h = bounds.height().toFloat().coerceAtLeast(1f)

            val bmp = bitmapCache[key]
            if (bmp != null) {
                val scale = maxOf(w / bmp.width, h / bmp.height)
                val sw = bmp.width * scale
                val sh = bmp.height * scale
                val left = (w - sw) / 2f
                val top = (h - sh) / 2f
                c.drawBitmap(bmp, null, RectF(left, top, left + sw, top + sh), p)
                p.shader = LinearGradient(
                    0f, 0f, 0f, h,
                                        intArrayOf(0x6605070B, 0x3305070B, 0xAA05070B.toInt()),

                    null,
                    Shader.TileMode.CLAMP
                )
                c.drawRect(0f, 0f, w, h, p)
                p.shader = null
                return
            }

            ensureLoaded(key) { invalidateSelf() }

            val bg = when (key) {
                "teal_gold" -> intArrayOf(0xFF060B10.toInt(), 0xFF0E242B.toInt())
                "royal_waves" -> intArrayOf(0xFF070A16.toInt(), 0xFF14213D.toInt())
                "crimson_silk" -> intArrayOf(0xFF12060A.toInt(), 0xFF2B0E18.toInt())
                "emerald_beam" -> intArrayOf(0xFF050E0C.toInt(), 0xFF0D2B24.toInt())
                "midnight_aurora" -> intArrayOf(0xFF060812.toInt(), 0xFF121829.toInt())
                else -> intArrayOf(0xFF07080B.toInt(), 0xFF14110D.toInt())
            }
            p.shader = LinearGradient(0f, 0f, w, h, bg, null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
            p.shader = null

            val accents = when (key) {
                "teal_gold" -> intArrayOf(0x66D49A3A, 0x551B6B7A, 0x00000000)
                "royal_waves" -> intArrayOf(0x663B82F6, 0x44F5C451, 0x00000000)
                "crimson_silk" -> intArrayOf(0x66E11D48, 0x44F59E0B, 0x00000000)
                "emerald_beam" -> intArrayOf(0x6610B981, 0x440D9488, 0x00000000)
                "midnight_aurora" -> intArrayOf(0x558B5CF6, 0x4406B6D4, 0x00000000)
                else -> intArrayOf(0x77C88A2E, 0x44194A54, 0x00000000)
            }
            for (i in 0..4) {
                c.save()
                c.translate(w * (0.25f + i * 0.14f), h * (0.35f + (i % 2) * 0.25f))
                c.rotate(-28f + i * 22f)
                p.shader = RadialGradient(0f, 0f, minOf(w, h) * 0.58f, accents, null, Shader.TileMode.CLAMP)
                val wave = Path().apply {
                    moveTo(-w * 0.35f, 0f)
                    cubicTo(-w * 0.1f, -h * 0.35f, w * 0.2f, h * 0.32f, w * 0.45f, -h * 0.1f)
                    cubicTo(w * 0.25f, h * 0.42f, -w * 0.15f, h * 0.18f, -w * 0.35f, 0f)
                }
                c.drawPath(wave, p)
                c.restore()
            }
            p.shader = null
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.OPAQUE
    }

    fun showPicker(context: Context, prefs: SharedPreferences, onPicked: () -> Unit) {
        fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()
        fun dpf(v: Float) = v * context.resources.displayMetrics.density
        val en = prefs.getString("app_lang", "ar") != "ar"
        val cur = prefs.getString("home_bg", "gold_smoke").orEmpty().ifBlank { "gold_smoke" }
        val dialog = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)

        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(22), dp(24), dp(24))
            addView(TextView(context).apply {
                text = if (en) "Choose Home Wallpaper" else "اختر خلفية الشاشة الرئيسية"
                textSize = 20f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dp(18))
            })
        }

        keys.chunked(3).forEach { chunk ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
            }
            chunk.forEach { key ->
                val frame = FrameLayout(context).apply {
                    isFocusable = true
                    isClickable = true
                    background = GradientDrawable().apply {
                        cornerRadius = dpf(8f)
                        setStroke(dp(if (key == cur) 3 else 1), if (key == cur) Color.parseColor("#F5C451") else Color.parseColor("#33FFFFFF"))
                    }
                    setPadding(dp(3), dp(3), dp(3), dp(3))
                    layoutParams = LinearLayout.LayoutParams(0, dp(145), 1f).apply {
                        setMargins(dp(8), dp(8), dp(8), dp(8))
                    }
                    addView(View(context).apply { background = drawable(key) })
                    setOnFocusChangeListener { _, hasFocus ->
                        background = GradientDrawable().apply {
                            cornerRadius = dpf(8f)
                            setStroke(dp(if (hasFocus) 3 else 1), if (hasFocus) Color.parseColor("#F5C451") else Color.parseColor("#33FFFFFF"))
                        }
                    }
                    setOnClickListener {
                        prefs.edit().putString("home_bg", key).apply()
                        dialog.dismiss()
                        onPicked()
                    }
                }
                row.addView(frame)
            }
            grid.addView(row)
        }

        dialog.setContentView(ScrollView(context).apply {
            isFillViewport = true
            setBackgroundColor(Color.BLACK)
            addView(grid)
        })
        dialog.show()
    }
}
