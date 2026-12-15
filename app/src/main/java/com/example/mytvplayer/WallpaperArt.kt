package com.example.mytvplayer

import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object WallpaperArt {
    val keys = listOf("bg_smoke", "bg_earth", "bg_balloons", "gold_smoke", "teal_gold", "royal_waves")

          private val thumbCache = HashMap<String, Bitmap>()

    fun drawable(context: Context, key: String, isThumb: Boolean = false): Drawable {
        val resId = when (key) {
            "bg_earth" -> R.drawable.erath
            "bg_balloons" -> R.drawable.balown
            "bg_smoke" -> R.drawable.color
            else -> 0
        }
        if (resId != 0) {
            try {
                val cacheKey = "${key}_$isThumb"
                val bmp = thumbCache[cacheKey] ?: run {
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = if (isThumb) 8 else 2
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    BitmapFactory.decodeResource(context.resources, resId, opts)?.also {
                        thumbCache[cacheKey] = it
                    }
                }
                if (bmp != null) {
                    return object : BitmapDrawable(context.resources, bmp) {
                        private val shade = Paint().apply { color = 0x4405070B }
                        override fun draw(canvas: Canvas) {
                            val b = bounds
                            if (b.width() <= 0 || b.height() <= 0) return
                            val scale = maxOf(b.width().toFloat() / bmp.width, b.height().toFloat() / bmp.height)
                            val sw = bmp.width * scale
                            val sh = bmp.height * scale
                            val left = (b.width() - sw) / 2f
                            val top = (b.height() - sh) / 2f
                            canvas.drawBitmap(bmp, null, RectF(left, top, left + sw, top + sh), paint)
                            canvas.drawRect(b, shade)
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
        return fallbackDrawable(key)
    }

      

    fun drawable(key: String): Drawable = fallbackDrawable(key)

    private fun fallbackDrawable(key: String): Drawable = object : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun draw(c: Canvas) {
            val w = bounds.width().toFloat().coerceAtLeast(1f)
            val h = bounds.height().toFloat().coerceAtLeast(1f)
            val bg = when (key) {
                "teal_gold" -> intArrayOf(0xFF060B10.toInt(), 0xFF0E242B.toInt())
                "royal_waves" -> intArrayOf(0xFF070A16.toInt(), 0xFF14213D.toInt())
                else -> intArrayOf(0xFF07080B.toInt(), 0xFF14110D.toInt())
            }
            p.shader = LinearGradient(0f, 0f, w, h, bg, null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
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
        val cur = prefs.getString("home_bg", "bg_smoke").orEmpty().ifBlank { "bg_smoke" }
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
                                        addView(View(context).apply { background = drawable(context, key, true) })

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
