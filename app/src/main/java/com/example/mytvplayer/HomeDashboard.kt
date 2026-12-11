package com.example.mytvplayer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object HomeDashboard {
    fun build(
        context: Context,
        statusView: TextView,
        onAddPlaylist: () -> Unit,
        onChangeServer: () -> Unit,
        onSettings: () -> Unit,
        onSection: (String) -> Unit
    ): LinearLayout {
        fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
        fun dpf(v: Float): Float = v * context.resources.displayMetrics.density

        fun bindFocus(view: View, scale: Float) {
            view.setOnFocusChangeListener { v, hasFocus ->
                val target = if (hasFocus) scale else 1f
                v.animate().scaleX(target).scaleY(target).setDuration(140).start()
            }
        }

        fun pillBg(): StateListDrawable {
            val focused = GradientDrawable().apply {
                cornerRadius = dpf(9f)
                setColor(Color.parseColor("#C2812B"))
                setStroke(dp(2), Color.parseColor("#FDE68A"))
            }
            val normal = GradientDrawable().apply {
                cornerRadius = dpf(9f)
                setColor(Color.parseColor("#6612151B"))
                setStroke(dp(1), Color.parseColor("#33FFFFFF"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), focused)
                addState(intArrayOf(), normal)
            }
        }

        fun cardBg(): StateListDrawable {
            val focused = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.parseColor("#CC9E6B2B"),
                    Color.parseColor("#AD5B4326"),
                    Color.parseColor("#99211E1D")
                )
            ).apply {
                cornerRadius = dpf(14f)
                setStroke(dp(2), Color.parseColor("#FDE68A"))
            }
            val normal = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.parseColor("#8C8F6229"),
                    Color.parseColor("#734A3823"),
                    Color.parseColor("#661C1B1B")
                )
            ).apply {
                cornerRadius = dpf(14f)
                setStroke(dp(1), Color.parseColor("#1AFFFFFF"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), focused)
                addState(intArrayOf(), normal)
            }
        }

        fun whiteIcon(kind: String): Drawable = object : Drawable() {
            private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#EBFFFFFF")
                style = Paint.Style.STROKE
                strokeWidth = dpf(2.8f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#EBFFFFFF")
                style = Paint.Style.FILL
            }
            private val cut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CC4A3823")
                style = Paint.Style.FILL
            }

            override fun draw(canvas: Canvas) {
                val w = bounds.width().toFloat()
                val h = bounds.height().toFloat()
                val cx = w / 2f
                val cy = h / 2f
                when (kind) {
                    "live" -> {
                        canvas.drawRoundRect(
                            RectF(w * 0.16f, h * 0.30f, w * 0.84f, h * 0.78f),
                            dpf(5f), dpf(5f), stroke
                        )
                        canvas.drawLine(cx, h * 0.30f, w * 0.36f, h * 0.14f, stroke)
                        canvas.drawLine(cx, h * 0.30f, w * 0.64f, h * 0.14f, stroke)
                        canvas.drawLine(w * 0.32f, h * 0.86f, w * 0.68f, h * 0.86f, stroke)
                    }
                    "movies" -> {
                        canvas.drawRoundRect(
                            RectF(w * 0.18f, h * 0.38f, w * 0.82f, h * 0.82f),
                            dpf(4f), dpf(4f), fill
                        )
                        canvas.save()
                        canvas.rotate(-14f, w * 0.20f, h * 0.34f)
                        canvas.drawRoundRect(
                            RectF(w * 0.18f, h * 0.20f, w * 0.82f, h * 0.34f),
                            dpf(3.5f), dpf(3.5f), fill
                        )
                        canvas.restore()
                    }
                    "series" -> {
                        val r = w * 0.32f
                        canvas.drawCircle(cx, cy, r, fill)
                        canvas.drawCircle(cx, cy, r * 0.16f, cut)
                        val offsets = arrayOf(
                            0f to -0.52f, 0.50f to -0.16f, 0.31f to 0.42f,
                            -0.31f to 0.42f, -0.50f to -0.16f
                        )
                        for ((ox, oy) in offsets) {
                            canvas.drawCircle(cx + r * ox, cy + r * oy, r * 0.20f, cut)
                        }
                    }
                    else -> {
                        val oval = RectF(w * 0.22f, h * 0.22f, w * 0.78f, h * 0.78f)
                        canvas.drawArc(oval, -60f, 290f, false, stroke)
                        val arrow = Path().apply {
                            moveTo(w * 0.24f, h * 0.24f)
                            lineTo(w * 0.24f, h * 0.42f)
                            lineTo(w * 0.42f, h * 0.36f)
                            close()
                        }
                        canvas.drawPath(arrow, fill)
                    }
                }
            }

            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }

        fun topBtn(label: String, onClick: () -> Unit): TextView = TextView(context).apply {
            text = label
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#EBFFFFFF"))
            isFocusable = true
            isClickable = true
            background = pillBg()
            setPadding(dp(14), dp(7), dp(14), dp(7))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(10), 0, 0, 0) }
            bindFocus(this, 1.03f)
            setOnClickListener { onClick() }
        }

        fun mainCard(kind: String, title: String, subtitle: String): LinearLayout =
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isFocusable = true
                isClickable = true
                background = cardBg()
                setPadding(dp(12), dp(16), dp(12), dp(16))
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
                ).apply { setMargins(dp(6), 0, dp(6), 0) }

                addView(View(context).apply {
                    background = whiteIcon(kind)
                    layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply {
                        setMargins(0, 0, 0, dp(12))
                    }
                })
                addView(TextView(context).apply {
                    text = title
                    textSize = 15f
                    maxLines = 1
                    gravity = Gravity.CENTER
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#F5FFFFFF"))
                })
                addView(TextView(context).apply {
                    text = subtitle
                    textSize = 11f
                    maxLines = 1
                    gravity = Gravity.CENTER
                    setTextColor(Color.parseColor("#B8E5E7EB"))
                    setPadding(0, dp(4), 0, 0)
                })
                bindFocus(this, 1.04f)
                if (kind == "live") post { requestFocus() }
                setOnClickListener { onSection(title) }
            }

        fun footerBox(): LinearLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dpf(16f)
                setColor(Color.parseColor("#7806080C"))
                setStroke(dp(1), Color.parseColor("#24FFFFFF"))
            }
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(20), dp(16), dp(20), dp(16))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#06080B"),
                    Color.parseColor("#3B250F"),
                    Color.parseColor("#18120B"),
                    Color.parseColor("#06080B")
                )
            )
        }

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(TextView(context).apply {
            text = "EMAD 8K"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C451"))
            setPadding(0, 0, dp(16), 0)
        })
        topBar.addView(topBtn("Add Playlist", onAddPlaylist))
        topBar.addView(topBtn("Change Server", onChangeServer))
        topBar.addView(topBtn("الإعدادات", onSettings))
        topBar.addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        root.addView(topBar)

        val cardsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { setMargins(0, dp(22), 0, dp(22)) }
        }
        cardsRow.addView(mainCard("live", "البث المباشر", "قنوات وباقات"))
        cardsRow.addView(mainCard("movies", "الأفلام", "مكتبة VOD"))
        cardsRow.addView(mainCard("series", "المسلسلات", "مواسم وحلقات"))
        cardsRow.addView(mainCard("recent", "متابعة", "آخر 15 عنصراً"))
        root.addView(cardsRow)

        val rawId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ).orEmpty().ifBlank { "emad0001" }
        val appKey = rawId.take(6).uppercase(Locale.US)

        val leftInfo = footerBox().apply {
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply { setMargins(0, 0, dp(36), 0) }
            addView(TextView(context).apply {
                text = "معرّف الجهاز: $rawId"
                textSize = 12f
                gravity = Gravity.END
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            addView(TextView(context).apply {
                text = "مفتاح الجهاز: $appKey"
                textSize = 12f
                gravity = Gravity.END
                setTextColor(Color.parseColor("#E5E7EB"))
                setPadding(0, dp(2), 0, dp(2))
            })
            statusView.apply {
                textSize = 12f
                gravity = Gravity.END
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#FBBF24"))
            }
            addView(statusView)
        }

        val ar = Locale("ar")
        val dateFmt = SimpleDateFormat("EEEE، d MMMM yyyy", ar)
        val timeFmt = SimpleDateFormat("HH:mm", ar)
        val dateText = TextView(context).apply {
            textSize = 12f
            gravity = Gravity.END
            setTextColor(Color.WHITE)
            setPadding(0, dp(2), 0, dp(2))
        }
        val timeText = TextView(context).apply {
            textSize = 13.5f
            gravity = Gravity.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#E5E7EB"))
        }

        val tick = object : Runnable {
            override fun run() {
                val now = Date()
                dateText.text = dateFmt.format(now)
                timeText.text = timeFmt.format(now)
                timeText.postDelayed(this, 30_000L)
            }
        }
        timeText.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                timeText.removeCallbacks(tick)
                tick.run()
            }

            override fun onViewDetachedFromWindow(v: View) {
                timeText.removeCallbacks(tick)
            }
        })

        val rightClock = footerBox().apply {
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply { setMargins(dp(36), 0, 0, 0) }
            addView(TextView(context).apply {
                text = "EMAD 8K"
                textSize = 13f
                gravity = Gravity.END
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F5C451"))
            })
            addView(dateText)
            addView(timeText)
        }

        val footer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
        }
        footer.addView(leftInfo)
        footer.addView(rightClock)
        root.addView(footer)

        return root
    }
}
