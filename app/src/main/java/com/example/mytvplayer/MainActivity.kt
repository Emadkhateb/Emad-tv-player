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

                statusView = TextView(this).apply {
            text = "جاهز"
        }
            homeView = buildHome(prefs)
     
            RemoteActivation.sync(this) { remoteUrl ->
            if (remoteUrl != prefs.getString("m3u_url", "")) {
                prefs.edit().putString("m3u_url", remoteUrl).apply()
                runOnUiThread { loadM3u(remoteUrl) }
            }
        }
   

                  val resId = androidx.media3.ui.R.layout.exo_player_view
        val parser = resources.getXml(resId)
        var attrs: android.util.AttributeSet? = null
        try {
            while (parser.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG) {
                    attrs = android.util.Xml.asAttributeSet(parser)
                    break
                }
            }
        } catch (_: Exception) {}
        playerView = (if (attrs != null) PlayerView(this, attrs) else PlayerView(this)).apply {
            setShutterBackgroundColor(Color.TRANSPARENT)
            setKeepContentOnPlayerReset(true)
        }
      

                       playerView.setShowSubtitleButton(true)
        playerView.resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
        playerView.post {
            val center = playerView.findViewById<android.view.View>(androidx.media3.ui.R.id.exo_center_controls)
            if (center != null) {
                center.layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
                center.scaleX = 0.65f
                center.scaleY = 0.65f
                val lp = center.layoutParams as? FrameLayout.LayoutParams
                if (lp != null) {
                    lp.gravity = android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL
                    lp.bottomMargin = 4
                    center.layoutParams = lp
                }
            }
            val bottomBar = playerView.findViewById<android.view.View>(androidx.media3.ui.R.id.exo_bottom_bar)
            if (bottomBar != null) {
                bottomBar.layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
                val blp = bottomBar.layoutParams as? FrameLayout.LayoutParams
                if (blp != null) {
                    blp.bottomMargin = 10
                    bottomBar.layoutParams = blp
                }
            }
            val progress = playerView.findViewById<android.view.View>(androidx.media3.ui.R.id.exo_progress)
            if (progress != null) {
                val plp = progress.layoutParams as? FrameLayout.LayoutParams
                if (plp != null) {
                    plp.bottomMargin = 58
                    progress.layoutParams = plp
                }
            }
        }
 
    

        fullPlayerBox = FrameLayout(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            visibility = View.GONE
                        fun trackBtn(label: String, trackType: Int) = TextView(this@MainActivity).apply {
                text = label
                textSize = 13f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#99000000"))
                isFocusable = true
                isClickable = true
                setPadding(22, 12, 22, 12)
                setOnClickListener { PlayerExtras.pickTracks(this@MainActivity, player, trackType, label) }
            }
                    val tracksBar = android.widget.LinearLayout(this@MainActivity).apply {
                visibility = View.GONE
                addView(trackBtn("الترجمة", androidx.media3.common.C.TRACK_TYPE_TEXT))
                addView(trackBtn("الصوت", androidx.media3.common.C.TRACK_TYPE_AUDIO))
            }
                      addView(
                tracksBar,
                FrameLayout.LayoutParams(-2, -2, android.view.Gravity.BOTTOM or android.view.Gravity.END).apply {
                    setMargins(20, 20, 20, 175)
                }
            )
  
            playerView.setControllerVisibilityListener(
                androidx.media3.ui.PlayerView.ControllerVisibilityListener { v ->
                    tracksBar.visibility = v
                }
            )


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
        PlayerExtras.recordRecent(this, item)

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

                val modeKey = if (isVodItem(item)) "vod_player_mode" else "player_mode"
        val mode = getSharedPreferences("emad_player", Context.MODE_PRIVATE).getString(modeKey, "media3")

        if (mode == "external") {
            openExternalPlayer(item)
            return
        }
   
               detachPlayerView()
        playerView.useController = isVodItem(item)
                playerView.setKeepContentOnPlayerReset(true)

        slot.addView(
            playerView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        if (player == null) {
            val alloc = androidx.media3.exoplayer.upstream.DefaultAllocator(true, 65536)
            val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
                .setAllocator(alloc)
                .setBufferDurationsMs(15000, 60000, 500, 1500)
                .setTargetBufferBytes(128 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
            val httpFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(8000)
                .setReadTimeoutMs(10000)
                .setUserAgent("Mozilla/5.0")
            val mediaFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(this)
                .setDataSourceFactory(httpFactory)
            val exo = ExoPlayer.Builder(this)
                .setLoadControl(loadControl)
                .setMediaSourceFactory(mediaFactory)
                .build()
            exo.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    val cur = currentItem
                    if (cur != null && !isVodItem(cur)) {
                        exo.prepare()
                        exo.playWhenReady = true
                    } else {
                        val msg = "Error: ${error.errorCodeName}"
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            })
            playerView.player = exo
            player = exo
        }
        player?.apply {
        
            clearMediaItems()
            setMediaItem(MediaItem.fromUri(item.url))
            if (isVodItem(item)) {
                val resumeMs = loadPlaybackPosition(item)
                if (resumeMs > 0L) seekTo(resumeMs)
            }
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
    private fun buildHome(prefs: android.content.SharedPreferences): LinearLayout =
        HomeDashboard.build(
            context = this,
            statusView = statusView,
            channels = channels,
            onOpenLive = { _ -> openLiveScreen() },
            onOpenVod = { title, isSeries, _ -> openVodScreen(title, isSeries) },
            onPlayItem = { item -> playFull(item) },
                        onOpenRecent = { showRecent() },

 
                        onSettings = { SettingsOverlay.show(this, prefs) { url -> loadM3u(url) } }

        )

    private fun rebuildHome() {
        val prefs = getSharedPreferences("emad_player", Context.MODE_PRIVATE)
        (statusView.parent as? android.view.ViewGroup)?.removeView(statusView)
        val fresh = buildHome(prefs)
        val idx = container.indexOfChild(homeView)
        val vis = homeView.visibility
        if (idx >= 0) container.removeViewAt(idx)
        fresh.visibility = vis
        homeView = fresh
        container.addView(homeView, if (idx >= 0) idx else 0)
    }

    private fun loadM3u(url: String) {
        statusView.text = "جاري التحميل..."
        thread {
            try {
                    val fixedUrl = url.replace("type=m3u&", "type=m3u_plus&", ignoreCase = true)
                                val conn = (URL(fixedUrl).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 20000
                    readTimeout = 60000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "IPTVSmartersPro")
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
                                        rebuildHome()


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
                    if (series.size < 4000) series.add(item)
                u.contains("/movie/") || g.contains("movie") || g.contains("vod") || g.contains("أفلام") || g.contains("افلام") ->
                    if (movies.size < 4000) movies.add(item)
                else ->
                    if (live.size < 4000) live.add(item)
            }
            if (live.size >= 4000 && movies.size >= 4000 && series.size >= 4000) break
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

    

