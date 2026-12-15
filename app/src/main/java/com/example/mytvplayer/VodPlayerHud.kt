package com.example.mytvplayer

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.Drawable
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
    private val titleText: TextView
    private val timeText: TextView
    private val seekBar: SeekBar
    private val playPauseBtn: FrameLayout
    private var playIconKind = "pause"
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
            gravity = Gravity.BOTTOM
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(
                    Color.parseColor("#E606090F"),
                    Color.parseColor("#B306090F"),
                    Color.parseColor("#4D06090F"),
                    Color.TRANSPARENT
                )
            )
            setPadding(dp(22), dp(28), dp(22), dp(14))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
        }

        posterImg = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.parseColor("#1E293B"))
            layoutParams = LinearLayout.LayoutParams(dp(68), dp(96)).apply {
                setMargins(0, 0, dp(16), 0)
            }
        }

        val rightCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        titleText = TextView(context).apply {
            textSize = 14f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(4), 0, 0, dp(2))
            }
        }

        val seekRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, dp(8))
            }
        }

        seekBar = SeekBar(context).apply {
            max = 1000
            progressTintList = ColorStateList.valueOf(Color.WHITE)
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            progressBackgroundTintList = ColorStateList.valueOf(Color.parseColor("#55FFFFFF"))
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, 0, dp(10), 0)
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

        timeText = TextView(context).apply {
            text = "0:00/-0:00"
            textSize = 10.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#E2E8F0"))
        }

        seekRow.addView(seekBar)
        seekRow.addView(timeText)

        val controlsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val centerGroup = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        val startBtn = iconCircleBtn("start", 28, false) {
            getPlayer()?.seekTo(0L)
            showHud()
        }

        val rewBtn = iconCircleBtn("rew", 32, false) {
            getPlayer()?.let { it.seekTo((it.currentPosition - 15000L).coerceAtLeast(0L)) }
            showHud()
        }

        playPauseBtn = iconCircleBtn("play_state", 44, true) {
            getPlayer()?.let {
                if (it.isPlaying) it.pause() else it.play()
                playIconKind = if (it.isPlaying) "pause" else "play"
                playPauseBtn.getChildAt(0).invalidate()
            }
            showHud()
        }

        val ffBtn = iconCircleBtn("ff", 32, false) {
            getPlayer()?.let { it.seekTo(it.currentPosition + 15000L) }
            showHud()
        }

        val endBtn = iconCircleBtn("end", 28, false) {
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

        val audioBtn = textCircleBtn("A", 26) {
            getPlayer()?.let { PlayerExtras.pickTracks(context, it, C.TRACK_TYPE_AUDIO, "الصوت") }
            showHud()
        }

        val ccBtn = textCircleBtn("CC", 26) {
            getPlayer()?.let { PlayerExtras.pickTracks(context, it, C.TRACK_TYPE_TEXT, "الترجمة") }
            showHud()
        }

        val aspectBtn = iconCircleBtn("aspect", 26, false) {
            resizeIdx = (resizeIdx + 1) % 3
            playerView.resizeMode = when (resizeIdx) {
                0 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                else -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            }
            showHud()
        }

        val backBtn = iconCircleBtn("back", 26, false) {
            (context as? Activity)?.onBackPressed()
        }

        toolsGroup.addView(audioBtn)
        toolsGroup.addView(ccBtn)
        toolsGroup.addView(aspectBtn)
        toolsGroup.addView(backBtn)

        controlsRow.addView(centerGroup)
        controlsRow.addView(toolsGroup)

        rightCol.addView(titleText)
        rightCol.addView(seekRow)
        rightCol.addView(controlsRow)

        card.addView(posterImg)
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
        playIconKind = if (getPlayer()?.isPlaying == true) "pause" else "play"
        playPauseBtn.getChildAt(0).invalidate()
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
        val dur = p.duration
        val pos = p.currentPosition
        if (dur > 0) {
            if (!isSeeking) seekBar.progress = ((pos * 1000L) / dur).toInt().coerceIn(0, 1000)
            val rem = (dur - pos).coerceAtLeast(0L)
            timeText.text = "${fmt(pos)}/-${fmt(rem)}"
        }
    }

    private fun fmt(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%d:%02d", m, s)
    }

    private fun hudIcon(kind: String, isPrimary: Boolean): Drawable = object : Drawable() {
        private val darkBlue = Color.parseColor("#1E3A8A")
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkBlue
            style = Paint.Style.FILL
        }
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkBlue
            style = Paint.Style.STROKE
            strokeWidth = dp(2).toFloat()
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        override fun draw(c: Canvas) {
            val w = bounds.width().toFloat()
            val h = bounds.height().toFloat()
            val actual = if (kind == "play_state") playIconKind else kind
            when (actual) {
                "play" -> {
                    val p = Path().apply {
                        moveTo(w * .36f, h * .28f)
                        lineTo(w * .74f, h * .50f)
                        lineTo(w * .36f, h * .72f)
                        close()
                    }
                    c.drawPath(p, fill)
                }
                "pause" -> {
                    c.drawRect(w * .34f, h * .28f, w * .45f, h * .72f, fill)
                    c.drawRect(w * .55f, h * .28f, w * .66f, h * .72f, fill)
                }
                "start" -> {
                    c.drawRect(w * .28f, h * .30f, w * .35f, h * .70f, fill)
                    val p = Path().apply {
                        moveTo(w * .70f, h * .30f)
                        lineTo(w * .40f, h * .50f)
                        lineTo(w * .70f, h * .70f)
                        close()
                    }
                    c.drawPath(p, fill)
                }
                "end" -> {
                    c.drawRect(w * .65f, h * .30f, w * .72f, h * .70f, fill)
                    val p = Path().apply {
                        moveTo(w * .30f, h * .30f)
                        lineTo(w * .60f, h * .50f)
                        lineTo(w * .30f, h * .70f)
                        close()
                    }
                    c.drawPath(p, fill)
                }
                "rew" -> {
                    val p1 = Path().apply { moveTo(w * .50f, h * .30f); lineTo(w * .26f, h * .50f); lineTo(w * .50f, h * .70f); close() }
                    val p2 = Path().apply { moveTo(w * .74f, h * .30f); lineTo(w * .50f, h * .50f); lineTo(w * .74f, h * .70f); close() }
                    c.drawPath(p1, fill); c.drawPath(p2, fill)
                }
                "ff" -> {
                    val p1 = Path().apply { moveTo(w * .26f, h * .30f); lineTo(w * .50f, h * .50f); lineTo(w * .26f, h * .70f); close() }
                    val p2 = Path().apply { moveTo(w * .50f, h * .30f); lineTo(w * .74f, h * .50f); lineTo(w * .50f, h * .70f); close() }
                    c.drawPath(p1, fill); c.drawPath(p2, fill)
                }
                "aspect" -> {
                    c.drawArc(RectF(w * .26f, h * .26f, w * .74f, h * .74f), -45f, 270f, false, stroke)
                    val p = Path().apply { moveTo(w * .64f, h * .20f); lineTo(w * .76f, h * .30f); lineTo(w * .62f, h * .36f); close() }
                    c.drawPath(p, fill)
                }
                "back" -> {
                    val p = Path().apply {
                        moveTo(w * .46f, h * .28f)
                        lineTo(w * .24f, h * .50f)
                        lineTo(w * .46f, h * .72f)
                    }
                    c.drawPath(p, stroke)
                    c.drawLine(w * .26f, h * .50f, w * .74f, h * .50f, stroke)
                }
            }
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(cf: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    private fun iconCircleBtn(kind: String, sizeDp: Int, isPrimary: Boolean, onClick: () -> Unit): FrameLayout {
        val isTool = kind == "aspect" || kind == "back"
        return FrameLayout(context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
            descendantFocusability = FOCUS_BLOCK_DESCENDANTS
            val strokePx = dp(if (isPrimary) 3 else 2)
            val normalFill = if (isTool) Color.parseColor("#E2E8F0") else Color.parseColor("#22000000")
            val normalStroke = if (isTool) Color.TRANSPARENT else Color.parseColor("#1E3A8A")
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(normalFill)
                setStroke(strokePx, normalStroke)
            }
            background = bg
            layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)).apply {
                setMargins(dp(if (isTool) 5 else 8), 0, dp(if (isTool) 5 else 8), 0)
            }
            addView(View(context).apply {
                background = hudIcon(kind, isPrimary)
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            })
            setOnFocusChangeListener { _, f ->
                bg.setColor(if (f) Color.parseColor("#4460A5FA") else normalFill)
                bg.setStroke(strokePx, if (f) Color.WHITE else normalStroke)
                scaleX = if (f) 1.12f else 1f
                scaleY = if (f) 1.12f else 1f
            }
            setOnClickListener { onClick() }
        }
    }

    private fun textCircleBtn(label: String, sizeDp: Int, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
            textSize = 9.5f
            gravity = Gravity.CENTER
            includeFontPadding = false
            setPadding(0, 0, 0, 0)
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E3A8A"))
            isFocusable = true
            isFocusableInTouchMode = true
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E2E8F0"))
                setStroke(dp(2), Color.TRANSPARENT)
            }
            background = bg
            layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)).apply {
                setMargins(dp(5), 0, dp(5), 0)
            }
            setOnFocusChangeListener { _, f ->
                bg.setColor(if (f) Color.parseColor("#60A5FA") else Color.parseColor("#E2E8F0"))
                bg.setStroke(dp(2), if (f) Color.WHITE else Color.TRANSPARENT)
                setTextColor(if (f) Color.WHITE else Color.parseColor("#1E3A8A"))
                scaleX = if (f) 1.12f else 1f
                scaleY = if (f) 1.12f else 1f
            }
            setOnClickListener { onClick() }
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
