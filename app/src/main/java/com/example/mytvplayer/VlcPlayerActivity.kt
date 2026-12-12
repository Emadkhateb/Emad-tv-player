package com.example.mytvplayer

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

class VlcPlayerActivity : Activity() {
    private lateinit var libVlc: LibVLC
    private lateinit var player: MediaPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("url").orEmpty()
        if (url.isBlank()) {
            finish()
            return
        }

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val videoLayout = VLCVideoLayout(this)
        root.addView(videoLayout, FrameLayout.LayoutParams(-1, -1))

        val subBtn = TextView(this).apply {
            text = "الترجمة"
            textSize = 13f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#99000000"))
            isFocusable = true
            isClickable = true
            setPadding(24, 14, 24, 14)
            setOnClickListener { pickSubtitle() }
        }
        root.addView(subBtn, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply {
            setMargins(24, 24, 24, 24)
        })
        setContentView(root)

        libVlc = LibVLC(this, arrayListOf("--network-caching=1500"))
        player = MediaPlayer(libVlc)
        player.attachViews(videoLayout, null, true, false)
        Media(libVlc, Uri.parse(url)).apply {
            player.media = this
            release()
        }
        player.play()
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

    override fun onStop() {
        super.onStop()
        player.stop()
        player.detachViews()
    }

    override fun onDestroy() {
        super.onDestroy()
        player.release()
        libVlc.release()
    }
}
