package com.example.mytvplayer

import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object WallpaperArt {
    val keys = listOf("purple_wave", "pink_dunes", "gold_smoke", "deep_plum", "sunset_dune", "emerald_beam", "bloom_blue", "bloom_amber", "bloom_rose")

    fun drawable(key: String): Drawable = object : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
                private var cache: Bitmap? = null
        private var cw = 0
        private var ch = 0

        override fun draw(c: Canvas) {
            val bw = (bounds.width() / 2).coerceAtLeast(1)
            val bh = (bounds.height() / 2).coerceAtLeast(1)
            if (cache == null || cw != bw || ch != bh) {
                cache?.recycle()
                val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.RGB_565)
                drawArt(Canvas(bmp), bw.toFloat(), bh.toFloat())
                cache = bmp
                cw = bw
                ch = bh
            }
            c.drawBitmap(cache!!, null, bounds, p)
        }

        private fun drawArt(c: Canvas, w: Float, h: Float) {

            val bg = when (key) {
                "pink_dunes" -> intArrayOf(0xFF1E1B4B.toInt(), 0xFF7E22CE.toInt(), 0xFFF472B6.toInt())
                "gold_smoke" -> intArrayOf(0xFF050A0E.toInt(), 0xFF0D1B22.toInt(), 0xFF06090D.toInt())
                "deep_plum" -> intArrayOf(0xFF0F0718.toInt(), 0xFF2E1042.toInt(), 0xFF14091F.toInt())
                "sunset_dune" -> intArrayOf(0xFF1D1B84.toInt(), 0xFF7C3AED.toInt(), 0xFFFDBA74.toInt())
                "emerald_beam" -> intArrayOf(0xFF030F0D.toInt(), 0xFF062822.toInt(), 0xFF040B10.toInt())
                "bloom_blue" -> intArrayOf(0xFF030712.toInt(), 0xFF0A1938.toInt(), 0xFF030712.toInt())
                "bloom_amber" -> intArrayOf(0xFF0B0604.toInt(), 0xFF271105.toInt(), 0xFF090504.toInt())
                "bloom_rose" -> intArrayOf(0xFF12040B.toInt(), 0xFF330A1E.toInt(), 0xFF0C0308.toInt())
                else -> intArrayOf(0xFF0E0824.toInt(), 0xFF3B1D7A.toInt(), 0xFF1A1040.toInt())
            }
            p.shader = LinearGradient(0f, 0f, w, h, bg, null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
            p.shader = null

            when {
                key.startsWith("bloom_") -> {
                    val cols = when (key) {
                        "bloom_amber" -> intArrayOf(0xFF7C2D12.toInt(), 0xFFEA580C.toInt(), 0xFFFDBA74.toInt())
                        "bloom_rose" -> intArrayOf(0xFF831843.toInt(), 0xFFEC4899.toInt(), 0xFFFBCFE8.toInt())
                        else -> intArrayOf(0xFF1E3A8A.toInt(), 0xFF2563EB.toInt(), 0xFF93C5FD.toInt())
                    }
                    for (i in 0..5) {
                        c.save()
                        c.translate(w * 0.5f, h * 0.52f)
                        c.rotate(-35f + i * 24f)
                        p.shader = RadialGradient(0f, 0f, minOf(w, h) * 0.42f, cols[i % 3], 0x10000000, Shader.TileMode.CLAMP)
                        val oval = Path().apply {
                            moveTo(0f, 0f)
                            cubicTo(w * 0.18f, -h * 0.34f, w * 0.28f, h * 0.08f, 0f, h * 0.28f)
                            cubicTo(-w * 0.16f, h * 0.12f, -w * 0.12f, -h * 0.18f, 0f, 0f)
                        }
                        c.drawPath(oval, p)
                        c.restore()
                    }
                    p.shader = null
                }
                key == "gold_smoke" -> {
                    val puffs = arrayOf(floatArrayOf(0.22f, 0.48f, 0.22f), floatArrayOf(0.46f, 0.56f, 0.26f), floatArrayOf(0.72f, 0.42f, 0.28f), floatArrayOf(0.86f, 0.34f, 0.2f))
                    puffs.forEach { f ->
                        p.shader = RadialGradient(w * f[0], h * f[1], w * f[2], intArrayOf(0xCCF59E0B.toInt(), 0x66B45309.toInt(), 0x00000000), null, Shader.TileMode.CLAMP)
                        c.drawCircle(w * f[0], h * f[1], w * f[2], p)
                    }
                    p.shader = null
                }
                key == "emerald_beam" -> {
                    p.shader = RadialGradient(w * 0.58f, h * 0.42f, maxOf(w, h) * 0.45f, intArrayOf(0xCC93C5FD.toInt(), 0x553B82F6.toInt(), 0x00000000), null, Shader.TileMode.CLAMP)
                    c.drawRect(0f, 0f, w, h, p)
                    p.shader = null
                }
                else -> {
                    val waveColor = if (key == "sunset_dune" || key == "pink_dunes") 0x55F9A8D4 else 0x44A855F7
                    for (layer in 0..2) {
                        p.color = waveColor
                        val baseY = h * (0.42f + layer * 0.17f)
                        val path = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, baseY)
                            cubicTo(w * 0.32f, baseY - h * 0.18f, w * 0.65f, baseY + h * 0.18f, w, baseY - h * 0.08f)
                            lineTo(w, h)
                            close()
                        }
                        c.drawPath(path, p)
                    }
                }
            }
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
        val cur = prefs.getString("home_bg", "gold_smoke").orEmpty()
        val dialog = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)

        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(22), dp(24), dp(24))
            addView(TextView(context).apply {
                text = if (en) "Choose Home Wallpaper" else "اختر خلفية للشاشة الرئيسية"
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
                        setStroke(dp(if (key == cur) 3 else 1), Color.parseColor(if (key == cur) "#F5C451" else "#475569"))
                    }
                    setPadding(dp(3), dp(3), dp(3), dp(3))
                    layoutParams = LinearLayout.LayoutParams(0, dp(104), 1f).apply { setMargins(dp(8), dp(8), dp(8), dp(8)) }
                    addView(View(context).apply { background = drawable(key) }, FrameLayout.LayoutParams(-1, -1))
                    setOnFocusChangeListener { _, hasFocus ->
                        background = GradientDrawable().apply {
                            cornerRadius = dpf(8f)
                            setStroke(dp(if (hasFocus) 3 else 1), Color.parseColor(if (hasFocus) "#FFFFFF" else "#475569"))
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
