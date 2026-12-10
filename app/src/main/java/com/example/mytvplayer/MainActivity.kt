package com.example.mytvplayer

import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.UUID

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        val (deviceId, deviceKey) = loadOrCreateDeviceIdentity()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#1D1711"),
                    Color.parseColor("#0E1015"),
                    Color.parseColor("#0A0B0E")
                )
            )
            setPadding(dp(22), dp(16), dp(22), dp(14))
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val brand = TextView(this).apply {
            text = "EMAD TV"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C469"))
        }
        topBar.addView(brand)

        topBar.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        })

        listOf("Add Playlist", "Change Server", "الإعدادات").forEach { label ->
            topBar.addView(topPill(label))
        }
        root.addView(topBar)

        val cardsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply {
                setMargins(0, dp(16), 0, dp(14))
            }
        }

        val sections = listOf(
            Triple("البث المباشر", "قنوات مباشرة", "#6D471B"),
            Triple("الأفلام", "مكتبة الأفلام", "#4C3720"),
            Triple("المسلسلات", "حلقات ومواسم", "#3E3024"),
            Triple("متابعة", "استكمال المشاهدة", "#2F2A26")
        )

        sections.forEach { (title, sub, topTint) ->
            cardsRow.addView(mainCard(title, sub, topTint))
        }
        root.addView(cardsRow)

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#16181F"))
                setStroke(dp(1), Color.parseColor("#2A2E39"))
            }
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }

        val status = TextView(this).apply {
            text = "جاهز لإضافة قائمة"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5C469"))
            setPadding(dp(12), 0, 0, 0)
        }
        bottomBar.addView(status)

        val idText = TextView(this).apply {
            text = "\u200EID: $deviceId  •  Key: $deviceKey"
            textSize = 13f
            gravity = Gravity.END
            setTextColor(Color.parseColor("#D4D7DF"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        bottomBar.addView(idText)

        root.addView(bottomBar)
        setContentView(root)
    }

    private fun topPill(label: String): TextView = TextView(this).apply {
        text = label
        textSize = 13f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.WHITE)
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        background = pillBg()
        setPadding(dp(14), dp(8), dp(14), dp(8))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(dp(8), 0, 0, 0)
        }
        setOnClickListener {
            Toast.makeText(this@MainActivity, label, Toast.LENGTH_SHORT).show()
        }
    }

    private fun mainCard(title: String, subtitle: String, topTint: String): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            background = cardBg(topTint)
            setPadding(dp(12), dp(16), dp(12), dp(18))
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                1f
            ).apply {
                setMargins(dp(7), dp(6), dp(7), dp(6))
            }

            addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 17f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })

            addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 12f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(Color.parseColor("#D6C7B2"))
                setPadding(0, dp(6), 0, 0)
            })

            setOnClickListener {
                Toast.makeText(this@MainActivity, title, Toast.LENGTH_SHORT).show()
            }
        }

    private fun cardBg(topTint: String): StateListDrawable {
        val focused = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#9A6526"), Color.parseColor("#2A2118"))
        ).apply {
            cornerRadius = dp(20).toFloat()
            setStroke(dp(3), Color.parseColor("#F5C469"))
        }
        val normal = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor(topTint), Color.parseColor("#181A20"))
        ).apply {
            cornerRadius = dp(20).toFloat()
            setStroke(dp(1), Color.parseColor("#3B352E"))
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), focused)
            addState(intArrayOf(), normal)
        }
    }

    private fun pillBg(): StateListDrawable {
        val focused = GradientDrawable().apply {
            cornerRadius = dp(999).toFloat()
            setColor(Color.parseColor("#8A5A22"))
            setStroke(dp(2), Color.parseColor("#F5C469"))
        }
        val normal = GradientDrawable().apply {
            cornerRadius = dp(999).toFloat()
            setColor(Color.parseColor("#22252E"))
            setStroke(dp(1), Color.parseColor("#3B404E"))
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), focused)
            addState(intArrayOf(), normal)
        }
    }

    private fun loadOrCreateDeviceIdentity(): Pair<String, String> {
        val prefs = getSharedPreferences("emad_player", Context.MODE_PRIVATE)
        val id = prefs.getString("device_id", null)
            ?: UUID.randomUUID().toString().replace("-", "").take(12).uppercase().also {
                prefs.edit().putString("device_id", it).apply()
            }
        val key = prefs.getString("device_key", null)
            ?: UUID.randomUUID().toString().replace("-", "").take(6).uppercase().also {
                prefs.edit().putString("device_key", it).apply()
            }
        return id to key
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
