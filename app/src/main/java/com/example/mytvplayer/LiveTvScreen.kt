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

    private val groupsBox: LinearLayout
    private val channelsBox: LinearLayout
    private val nowPlayingText: TextView
    val previewSlot: FrameLayout

    private var selectedGroup = "الكل"
    private var query = ""

    init {
        orientation = HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        setBackgroundColor(Color.parseColor("#070D18"))
        setPadding(dp(10), dp(10), dp(10), dp(10))

        groupsBox = LinearLayout(context).apply { orientation = VERTICAL }
        val groupsScroll = ScrollView(context).apply {
            addView(groupsBox)
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1.15f)
        }

        channelsBox = LinearLayout(context).apply { orientation = VERTICAL }
        val channelsScroll = ScrollView(context).apply {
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

        nowPlayingText = TextView(context).apply {
            text = "اختر قناة للمعاينة"
            textSize = 14f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(6), dp(8), dp(6), dp(8))
        }

        val searchBox = EditText(context).apply {
            hint = "البحث في البث المباشر"
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.WHITE)
            textSize = 13f
            setSingleLine(true)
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
                    renderChannels()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        val backBtn = TextView(context).apply {
            text = "رجوع للرئيسية"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(dp(6), dp(8), dp(6), dp(2))
            setOnClickListener { onClose() }
        }

        rightPane.addView(previewSlot)
        rightPane.addView(nowPlayingText)
        rightPane.addView(searchBox)
        rightPane.addView(backBtn)

        addView(groupsScroll)
        addView(channelsScroll)
        addView(rightPane)

        renderGroups()
        renderChannels()
    }

    private fun renderGroups() {
        groupsBox.removeAllViews()
        val groups = listOf("الكل") + channels.map { it.group }.distinct()
        groups.forEach { group ->
            val active = group == selectedGroup
            groupsBox.addView(rowItem(group, active) {
                selectedGroup = group
                renderGroups()
                renderChannels()
            })
        }
    }

    private fun renderChannels() {
        channelsBox.removeAllViews()
        val filtered = channels.filter { item ->
            val okGroup = selectedGroup == "الكل" || item.group == selectedGroup
            val okQuery = query.isBlank() || item.name.contains(query, ignoreCase = true)
            okGroup && okQuery
        }.take(120)

        filtered.forEachIndexed { index, item ->
            val label = "${index + 1}  ${item.name}"
            channelsBox.addView(rowItem(label, false) {
                nowPlayingText.text = item.name
                onSelectChannel(item)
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
            setBackgroundColor(Color.parseColor(if (active) "#0284C7" else "#101B2E"))
            setPadding(dp(10), dp(9), dp(10), dp(9))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(4))
            }
            setOnClickListener { onClick() }
        }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
