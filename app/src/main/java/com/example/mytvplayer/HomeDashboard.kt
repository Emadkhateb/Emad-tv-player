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
        onOpenRecent: () -> Unit,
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
                cornerRadius = dpf(4f)
                setColor(Color.parseColor("#B87B28"))
                setStroke(dp(2), Color.parseColor("#FDE68A"))
            }
            val n = GradientDrawable().apply {
                cornerRadius = dpf(4f)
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
            val focused = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                           intArrayOf(Color.parseColor("#B3C88324"), Color.parseColor("#99181B22"))

            ).apply {
                cornerRadius = dpf(10f)
                setStroke(dp(2), Color.parseColor("#FDE68A"))
            }
            val normal = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                           intArrayOf(Color.parseColor("#88A66E1E"), Color.parseColor("#88181A20"))
            ).apply {
                cornerRadius = dpf(10f)
                setStroke(dp(1), Color.parseColor("#33FFFFFF"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), focused)
                addState(intArrayOf(), normal)
            }
        }


                fun icon(kind: String): Drawable = object : Drawable() {
            val s = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F8FAFC")
                style = Paint.Style.STROKE
                strokeWidth = dpf(3.2f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
            val c = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#181A20") }
            val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F5C451")
                style = Paint.Style.STROKE
                strokeWidth = dpf(3f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val goldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F5C451")
                textSize = dpf(19f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            override fun draw(canvas: Canvas) {
                val w = bounds.width().toFloat()
                val h = bounds.height().toFloat()
                when (kind) {
                    "logo8k" -> {
                        val tv = RectF(w * .08f, h * .34f, w * .84f, h * .88f)
                        canvas.drawRoundRect(tv, dpf(6f), dpf(6f), gold)
                        canvas.drawLine(w * .88f, h * .40f, w * .88f, h * .82f, gold)
                        canvas.drawLine(w * .93f, h * .46f, w * .93f, h * .76f, gold)
                        val chk = Path().apply {
                            moveTo(w * .34f, h * .20f)
                            lineTo(w * .45f, h * .31f)
                            lineTo(w * .68f, h * .08f)
                        }
                        canvas.drawPath(chk, gold)
                        canvas.drawText("8K", w * .22f, h * .71f, goldFill)
                    }
                    "live" -> {
                        canvas.drawRoundRect(RectF(w * .16f, h * .30f, w * .84f, h * .76f), dpf(7f), dpf(7f), s)
                        canvas.drawLine(w / 2f, h * .30f, w * .34f, h * .14f, s)
                        canvas.drawLine(w / 2f, h * .30f, w * .66f, h * .14f, s)
                        canvas.drawLine(w * .30f, h * .86f, w * .70f, h * .86f, s)
                    }
                    "movies" -> {
                        canvas.drawRoundRect(RectF(w * .18f, h * .36f, w * .82f, h * .82f), dpf(6f), dpf(6f), s)
                        canvas.save()
                        canvas.rotate(-14f, w * .20f, h * .34f)
                        canvas.drawRoundRect(RectF(w * .18f, h * .20f, w * .82f, h * .33f), dpf(4f), dpf(4f), s)
                        canvas.restore()
                    }
                    "series" -> {
                        val r = w * .32f
                        canvas.drawCircle(w / 2f, h / 2f, r, f)
                        canvas.drawCircle(w / 2f, h / 2f, r * .16f, c)
                        for ((ox, oy) in arrayOf(0f to -.52f, .5f to -.2f, .32f to .45f, -.32f to .45f, -.5f to -.2f)) {
                            canvas.drawCircle(w / 2f + r * ox, h / 2f + r * oy, r * .17f, c)
                        }
                        canvas.drawLine(w / 2f + r * .65f, h / 2f + r * .88f, w * .88f, h * .84f, s)
                    }
                                        "recent" -> {
                        canvas.drawArc(RectF(w * .22f, h * .22f, w * .78f, h * .78f), -120f, 300f, false, s)
                        val p = Path().apply {
                            moveTo(w * .48f, h * .12f)
                            lineTo(w * .32f, h * .23f)
                            lineTo(w * .48f, h * .34f)
                        }
                        canvas.drawPath(p, s)
                    }

                    "pill_list" -> {
                        s.strokeWidth = dpf(1.8f)
                        canvas.drawRoundRect(RectF(w * .15f, h * .20f, w * .85f, h * .80f), dpf(3f), dpf(3f), s)
                        canvas.drawLine(w * .30f, h * .38f, w * .70f, h * .38f, s)
                        canvas.drawLine(w * .30f, h * .52f, w * .70f, h * .52f, s)
                        canvas.drawLine(w * .30f, h * .66f, w * .55f, h * .66f, s)
                    }
                                        "gear" -> {
                        s.strokeWidth = dpf(1.8f)
                        canvas.drawCircle(w / 2f, h / 2f, w * .22f, s)
                        canvas.drawCircle(w / 2f, h / 2f, w * .08f, s)
                        for (a in 0 until 360 step 45) {
                            val rad = Math.toRadians(a.toDouble())
                            canvas.drawLine(
                                (w / 2f + Math.cos(rad) * w * .24f).toFloat(),
                                (h / 2f + Math.sin(rad) * h * .24f).toFloat(),
                                (w / 2f + Math.cos(rad) * w * .36f).toFloat(),
                                (h / 2f + Math.sin(rad) * h * .36f).toFloat(),
                                s
                            )
                        }
                    }

                    "circle_tv" -> {
                        s.strokeWidth = dpf(1.8f)
                        canvas.drawRoundRect(RectF(w * .18f, h * .24f, w * .82f, h * .68f), dpf(3f), dpf(3f), s)
                        canvas.drawLine(w * .35f, h * .78f, w * .65f, h * .78f, s)
                    }
                    "circle_user" -> {
                        canvas.drawCircle(w / 2f, h * .38f, w * .17f, f)
                        canvas.drawArc(RectF(w * .24f, h * .58f, w * .76f, h * .92f), 180f, 180f, true, f)
                    }
                }
            }
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
            @Deprecated("Deprecated in Java")
            override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
        }

        fun topBtn(label: String, iconKind: String, onClick: () -> Unit): LinearLayout {
            return LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isFocusable = true
                isClickable = true
                descendantFocusability = LinearLayout.FOCUS_BLOCK_DESCENDANTS
                background = pillBg()
                setPadding(dp(9), dp(6), dp(10), dp(6))
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply {
                    marginEnd = dp(6)
                }
                addView(View(context).apply {
                    background = icon(iconKind)
                    layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply {
                        marginEnd = dp(7)
                    }
                })
                addView(TextView(context).apply {
                    text = label
                    textSize = 11.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#F8FAFC"))
                })
                bindFocus(this, 1.04f)
                setOnClickListener { onClick() }
            }
        }

        fun circleIconBtn(iconKind: String, onClick: () -> Unit): LinearLayout {
            val f = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#B87B28"))
                setStroke(dp(2), Color.parseColor("#FDE68A"))
            }
            val n = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#66121418"))
                setStroke(dp(1), Color.parseColor("#44FFFFFF"))
            }
            val stateBg = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), f)
                addState(intArrayOf(), n)
            }
            return LinearLayout(context).apply {
                gravity = Gravity.CENTER
                isFocusable = true
                isClickable = true
                descendantFocusability = LinearLayout.FOCUS_BLOCK_DESCENDANTS
                background = stateBg
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply {
                    marginStart = dp(6)
                }
                addView(View(context).apply {
                    background = icon(iconKind)
                    layoutParams = LinearLayout.LayoutParams(dp(19), dp(19))
                })
                bindFocus(this, 1.06f)
                setOnClickListener { onClick() }
            }
        }

        fun card(kind: String, title: String, onClick: () -> Unit) = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isClickable = true
            descendantFocusability = LinearLayout.FOCUS_BLOCK_DESCENDANTS
            background = cardBg()
            setPadding(dp(12), dp(16), dp(12), dp(16))
            layoutParams = LinearLayout.LayoutParams(0, dp(190), 1f).apply {
                setMargins(dp(10), 0, dp(10), 0)
            }
            addView(View(context).apply {
                background = icon(kind)
                layoutParams = LinearLayout.LayoutParams(dp(50), dp(50))
            })
            addView(TextView(context).apply {
                text = title
                textSize = 15f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F8FAFC"))
                setPadding(0, dp(12), 0, 0)
            })
            bindFocus(this, 1.04f)
            if (kind == "live") post { requestFocus() }
            setOnClickListener { onClick() }
        }

        fun footerBox() = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dpf(14f)
                setColor(Color.parseColor("#880B0E14"))
                setStroke(dp(1), Color.parseColor("#24FFFFFF"))
            }
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(24), dp(14), dp(24), dp(14))
                            background = WallpaperArt.drawable(
                context,
                context.getSharedPreferences("emad_player", Context.MODE_PRIVATE).getString("home_bg", "bg_smoke") ?: "bg_smoke"
            )

                context.getSharedPreferences("emad_player", Context.MODE_PRIVATE).getString("home_bg","gold_smoke") ?: "gold_smoke"
            )
      
        }

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(View(context).apply {
            background = icon("logo8k")
            layoutParams = LinearLayout.LayoutParams(dp(64), dp(48)).apply {
                marginEnd = dp(8)
            }
        })
                topBar.addView(TextView(context).apply {
                        text = "EMAD TV"

            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C451"))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply {
                marginEnd = dp(24)
            }
        })

        topBar.addView(topBtn("Add Playlist", "pill_list", onSettings))
        topBar.addView(topBtn("Change Server", "pill_list", onSettings))
        topBar.addView(topBtn(t("الإعدادات", "Settings"), "gear", onSettings))
        topBar.addView(View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        })
        topBar.addView(circleIconBtn("recent") { onOpenLive(null) })
        topBar.addView(circleIconBtn("circle_tv", onSettings))
        topBar.addView(circleIconBtn("circle_user", onSettings))
        root.addView(topBar)

        val centerWrap = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply {
                setMargins(dp(36), 0, dp(36), 0)
            }
            addView(card("live", t("البث المباشر", "Live TV")) { onOpenLive(null) })
            addView(card("movies", t("الأفلام", "Movies")) { onOpenVod(t("الأفلام", "Movies"), false, null) })
            addView(card("series", t("المسلسلات", "Series")) { onOpenVod(t("المسلسلات", "Series"), true, null) })
            addView(card("recent", t("متابعة", "Continue")) { onOpenRecent() })
        }
        root.addView(centerWrap)

        val rawId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "000000000000"
        val macLike = rawId.padEnd(12, '0').take(12).chunked(2).joinToString(":")
        val devKey = rawId.take(6).uppercase()

        val left = footerBox().apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(120) }
            addView(TextView(context).apply {
                text = "${t("معرف الجهاز", "Device ID")}: $macLike"
                textSize = 11.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            addView(TextView(context).apply {
                text = "${t("مفتاح الجهاز", "Device Key")}: $devKey"
                textSize = 11.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, dp(2), 0, dp(2))
            })
            statusView.apply {
                textSize = 11.5f
                gravity = Gravity.START
                setTextColor(Color.parseColor("#F5C451"))
            }
            addView(statusView)
        }

        val ar = Locale(if (en) "en" else "ar")
        val now = Date()
                val right = footerBox().apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(100) }
            addView(TextView(context).apply {
                text = "EMAD 8K"
                textSize = 11.5f
                gravity = Gravity.START
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            addView(TextView(context).apply {
                text = SimpleDateFormat("EEEE، d MMMM yyyy", ar).format(now)
                textSize = 11.5f
                gravity = Gravity.START
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
                setTextColor(Color.parseColor("#E2E8F0"))
                setPadding(0, dp(2), 0, dp(4))
            })
            val bottomLine = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                addView(TextView(context).apply {
                    text = SimpleDateFormat("HH:mm", Locale.US).format(now)
                    textSize = 11.5f
                    gravity = Gravity.START
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                })
                addView(TextView(context).apply {
                    text = "${channels.size}"
                    textSize = 11.5f
                    gravity = Gravity.END
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#F5C451"))
                })
            }
            addView(bottomLine)
        }

        

        root.addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            addView(left)
            addView(right)
        })
        return root
    }
}
