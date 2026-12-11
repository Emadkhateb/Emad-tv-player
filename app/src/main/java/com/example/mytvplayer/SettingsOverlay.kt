package com.example.mytvplayer

import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.net.URLEncoder
import java.util.Locale

object SettingsOverlay {
    fun show(context: Context, prefs: SharedPreferences, onLoadUrl: (String) -> Unit) {
        fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()
        fun dpf(v: Float) = v * context.resources.displayMetrics.density
        val dialog = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)

        fun pill(fill: String, stroke: String) = GradientDrawable().apply {
            cornerRadius = dpf(24f)
            setColor(Color.parseColor(fill))
            setStroke(dp(1), Color.parseColor(stroke))
        }

        fun input(h: String, pass: Boolean = false) = EditText(context).apply {
            hint = h
            setHintTextColor(Color.parseColor("#9CA3AF"))
            setTextColor(Color.WHITE)
            textSize = 14f
            background = pill("#18181B", "#323238")
            setPadding(dp(18), dp(12), dp(18), dp(12))
            if (pass) inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(10)) }
        }

        fun btn(label: String, fill: String, stroke: String, onClick: () -> Unit) = TextView(context).apply {
            text = label
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isClickable = true
            background = pill(fill, stroke)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(10)) }
            setOnClickListener { onClick() }
        }

        val hostBox = input("السيرفر (مثال: http://example.com:80)")
        val userBox = input("Username")
        val passBox = input("Password", pass = true)
        var showPass = false
        val toggle = TextView(context).apply {
            text = "إظهار كلمة المرور"
            textSize = 12f
            gravity = Gravity.END
            setTextColor(Color.parseColor("#F5C451"))
            isFocusable = true
            isClickable = true
            setPadding(0, 0, dp(6), dp(10))
            setOnClickListener {
                showPass = !showPass
                passBox.inputType = InputType.TYPE_CLASS_TEXT or (
                    if (showPass) InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    else InputType.TYPE_TEXT_VARIATION_PASSWORD
                )
                passBox.setSelection(passBox.text.length)
                text = if (showPass) "إخفاء كلمة المرور" else "إظهار كلمة المرور"
            }
        }

        val devId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            .orEmpty().ifBlank { "emad0001" }

        val left = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1.05f).apply { setMargins(0, 0, dp(22), 0) }
            addView(TextView(context).apply {
                text = "بيانات الاشتراك"
                textSize = 20f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dp(14))
            })
            addView(hostBox)
            addView(userBox)
            addView(passBox)
            addView(toggle)
            addView(btn("دخول", "#8A6B32", "#F5C451") {
                val raw = hostBox.text.toString().trim().trimEnd('/')
                val u = userBox.text.toString().trim()
                val p = passBox.text.toString().trim()
                if (raw.isBlank() || u.isBlank() || p.isBlank()) {
                    Toast.makeText(context, "أكمل السيرفر واسم المستخدم وكلمة المرور", Toast.LENGTH_SHORT).show()
                    return@btn
                }
                val host = if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) raw else "http://$raw"
                val enc = { s: String -> URLEncoder.encode(s, "UTF-8") }
                val url = "$host/get.php?username=${enc(u)}&password=${enc(p)}&type=m3u_plus&output=ts"
                prefs.edit().putString("m3u_url", url).apply()
                dialog.dismiss()
                onLoadUrl(url)
            })
            addView(TextView(context).apply {
                text = "Device ID: ${devId.lowercase(Locale.US)}"
                textSize = 11.5f
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#D1D5DB"))
            })
        }

        val modeBtn = TextView(context)
        fun syncMode() {
            val ext = prefs.getString("player_mode", "media3") == "external"
            modeBtn.text = if (ext) "المشغّل: خارجي (VLC / MX)" else "المشغّل: Media3 (مدمج)"
        }
        modeBtn.apply {
            textSize = 13.5f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isClickable = true
            background = pill("#1B1915", "#6B5630")
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(10)) }
            setOnClickListener {
                val next = if (prefs.getString("player_mode", "media3") == "external") "media3" else "external"
                prefs.edit().putString("player_mode", next).apply()
                syncMode()
            }
        }
        syncMode()

        val right = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = GradientDrawable().apply {
                cornerRadius = dpf(18f)
                setColor(Color.parseColor("#CC11100E"))
                setStroke(dp(1), Color.parseColor("#3B3120"))
            }
            layoutParams = LinearLayout.LayoutParams(0, -2, 0.95f)
            addView(btn("قوائم M3U / رابط مباشر", "#241D13", "#8A6B32") {
                PlaylistStore.openManager(context, prefs) { url ->
                    dialog.dismiss()
                    onLoadUrl(url)
                }
            })
            addView(modeBtn)
            addView(btn("إغلاق", "#18181B", "#3F3F46") { dialog.dismiss() })
        }

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(26), dp(22), dp(26), dp(22))
            addView(left)
            addView(right)
        }
        dialog.setContentView(ScrollView(context).apply {
            isFillViewport = true
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#040405"), Color.parseColor("#1D1408"), Color.parseColor("#050506"))
            )
            addView(row)
        })
        dialog.show()
    }
}
