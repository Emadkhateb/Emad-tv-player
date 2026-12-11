package com.example.mytvplayer

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView

import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

private data class VodEntry(
    val title: String,
    val group: String,
    val year: String,
    val episodes: List<ChannelItem>
)

class VodScreen(
    context: Context,
    private val screenTitle: String,
    private val isSeries: Boolean,
    rawItems: List<ChannelItem>,
    private val onPlay: (ChannelItem) -> Unit,
    private val onClose: () -> Unit
) : LinearLayout(context) {

    private val entries: List<VodEntry> = buildEntries(rawItems, isSeries)
    private val groupsBox: LinearLayout
    private val gridBox: LinearLayout
    private val countText: TextView

    private var selectedGroup = "الكل"
    private var query = ""
    private val previewTitle = TextView(context)
    private val previewPlot = TextView(context)

    init {
        orientation = HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        setBackgroundColor(Color.parseColor("#070D18"))
        setPadding(dp(10), dp(10), dp(10), dp(10))

        val leftPane = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1.15f)
        }

        leftPane.addView(TextView(context).apply {
            text = screenTitle
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(dp(8), dp(4), dp(8), dp(8))
        })

        groupsBox = LinearLayout(context).apply { orientation = VERTICAL }
        leftPane.addView(ScrollView(context).apply {
            addView(groupsBox)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        })

        leftPane.addView(TextView(context).apply {
            text = "رجوع للرئيسية"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(dp(8), dp(10), dp(8), dp(4))
            setOnClickListener { onClose() }
        })

        val rightPane = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 3.1f).apply {
                setMargins(dp(10), 0, 0, 0)
            }
        }

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(10))
            }
        }
        previewTitle.apply {
            textSize = 17f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C451"))
        }
        previewPlot.apply {
            textSize = 12.5f
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.END
            setTextColor(Color.parseColor("#E5E7EB"))
            setPadding(0, dp(4), 0, 0)
        }
        rightPane.addView(LinearLayout(context).apply {


            orientation = VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#CC0B1220"))
                setStroke(dp(1), Color.parseColor("#2B4162"))
            }
            layoutParams = LayoutParams(-1, -2).apply { setMargins(dp(5), 0, dp(5), dp(8)) }
            addView(previewTitle)
            addView(previewPlot)
        })

        val searchBox = EditText(context).apply {
            hint = "بحث في $screenTitle"
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.WHITE)
            textSize = 13f
            setSingleLine(true)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#162238"))
                setStroke(dp(1), Color.parseColor("#2B4162"))
            }
            setPadding(dp(14), dp(8), dp(14), dp(8))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                    query = s?.toString().orEmpty().trim()
                    renderGrid()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        countText = TextView(context).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(dp(12), 0, dp(4), 0)
        }

        header.addView(searchBox)
        header.addView(countText)

        gridBox = LinearLayout(context).apply { orientation = VERTICAL }
        val gridScroll = ScrollView(context).apply {
            addView(gridBox)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        rightPane.addView(header)
        rightPane.addView(gridScroll)

        addView(leftPane)
        addView(rightPane)

        renderGroups()
        renderGrid()
    }

    private fun renderGroups() {
        groupsBox.removeAllViews()
        val groups = listOf("الكل") + entries.map { it.group }.distinct()
        groups.forEach { group ->
            val active = group == selectedGroup
            groupsBox.addView(TextView(context).apply {
                text = group
                textSize = 13f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(Color.WHITE)
                setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
                isFocusable = true
                isClickable = true
                setBackgroundColor(Color.parseColor(if (active) "#0284C7" else "#101B2E"))
                setPadding(dp(10), dp(9), dp(10), dp(9))
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, dp(4))
                }
                setOnClickListener {
                    selectedGroup = group
                    renderGroups()
                    renderGrid()
                }
            })
        }
    }

    private fun renderGrid() {
        gridBox.removeAllViews()
        val filtered = entries.filter { item ->
            val okGroup = selectedGroup == "الكل" || item.group == selectedGroup
            val okQuery = query.isBlank() || item.title.contains(query, ignoreCase = true)
            okGroup && okQuery
        }.take(96)

        countText.text = "${filtered.size} عنصر"

        val cols = 4
        filtered.chunked(cols).forEach { rowItems ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, dp(10))
                }
            }
            rowItems.forEach { entry -> row.addView(posterCard(entry)) }
            repeat(cols - rowItems.size) {
                row.addView(View(context).apply {
                    layoutParams = LayoutParams(0, dp(1), 1f).apply {
                        setMargins(dp(5), 0, dp(5), 0)
                    }
                })
            }
            gridBox.addView(row)
        }
    }

           private fun posterCard(entry: VodEntry): FrameLayout = FrameLayout(context).apply {
        isFocusable = true
        isClickable = true
        descendantFocusability = FOCUS_BLOCK_DESCENDANTS
        layoutParams = LayoutParams(0, dp(164), 1f).apply { setMargins(dp(5), 0, dp(5), 0) }

        fun cardFrame(focused: Boolean) = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#1D4E89"), Color.parseColor("#0F172A"))
        ).apply {
            cornerRadius = dp(12).toFloat()
            setStroke(dp(if (focused) 3 else 1), Color.parseColor(if (focused) "#F5C451" else "#2B4162"))
        }
        background = cardFrame(false)

        val poster = ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        PosterLoader.load(entry.episodes.first().logo, poster)
        addView(poster, FrameLayout.LayoutParams(-1, -1))

        val scrim = View(context).apply {
            visibility = GONE
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#1A070D18"), Color.parseColor("#EB070D18"))
            )
        }
        addView(scrim, FrameLayout.LayoutParams(-1, -1))

        val content = LinearLayout(context).apply {
            orientation = VERTICAL
            visibility = GONE
            setPadding(dp(10), dp(10), dp(10), dp(10))
        }
        val badge = when {
            isSeries -> "${entry.episodes.size} حلقة"
            entry.year.isNotBlank() -> entry.year
            else -> "VOD"
        }
        content.addView(TextView(context).apply {
            text = badge; textSize = 11f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C451"))
        })
        content.addView(View(context).apply { layoutParams = LayoutParams(1, 0, 1f) })
        content.addView(TextView(context).apply {
            text = entry.title; textSize = 13f; maxLines = 2; ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
        })
        content.addView(TextView(context).apply {
            text = entry.group; textSize = 11f; maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            setTextColor(Color.parseColor("#CBD5E1")); setPadding(0, dp(4), 0, 0)
        })
        addView(content, FrameLayout.LayoutParams(-1, -1))

        setOnFocusChangeListener { v, hasFocus ->
            val scale = if (hasFocus) 1.07f else 1f
            v.animate().scaleX(scale).scaleY(scale).setDuration(130).start()
            v.elevation = if (hasFocus) dp(8).toFloat() else 0f
            background = cardFrame(hasFocus)
            scrim.visibility = if (hasFocus) VISIBLE else GONE
            content.visibility = if (hasFocus) VISIBLE else GONE
                        if (hasFocus) {
                val first = entry.episodes.first()
                previewTitle.text = entry.title
                previewPlot.text = if (isSeries) "${entry.group} • ${entry.episodes.size} حلقة" else "جاري جلب الشرح..."
                previewPlot.tag = first.url
                if (!isSeries) {
                    val m3u = context.getSharedPreferences("emad_player", Context.MODE_PRIVATE)
                        .getString("m3u_url", "").orEmpty()
                    XtreamInfo.fetchMovie(m3u, first.url) { meta ->
                        previewPlot.post {
                            if (previewPlot.tag != first.url) return@post
                            val info = listOfNotNull(
                                meta?.year?.takeIf { it.isNotBlank() },
                                meta?.rating?.takeIf { it.isNotBlank() }?.let { "★ $it" }
                            ).joinToString(" • ")
                            val plot = meta?.plot.orEmpty().ifBlank { entry.group }
                            previewPlot.text = if (info.isBlank()) plot else "$info — $plot"
                        }
                    }
                }
            }

        }
        setOnClickListener { openDetails(entry) }
    }

    private fun openDetails(entry: VodEntry) {
        if (!isSeries || entry.episodes.size == 1) {
            val item = entry.episodes.first()
            val meta = listOf(entry.group, entry.year).filter { it.isNotBlank() }.joinToString(" • ")
            AlertDialog.Builder(context)
                .setTitle(entry.title)
                .setMessage(meta.ifBlank { "جاهز للتشغيل" })
                .setPositiveButton("تشغيل") { _, _ -> onPlay(item) }
                .setNegativeButton("إغلاق", null)
                .show()
            return
        }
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
    fun show(context: Context, entry: VodEntry, onPlay: (ChannelItem) -> Unit) {
        fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()
        fun dpf(v: Float) = v * context.resources.displayMetrics.density

        fun seasonOf(name: String): String {
            val en = Regex("(?i)S(\\d{1,2})[\\s._-]*E\\d{1,3}").find(name)?.groupValues?.get(1)?.toIntOrNull()
            val ar = Regex("موسم\\s*(\\d{1,2})").find(name)?.groupValues?.get(1)?.toIntOrNull()
            return "الموسم ${en ?: ar ?: 1}"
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
            layoutParams = LinearLayout.LayoutParams(dp(84), dp(116)).apply { setMargins(0, 0, 0, dp(10)) }
        }
        PosterLoader.load(entry.episodes.first().logo, poster)

        val left = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(dp(205), -1).apply { setMargins(0, 0, dp(14), 0) }
            addView(poster)
            addView(TextView(context).apply {
                text = "رجوع"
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
            addView(ScrollView(context).apply { addView(seasonsBox) })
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
                text = "${entry.group} • ${entry.episodes.size} حلقة"
                textSize = 12f
                gravity = Gravity.END
                setTextColor(Color.parseColor("#CBD5E1"))
                setPadding(0, dp(2), 0, dp(12))
            })
            addView(ScrollView(context).apply { addView(episodesBox) })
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

        val labels = entry.episodes.mapIndexed { idx, ep -> "${idx + 1}. ${ep.name}" }.toTypedArray()
        AlertDialog.Builder(context)
            .setTitle("${entry.title} (${entry.episodes.size})")
            .setItems(labels) { _, which -> onPlay(entry.episodes[which]) }
            .setNegativeButton("إغلاق", null)
            .show()
    }

    private fun buildEntries(rawItems: List<ChannelItem>, seriesMode: Boolean): List<VodEntry> {
        val yearRegex = Regex("\\b(19|20)\\d{2}\\b")
        val epRegex = Regex("(?i)[\\s._-]*S\\d{1,2}[\\s._-]*E\\d{1,3}.*$")

        if (!seriesMode) {
            return rawItems.map { item ->
                val year = yearRegex.find(item.name)?.value.orEmpty()
                VodEntry(item.name, sectionOf(item), year, listOf(item))
            }
        }
        val grouped = LinkedHashMap<String, MutableList<ChannelItem>>()
        rawItems.forEach { item ->
            val clean = item.name.replace(epRegex, "").trim().ifBlank { item.name }
            grouped.getOrPut(clean) { ArrayList<ChannelItem>() }.add(item)
        }
        return grouped.map { (showTitle, eps) ->
            val first = eps.first()
            val year = yearRegex.find(showTitle)?.value.orEmpty()
            VodEntry(showTitle, sectionOf(first), year, eps)
        }
    }

    private fun sectionOf(item: ChannelItem): String {
        if (item.group.isNotBlank() && item.group != "عام") return item.group
        val colon = item.name.substringBefore(":", "").trim()
        if (colon.length in 2..16 && colon != item.name) return colon
        val pipe = item.name.substringBefore("|", "").trim()
        if (pipe.length in 2..16 && pipe != item.name) return pipe
        return "عام"
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

