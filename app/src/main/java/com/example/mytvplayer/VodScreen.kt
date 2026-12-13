package com.example.mytvplayer

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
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
) : LinearLayout(context) {

    private val entries: List<VodEntry> = buildEntries(rawItems)
    private val groupsBox: LinearLayout
    private val gridBox: LinearLayout
    private val countText: TextView

    private var selectedGroup = entries.firstOrNull { it.group.contains(Regex("[\\u0600-\\u06FF]")) }?.group
        ?: entries.firstOrNull { it.episodes.first().logo.isNotBlank() }?.group
        ?: entries.firstOrNull()?.group ?: ""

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
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1.05f).apply {
                setMargins(0, 0, dp(10), 0)
            }
        }

        val backBtn = TextView(context).apply {
            text = "رجوع"
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isFocusableInTouchMode = true
            val bg = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#1E3A8A"))
            }
            background = bg
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(8))
            }
            setOnFocusChangeListener { _, f ->
                bg.setColor(Color.parseColor(if (f) "#F5C451" else "#1E3A8A"))
                setTextColor(if (f) Color.parseColor("#070D18") else Color.WHITE)
            }
            setOnClickListener { onClose() }
        }

        groupsBox = LinearLayout(context).apply { orientation = VERTICAL }
        val groupsScroll = ScrollView(context).apply {
            isFocusable = false
            addView(groupsBox)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        leftPane.addView(backBtn)
        leftPane.addView(groupsScroll)

        val rightPane = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 2.95f)
        }

        val topBar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(8))
            }
        }

        val titleBadge = TextView(context).apply {
            text = screenTitle
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C451"))
            setPadding(0, 0, dp(12), 0)
        }

        val searchBox = TextView(context).apply {
            text = "🔍  بحث في $screenTitle"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 13f
            isFocusable = true
            isFocusableInTouchMode = true
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            val bg = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#162238"))
                setStroke(dp(1), Color.parseColor("#2B4162"))
            }
            background = bg
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setOnFocusChangeListener { _, f ->
                bg.setStroke(dp(2), Color.parseColor(if (f) "#F5C451" else "#2B4162"))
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
                        text = if (query.isBlank()) "🔍  بحث في $screenTitle" else "🔍  $query"
                        renderGrid()
                    }
                    .setNeutralButton("مسح") { _, _ ->
                        query = ""
                        text = "🔍  بحث في $screenTitle"
                        renderGrid()
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }

        countText = TextView(context).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(dp(10), 0, 0, 0)
        }

        topBar.addView(titleBadge)
        topBar.addView(searchBox)
        topBar.addView(countText)

        previewTitle.apply {
            textSize = 15f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }

        previewPlot.apply {
            textSize = 12f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, dp(2), 0, dp(6))
        }

        gridBox = LinearLayout(context).apply { orientation = VERTICAL }
        val gridScroll = ScrollView(context).apply {
            isFocusable = false
            addView(gridBox)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        rightPane.addView(topBar)
        rightPane.addView(previewTitle)
        rightPane.addView(previewPlot)
        rightPane.addView(gridScroll)

        addView(leftPane)
        addView(rightPane)

        renderGroups()
        renderGrid()
        post { (gridBox.getChildAt(0) as? LinearLayout)?.getChildAt(0)?.requestFocus() }
    }

    private fun renderGroups() {
        groupsBox.removeAllViews()
        val groups = entries.map { it.group }.distinct()
            .sortedByDescending { it.contains(Regex("[\\u0600-\\u06FF]")) }
        groups.forEach { grp ->
            val count = entries.count { it.group == grp }
            val active = grp == selectedGroup
            groupsBox.addView(TextView(context).apply {
                text = "$grp ($count)"
                textSize = 13f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(Color.WHITE)
                isFocusable = true
                isFocusableInTouchMode = true
                val baseColor = Color.parseColor(if (active) "#0284C7" else "#1E3A8A")
                setBackgroundColor(baseColor)
                setPadding(dp(12), dp(11), dp(12), dp(11))
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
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
                setOnClickListener {
                    selectedGroup = grp
                    renderGroups()
                    renderGrid()
                    post { (gridBox.getChildAt(0) as? LinearLayout)?.getChildAt(0)?.requestFocus() }
                }
            })
        }
    }

    private fun renderGrid() {
        gridBox.removeAllViews()
        val list = entries.filter {
            (query.isNotBlank() || it.group == selectedGroup) &&
                (query.isBlank() || it.title.contains(query, ignoreCase = true))
        }.take(120)

        countText.text = "${list.size} عنصر"
        list.firstOrNull()?.let { showPreview(it) }

        val cols = 5
        list.chunked(cols).forEach { rowEntries ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, dp(10))
                }
            }
            for (i in 0 until cols) {
                val entry = rowEntries.getOrNull(i)
                if (entry != null) {
                    row.addView(posterCard(entry))
                } else {
                    row.addView(View(context).apply {
                        layoutParams = LayoutParams(0, dp(170), 1f).apply {
                            setMargins(dp(4), 0, dp(4), 0)
                        }
                    })
