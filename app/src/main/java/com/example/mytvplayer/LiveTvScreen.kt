package com.example.mytvplayer

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.View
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
    private val searchBox: EditText
    private val backBtn: TextView
    private val hintText: TextView
    val previewSlot: FrameLayout

    private var selectedGroup = "الكل"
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
            addView(groupsBox)
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1.15f)
        }

        channelsBox = LinearLayout(context).apply { orientation = VERTICAL }
        channelsScroll = ScrollView(context).apply {
            addView(channelsBox)
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1.65f).apply {
                setMargins(dp(8), 0, dp(8), 0)
            }
        }

        val rightPane = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1.8f)
        }

        previewSlot = FrameLayout(context).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val tapCatcher = View(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener {
                if (isFull) setFull(false)
            }
        }

        val previewWrap = FrameLayout(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            addView(previewSlot, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))
            addView(tapCatcher, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))
        }

        nowPlayingText = TextView(context).apply {
            text = "اختر قناة للمعاينة"
            textSize = 14f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(6), dp(8), dp(6), dp(2))
        }

        hintText = TextView(context).apply {
            text = "اضغط نفس القناة مرة ثانية لملء الشاشة"
            textSize = 11f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(dp(6), 0, dp(6), dp(6))
        }

         searchBox = TextView(context).apply {
            text = "🔍  البحث في البث المباشر"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 13f
            isFocusable = true
            isFocusableInTouchMode = true
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#162238"))
                setStroke(dp(1), Color.parseColor("#2B4162"))
            }
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setOnClickListener {
                val input = EditText(context).apply {
                    setText(query)
                    hint = "اكتب اسم القناة..."
                    setSingleLine(true)
                }
                android.app.AlertDialog.Builder(context)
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
       
        

        backBtn = TextView(context).apply {
            text = "رجوع للرئيسية"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(dp(6), dp(8), dp(6), dp(2))
            setOnClickListener { onClose() }
        }

        rightPane.addView(previewWrap)
        rightPane.addView(nowPlayingText)
        rightPane.addView(hintText)
        rightPane.addView(searchBox)
        rightPane.addView(backBtn)

        addView(groupsScroll)
        addView(channelsScroll)
        addView(rightPane)

        renderGroups()
        renderChannels()
    }

    private fun sectionOf(item: ChannelItem): String {
        if (item.group.isNotBlank() && item.group != "عام") return item.group
        val colon = item.name.substringBefore(":", "").trim()
        if (colon.length in 2..16 && colon != item.name) return colon
        val pipe = item.name.substringBefore("|", "").trim()
        if (pipe.length in 2..16 && pipe != item.name) return pipe
        return "عام"
    }

    private fun setFull(full: Boolean) {
        isFull = full
        val v = if (full) View.GONE else View.VISIBLE
        groupsScroll.visibility = v
        channelsScroll.visibility = v
        nowPlayingText.visibility = v
        hintText.visibility = v
        searchBox.visibility = v
        backBtn.visibility = v
        setPadding(
            if (full) 0 else dp(10),
            if (full) 0 else dp(10),
            if (full) 0 else dp(10),
            if (full) 0 else dp(10)
        )
    }

    private fun renderGroups() {
        groupsBox.removeAllViews()
        val groups = listOf("الكل") + channels.map { sectionOf(it) }.distinct()
        groups.forEach { group ->
            groupsBox.addView(rowItem(group, group == selectedGroup) {
                selectedGroup = group
                renderGroups()
                renderChannels()
            })
        }
    }

    private fun renderChannels() {
        channelsBox.removeAllViews()
        val filtered = channels.filter { item ->
            val okGroup = selectedGroup == "الكل" || sectionOf(item) == selectedGroup
            val okQuery = query.isBlank() || item.name.contains(query, ignoreCase = true)
            okGroup && okQuery
        }.take(120)

        filtered.forEachIndexed { index, item ->
            val selected = item.url == lastUrl
            channelsBox.addView(rowItem("${index + 1}  ${item.name}", selected) {
                if (item.url == lastUrl) {
                    setFull(true)
                } else {
                    lastUrl = item.url
                    nowPlayingText.text = item.name
                    renderChannels()
                    onSelectChannel(item)
                }
            })
        }
    }

    private fun rowItem(text: String, active: Boolean, onClick: () -> Unit): TextView =
        TextView(context).apply {
            this.text = text
            textSize = 13f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(Color.WHITE)
            setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
            isFocusable = true
            isClickable = true
                        val baseColor = Color.parseColor(if (active) "#0284C7" else "#1E3A8A")
            setBackgroundColor(baseColor)
            setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    setBackgroundColor(Color.parseColor("#F5C451"))
                    setTextColor(Color.parseColor("#070D18"))
                } else {
                    setBackgroundColor(baseColor)
                    setTextColor(Color.WHITE)
                }
            }

            setPadding(dp(10), dp(9), dp(10), dp(9))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(4))
            }
            setOnClickListener { onClick() }
        }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
