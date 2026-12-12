package com.example.mytvplayer

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

class VlcPlayerActivity : Activity() {
    private lateinit var libVlc: LibVLC
    private lateinit var player: MediaPlayer
    private lateinit var controls: LinearLayout
    private lateinit var seek: SeekBar
    private lateinit var timeTxt: TextView
    private lateinit var playBtn: TextView
    private val ui = Handler(Looper.getMainLooper())
    private var dragging = false

    private val tick = object : Runnable {
        override fun run() {
            val len = player.length
            val cur = player.time
            if (len > 0 && !dragging) {
                seek.max = (len / 1000L).toInt()
                seek.progress = (cur / 1000L).toInt()
                timeTxt.text = "${fmt(cur)} / ${fmt(len)}"
            }
            ui.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("url").orEmpty()
        if (url.isBlank()) {
            finish()
            return
        }

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val video = VLCVideoLayout(this)
        root.addView(video, FrameLayout.LayoutParams(-1, -1))

        fun btn(label: String, onClick: () -> Unit) = TextView(this).apply {
            text = label
            textSize = 13.5f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#B318181B"))
            isFocusable = true
            isClickable = true
            setPadding(22, 12, 22, 12)
            setOnClickListener { onClick() }
        }

        playBtn = btn("إيقاف") { togglePlay() }
        timeTxt = TextView(this).apply {
            text = "00:00 / 00:00"
            textSize = 12f
            setTextColor(Color.WHITE)
        }
        seek = SeekBar(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) timeTxt.text = "${fmt(p * 1000L)} / ${fmt(player.length)}"
                }
                override fun onStartTrackingTouch(s: SeekBar?) { dragging = true }
                override fun onStopTrackingTouch(s: SeekBar?) {
                    dragging = false
                    player.time = (s?.progress ?: 0) * 1000L
                }
            })
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(btn("-15ث") { jump(-15000L) })
            addView(playBtn)
            addView(btn("+15ث") { jump(15000L) })
            addView(btn("الترجمة") { pickSubtitle() })
            addView(btn("رجوع") { finish() })
        }

        controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#B3000000"))
            setPadding(20, 14, 20, 18)
            addView(timeTxt)
            addView(seek)
            addView(row)
        }
        root.addView(controls, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        video.setOnClickListener {
            controls.visibility = if (controls.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        setContentView(root)

        libVlc = LibVLC(this, arrayListOf("--network-caching=2500", "--http-reconnect"))
        player = MediaPlayer(libVlc)
        player.setEventListener { ev ->
            if (ev.type == MediaPlayer.Event.EncounteredError) {
                runOnUiThread { Toast.makeText(this, "تعذّر تشغيل الرابط", Toast.LENGTH_LONG).show() }
            }
        }
        player.attachViews(video, null, true, false)
        Media(libVlc, Uri.parse(url)).apply {
            addOption(":http-user-agent=IPTVSmartersPlayer")
            player.media = this
            release()
        }
        player.play()
        ui.post(tick)
    }

    private fun togglePlay() {
        if (player.isPlaying) {
            player.pause()
            playBtn.text = "تشغيل"
        } else {
            player.play()
            playBtn.text = "إيقاف"
        }
    }

    private fun jump(deltaMs: Long) {
        val len = player.length
        if (len <= 0) return
        player.time = (player.time + deltaMs).coerceIn(0L, len)
    }

    private fun fmt(ms: Long): String {
        val total = (ms / 1000L).coerceAtLeast(0L)
        val h = total / 3600L
        val m = (total % 3600L) / 60L
        val s = total % 60L
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    private fun pickSubtitle() {
        val tracks = player.spuTracks ?: emptyArray()
        val labels = tracks.map { it.name.ifBlank { "مسار ${it.id}" } } + "إيقاف الترجمة"
        AlertDialog.Builder(this)
            .setTitle("الترجمة")
            .setItems(labels.toTypedArray()) { _, which ->
                player.spuTrack = if (which == tracks.size) -1 else tracks[which].id
            }
            .setNegativeButton("إغلاق", null)
            .show()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        controls.visibility = View.VISIBLE
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_RIGHT -> { jump(15000L); true }
            KeyEvent.KEYCODE_DPAD_LEFT -> { jump(-15000L); true }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { togglePlay(); true }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onStop() {
        super.onStop()
        ui.removeCallbacks(tick)
        player.stop()
        player.detachViews()
    }

    override fun onDestroy() {
        super.onDestroy()
        player.release()
        libVlc.release()
    }
}
