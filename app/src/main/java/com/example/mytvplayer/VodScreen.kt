package com.example.mytvplayer

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

data class VodEntry(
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
) : FrameLayout(context) {

    private val entries: List<VodEntry> = buildEntries(rawItems)
    private val backdropImg: ImageView
    private val groupsBox: LinearLayout
    private val gridBox: LinearLayout
    private val gridScroll: ScrollView
    private val countText: TextView
    private val heroTitle = TextView(context)
    private val heroMeta = TextView(context)
    private val heroGroupLabel = TextView(context)
    private val firstPosterId = View.generateViewId()

    private var selectedGroup = entries.firstOrNull { it.group.contains(Regex("[\\u0600-\\u06FF]")) }?.group
        ?: entries.firstOrNull { it.episodes.first().logo.isNotBlank() }?.group
        ?: entries.firstOrNull()?.group ?: ""

    private var query = ""

    init {
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        setBackgroundColor(Color.parseColor("#070D18"))

                backdropImg = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_END
            alpha = 0.92f
        }
        addView(backdropImg, LayoutParams(dp(340), LayoutParams.MATCH_PARENT, Gravity.END))


        val leftFade = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#F2070D18"), Color.parseColor("#B3070D18"), Color.TRANSPARENT)
            )
        }
        addView(leftFade, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val bottomFade = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(Color.parseColor("#FA070D18"), Color.parseColor("#CC070D18"), Color.TRANSPARENT)
            )
        }
        addView(bottomFade, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val mainRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(12), dp(12), dp(8))
        }
        addView(mainRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val leftPane = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(dp(195), LayoutParams.MATCH_PARENT).apply {
                setMargins(0, 0, dp(14), 0)
            }
        }

        val backBtn = TextView(context).apply {
            text = "↩  رجوع"
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isFocusableInTouchMode = true
            nextFocusRightId = firstPosterId
            val bg = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#801E3A8A"))
            }
            background = bg
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(8))
            }
            setOnFocusChangeListener { _, f ->
                bg.setColor(Color.parseColor(if (f) "#F5C451" else "#801E3A8A"))
                setTextColor(if (f) Color.parseColor("#070D18") else Color.WHITE)
            }
            setOnClickListener { onClose() }
        }

        groupsBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val groupsScroll = ScrollView(context).apply {
            isFocusable = false
            isVerticalScrollBarEnabled = false
            addView(groupsBox)
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        leftPane.addView(backBtn)
        leftPane.addView(groupsScroll)

        val rightPane = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
        }

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        val spacer = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }

        val searchBtn = TextView(context).apply {
            text = "🔍"
            textSize = 14f
            gravity = Gravity.CENTER
            isFocusable = true
            isFocusableInTouchMode = true
            nextFocusLeftId = firstPosterId
            nextFocusDownId = firstPosterId
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#80162238"))
                setStroke(dp(1), Color.parseColor("#475569"))
            }
            background = bg
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                setMargins(0, 0, dp(8), 0)
            }
            setOnFocusChangeListener { _, f ->
                bg.setStroke(dp(2), Color.parseColor(if (f) "#F5C451" else "#475569"))
            }
            setOnClickListener {
                val input = EditText(context).apply {
                    setText(query)
                    hint = "اكتب اسم الفيلم أو المسلسل..."
                    setSingleLine(true)
                }
                AlertDialog.Builder(context)
                    .setTitle("بحث في $screenTitle")
                    .setView(input)
                    .setPositiveButton("بحث") { _, _ ->
                        query = input.text.toString().trim()
                        renderGrid()
                    }
                    .setNeutralButton("مسح") { _, _ ->
                        query = ""
                        renderGrid()
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }

        countText = TextView(context).apply {
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#E2E8F0"))
            setBackgroundColor(Color.parseColor("#66000000"))
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }

        topBar.addView(spacer)
        topBar.addView(searchBtn)
        topBar.addView(countText)

        heroTitle.apply {
            textSize = 22f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.START
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START

            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, dp(4), dp(140), dp(4))
            }
        }

        heroMeta.apply {
            textSize = 13f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(Color.parseColor("#F5C451"))
            gravity = Gravity.START
textAlignment = View.TEXT_ALIGNMENT_VIEW_START

            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, dp(140), dp(12))
            }
        }

        heroGroupLabel.apply {
            textSize = 13f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.START
textAlignment = View.TEXT_ALIGNMENT_VIEW_START

            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(6))
            }
        }

        gridBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        gridScroll = ScrollView(context).apply {
            isFocusable = false
            isVerticalScrollBarEnabled = false
            addView(gridBox)
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        rightPane.addView(topBar)
        rightPane.addView(heroTitle)
        rightPane.addView(heroMeta)
        rightPane.addView(heroGroupLabel)
        rightPane.addView(gridScroll)

        mainRow.addView(leftPane)
        mainRow.addView(rightPane)

        renderGroups()
        renderGrid()
        post { firstPoster()?.requestFocus() }
    }

    private fun firstPoster(): View? =
        (gridBox.getChildAt(0) as? LinearLayout)?.getChildAt(0)

    private fun renderGroups() {
        groupsBox.removeAllViews()
        val groups = entries.map { it.group }.distinct()
            .sortedByDescending { it.contains(Regex("[\\u0600-\\u06FF]")) }
        groups.forEach { grp ->
            val count = entries.count { it.group == grp }
            val active = grp == selectedGroup
            groupsBox.addView(TextView(context).apply {
                text = "$grp ($count)"
                textSize = 12.5f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (active) Color.parseColor("#F5C451") else Color.parseColor("#E2E8F0"))
                isFocusable = true
                isFocusableInTouchMode = true
                nextFocusRightId = firstPosterId
                val baseBg = Color.parseColor(if (active) "#40FFFFFF" else "#00000000")
                setBackgroundColor(baseBg)
                setPadding(dp(10), dp(9), dp(10), dp(9))
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, dp(2))
                }
                setOnFocusChangeListener { _, f ->
                    if (f) {
                        setBackgroundColor(Color.parseColor("#F5C451"))
                        setTextColor(Color.parseColor("#070D18"))
                    } else {
                        setBackgroundColor(baseBg)
                        setTextColor(if (active) Color.parseColor("#F5C451") else Color.parseColor("#E2E8F0"))
                    }
                }
                setOnKeyListener { _, keyCode, event ->
                    if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                        firstPoster()?.requestFocus()
                        true
                    } else false
                }
                setOnClickListener {
                    selectedGroup = grp
                    query = ""
                    renderGroups()
                    renderGrid()
                    gridScroll.scrollTo(0, 0)
                    post { firstPoster()?.requestFocus() }
                }
            })
        }
    }

    private fun renderGrid() {
        gridBox.removeAllViews()
        val list = entries.filter {
            (query.isNotBlank() || it.group == selectedGroup) &&
                (query.isBlank() || it.title.contains(query, ignoreCase = true))
        }

        heroGroupLabel.text = if (query.isNotBlank()) "نتائج البحث: $query" else selectedGroup
        countText.text = "1 / ${list.size}"
        list.firstOrNull()?.let { showHero(it, 1, list.size) }

        val cols = 6
        list.chunked(cols).forEachIndexed { rowIdx, rowEntries ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, dp(10))
                }
            }
            for (i in 0 until cols) {
                val entry = rowEntries.getOrNull(i)
                if (entry != null) {
                    val idx = rowIdx * cols + i + 1
                    val card = posterCard(entry, idx, list.size)
                    if (rowIdx == 0 && i == 0) card.id = firstPosterId
                    row.addView(card)
                } else {
                    row.addView(View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, dp(135), 1f).apply {
                            setMargins(dp(4), 0, dp(4), 0)
                        }
                    })
                }
            }
            gridBox.addView(row)
        }
    }

    private fun posterCard(entry: VodEntry, index: Int, total: Int): FrameLayout {
        return FrameLayout(context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
            val border = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#121C2E"))
                setStroke(dp(2), Color.parseColor("#33FFFFFF"))
            }
            background = border
            setPadding(dp(2), dp(2), dp(2), dp(2))
            layoutParams = LinearLayout.LayoutParams(0, dp(135), 1f).apply {
                setMargins(dp(4), 0, dp(4), 0)
            }

            val poster = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_XY
            }
            val fallbackTitle = TextView(context).apply {
                text = entry.title
                textSize = 11.5f
                maxLines = 3
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#CBD5E1"))
                setPadding(dp(6), dp(6), dp(6), dp(6))
                visibility = GONE
            }

            addView(fallbackTitle, LayoutParams(-1, -1))
            addView(poster, LayoutParams(-1, -1))

            PosterLoader.load(entry.episodes.first().logo, poster) {
                fallbackTitle.visibility = VISIBLE
            }

            setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    border.setStroke(dp(3), Color.parseColor("#F5C451"))
                    scaleX = 1.05f
                    scaleY = 1.05f
                    showHero(entry, index, total)
                } else {
                    border.setStroke(dp(2), Color.parseColor("#33FFFFFF"))
                    scaleX = 1f
                    scaleY = 1f
                }
            }

            setOnClickListener {
                SeriesOverlay.show(context, entry, isSeries, onPlay)
            }
        }
    }

    private fun showHero(entry: VodEntry, index: Int, total: Int) {
        countText.text = "$index / $total"
        heroTitle.text = entry.title
        val details = mutableListOf<String>()
                details.add("★★★★★")

        if (entry.year.isNotBlank()) details.add(entry.year)
        if (isSeries) details.add("${entry.episodes.size} حلقة")
        details.add(entry.group)
        heroMeta.text = details.joinToString("  •  ")

        val logo = entry.episodes.first().logo
        if (logo.isNotBlank()) {
            PosterLoader.load(logo, backdropImg) {}
        } else {
            backdropImg.setImageDrawable(null)
        }
    }

    private fun buildEntries(items: List<ChannelItem>): List<VodEntry> {
        if (!isSeries) {
            return items.map { item ->
                val yr = Regex("\\((19\\d{2}|20\\d{2})\\)").find(item.name)?.groupValues?.get(1) ?: ""
                VodEntry(item.name, item.group, yr, listOf(item))
            }
        }
        val grouped = LinkedHashMap<String, MutableList<ChannelItem>>()
        items.forEach { item ->
            val clean = item.name.replace(Regex("(?i)\\s*(S\\d+\\s*E\\d+|E\\d+|EP\\s*\\d+|الحلقة\\s*\\d+|موسم\\s*\\d+).*"), "").trim()
                .ifBlank { item.name }
            grouped.getOrPut("${item.group}::$clean") { mutableListOf() }.add(item)
        }
        return grouped.values.map { eps ->
            val first = eps.first()
            val cleanTitle = first.name.replace(Regex("(?i)\\s*(S\\d+\\s*E\\d+|E\\d+|EP\\s*\\d+|الحلقة\\s*\\d+|موسم\\s*\\d+).*"), "").trim()
                .ifBlank { first.name }
            VodEntry(cleanTitle, first.group, "", eps)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
