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
            val f = GradientDrawable().apply {
                cornerRadius = dpf(99f)
                setColor(Color.parseColor("#164E63"))
                setStroke(dp(2), Color.parseColor("#22D3EE"))
            }
            val n = GradientDrawable().apply {
                cornerRadius = dpf(99f)
                setColor(Color.parseColor("#141C2B"))
                setStroke(dp(1), Color.parseColor("#263449"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), f)
                addState(intArrayOf(), n)
            }
        }

        fun tileBg(topHex: String, bottomHex: String): StateListDrawable {
            val f = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor(topHex), Color.parseColor("#0F172A"))
            ).apply {
                cornerRadius = dpf(18f)
                setStroke(dp(2), Color.parseColor("#22D3EE"))
            }
            val n = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor(topHex), Color.parseColor(bottomHex))
            ).apply {
                cornerRadius = dpf(18f)
                setStroke(dp(1), Color.parseColor("#243247"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), f)
                addState(intArrayOf(), n)
            }
        }

        fun iconDrawable(kind: String, tintHex: String): Drawable = object : Drawable() {
            private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(tintHex)
                style = Paint.Style.STROKE
                strokeWidth = dpf(2.6f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(tintHex)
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
                            RectF(w * 0.14f, h * 0.24f, w * 0.86f, h * 0.76f),
                            dpf(6f), dpf(6f), stroke
                        )
                        val play = Path().apply {
                            moveTo(w * 0.44f, h * 0.39f)
                            lineTo(w * 0.44f, h * 0.61f)
                            lineTo(w * 0.63f, cy)
                            close()
                        }
                        canvas.drawPath(play, fill)
                        canvas.drawLine(w * 0.34f, h * 0.86f, w * 0.66f, h * 0.86f, stroke)
                    }
                    "movies" -> {
                        canvas.drawRoundRect(
                            RectF(w * 0.16f, h * 0.22f, w * 0.84f, h * 0.78f),
                            dpf(5f), dpf(5f), stroke
                        )
                        canvas.drawLine(w * 0.32f, h * 0.22f, w * 0.32f, h * 0.78f, stroke)
                        canvas.drawLine(w * 0.68f, h * 0.22f, w * 0.68f, h * 0.78f, stroke)
                        canvas.drawLine(w * 0.16f, cy, w * 0.84f, cy, stroke)
                    }
                    "series" -> {
                        canvas.drawRoundRect(
                            RectF(w * 0.18f, h * 0.34f, w * 0.82f, h * 0.80f),
                            dpf(5f), dpf(5f), stroke
                        )
                        canvas.drawLine(w * 0.26f, h * 0.24f, w * 0.74f, h * 0.24f, stroke)
                        canvas.drawLine(w * 0.34f, h * 0.15f, w * 0.66f, h * 0.15f, stroke)
                    }
                    else -> {
                        val oval = RectF(w * 0.20f, h * 0.20f, w * 0.80f, h * 0.80f)
                        canvas.drawArc(oval, -55f, 285f, false, stroke)
                        val arrow = Path().apply {
                            moveTo(w * 0.22f, h * 0.22f)
                            lineTo(w * 0.22f, h * 0.42f)
                            lineTo(w * 0.42f, h * 0.35f)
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
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#E2E8F0"))
            isFocusable = true
            isClickable = true
            background = pillBg()
            setPadding(dp(14), dp(7), dp(14), dp(7))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(8), 0, 0, 0) }
            bindFocus(this, 1.03f)
            setOnClickListener { onClick() }
        }

        fun sideTile(
            kind: String,
            title: String,
            subtitle: String,
            tintHex: String,
            topHex: String
        ): LinearLayout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            isClickable = true
            background = tileBg(topHex, "#0D1422")
            setPadding(dp(16), dp(12), dp(16), dp(12))
                        descendantFocusability = LinearLayout.FOCUS_BLOCK_DESCENDANTS

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { setMargins(0, dp(5), 0, dp(5)) }

            addView(View(context).apply {
                background = iconDrawable(kind, tintHex)
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
            })
            val texts = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply { setMargins(dp(14), 0, 0, 0) }
                addView(TextView(context).apply {
                    text = title
                    textSize = 16f
                    gravity = Gravity.END
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#F8FAFC"))
                })
                addView(TextView(context).apply {
                    text = subtitle
                    textSize = 11.5f
                    gravity = Gravity.END
                    setTextColor(Color.parseColor("#94A3B8"))
                    setPadding(0, dp(2), 0, 0)
                })
            }
            addView(texts)
            bindFocus(this, 1.02f)
            setOnClickListener { onSection(title) }
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(22), dp(16), dp(22), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#060A12"),
                    Color.parseColor("#0C1829"),
                    Color.parseColor("#070B12")
                )
            )
        }

        val ar = Locale("ar")
        val timeFmt = SimpleDateFormat("HH:mm", ar)
        val dateFmt = SimpleDateFormat("EEEE، d MMMM", ar)
        val clockText = TextView(context).apply {
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F8FAFC"))
        }
        val dateText = TextView(context).apply {
            textSize = 11.5f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 0, dp(10), 0)
        }
        val tick = object : Runnable {
            override fun run() {
                val now = Date()
                clockText.text = timeFmt.format(now)
                dateText.text = dateFmt.format(now)
                clockText.postDelayed(this, 30_000L)
            }
        }
        clockText.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                clockText.removeCallbacks(tick)
                tick.run()
            }

            override fun onViewDetachedFromWindow(v: View) {
                clockText.removeCallbacks(tick)
            }
        })

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(TextView(context).apply {
            text = "EMAD"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        topBar.addView(TextView(context).apply {
            text = " 8K"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#22D3EE"))
            setPadding(0, 0, dp(14), 0)
        })
        topBar.addView(topBtn("قائمة جديدة", onAddPlaylist))
        topBar.addView(topBtn("السيرفر", onChangeServer))
        topBar.addView(topBtn("الإعدادات", onSettings))
        topBar.addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        topBar.addView(dateText)
        topBar.addView(clockText)
        root.addView(topBar)

        val heroLive = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isFocusable = true
            isClickable = true
            background = tileBg("#123548", "#0C1424")
                        descendantFocusability = LinearLayout.FOCUS_BLOCK_DESCENDANTS

            setPadding(dp(22), dp(20), dp(22), dp(20))
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                1.18f
            ).apply { setMargins(0, dp(5), dp(14), dp(5)) }

            addView(TextView(context).apply {
                text = "LIVE"
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#22D3EE"))
            })
            addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(1, 0, 1f) })
            addView(View(context).apply {
                background = iconDrawable("live", "#22D3EE")
                layoutParams = LinearLayout.LayoutParams(dp(56), dp(56)).apply {
                    gravity = Gravity.END
                    setMargins(0, 0, 0, dp(14))
                }
            })
            addView(TextView(context).apply {
                text = "البث المباشر"
                textSize = 24f
                gravity = Gravity.END
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            addView(TextView(context).apply {
                text = "باقات القنوات، البحث الفوري، والمعاينة قبل التكبير"
                textSize = 12.5f
                gravity = Gravity.END
                setTextColor(Color.parseColor("#CBD5E1"))
                setPadding(0, dp(6), 0, 0)
            })
            bindFocus(this, 1.02f)
            post { requestFocus() }
            setOnClickListener { onSection("البث المباشر") }
        }

        val rightStack = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                1f
            )
            addView(sideTile("movies", "الأفلام", "بوسترات واستئناف المشاهدة", "#38BDF8", "#16263E"))
            addView(sideTile("series", "المسلسلات", "تجميع تلقائي للمواسم والحلقات", "#A78BFA", "#1F1D3A"))
            addView(sideTile("recent", "متابعة", "آخر 15 قناة وفيلم وحلقة", "#34D399", "#132A29"))
        }

        val body = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { setMargins(0, dp(16), 0, dp(12)) }
            addView(heroLive)
            addView(rightStack)
        }
        root.addView(body)

        val statusBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dpf(12f)
                setColor(Color.parseColor("#990B1220"))
                setStroke(dp(1), Color.parseColor("#1E293B"))
            }
            addView(TextView(context).apply {
                text = "D-pad للتنقل • OK للتشغيل"
                textSize = 11.5f
                setTextColor(Color.parseColor("#64748B"))
            })
            addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
            statusView.apply {
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#22D3EE"))
            }
            addView(statusView)
        }
        root.addView(statusBar)

        return root
    }
}
