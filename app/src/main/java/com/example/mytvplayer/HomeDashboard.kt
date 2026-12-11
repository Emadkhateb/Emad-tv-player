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
import android.widget.HorizontalScrollView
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
                v.animate().scaleX(target).scaleY(target).setDuration(120).start()
            }
        }

        fun focusFrame(radius: Float, fillHex: String): StateListDrawable {
            val f = GradientDrawable().apply {
                cornerRadius = dpf(radius)
                setColor(Color.parseColor(fillHex))
                setStroke(dp(2), Color.parseColor("#F5C451"))
            }
            val n = GradientDrawable().apply {
                cornerRadius = dpf(radius)
                setColor(Color.parseColor(fillHex))
                setStroke(dp(1), Color.parseColor("#2A241A"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), f)
                addState(intArrayOf(), n)
            }
        }

        val seriesRegex = Regex("(?i)(S\\d{1,2}[\\s._-]*E\\d{1,3}|الحلقة\\s*\\d+|حلقة\\s*\\d+|موسم\\s*\\d+)")
        fun isSeries(item: ChannelItem): Boolean {
            val u = item.url.lowercase()
            val g = item.group.lowercase()
            return u.contains("/series/") || g.contains("series") || g.contains("مسلسل") ||
                seriesRegex.containsMatchIn(item.name)
        }

        fun isMovie(item: ChannelItem): Boolean {
            val u = item.url.lowercase()
            val g = item.group.lowercase()
            return !isSeries(item) && (u.contains("/movie/") || g.contains("movie") ||
                g.contains("vod") || g.contains("أفلام") || g.contains("افلام"))
        }

        fun posterTile(item: ChannelItem): FrameLayout = FrameLayout(context).apply {
            isFocusable = true
            isClickable = true
            descendantFocusability = LinearLayout.FOCUS_BLOCK_DESCENDANTS
            background = focusFrame(6f, "#141416")
            layoutParams = LinearLayout.LayoutParams(dp(94), dp(132)).apply {
                setMargins(dp(4), 0, dp(4), 0)
            }

            val img = ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
            PosterLoader.load(item.logo, img)
            addView(img, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))

            addView(View(context).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(Color.parseColor("#00000000"), Color.parseColor("#E6050507"))
                )
            }, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))

            addView(TextView(context).apply {
                text = item.name
                textSize = 10.5f
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.END or Gravity.BOTTOM
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(dp(6), dp(6), dp(6), dp(6))
            }, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))

            bindFocus(this, 1.05f)
            setOnClickListener { onPlayItem(item) }
        }

        fun posterShelf(heading: String, items: List<ChannelItem>): LinearLayout =
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    text = heading
                    textSize = 12.5f
                    gravity = Gravity.END
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#E5E7EB"))
                    setPadding(0, dp(4), dp(6), dp(4))
                })
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                }
                if (items.isEmpty()) {
                    row.addView(TextView(context).apply {
                        text = "اضغط السيرفر لتحميل القائمة"
                        textSize = 11.5f
                        setTextColor(Color.parseColor("#9CA3AF"))
                        setPadding(dp(10), dp(22), dp(10), dp(22))
                    })
                } else {
                    items.take(15).forEach { row.addView(posterTile(it)) }
                }
                addView(HorizontalScrollView(context).apply {
                    isHorizontalScrollBarEnabled = false
                    addView(row)
                })
            }

        fun dockItem(
            badge: String,
            subBadge: String,
            label: String,
            accentHex: String,
            onClick: () -> Unit
        ): LinearLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isClickable = true
            descendantFocusability = LinearLayout.FOCUS_BLOCK_DESCENDANTS
            setPadding(dp(3), dp(4), dp(3), dp(4))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = focusFrame(10f, "#171410")
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(38))
                if (subBadge.isNotBlank()) {
                    addView(TextView(context).apply {
                        text = subBadge
                        textSize = 7.5f
                        gravity = Gravity.CENTER
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.parseColor("#E5D3A1"))
                    })
                }
                addView(TextView(context).apply {
                    text = badge
                    textSize = if (badge.length <= 2) 14f else 9.5f
                    maxLines = 1
                    gravity = Gravity.CENTER
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor(accentHex))
                })
            })
            addView(TextView(context).apply {
                text = label
                textSize = 9.5f
                maxLines = 1
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#E5E7EB"))
                setPadding(0, dp(3), 0, 0)
            })
            bindFocus(this, 1.08f)
            setOnClickListener { onClick() }
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.parseColor("#000000"),
                    Color.parseColor("#060504"),
                    Color.parseColor("#2B1F0E"),
                    Color.parseColor("#050506")
                )
            )
        }

        root.addView(View(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        })

        val movies = channels.filter(::isMovie)
        val series = channels.filter(::isSeries).distinctBy {
            it.name.replace(seriesRegex, "").trim().ifBlank { it.name }
        }
        root.addView(posterShelf("أحدث الأفلام", movies))
        root.addView(posterShelf("أحدث المسلسلات", series))

        val dock = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(8), dp(4), dp(2))
        }
        dock.addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = focusFrame(8f, "#15120D")
            setPadding(dp(6), dp(6), dp(6), dp(6))
            layoutParams = LinearLayout.LayoutParams(dp(50), dp(46)).apply {
                setMargins(dp(4), 0, dp(4), 0)
            }
            addView(TextView(context).apply {
                text = "8K"
                textSize = 14f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F5C451"))
            })
            addView(TextView(context).apply {
                text = "EMAD"
                textSize = 7.5f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
            })
        })

        val liveBtn = dockItem("TV", "", "القنوات", "#F5C451") { onOpenLive(null) }
        dock.addView(liveBtn)
        dock.addView(dockItem("أفلام", "VOD", "أفلام", "#F5C451") { onOpenVod("الأفلام", false, null) })
        dock.addView(dockItem("حلقات", "VOD", "مسلسلات", "#F5C451") { onOpenVod("المسلسلات", true, null) })
        dock.addView(dockItem("KIDS", "", "أطفال", "#FBBF24") { onOpenVod("أطفال", false, "kids|أطفال|اطفال|كرتون") })
        dock.addView(dockItem("NFX", "4K", "نتفلكس", "#E5A93C") { onOpenVod("نتفلكس", false, "netflix|نتفلكس") })
        dock.addView(dockItem("prime", "4K", "PRIME", "#F5C451") { onOpenVod("PRIME", false, "prime|amazon") })
        dock.addView(dockItem("SHD", "4K", "شاهد", "#F5C451") { onOpenVod("شاهد", true, "shahid|شاهد") })
        dock.addView(dockItem("TOP", "MOVIES", "TOP MOVIES", "#E5C068") { onOpenVod("TOP MOVIES", false, "top") })
        dock.addView(dockItem("•••", "AR", "SHAHID", "#F5C451") { onOpenVod("SHAHID", false, "shahid|شاهد") })
        dock.addView(dockItem("⚙", "", "إعدادات", "#F5C451") { onSettings() })
        liveBtn.post { liveBtn.requestFocus() }
        root.addView(dock)

        statusView.apply {
            textSize = 10.5f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#D1D5DB"))
            setPadding(0, dp(2), 0, dp(2))
        }
        root.addView(statusView)

        return root
    }
}
