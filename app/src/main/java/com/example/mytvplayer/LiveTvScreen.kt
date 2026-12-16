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
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class LiveTvScreen(
    context: Context,
    private val channels: List<ChannelItem>,
    private val onSelectChannel: (ChannelItem) -> Unit,
    private val onClose: () -> Unit
) : LinearLayout(context) {

    private val prefs = context.getSharedPreferences("emad_player", Context.MODE_PRIVATE)
    private val favUrls = prefs.getStringSet("live_favs", emptySet())?.toMutableSet() ?: mutableSetOf()

    private val groupHeaderText: TextView
    private val groupsScroll: ScrollView
    private val channelsScroll: ScrollView
    private val groupsBox: LinearLayout
    private val channelsBox: LinearLayout
    private val nowPlayingText: TextView
    private val searchBox: TextView
    private val hintText: TextView
    val previewSlot: FrameLayout

    private var selectedGroup = channels.firstOrNull { it.group != "الكل" }?.group
        ?: channels.firstOrNull()?.group ?: "الكل"
    private var query = ""
    private var lastUrl = ""
    private var isFull = false
    private var currentList: List<ChannelItem> = emptyList()
    private var currentIndex = 0

    init {
        orientation = VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#141B29"), Color.parseColor("#0D1526"))
        )
        setPadding(dp(14), dp(12), dp(14), dp(10))

        val mainRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val leftCol = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 0.23f).apply {
                setMargins(0, 0, dp(8), 0)
            }
        }

        groupHeaderText = TextView(context).apply {
            text = selectedGroup
            textSize = 13f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(6), dp(4), dp(6), dp(8))
        }

        groupsBox = LinearLayout(context).apply { orientation = VERTICAL }
        groupsScroll = ScrollView(context).apply {
            isFocusable = false
            addView(groupsBox)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }

        leftCol.addView(groupHeaderText)
        leftCol.addView(groupsScroll)

        channelsBox = LinearLayout(context).apply { orientation = VERTICAL }
        channelsScroll = ScrollView(context).apply {
            isFocusable = false
            addView(channelsBox)
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 0.35f).apply {
                setMargins(0, 0, dp(10), 0)
            }
        }

        val rightPane = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 0.42f)
        }

        previewSlot = FrameLayout(context).apply {
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            isFocusable = true
            isFocusableInTouchMode = true
            setBackgroundColor(Color.BLACK)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 0.62f).apply {
                setMargins(0, 0, 0, dp(10))
            }
            setOnClickListener { setFull(!isFull) }
        }

        nowPlayingText = TextView(context).apply {
            text = "اختر قناة للتشغيل"
            textSize = 15f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(4), dp(4), dp(4), dp(6))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 0.38f)
        }

        rightPane.addView(previewSlot)
        rightPane.addView(nowPlayingText)

        mainRow.addView(leftCol)
        mainRow.addView(channelsScroll)
        mainRow.addView(rightPane)

        val bottomBar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, dp(6), 0, 0)
            }
        }

        hintText = TextView(context).apply {
            text = "اضغط لفترة طويلة على زر موافق لإدارة المفضلة."
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#E2E8F0"))
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(dp(4), 0, dp(12), 0)
            }
        }

        searchBox = TextView(context).apply {
            text = "البحث في البث المباشر"
            setTextColor(Color.parseColor("#334155"))
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
            isFocusable = true
            isFocusableInTouchMode = true
            val bg = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#CBD5E1"))
                setStroke(dp(2), Color.TRANSPARENT)
            }
            background = bg
            setPadding(dp(18), dp(7), dp(18), dp(7))
            setOnFocusChangeListener { _, f ->
                bg.setColor(Color.parseColor(if (f) "#FFFFFF" else "#CBD5E1"))
                bg.setStroke(dp(2), Color.parseColor(if (f) "#FDE047" else "#00000000"))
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
                        text = if (query.isBlank()) "البحث في البث المباشر" else "بحث: $query"
                        renderChannels()
                    }
                    .setNeutralButton("مسح") { _, _ ->
                        query = ""
                        text = "البحث في البث المباشر"
                        renderChannels()
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }

        bottomBar.addView(hintText)
        bottomBar.addView(searchBox)

        addView(mainRow)
        addView(bottomBar)

        renderGroups()
        renderChannels()
        post { channelsBox.getChildAt(0)?.requestFocus() }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isFull && event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP -> {
                    stepChannel(-1); return true
                }
                KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                    stepChannel(1); return true
                }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    setFull(false); return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun stepChannel(delta: Int) {
        if (currentList.isEmpty()) return
        currentIndex = (currentIndex + delta + currentList.size) % currentList.size
        val next = currentList[currentIndex]
        lastUrl = next.url
        nowPlayingText.text = next.name
        updateGroupHeader()
        onSelectChannel(next)
    }

      fun setFull(full: Boolean) {
        isFull = full
        if (full) setPadding(0, 0, 0, 0) else setPadding(dp(14), dp(12), dp(14), dp(10))
        val mainRow = getChildAt(0) as? LinearLayout
        val leftCol = mainRow?.getChildAt(0)
        val rightPane = mainRow?.getChildAt(2)
        leftCol?.visibility = if (full) GONE else VISIBLE
        channelsScroll.visibility = if (full) GONE else VISIBLE
        nowPlayingText.visibility = if (full) GONE else VISIBLE
        hintText.visibility = if (full) GONE else VISIBLE
        searchBox.visibility = if (full) GONE else VISIBLE
        (rightPane?.layoutParams as? LayoutParams)?.apply {
            width = if (full) LayoutParams.MATCH_PARENT else 0
            weight = if (full) 1f else 0.42f
        }
        (previewSlot.layoutParams as? LayoutParams)?.apply {
            height = if (full) LayoutParams.MATCH_PARENT else 0
            weight = if (full) 1f else 0.62f
            setMargins(0, 0, 0, if (full) 0 else dp(10))
        }
        rightPane?.requestLayout()
        previewSlot.requestLayout()
        if (full) {
            post { previewSlot.requestFocus() }
        } else {
            renderChannels()
            post {
                val target = channelsBox.getChildAt(currentIndex)
                target?.requestFocus()
                channelsScroll.smoothScrollTo(0, target?.top ?: 0)
            }
        }
    }
  

    fun handleBack(): Boolean {
        if (isFull) {
            setFull(false)
            return true
        }
        return false
    }

    private fun updateGroupHeader() {
        val total = currentList.size
        val pos = if (total > 0) (currentIndex + 1).coerceIn(1, total) else 0
        groupHeaderText.text = "$selectedGroup ($pos / $total)"
    }

    private fun renderGroups() {
        groupsBox.removeAllViews()
        val rawGroups = channels.map { it.group }.distinct()
            .sortedByDescending { it.contains(Regex("[\u0600-\u06FF]")) }
        val groups = listOf("المفضلة", "الكل") + rawGroups
        groups.forEach { grp ->
            val active = grp == selectedGroup
            groupsBox.addView(groupRowItem(grp, active) {
                selectedGroup = grp
                currentIndex = 0
                renderGroups()
                renderChannels()
                post { channelsBox.getChildAt(0)?.requestFocus() }
            })
        }
    }

    private fun renderChannels() {
        channelsBox.removeAllViews()
        currentList = channels.filter {
            val matchGroup = when (selectedGroup) {
                "الكل" -> true
                "المفضلة" -> favUrls.contains(it.url)
                else -> it.group == selectedGroup
            }
            matchGroup && (query.isBlank() || it.name.contains(query, ignoreCase = true))
        }.take(400)

        updateGroupHeader()

        currentList.forEachIndexed { index, item ->
            val selected = item.url == lastUrl
            if (selected) currentIndex = index
            val globalNum = channels.indexOf(item).let { if (it >= 0) it + 1 else index + 1 }
            channelsBox.addView(channelRowItem(globalNum, item, {
                currentIndex = index
                updateGroupHeader()
                if (item.url == lastUrl) {
                    setFull(true)
                } else {
                    lastUrl = item.url
                    nowPlayingText.text = item.name
                    onSelectChannel(item)
                }
            }, {
                if (favUrls.contains(item.url)) {
                    favUrls.remove(item.url)
                    Toast.makeText(context, "تمت الإزالة من المفضلة", Toast.LENGTH_SHORT).show()
                } else {
                    favUrls.add(item.url)
                    Toast.makeText(context, "تمت الإضافة إلى المفضلة ⭐", Toast.LENGTH_SHORT).show()
                }
                prefs.edit().putStringSet("live_favs", favUrls.toSet()).apply()
                if (selectedGroup == "المفضلة") renderChannels()
            }))
        }
    }

    private fun groupRowItem(label: String, active: Boolean, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
            textSize = 12f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isFocusableInTouchMode = true
            val bg = GradientDrawable().apply {
                setColor(Color.parseColor(if (active) "#232F46" else "#101622"))
                setStroke(dp(1), Color.parseColor(if (active) "#60A5FA" else "#1E293B"))
            }
            background = bg
            setPadding(dp(10), dp(9), dp(10), dp(9))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(2))
            }
            setOnFocusChangeListener { _, hasFocus ->
                bg.setColor(Color.parseColor(if (hasFocus) "#2B4C8C" else if (active) "#243B6B" else "#121E36"))
                bg.setStroke(dp(2), Color.parseColor(if (hasFocus) "#FFFFFF" else if (active) "#60A5FA" else "#1E293B"))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun channelRowItem(num: Int, item: ChannelItem, onClick: () -> Unit, onLongClick: () -> Unit): LinearLayout {
        return LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            isFocusableInTouchMode = true
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(2))
            }

            val numBox = TextView(context).apply {
                text = num.toString()
                textSize = 11.5f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#131B2B"))
                setPadding(dp(4), dp(9), dp(4), dp(9))
                layoutParams = LayoutParams(dp(46), LayoutParams.WRAP_CONTENT)
            }

            val contentBox = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.parseColor("#192338"))
                setPadding(dp(8), dp(6), dp(8), dp(6))
                layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
            }

            val logoImg = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LayoutParams(dp(24), dp(20)).apply {
                    setMargins(0, 0, dp(8), 0)
                }
            }
            if (item.logo.isNotBlank()) PosterLoader.load(item.logo, logoImg) {}

            val nameText = TextView(context).apply {
                text = item.name
                textSize = 12f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            }

            contentBox.addView(logoImg)
            contentBox.addView(nameText)

            addView(numBox)
            addView(contentBox)

            setOnFocusChangeListener { _, f ->
                if (f) {
                    numBox.setBackgroundColor(Color.parseColor("#FDE047"))
                    numBox.setTextColor(Color.parseColor("#0F172A"))
                    contentBox.setBackgroundColor(Color.parseColor("#7DD3FC"))
                    nameText.setTextColor(Color.parseColor("#0F172A"))
                } else {
                    numBox.setBackgroundColor(Color.parseColor("#162544"))
                    numBox.setTextColor(Color.WHITE)
                    contentBox.setBackgroundColor(Color.parseColor("#1B2D52"))
                    nameText.setTextColor(Color.WHITE)
                }
            }
            setOnClickListener { onClick() }
            setOnLongClickListener { onLongClick(); true }
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
