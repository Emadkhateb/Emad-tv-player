package com.example.mytvplayer

import android.app.AlertDialog
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlin.concurrent.thread

data class ChannelItem(val name: String, val url: String, val group: String = "عام")

class MainActivity : AppCompatActivity() {
    private lateinit var statusView: TextView
    private lateinit var container: FrameLayout
    private lateinit var homeView: LinearLayout
    private lateinit var fullPlayerBox: FrameLayout
    private lateinit var playerView: PlayerView
    private var liveScreen: LiveTvScreen? = null
    private var player: ExoPlayer? = null
    private var channels: List<ChannelItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        val prefs = getSharedPreferences("emad_player", Context.MODE_PRIVATE)
        val deviceId = prefs.getString("device_id", null)
            ?: UUID.randomUUID().toString().replace("-", "").take(12).uppercase().also {
                prefs.edit().putString("device_id", it).apply()
            }
        val deviceKey = prefs.getString("device_key", null)
            ?: UUID.randomUUID().toString().replace("-", "").take(6).uppercase().also {
                prefs.edit().putString("device_key", it).apply()
            }

        homeView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#0B1628"), Color.parseColor("#060911"))
            )
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(TextView(this).apply {
            text = "EMAD"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(0, 0, dp(14), 0)
        })
        topBar.addView(pill("Add Playlist") { openUrlDialog(prefs) })
        topBar.addView(pill("Change Server") {
            val saved = prefs.getString("m3u_url", "").orEmpty()
            if (saved.isBlank()) openUrlDialog(prefs) else loadM3u(saved)
        })
        topBar.addView(pill("الإعدادات") {
            Toast.makeText(this, "القنوات: ${channels.size}", Toast.LENGTH_SHORT).show()
        })
        homeView.addView(topBar)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            ).apply { setMargins(0, dp(14), 0, dp(14)) }
        }
        listOf("البث المباشر", "الأفلام", "المسلسلات", "متابعة").forEach { title ->
            row.addView(card(title) {
                if (title == "البث المباشر") openLiveScreen() else showChannels(title)
            })
        }
        homeView.addView(row)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#0D1524"))
                setStroke(dp(1), Color.parseColor("#243654"))
            }
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        statusView = TextView(this).apply {
            text = "جاهز لإضافة M3U"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        bottom.addView(statusView)
        bottom.addView(TextView(this).apply {
            text = "ID: $deviceId  |  Key: $deviceKey"
            textSize = 12f
            setTextColor(Color.WHITE)
        })
        homeView.addView(bottom)

        playerView = PlayerView(this)
        fullPlayerBox = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }

        container = FrameLayout(this).apply {
            addView(homeView)
            addView(fullPlayerBox)
        }
        setContentView(container)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    fullPlayerBox.visibility == View.VISIBLE -> closeFullPlayer()
                    liveScreen != null -> closeLiveScreen()
                    else -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })

        val saved = prefs.getString("m3u_url", "").orEmpty()
        if (saved.isNotBlank()) loadM3u(saved)
    }

    private fun openLiveScreen() {
        if (channels.isEmpty()) {
            Toast.makeText(this, "أضف M3U من Add Playlist", Toast.LENGTH_SHORT).show()
            return
        }
        closeLiveScreen()
        val screen = LiveTvScreen(
            context = this,
            channels = channels,
            onSelectChannel = { item -> playInSlot(item, liveScreen?.previewSlot ?: fullPlayerBox) },
            onClose = { closeLiveScreen() }
        )
        liveScreen = screen
        homeView.visibility = View.GONE
        container.addView(screen)
    }

    private fun closeLiveScreen() {
        player?.stop()
        detachPlayerView()
        liveScreen?.let { container.removeView(it) }
        liveScreen = null
        homeView.visibility = View.VISIBLE
    }

    private fun playFull(item: ChannelItem) {
        homeView.visibility = View.GONE
        fullPlayerBox.visibility = View.VISIBLE
        playInSlot(item, fullPlayerBox)
    }

    private fun closeFullPlayer() {
        player?.stop()
        detachPlayerView()
        fullPlayerBox.visibility = View.GONE
        homeView.visibility = View.VISIBLE
    }

    private fun playInSlot(item: ChannelItem, slot: FrameLayout) {
        detachPlayerView()
        slot.addView(
            playerView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        if (player == null) {
            player = ExoPlayer.Builder(this).build().also { exo ->
                exo.addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        Toast.makeText(
                            this@MainActivity,
                            "تعذر التشغيل: ${error.errorCodeName}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                })
                playerView.player = exo
            }
        }
        player?.apply {
            setMediaItem(MediaItem.fromUri(item.url))
            prepare()
            playWhenReady = true
        }
    }

    private fun detachPlayerView() {
        (playerView.parent as? ViewGroup)?.removeView(playerView)
    }

    override fun onStop() {
        super.onStop()
        player?.release()
        player = null
        playerView.player = null
    }

    private fun openUrlDialog(prefs: android.content.SharedPreferences) {
        val input = EditText(this).apply {
            hint = "https://example.com"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setText(prefs.getString("m3u_url", ""))
            setSingleLine(true)
        }
        AlertDialog.Builder(this)
            .setTitle("إضافة رابط M3U")
            .setView(input)
            .setPositiveButton("حفظ وتحميل") { _, _ ->
                val url = input.text.toString().trim()
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    Toast.makeText(this, "ابدأ الرابط بـ http:// أو https://", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                prefs.edit().putString("m3u_url", url).apply()
                loadM3u(url)
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun loadM3u(url: String) {
        statusView.text = "جاري التحميل..."
        thread {
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 20000
                }
                val list = ArrayList<ChannelItem>()
                var title = ""
                var group = "عام"
                conn.inputStream.bufferedReader(Charsets.UTF_8).forEachLine { raw ->
                    val line = raw.trim()
                    if (line.startsWith("#EXTINF:", true)) {
