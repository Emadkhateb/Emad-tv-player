package com.example.mytvplayer

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object SeriesOverlay {
        fun show(context: Context, entry: VodEntry, isSeries: Boolean = true, onPlay: (ChannelItem) -> Unit) {

        fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()
        fun dpf(v: Float) = v * context.resources.displayMetrics.density
        val en = context.getSharedPreferences("emad_player", Context.MODE_PRIVATE)
            .getString("app_lang", "ar") != "ar"
        fun t(ar: String, eng: String) = if (en) eng else ar

        fun seasonOf(name: String): String {
            val en = Regex("(?i)S(\\d{1,2})[\\s._-]*E\\d{1,3}").find(name)?.groupValues?.get(1)?.toIntOrNull()
            val ar = Regex("موسم\\s*(\\d{1,2})").find(name)?.groupValues?.get(1)?.toIntOrNull()
                        return "${t("الموسم", "Season")} ${en ?: ar ?: 1}"

        }

        fun pill(active: Boolean): StateListDrawable {
            val focused = GradientDrawable().apply {
                cornerRadius = dpf(10f)
                setColor(Color.parseColor("#8A6B32"))
                setStroke(dp(2), Color.parseColor("#F5C451"))
            }
            val normal = GradientDrawable().apply {
                cornerRadius = dpf(10f)
                setColor(Color.parseColor(if (active) "#243B5E" else "#121C2E"))
                setStroke(dp(1), Color.parseColor(if (active) "#F5C451" else "#23344F"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), focused)
                addState(intArrayOf(), normal)
            }
        }

        val grouped = entry.episodes.groupBy { seasonOf(it.name) }
        val seasons = grouped.keys.toList()
        var selected = seasons.first()

        val dialog = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val seasonsBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val episodesBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        fun render() {
            seasonsBox.removeAllViews()
            seasons.forEach { s ->
                seasonsBox.addView(TextView(context).apply {
                    text = "$s (${grouped[s].orEmpty().size})"
                    textSize = 13.5f
                    gravity = Gravity.END
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    isFocusable = true
                    isClickable = true
                    background = pill(s == selected)
                    setPadding(dp(14), dp(11), dp(14), dp(11))
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(8)) }
                    setOnClickListener {
                        selected = s
                        render()
                    }
                })
            }

            episodesBox.removeAllViews()
            grouped[selected].orEmpty().forEachIndexed { i, ep ->
                episodesBox.addView(TextView(context).apply {
                    text = "${i + 1}. ${ep.name}"
                    textSize = 14f
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    gravity = Gravity.END
                    setTextColor(Color.WHITE)
                    isFocusable = true
                    isClickable = true
                    background = pill(false)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(8)) }
                    setOnClickListener {
                        dialog.dismiss()
                        onPlay(ep)
                    }
                })
            }
        }

        val poster = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
                        layoutParams = LinearLayout.LayoutParams(dp(if (isSeries) 84 else 160), dp(if (isSeries) 116 else 230)).apply { setMargins(0, 0, 0, dp(12)) }

        }
        PosterLoader.load(entry.episodes.first().logo, poster)

        val left = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(dp(205), -1).apply { setMargins(0, 0, dp(14), 0) }
            addView(poster)
            addView(TextView(context).apply {
                                text = t("رجوع", "Back")

                textSize = 13.5f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                isFocusable = true
                isClickable = true
                background = pill(false)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(12)) }
                setOnClickListener { dialog.dismiss() }
            })
                   if (isSeries) addView(ScrollView(context).apply { addView(seasonsBox) })
 
        }

        val right = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
            addView(TextView(context).apply {
                text = entry.title
                textSize = 20f
                gravity = Gravity.END
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F5C451"))
            })
            addView(TextView(context).apply {
                 text = if (isSeries) "${entry.group} • ${entry.episodes.size} ${t("حلقة", "ep")}" else entry.group

                textSize = 12f
                gravity = Gravity.END
                setTextColor(Color.parseColor("#CBD5E1"))
                setPadding(0, dp(2), 0, dp(12))
            })
               val plotView = TextView(context).apply {
                                text = t("جاري جلب الشرح...", "Loading description...")

                textSize = 12.5f
           maxLines = if (isSeries) 4 else 10

                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.END
                setTextColor(Color.parseColor("#E5E7EB"))
                setPadding(0, 0, 0, dp(10))
            }
                        if (isSeries) addView(plotView)

             val m3u = context.getSharedPreferences("emad_player", Context.MODE_PRIVATE).getString("m3u_url", "").orEmpty()

                    val first = entry.episodes.first()
            val onMeta: (XtreamInfo.Meta?) -> Unit = { meta ->
                plotView.post {
                    val head = listOfNotNull(
                        meta?.year?.takeIf { it.isNotBlank() },
                        meta?.rating?.takeIf { it.isNotBlank() }?.let { "★ $it" }
                    ).joinToString(" • ")
                                   val body = meta?.plot.orEmpty().ifBlank { t("لا يوجد شرح من السيرفر", "No description from server") }
                plotView.text = if (head.isBlank()) body else "$head — $body"
 
                }
            }
            if (isSeries) XtreamInfo.fetchSeries(m3u, entry.title, onMeta)
            else XtreamInfo.fetchMovie(m3u, first.url, onMeta)

            if (!isSeries) {
                addView(TextView(context).apply {
                                        text = t("تشغيل", "Play")

                    textSize = 15f
                    gravity = Gravity.CENTER
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    isFocusable = true
                    isClickable = true
                    background = pill(true)
                    setPadding(dp(18), dp(12), dp(18), dp(12))
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(12)) }
                    post { requestFocus() }
                    setOnClickListener {
                        dialog.dismiss()
                        onPlay(first)
                    }
                })
                         addView(ScrollView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { setMargins(0, dp(6), 0, 0) }
                    addView(plotView)
                })
       
            }
        
        
         
                if (isSeries) addView(ScrollView(context).apply { addView(episodesBox) })
                    

        }

        render()
        dialog.setContentView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(Color.parseColor("#070D18"))
            setPadding(dp(16), dp(14), dp(16), dp(14))
            addView(left)
            addView(right)
        })
        dialog.show()
    }
}
