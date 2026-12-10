package com.example.mytvplayer

import android.app.AlertDialog
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.concurrent.thread

data class ChannelItem(
    val name: String,
    val group: String,
    val url: String
)

class MainActivity : AppCompatActivity() {
    companion object {
        private const val BG_TOP = "#0B1628"
        private const val BG_MID = "#09101D"
        private const val BG_BOT = "#060911"
        private const val ACCENT = "#38BDF8"
        private const val CARD_TOP = "#1D4E89"
        private const val CARD_FOCUS_TOP = "#0284C7"
        private const val CARD_BOT = "#121B2B"
        private const val PANEL_BG = "#CC0D1524"
    }

    private lateinit var statusView: TextView
    private var channels: List<ChannelItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        val (deviceId, deviceKey) = loadOrCreateDeviceIdentity()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor(BG_TOP),
                    Color.parseColor(BG_MID),
                    Color.parseColor(BG_BOT)
                )
            )
            setPadding(dp(20), dp(14), dp(20), dp(14))
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val logo = TextView(this).apply {
            text = "EMAD"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(ACCENT))
            setPadding(dp(8), dp(4), dp(14), dp(4))
        }
        topBar.addView(logo)

        topBar.addView(topPill("Add Playlist") { showAddPlaylistDialog() })
        topBar.addView(topPill("Change Server") {
            val saved = loadSavedPlaylistUrl()
            if (saved.isBlank()) showAddPlaylistDialog() else fetchPlaylist(saved)
        })
        topBar.addView(topPill("الإعدادات") {
            Toast.makeText(this, "القنوات المحمّلة: ${channels.size}", Toast.LENGTH_SHORT).show()
        })

        topBar.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        })

        topBar.addView(circleBadge("TV") {
            Toast.makeText(this, "وضع الشاشة", Toast.LENGTH_SHORT).show()
        })
        topBar.addView(circleBadge("●") {
            Toast.makeText(this, "الحساب المحلي", Toast.LENGTH_SHORT).show()
        })
        root.addView(topBar)

        val cardsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply {
                setMargins(0, dp(14), 0, dp(14))
            }
        }

        val sections = listOf(
            "البث المباشر" to "tv",
            "الأفلام" to "movie",
            "المسلسلات" to "reel",
            "متابعة" to "replay"
        )
        sections.forEach { (title, iconType) ->
            cardsRow.addView(mainCard(title, iconType) {
                showChannelsDialog(title)
            })
        }
        root.addView(cardsRow)

        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val deviceBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = bottomPanelBg()
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                setMargins(0, 0, dp(12), 0)
            }
        }
        deviceBox.addView(infoLine("معرّف الجهاز: $deviceId", Color.WHITE))
        deviceBox.addView(infoLine("مفتاح الجهاز: $deviceKey", Color.WHITE))
        deviceBox.addView(infoLine("النسخة: الخاصة بك", Color.parseColor(ACCENT)))
        bottomRow.addView(deviceBox)

        val clockBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = bottomPanelBg()
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                setMargins(dp(12), 0, 0, 0)
            }
        }

        val now = Date()
        val timeText = SimpleDateFormat("HH:mm", Locale.US).format(now)
        val dateText = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar")).format(now)

        clockBox.addView(infoLine("EMAD TV Player", Color.WHITE, bold = true))
        clockBox.addView(infoLine("$dateText  •  $timeText", Color.parseColor("#CBD5E1")))
        statusView = infoLine("جاهز لإضافة M3U", Color.parseColor(ACCENT), bold = true)
        clockBox.addView(statusView)
        bottomRow.addView(clockBox)

        root.addView(bottomRow)
        setContentView(root)

        val savedUrl = loadSavedPlaylistUrl()
        if (savedUrl.isNotBlank()) {
            fetchPlaylist(savedUrl)
        }
    }

    private fun mainCard(title: String, iconType: String, onClick: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            background = cardBg()
            setPadding(dp(10), dp(14), dp(10), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                1f
            ).apply {
                setMargins(dp(7), dp(4), dp(7), dp(4))
            }

            addView(CardIconView(this@MainActivity, iconType).apply {
                layoutParams = LinearLayout.LayoutParams(dp(54), dp(54)).apply {
                    setMargins(0, 0, 0, dp(14))
                }
            })

            addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 16f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })

            setOnClickListener { onClick() }
        }

    private fun topPill(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 12f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        background = pillBg()
        setPadding(dp(12), dp(7), dp(12), dp(7))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(dp(6), 0, 0, 0)
        }
        setOnClickListener { onClick() }
    }

    private fun circleBadge(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 11f
        gravity = Gravity.CENTER
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        background = pillBg()
        layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
            setMargins(dp(6), 0, 0, 0)
        }
        setOnClickListener { onClick() }
    }

    private fun infoLine(text: String, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 12f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.END
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(1), 0, dp(1))
        }

    private fun cardBg(): StateListDrawable {
        val focused = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor(CARD_FOCUS_TOP), Color.parseColor(CARD_BOT))
        ).apply {
            cornerRadius = dp(18).toFloat()
            setStroke(dp(3), Color.parseColor(ACCENT))
        }
        val normal = GradientDrawable(
