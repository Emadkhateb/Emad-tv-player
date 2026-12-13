package com.example.mytvplayer

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class LiveTvScreen(
    context: Context,
    private val channels: List<ChannelItem>,
    private val onSelectChannel: (ChannelItem) -> Unit,
    private val onClose: () -> Unit
) : LinearLayout(context) {

    private val groupsScroll: ScrollView
    private val channelsScroll: ScrollView
    private val groupsBox: LinearLayout
    private val channelsBox: LinearLayout
    private val nowPlayingText: TextView
    private val searchBox: TextView
    private val backBtn: TextView
    private val hintText: TextView
    val previewSlot: FrameLayout

    private var selectedGroup = channels.firstOrNull { it.group.contains(Regex("[\\u0600-\\u06FF]")) }?.group
        ?: channels.firstOrNull()?.group ?: "الكل"
    private var query = ""
    private var lastUrl = ""
    private var isFull = false

    init {
        orientation = HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        setBackgroundColor(Color.parseColor("#070D18"))
        setPadding(dp(10), dp(10), dp(10), dp(10))

        groupsBox = LinearLayout(context).apply { orientation = VERTICAL }
        groupsScroll = ScrollView(context).apply {
            isFocusable = false
            addView(groupsBox)
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1.1f).apply {
                setMargins(0, 0, dp(8), 0)
            }
        }

        channelsBox = LinearLayout(context).apply { orientation = VERTICAL }
        channelsScroll = ScrollView(context).apply {
            isFocusable = false
            addView(channelsBox)
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1.5f).apply {
                setMargins(0, 0, dp(8), 0)
            }
        }

        val rightPane = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1.8f)
        }

        val topBar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(8))
            }
        }

        backBtn = TextView(context).apply {
            text = "رجوع"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isFocusableInTouchMode = true
            val bg = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#1E3A8A"))
            }
            background = bg
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setOnFocusChangeListener { _, f ->
                bg.setColor(Color.parseColor(if (f) "#F5C451" else "#1E3A8A"))
                setTextColor(if (f) Color.parseColor("#070D18") else Color.WHITE)
            }
            setOnClickListener {
                if (isFull) setFull(false) else onClose()
            }
        }

        nowPlayingText = TextView(context).apply {
            text = "اختر قناة للتشغيل"
            textSize = 14f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C451"))
            setPadding(dp(10), dp(6), dp(6), dp(6))
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        topBar.addView(backBtn)
        topBar.addView(nowPlayingText)

        previewSlot = FrameLayout(context).apply {
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            isFocusable = false
            setBackgroundColor(Color.BLACK)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            setOnClickListener { setFull(!isFull) }
        }

        hintText = TextView(context).apply {
            text = "ضغطة أولى: معاينة  |  ضغطة ثانية: ملء الشاشة"
            textSize = 11f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(dp(4), dp(6), dp(4), dp(6))
        }

        searchBox = TextView(context).apply {
            text = "🔍  البحث في البث المباشر"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 13f
            isFocusable = true
            isFocusableInTouchMode = true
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
                    hint = "اكتب اسم القناة..."
                    setSingleLine(true)
                }
                AlertDialog.Builder(context)
                    .setTitle("البحث في البث المباشر")
                    .setView(input)
                    .setPositiveButton("بحث") { _, _ ->
                        query = input.text.toString().trim()
                        text = if (query.isBlank()) "🔍  البحث في البث المباشر" else "🔍  $query"
                        renderChannels()
                    }
                    .setNeutralButton("مسح") { _, _ ->
                        query = ""
                        text = "🔍  البحث في البث المباشر"
                        renderChannels()
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }

        rightPane.addView(topBar)
        rightPane.addView(previewSlot)
        rightPane.addView(hintText)
        rightPane.addView(searchBox)

        addView(groupsScroll)
        addView(channelsScroll)
        addView(rightPane)

        renderGroups()
        renderChannels()
        post { channelsBox.getChildAt(0)?.requestFocus() }
    }

    fun setFull(full: Boolean) {
        isFull = full
        groupsScroll.visibility = if (full) GONE else VISIBLE
        channelsScroll.visibility = if (full) GONE else VISIBLE
        hintText.visibility = if (full) GONE else VISIBLE
        searchBox.visibility = if (full) GONE else VISIBLE
    }

    fun handleBack(): Boolean {
        if (isFull) {
            setFull(false)
            post { channelsBox.getChildAt(0)?.requestFocus() }
            return true
        }
        return false
    }

    private fun renderGroups() {
        groupsBox.removeAllViews()
        val rawGroups = channels.map { it.group }.distinct()
            .sortedByDescending { it.contains(Regex("[\\u0600-\\u06FF]")) }
        val groups = listOf("الكل") + rawGroups
        groups.forEach { grp ->
            val count = if (grp == "الكل") channels.size else channels.count { it.group == grp }
            val active = grp == selectedGroup
            groupsBox.addView(rowItem("$grp ($count)", active) {
                selectedGroup = grp
                renderGroups()
                renderChannels()
                post { channelsBox.getChildAt(0)?.requestFocus() }
            })
        }
    }

    private fun renderChannels() {
        channelsBox.removeAllViews()
        val filtered = channels.filter {
            (selectedGroup == "الكل" || it.group == selectedGroup) &&
                (query.isBlank() || it.name.contains(query, ignoreCase = true))
        }.take(400)

        filtered.forEachIndexed { index, item ->
            val selected = item.url == lastUrl
            channelsBox.addView(rowItem("${index + 1}  ${item.name}", selected) {
                if (item.url == lastUrl) {
                    setFull(true)
                } else {
                    lastUrl = item.url
                    nowPlayingText.text = item.name
                    onSelectChannel(item)
                }
            })
        }
    }

    private fun rowItem(label: String, active: Boolean, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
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
            setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    setBackgroundColor(Color.parseColor("#F5C451"))
                    setTextColor(Color.parseColor("#070D18"))
                } else {
                    setBackgroundColor(baseColor)
                    setTextColor(Color.WHITE)
                }
            }
            setOnClickListener { onClick() }
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
