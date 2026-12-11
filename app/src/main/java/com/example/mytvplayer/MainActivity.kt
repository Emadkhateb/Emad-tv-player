package com.example.mytvplayer

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri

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

data class ChannelItem(
    val name: String,
    val url: String,
    val group: String = "عام",
    val logo: String = ""
)

class MainActivity : AppCompatActivity() {
    private lateinit var statusView: TextView
    private lateinit var container: FrameLayout
    private lateinit var homeView: LinearLayout
    private lateinit var fullPlayerBox: FrameLayout
    private lateinit var playerView: PlayerView
    private var liveScreen: LiveTvScreen? = null
        private var vodScreen: VodScreen? = null

    private var player: ExoPlayer? = null
    private var channels: List<ChannelItem> = emptyList()
    private var currentItem: ChannelItem? = null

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
            val options = arrayOf("Media3 (مدمج)", "مشغّل خارجي (VLC / MX)")
            val current = if (prefs.getString("player_mode", "media3") == "external") 1 else 0
            AlertDialog.Builder(this)
                .setTitle("اختيار المشغّل")
                .setSingleChoiceItems(options, current) { dialog, which ->
                    val mode = if (which == 1) "external" else "media3"
                    prefs.edit().putString("player_mode", mode).apply()
                    Toast.makeText(this, options[which], Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
                .setNegativeButton("إغلاق", null)
                .show()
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
                              when (title) {
                    "البث المباشر" -> openLiveScreen()
                    "الأفلام" -> openVodScreen("الأفلام", false)
                    "المسلسلات" -> openVodScreen("المسلسلات", true)
                                        else -> showRecent()

                }
  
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
                                        vodScreen != null -> closeVodScreen()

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
             savePlaybackPosition()
   
        player?.stop()
        detachPlayerView()
        liveScreen?.let { container.removeView(it) }
        liveScreen = null
        homeView.visibility = View.VISIBLE
    }
    private fun openVodScreen(title: String, isSeries: Boolean) {
        val list = filterForVod(isSeries)
        if (list.isEmpty()) {
            Toast.makeText(this, "لا توجد عناصر في $title", Toast.LENGTH_SHORT).show()
            return
        }
        closeVodScreen()
        val screen = VodScreen(
            context = this,
            screenTitle = title,
            isSeries = isSeries,
            rawItems = list,
            onPlay = { item -> playFull(item) },
            onClose = { closeVodScreen() }
        )
        vodScreen = screen
        homeView.visibility = View.GONE
        container.addView(screen)
    }

    private fun closeVodScreen() {
        vodScreen?.let { container.removeView(it) }
        vodScreen = null
        if (fullPlayerBox.visibility != View.VISIBLE && liveScreen == null) {
            homeView.visibility = View.VISIBLE
        }
    }

    private fun filterForVod(isSeries: Boolean): List<ChannelItem> {
        val seriesRegex = Regex("(?i)S\\d{1,2}[\\s._-]*E\\d{1,3}")
        return channels.filter { item ->
            val u = item.url.lowercase()
            val g = item.group.lowercase()
            if (isSeries) {
                u.contains("/series/") || g.contains("series") || g.contains("مسلسل") || seriesRegex.containsMatchIn(item.name)
            } else {
                u.contains("/movie/") || g.contains("movie") || g.contains("vod") || g.contains("أفلام") || g.contains("افلام")
            }
        }
    }

    private fun playFull(item: ChannelItem) {
        homeView.visibility = View.GONE
                vodScreen?.visibility = View.GONE

        fullPlayerBox.visibility = View.VISIBLE
        playInSlot(item, fullPlayerBox)
    }

        private fun closeFullPlayer() {
                    savePlaybackPosition()

        player?.stop()
        detachPlayerView()
                if (vodScreen != null) {
            vodScreen?.visibility = View.VISIBLE
        } else {
            homeView.visibility = View.VISIBLE
        }

        fullPlayerBox.visibility = View.GONE
    
    }
            private fun isVodItem(item: ChannelItem): Boolean {
        val u = item.url.lowercase()
        val g = item.group.lowercase()
        return u.contains("/movie/") || u.contains("/series/") ||
            g.contains("movie") || g.contains("series") || g.contains("vod") ||
            g.contains("أفلام") || g.contains("افلام") || g.contains("مسلسل")
    }

    private fun savePlaybackPosition() {
        val item = currentItem ?: return
        val pos = player?.currentPosition ?: return
        if (!isVodItem(item) || pos < 15_000L) return
        getSharedPreferences("emad_player", Context.MODE_PRIVATE)
            .edit()
            .putLong("pos_${item.url.hashCode()}", pos)
            .apply()
    }

    private fun loadPlaybackPosition(item: ChannelItem): Long {
        if (!isVodItem(item)) return 0L
        return getSharedPreferences("emad_player", Context.MODE_PRIVATE)
            .getLong("pos_${item.url.hashCode()}", 0L)
    }

    private fun openExternalPlayer(item: ChannelItem) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(item.url), "video/*")
        }
        try {
            startActivity(Intent.createChooser(intent, item.name))
        } catch (_: Exception) {
            Toast.makeText(this, "ثبّت مشغّل فيديو مثل VLC أولاً", Toast.LENGTH_LONG).show()
        }
    }

    private fun playInSlot(item: ChannelItem, slot: FrameLayout) {
                saveRecent(item)
                        savePlaybackPosition()
        currentItem = item

                     val mode = getSharedPreferences("emad_player", Context.MODE_PRIVATE)
            .getString("player_mode", "media3")
        if (mode == "external") {
            openExternalPlayer(item)
            return
        }
   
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
                        val resumeMs = loadPlaybackPosition(item)
            if (resumeMs > 0L) seekTo(resumeMs)

            prepare()
            playWhenReady = true
        }
    }

    private fun detachPlayerView() {
        (playerView.parent as? ViewGroup)?.removeView(playerView)
    }

    override fun onStop() {
        super.onStop()
         savePlaybackPosition()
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
                    val fixedUrl = url.replace("type=m3u&", "type=m3u_plus&", ignoreCase = true)
                val conn = (URL(fixedUrl).openConnection() as HttpURLConnection).apply {
        
                    connectTimeout = 15000
                    readTimeout = 20000
                }
                val list = ArrayList<ChannelItem>()
                var title = ""
                var group = "عام"
                                var logo = ""
                conn.inputStream.bufferedReader(Charsets.UTF_8).forEachLine { raw ->
                    val line = raw.trim()

                          if (line.startsWith("#EXTINF:", true)) {
                        group = readAttr(line, "group-title").ifBlank { "عام" }
                        logo = readAttr(line, "tvg-logo")
                        title = line.substringAfterLast(",", "").trim()
                    } else if (line.startsWith("http", true)) {
                        list.add(ChannelItem(title.ifBlank { "قناة" }, line, group, logo))
                        title = ""
                        group = "عام"
                        logo = ""
                    }
          
                }
                runOnUiThread {
                channels=balancePlaylist(list)

                    statusView.text = "تم تحميل ${channels.size} قناة"
                }
            } catch (e: Exception) {
                runOnUiThread { statusView.text = "فشل: ${e.message}" }
            }
        }
        }
       private fun saveRecent(item: ChannelItem) {
        val prefs = getSharedPreferences("emad_player", Context.MODE_PRIVATE)
        val sep = "\u001F"
        val entry = "${item.name.replace(sep, " ")}$sep${item.url}$sep${item.group.replace(sep, " ")}"
        val old = prefs.getString("recent_items", "").orEmpty()
            .lines()
            .filter { it.isNotBlank() && !it.contains("$sep${item.url}$sep") }
        val updated = (listOf(entry) + old).take(15).joinToString("\n")
        prefs.edit().putString("recent_items", updated).apply()
    }

    private fun loadRecent(): List<ChannelItem> {
        val prefs = getSharedPreferences("emad_player", Context.MODE_PRIVATE)
        val sep = "\u001F"
        return prefs.getString("recent_items", "").orEmpty()
            .lines()
            .mapNotNull { line ->
                val parts = line.split(sep)
                if (parts.size >= 2 && parts[1].isNotBlank()) {
                    ChannelItem(parts[0], parts[1], parts.getOrElse(2) { "عام" })
                } else null
            }
    }
    private fun readAttr(line: String, attr: String): String {
        val marker = attr + "=" + '"'
        val start = line.indexOf(marker, ignoreCase = true)
        if (start == -1) return ""
        val valueStart = start + marker.length
        val end = line.indexOf('"', valueStart)
        return if (end == -1) "" else line.substring(valueStart, end).trim()
    }

    private fun showRecent() {
        val recent = loadRecent()
        if (recent.isEmpty()) {
            Toast.makeText(this, "لم تشغّل شيئاً بعد", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("متابعة (${recent.size})")
            .setItems(recent.map { it.name }.toTypedArray()) { _, i -> playFull(recent[i]) }
            .setNeutralButton("مسح الكل") { _, _ ->
                getSharedPreferences("emad_player", Context.MODE_PRIVATE)
                    .edit()
                    .remove("recent_items")
                    .apply()
                Toast.makeText(this, "تم مسح السجل", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("إغلاق", null)
            .show()
    }
 
    private fun balancePlaylist(all: List<ChannelItem>): List<ChannelItem> {
        val seriesRegex = Regex("(?i)S\\d{1,2}[\\s._-]*E\\d{1,3}")
        val movies = ArrayList<ChannelItem>()
        val series = ArrayList<ChannelItem>()
        val live = ArrayList<ChannelItem>()

        for (item in all) {
            val u = item.url.lowercase()
            val g = item.group.lowercase()
            when {
                u.contains("/series/") || g.contains("series") || g.contains("مسلسل") || seriesRegex.containsMatchIn(item.name) ->
                    if (series.size < 400) series.add(item)
                u.contains("/movie/") || g.contains("movie") || g.contains("vod") || g.contains("أفلام") || g.contains("افلام") ->
                    if (movies.size < 400) movies.add(item)
                else ->
                    if (live.size < 400) live.add(item)
            }
            if (live.size >= 400 && movies.size >= 400 && series.size >= 400) break
        }
        return live + movies + series
    }
    private fun readGroup(line: String): String {
        val marker = "group-title=" + '"'
        val start = line.indexOf(marker, ignoreCase = true)
        if (start == -1) return "عام"
        val valueStart = start + marker.length
        val end = line.indexOf('"', valueStart)
        if (end == -1) return "عام"
        return line.substring(valueStart, end).trim().ifBlank { "عام" }
    }

    private fun showChannels(section: String) {
        if (channels.isEmpty()) {
            Toast.makeText(this, "أضف M3U من Add Playlist", Toast.LENGTH_SHORT).show()
            return
        }
        val shown = channels.take(100)
        AlertDialog.Builder(this)
            .setTitle("$section (${channels.size})")
            .setItems(shown.map { it.name }.toTypedArray()) { _, i -> playFull(shown[i]) }
            .setNegativeButton("إغلاق", null)
            .show()
    }

    private fun pill(text: String, onClick: () -> Unit): TextView = TextView(this).apply {
        this.text = text
        textSize = 12f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        isFocusable = true
        isClickable = true
        background = bg("#162238", "#0284C7", 10)
        setPadding(dp(12), dp(7), dp(12), dp(7))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(dp(6), 0, 0, 0) }
        setOnClickListener { onClick() }
    }

    private fun card(title: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = title
        textSize = 16f
        maxLines = 1
        gravity = Gravity.CENTER
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        isFocusable = true
        isClickable = true
        background = bg("#1D4E89", "#0284C7", 18)
        layoutParams = LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.MATCH_PARENT, 1f
        ).apply { setMargins(dp(7), dp(4), dp(7), dp(4)) }
        setOnClickListener { onClick() }
    }

    private fun bg(normalHex: String, focusHex: String, radiusDp: Int): StateListDrawable {
        val f = GradientDrawable().apply {
            cornerRadius = dp(radiusDp).toFloat()
            setColor(Color.parseColor(focusHex))
            setStroke(dp(2), Color.parseColor("#38BDF8"))
        }
        val n = GradientDrawable().apply {
            cornerRadius = dp(radiusDp).toFloat()
            setColor(Color.parseColor(normalHex))
            setStroke(dp(1), Color.parseColor("#2B4162"))
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), f)
            addState(intArrayOf(), n)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

    

