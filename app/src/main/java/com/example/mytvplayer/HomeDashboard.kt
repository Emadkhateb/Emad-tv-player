package com.example.mytvplayer

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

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
                val target = if (hasFocus) scale else 1f
                v.animate().scaleX(target).scaleY(target).setDuration(130).start()
            }
        }

        fun surface(fill: String, focusFill: String, strokeFocus: String, r: Float): StateListDrawable {
            val f = GradientDrawable().apply {
                cornerRadius = dpf(r)
                setColor(Color.parseColor(focusFill))
                setStroke(dp(2), Color.parseColor(strokeFocus))
            }
            val n = GradientDrawable().apply {
                cornerRadius = dpf(r)
                setColor(Color.parseColor(fill))
                setStroke(dp(1), Color.parseColor("#232832"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), f)
                addState(intArrayOf(), n)
            }
        }

        fun topChip(label: String, onClick: () -> Unit): TextView = TextView(context).apply {
            text = label
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5F2EB"))
            isFocusable = true
            isClickable = true
            background = surface("#171B22", "#133229", "#10B981", 99f)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            bindFocus(this, 1.03f)
            setOnClickListener { onClick() }
        }

        fun portal(code: String, title: String, accent: String, onClick: () -> Unit): LinearLayout =
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                isFocusable = true
                isClickable = true
                descendantFocusability = LinearLayout.FOCUS_BLOCK_DESCENDANTS
                background = surface("#151920", "#1B222C", accent, 18f)
                setPadding(dp(18), dp(16), dp(18), dp(16))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                    .apply { setMargins(dp(6), 0, dp(6), 0) }

                addView(TextView(context).apply {
                    text = code
                    textSize = 11f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor(accent))
                })
                addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(1, 0, 1f) })
                addView(TextView(context).apply {
                    text = title
                    textSize = 18f
                    gravity = Gravity.END
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#F5F2EB"))
                })
                bindFocus(this, 1.03f)
                setOnClickListener { onClick() }
            }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(22), dp(16), dp(22), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#0D0F13"), Color.parseColor("#111B19"), Color.parseColor("#0E1014"))
            )
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(context).apply {
            text = "EMAD 8K"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#10B981"))
        })
        header.addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        header.addView(topChip("الإعدادات", onSettings))
        root.addView(header)

        val featured = channels.firstOrNull { it.logo.isNotBlank() } ?: channels.firstOrNull()
        val spotlight = FrameLayout(context).apply {
            isFocusable = true
            isClickable = true
            descendantFocusability = LinearLayout.FOCUS_BLOCK_DESCENDANTS
            background = surface("#161B23", "#182423", "#10B981", 22f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.35f)
                .apply { setMargins(dp(6), dp(16), dp(6), dp(14)) }

            val art = ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
            if (featured != null) PosterLoader.load(featured.logo, art)
            addView(art, FrameLayout.LayoutParams(-1, -1))

            addView(View(context).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(Color.parseColor("#4D0E1014"), Color.parseColor("#E60E1014"))
                )
            }, FrameLayout.LayoutParams(-1, -1))

            val meta = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.END or Gravity.BOTTOM
                setPadding(dp(24), dp(20), dp(24), dp(20))
            }
            meta.addView(TextView(context).apply {
                text = featured?.group ?: "جاهز للتشغيل"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#34D399"))
            })
            meta.addView(TextView(context).apply {
                text = featured?.name ?: "أضف رابط M3U من الإعدادات"
                textSize = 23f
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.END
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F5F2EB"))
                setPadding(0, dp(4), 0, dp(12))
            })
            meta.addView(TextView(context).apply {
                text = if (featured != null) "تشغيل الآن" else "فتح الإعدادات"
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#07130F"))
                setPadding(dp(18), dp(8), dp(18), dp(8))
                background = GradientDrawable().apply {
                    cornerRadius = dpf(99f)
                    setColor(Color.parseColor("#10B981"))
                }
            })
            addView(meta, FrameLayout.LayoutParams(-1, -1))
            bindFocus(this, 1.015f)
            setOnClickListener { if (featured != null) onPlayItem(featured) else onSettings() }
        }
        root.addView(spotlight)

        val live = portal("LIVE", "البث المباشر", "#10B981") { onOpenLive(null) }
        val portals = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.85f)
            addView(live)
            addView(portal("VOD", "الأفلام", "#E07A5F") { onOpenVod("الأفلام", false, null) })
            addView(portal("SERIES", "المسلسلات", "#E9C46A") { onOpenVod("المسلسلات", true, null) })
        }
        live.post { live.requestFocus() }
        root.addView(portals)

        statusView.apply {
            textSize = 11f
            gravity = Gravity.END
            setTextColor(Color.parseColor("#8B95A5"))
            setPadding(dp(8), dp(10), dp(8), 0)
        }
        root.addView(statusView)
        return root
    }
}
