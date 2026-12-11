package com.example.mytvplayer

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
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

        fun pillBg(): StateListDrawable {
            val f = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#B47624"))
                setStroke(dp(2), Color.parseColor("#FBBF24"))
            }
            val n = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#CC1B1E24"))
                setStroke(dp(1), Color.parseColor("#4B5563"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), f)
                addState(intArrayOf(), n)
            }
        }

        fun cardBg(): StateListDrawable {
            val f = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#D99438"), Color.parseColor("#3B2B17"))
            ).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(3), Color.parseColor("#FDE68A"))
            }
            val n = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#B57A2B"), Color.parseColor("#24262B"))
            ).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.parseColor("#52525B"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), f)
                addState(intArrayOf(), n)
            }
        }

        fun topBtn(label: String, onClick: () -> Unit): TextView = TextView(context).apply {
            text = label
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isClickable = true
            background = pillBg()
            setPadding(dp(14), dp(8), dp(14), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(8), 0, 0, 0) }
            setOnClickListener { onClick() }
        }

        fun mainCard(icon: String, title: String): LinearLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isClickable = true
            background = cardBg()
            setPadding(dp(12), dp(18), dp(12), dp(18))
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                1f
            ).apply { setMargins(dp(8), 0, dp(8), 0) }

            addView(TextView(context).apply {
                text = icon
                textSize = 36f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dp(14))
            })
            addView(TextView(context).apply {
                text = title
                textSize = 17f
                maxLines = 1
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            setOnClickListener { onSection(title) }
        }

        fun footerBox(): LinearLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#B30B0D12"))
                setStroke(dp(1), Color.parseColor("#3F3F46"))
            }
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(16))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#090B10"),
                    Color.parseColor("#3A2510"),
                    Color.parseColor("#0A0C11")
                )
            )
        }

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(TextView(context).apply {
            text = "EMAD IPTV"
            textSize = 23f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C451"))
            setPadding(0, 0, dp(12), 0)
        })
        topBar.addView(View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        })
        topBar.addView(topBtn("Add Playlist", onAddPlaylist))
        topBar.addView(topBtn("Change Server", onChangeServer))
        topBar.addView(topBtn("الإعدادات", onSettings))
        root.addView(topBar)

        val cardsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { setMargins(0, dp(20), 0, dp(20)) }
        }
        cardsRow.addView(mainCard("📺", "البث المباشر"))
        cardsRow.addView(mainCard("🎬", "الأفلام"))
        cardsRow.addView(mainCard("🎞", "المسلسلات"))
        cardsRow.addView(mainCard("↺", "متابعة"))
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
            ).apply { setMargins(0, 0, dp(14), 0) }
            addView(TextView(context).apply {
                text = "معرّف التطبيق: $rawId"
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            addView(TextView(context).apply {
                text = "رمز الجهاز: $appKey"
                textSize = 13f
                setTextColor(Color.parseColor("#E5E7EB"))
                setPadding(0, dp(3), 0, dp(3))
            })
            statusView.apply {
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#FBBF24"))
            }
            addView(statusView)
        }

        val ar = Locale("ar")
        val now = Date()
        val rightClock = footerBox().apply {
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply { setMargins(dp(14), 0, 0, 0) }
            addView(TextView(context).apply {
                text = "EMAD IPTV"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F5C451"))
            })
            addView(TextView(context).apply {
                text = SimpleDateFormat("EEEE، d MMMM yyyy", ar).format(now)
                textSize = 13f
                setTextColor(Color.WHITE)
                setPadding(0, dp(3), 0, dp(2))
            })
            addView(TextView(context).apply {
                text = SimpleDateFormat("HH:mm", ar).format(now)
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#E5E7EB"))
            })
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
