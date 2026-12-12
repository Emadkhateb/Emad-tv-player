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
        channels: List<ChannelItem>,
        onOpenLive: (String?) -> Unit,
        onOpenVod: (String, Boolean, String?) -> Unit,
        onPlayItem: (ChannelItem) -> Unit,
        onSettings: () -> Unit
    ): LinearLayout {
        fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
        fun dpf(v: Float): Float = v * context.resources.displayMetrics.density

        fun bindFocus(view: View, scale: Float) {
            view.setOnFocusChangeListener { v, hasFocus ->
                val t = if (hasFocus) scale else 1f
                v.animate().scaleX(t).scaleY(t).setDuration(120).start()
            }
        }

        fun pillBg(): StateListDrawable {
            val f = GradientDrawable().apply {
                cornerRadius = dpf(8f)
                setColor(Color.parseColor("#B87B28"))
                setStroke(dp(2), Color.parseColor("#FDE68A"))
            }
            val n = GradientDrawable().apply {
                cornerRadius = dpf(8f)
                setColor(Color.parseColor("#66121418"))
                setStroke(dp(1), Color.parseColor("#33FFFFFF"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), f)
                addState(intArrayOf(), n)
            }
        }

                val en = context.getSharedPreferences("emad_player", Context.MODE_PRIVATE)
            .getString("app_lang", "ar") != "ar"
        fun t(ar: String, eng: String) = if (en) eng else ar

        fun cardBg(): StateListDrawable {
            val f = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#C49B6A2B"), Color.parseColor("#A6594226"), Color.parseColor("#99221F1E"))
            ).apply {
                cornerRadius = dpf(14f)
                setStroke(dp(2), Color.parseColor("#FDE68A"))
            }
            val n = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#998F6229"), Color.parseColor("#804A3823"), Color.parseColor("#731C1B1B"))
            ).apply {
                cornerRadius = dpf(14f)
                setStroke(dp(1), Color.parseColor("#18FFFFFF"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), f)
                addState(intArrayOf(), n)
            }
        }

        fun icon(kind: String): Drawable = object : Drawable() {
            val s = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#EBFFFFFF")
                style = Paint.Style.STROKE
                strokeWidth = dpf(2.8f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EBFFFFFF") }
            val c = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CC4A3823") }

            override fun draw(canvas: Canvas) {
                val w = bounds.width().toFloat()
                val h = bounds.height().toFloat()
                when (kind) {
                    "live" -> {
                        canvas.drawRoundRect(RectF(w * .16f, h * .30f, w * .84f, h * .78f), dpf(5f), dpf(5f), s)
                        canvas.drawLine(w / 2f, h * .30f, w * .36f, h * .14f, s)
                        canvas.drawLine(w / 2f, h * .30f, w * .64f, h * .14f, s)
                        canvas.drawLine(w * .32f, h * .86f, w * .68f, h * .86f, s)
                    }
                    "movies" -> {
                        canvas.drawRoundRect(RectF(w * .18f, h * .38f, w * .82f, h * .82f), dpf(4f), dpf(4f), f)
                        canvas.save()
                        canvas.rotate(-14f, w * .20f, h * .34f)
                        canvas.drawRoundRect(RectF(w * .18f, h * .20f, w * .82f, h * .34f), dpf(3.5f), dpf(3.5f), f)
                        canvas.restore()
                    }
                    "series" -> {
                        val r = w * .32f
                        canvas.drawCircle(w / 2f, h / 2f, r, f)
                        canvas.drawCircle(w / 2f, h / 2f, r * .16f, c)
                        for ((ox, oy) in arrayOf(0f to -.52f, .5f to -.16f, .31f to .42f, -.31f to .42f, -.5f to -.16f)) {
                            canvas.drawCircle(w / 2f + r * ox, h / 2f + r * oy, r * .2f, c)
                        }
                    }
                    else -> {
                        canvas.drawArc(RectF(w * .22f, h * .22f, w * .78f, h * .78f), -60f, 290f, false, s)
                        val p = Path().apply {
                            moveTo(w * .24f, h * .24f); lineTo(w * .24f, h * .42f); lineTo(w * .42f, h * .36f); close()
                        }
                        canvas.drawPath(p, f)
                    }
                }
            }
            override fun setAlpha(a: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
        }

        fun topBtn(label: String, onClick: () -> Unit) = TextView(context).apply {
            text = label; textSize = 12.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#EBFFFFFF"))
            isFocusable = true; isClickable = true; background = pillBg()
            setPadding(dp(14), dp(7), dp(14), dp(7))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { setMargins(dp(10), 0, 0, 0) }
            bindFocus(this, 1.03f); setOnClickListener { onClick() }
        }

        fun card(kind: String, title: String, onClick: () -> Unit) = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            isFocusable = true; isClickable = true
            descendantFocusability = LinearLayout.FOCUS_BLOCK_DESCENDANTS
            background = cardBg(); setPadding(dp(12), dp(16), dp(12), dp(16))
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { setMargins(dp(6), 0, dp(6), 0) }
            addView(View(context).apply {
                background = icon(kind)
                layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply { setMargins(0, 0, 0, dp(12)) }
            })
            addView(TextView(context).apply {
                text = title; textSize = 15f; gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            })
            bindFocus(this, 1.03f)
            if (kind == "live") post { requestFocus() }
            setOnClickListener { onClick() }
        }

        fun footerBox() = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(10), dp(16), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dpf(18f); setColor(Color.parseColor("#7806080C"))
                setStroke(dp(1), Color.parseColor("#24FFFFFF"))
            }
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(20), dp(16), dp(20), dp(16))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                      when (context.getSharedPreferences("emad_player", Context.MODE_PRIVATE).getString("home_bg", "gold")) {
                    "navy" -> intArrayOf(Color.parseColor("#060B19"), Color.parseColor("#112240"), Color.parseColor("#091326"))
                    "emerald" -> intArrayOf(Color.parseColor("#051412"), Color.parseColor("#0E3A33"), Color.parseColor("#071C19"))
                    "crimson" -> intArrayOf(Color.parseColor("#16070B"), Color.parseColor("#3B121E"), Color.parseColor("#14090D"))
                    "slate" -> intArrayOf(Color.parseColor("#0B0F17"), Color.parseColor("#1F2937"), Color.parseColor("#111827"))
                    else -> intArrayOf(Color.parseColor("#070B14"), Color.parseColor("#24190A"), Color.parseColor("#0B1628"))
                }
          
            )
        }

        val topBar = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        topBar.addView(TextView(context).apply {
            text = "EMAD 8K"; textSize = 21f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C451")); setPadding(0, 0, dp(14), 0)
        })
        topBar.addView(topBtn("Add Playlist", onSettings))
        topBar.addView(topBtn("Change Server", onSettings))
        topBar.addView(topBtn(t("الإعدادات", "Settings"), onSettings))

        root.addView(topBar)

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { setMargins(0, dp(20), 0, dp(20)) }
                        addView(card("live", t("البث المباشر", "Live TV")) { onOpenLive(null) })
            addView(card("movies", t("الأفلام", "Movies")) { onOpenVod(t("الأفلام", "Movies"), false, null) })
            addView(card("series", t("المسلسلات", "Series")) { onOpenVod(t("المسلسلات", "Series"), true, null) })
            addView(card("recent", t("متابعة", "Continue")) { PlayerExtras.showRecent(context, channels, onPlayItem) })


        }
        root.addView(row)

        val rawId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty().ifBlank { "emad0001" }
        val left = footerBox().apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, dp(36), 0) }
                        addView(TextView(context).apply { text = "${t("معرّف الجهاز", "Device ID")}: $rawId"; textSize = 12f; gravity = Gravity.END; setTextColor(Color.WHITE) })
            addView(TextView(context).apply { text = "${t("مفتاح الجهاز", "Device Key")}: ${rawId.take(6).uppercase()}"; textSize = 12f; gravity = Gravity.END; setTextColor(Color.WHITE) })

            
            statusView.apply { textSize = 12f; gravity = Gravity.END; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FBBF24")) }
            addView(statusView)
        }

                val ar = Locale(if (en) "en" else "ar")

        val now = Date()
        val right = footerBox().apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(36), 0, 0, 0) }
            addView(TextView(context).apply { text = "EMAD 8K"; textSize = 13f; gravity = Gravity.END; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F5C451")) })
            addView(TextView(context).apply { text = SimpleDateFormat("EEEE، d MMMM yyyy", ar).format(now); textSize = 12f; gravity = Gravity.END; setTextColor(Color.WHITE) })
            addView(TextView(context).apply { text = SimpleDateFormat("HH:mm", ar).format(now); textSize = 13.5f; gravity = Gravity.END; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#E5E7EB")) })
        }

        root.addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM
            addView(left); addView(right)
        })
        return root
    }
}
