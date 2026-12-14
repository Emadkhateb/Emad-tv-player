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
    private val groupsBox: LinearLayout
    private val gridBox: LinearLayout
    private val gridScroll: ScrollView
    private val countText: TextView
    private val groupTitleText: TextView
    private val firstPosterId = View.generateViewId()
    private val selectedMovieBar = TextView(context)
    private lateinit var leftPaneRef: LinearLayout

    private var visibleLimit = 35
    private var currentFiltered: List<VodEntry> = emptyList()

    private var selectedGroup = entries.firstOrNull { it.group.contains(Regex("[\\u0600-\\u06FF]")) }?.group
        ?: entries.firstOrNull { it.episodes.first().logo.isNotBlank() }?.group
        ?: entries.firstOrNull()?.group ?: ""

    private var query = ""

    init {
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        setBackgroundColor(Color.parseColor("#070D18"))

        val mainRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(12), dp(12), dp(10))
        }
        addView(mainRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

                leftPaneRef = LinearLayout(context).apply {

            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(dp(205), LayoutParams.MATCH_PARENT).apply {
                setMargins(0, 0, dp(14), 0)
            }
        }

        val backBtn = TextView(context).apply {
            text = "↩  رجوع"
            textSize = 13.5f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isFocusableInTouchMode = true
            nextFocusRightId = firstPosterId
            val bg = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#1E3A8A"))
            }
            background = bg
            setPadding(dp(10), dp(10), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(8))
            }
            setOnFocusChangeListener { _, f ->
                bg.setColor(Color.parseColor(if (f) "#F5C451" else "#1E3A8A"))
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

        leftPaneRef.addView(backBtn)
        leftPaneRef.addView(groupsScroll)

        val rightPane = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
        }

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(8))
            }
        }

        groupTitleText = TextView(context).apply {
            textSize = 15f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C451"))
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        val searchBtn = TextView(context).apply {
            text = "🔍 بحث"
            textSize = 12.5f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isFocusableInTouchMode = true
            nextFocusLeftId = firstPosterId
            nextFocusRightId = firstPosterId
            nextFocusDownId = firstPosterId
            val bg = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor("#162238"))
                setStroke(dp(1), Color.parseColor("#475569"))
            }
            background = bg
            setPadding(dp(12), dp(6), dp(12), dp(6))
            layoutParams = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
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
                        renderGrid(false)
                    }
                    .setNeutralButton("مسح") { _, _ ->
                        query = ""
                        renderGrid(false)
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }

        countText = TextView(context).apply {
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#CBD5E1"))
        }

        topBar.addView(groupTitleText)
        topBar.addView(searchBtn)
        topBar.addView(countText)

        gridBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        gridScroll = ScrollView(context).apply {
            isFocusable = false
            isVerticalScrollBarEnabled = false
            addView(gridBox)
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        rightPane.addView(topBar)
        rightPane.addView(gridScroll)

    mainRow.addView(leftPaneRef)
        mainRow.addView(rightPane)

        renderGroups()
        renderGrid(false)
        post {
            groupsBox.getChildAt(0)?.requestFocus()
        }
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
            val baseColor = Color.parseColor(if (active) "#1E3A8A" else "#101A2C")
            groupsBox.addView(TextView(context).apply {
                text = "$grp ($count)"
                textSize = 12.5f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(Color.WHITE)
                isFocusable = true
                isFocusableInTouchMode = true
                nextFocusRightId = firstPosterId
                setBackgroundColor(baseColor)
                setPadding(dp(10), dp(9), dp(10), dp(9))
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, dp(3))
                }
                setOnFocusChangeListener { _, f ->
                    if (f) {
                        setBackgroundColor(Color.parseColor("#F5C451"))
                        setTextColor(Color.parseColor("#070D18"))
                    } else {
                        setBackgroundColor(baseColor)
                        setTextColor(Color.WHITE)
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
                    renderGrid(true)
                    gridScroll.scrollTo(0, 0)
                }
            })
        }
    }

    private fun renderGrid(requestPosterFocus: Boolean) {
        gridBox.removeAllViews()
        currentFiltered = entries.filter {
            (query.isNotBlank() || it.group == selectedGroup) &&
                (query.isBlank() || it.title.contains(query, ignoreCase = true))
        }
        visibleLimit = 35
        groupTitleText.text = if (query.isNotBlank()) "نتائج البحث: $query" else "$screenTitle • $selectedGroup"
        countText.text = "${currentFiltered.size}"
        appendRows(0, visibleLimit, requestPosterFocus)
    }

    private fun appendRows(fromIdx: Int, toIdx: Int, requestPosterFocus: Boolean) {
        val slice = currentFiltered.subList(
            fromIdx.coerceAtMost(currentFiltered.size),
            toIdx.coerceAtMost(currentFiltered.size)
        )
        if (slice.isEmpty()) return

        val cols = 5
        slice.chunked(cols).forEachIndexed { localRowIdx, rowEntries ->
            val rowIdx = (fromIdx / cols) + localRowIdx
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, dp(10))
                }
            }
            for (i in 0 until cols) {
                val entry = rowEntries.getOrNull(i)
                if (entry != null) {
                    val zeroIdx = rowIdx * cols + i
                    val card = posterCard(entry, zeroIdx)
                    if (zeroIdx == 0) card.id = firstPosterId
                    row.addView(card)
                } else {
                    row.addView(View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, dp(155), 1f).apply {
                            setMargins(dp(4), 0, dp(4), 0)
                        }
                    })
                }
            }
            gridBox.addView(row)
        }

        if (requestPosterFocus) {
            post { firstPoster()?.requestFocus() }
        }
    }

    private fun posterCard(entry: VodEntry, zeroIdx: Int): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isFocusable = true
            isFocusableInTouchMode = true
            val border = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor("#101A2C"))
                setStroke(dp(2), Color.parseColor("#24344D"))
            }
            background = border
            setPadding(dp(3), dp(3), dp(3), dp(5))
            layoutParams = LinearLayout.LayoutParams(0, dp(155), 1f).apply {
                setMargins(dp(4), 0, dp(4), 0)
            }

            val poster = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_XY
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            }

            val titleTv = TextView(context).apply {
                text = entry.title
                textSize = 11f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(dp(4), dp(4), dp(4), 0)
            }

            addView(poster)
            addView(titleTv)

            PosterLoader.load(entry.episodes.first().logo, poster) {}

            setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    border.setStroke(dp(3), Color.parseColor("#F5C451"))
                    scaleX = 1.04f
                    scaleY = 1.04f
                                        leftPaneRef.visibility = GONE
                    selectedMovieBar.text = "★★★★★   ${entry.title}   •   ${entry.group}"

                    if (zeroIdx >= visibleLimit - 10 && visibleLimit < currentFiltered.size) {
                        val oldLimit = visibleLimit
                        visibleLimit += 35
                        appendRows(oldLimit, visibleLimit, false)
                    }
                } else {
                    border.setStroke(dp(2), Color.parseColor("#24344D"))
                    scaleX = 1f
                    scaleY = 1f
                }
            }
            setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_LEFT && zeroIdx % 5 == 0 && leftPaneRef.visibility != VISIBLE) {
                    leftPaneRef.visibility = VISIBLE
                    groupsBox.getChildAt(0)?.requestFocus()
                    true
                } else false
            }

            setOnClickListener {
                SeriesOverlay.show(context, entry, isSeries, onPlay)
            }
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
