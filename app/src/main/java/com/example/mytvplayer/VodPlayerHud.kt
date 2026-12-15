package com.example.mytvplayer

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import java.util.Locale

class VodPlayerHud(
    context: Context,
    private val playerView: PlayerView,
    private val getPlayer: () -> ExoPlayer?
) : FrameLayout(context) {

    private val card: LinearLayout
    private val posterImg: ImageView
    private val resText: TextView
    private val titleText: TextView
    private val timeText: TextView
    private val seekBar: SeekBar
    private val playPauseBtn: TextView
    private var resizeIdx = 0
    private val handler = Handler(Looper.getMainLooper())
    private var isSeeking = false

    private val hideRunnable = Runnable { card.visibility = GONE }
    private val tickRunnable = object : Runnable {
        override fun run() {
            updateProgress()
            handler.postDelayed(this, 500)
        }
    }

    init {
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        isFocusable = true
        isFocusableInTouchMode = true

        card = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#D9070D18"))
            setPadding(dp(18), dp(12), dp(18), dp(12))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
        }

        val leftCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(dp(64), LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, dp(16), 0)
            }
        }

        posterImg = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.parseColor("#1E293B"))
            layoutParams = LinearLayout.LayoutParams(dp(58), dp(82))
        }

        resText = TextView(context).apply {
            text = "1920 x 1080"
            textSize = 9.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#E2E8F0"))
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        }

        leftCol.addView(posterImg)
        leftCol.addView(resText)

        val rightCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        timeText = TextView(context).apply {
            text = "00:00 / 00:00"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { setMargins(0, 0, dp(14), 0) }
        }

        titleText = TextView(context).apply {
            textSize = 14f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }

        headerRow.addView(timeText)
        headerRow.addView(titleText)

        seekBar = SeekBar(context).apply {
            max = 1000
            progressTintList = ColorStateList.valueOf(Color.WHITE)
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            progressBackgroundTintList = ColorStateList.valueOf(Color.parseColor("#66FFFFFF"))
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, dp(2), 0, dp(6))
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val p = getPlayer() ?: return
                        if (p.duration > 0) p.seekTo((p.duration * progress) / 1000L)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) { isSeeking = true }
                override fun onStopTrackingTouch(sb: SeekBar?) { isSeeking = false; showHud() }
            })
        }

        val controlsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val centerGroup = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        val startBtn = circleBtn("|◀", 32, false) {
            getPlayer()?.seekTo(0L)
            showHud()
        }

        val rewBtn = circleBtn("◀◀", 34, false) {
            getPlayer()?.let { it.seekTo((it.currentPosition - 15000L).coerceAtLeast(0L)) }
            showHud()
        }

        playPauseBtn = circleBtn("❚❚", 40, true) {
            getPlayer()?.let {
                if (it.isPlaying) it.pause() else it.play()
                playPauseBtn.text = if (it.isPlaying) "❚❚" else "▶\uFE0E"
            }
            showHud()
        }

        val ffBtn = circleBtn("▶▶", 34, false) {
            getPlayer()?.let { it.seekTo(it.currentPosition + 15000L) }
            showHud()
        }

        val endBtn = circleBtn("▶|", 32, false) {
            getPlayer()?.let { if (it.duration > 10000L) it.seekTo(it.duration - 5000L) }
            showHud()
        }

        centerGroup.addView(startBtn)
        centerGroup.addView(rewBtn)
        centerGroup.addView(playPauseBtn)
        centerGroup.addView(ffBtn)
        centerGroup.addView(endBtn)

        val toolsGroup = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val audioBtn = circleBtn("A", 30, false) {
                   getPlayer()?.let { PlayerExtras.pickTracks(context, it, C.TRACK_TYPE_AUDIO, "الصوت") }
            showHud()
        }

        val ccBtn = circleBtn("CC", 30, false) {
                   getPlayer()?.let { PlayerExtras.pickTracks(context, it, C.TRACK_TYPE_TEXT, "الترجمة") }
            showHud()
        }

        val aspectBtn = circleBtn("⛶\uFE0E", 30, false) {
            resizeIdx = (resizeIdx + 1) % 3
            playerView.resizeMode = when (resizeIdx) {
                0 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                else -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            }
            showHud()
        }

        val backBtn = circleBtn("↩\uFE0E", 30, false) {
            (context as? Activity)?.onBackPressed()
        }

        toolsGroup.addView(audioBtn)
        toolsGroup.addView(ccBtn)
        toolsGroup.addView(aspectBtn)
        toolsGroup.addView(backBtn)

        controlsRow.addView(centerGroup)
        controlsRow.addView(toolsGroup)

        rightCol.addView(headerRow)
        rightCol.addView(seekBar)
        rightCol.addView(controlsRow)

        card.addView(leftCol)
        card.addView(rightCol)
        addView(card)
    }

    fun bind(item: ChannelItem) {
        titleText.text = item.name
        posterImg.setImageDrawable(null)
        if (item.logo.isNotBlank()) PosterLoader.load(item.logo, posterImg) {}
        playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
        resizeIdx = 0
        showHud()
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
    }

    fun showHud() {
        card.visibility = VISIBLE
        playPauseBtn.text = if (getPlayer()?.isPlaying == true) "❚❚" else "▶\uFE0E"
        handler.removeCallbacks(hideRunnable)
        handler.postDelayed(hideRunnable, 5000)
        if (card.findFocus() == null) playPauseBtn.requestFocus()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (card.visibility != VISIBLE && event.keyCode != KeyEvent.KEYCODE_BACK) {
                showHud()
                return true
            }
            showHud()
        }
        return super.dispatchKeyEvent(event)
    }

    private fun updateProgress() {
        val p = getPlayer() ?: return
        val vs = p.videoSize
        if (vs.width > 0 && vs.height > 0) resText.text = "${vs.width} x ${vs.height}"
        val dur = p.duration
        val pos = p.currentPosition
        if (dur > 0) {
            if (!isSeeking) seekBar.progress = ((pos * 1000L) / dur).toInt().coerceIn(0, 1000)
            timeText.text = "${fmt(pos)} / ${fmt(dur)}"
        }
    }

    private fun fmt(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    private fun circleBtn(label: String, sizeDp: Int, primary: Boolean, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
            textSize = if (primary) 15f else 11.5f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
            isFocusable = true
            isFocusableInTouchMode = true
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
                setStroke(dp(3), Color.TRANSPARENT)
            }
            background = bg
            layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)).apply {
                setMargins(dp(6), 0, dp(6), 0)
            }
            setOnFocusChangeListener { _, f ->
                bg.setStroke(dp(3), if (f) Color.parseColor("#F5C451") else Color.TRANSPARENT)
                scaleX = if (f) 1.12f else 1f
                scaleY = if (f) 1.12f else 1f
            }
            setOnClickListener { onClick() }
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
