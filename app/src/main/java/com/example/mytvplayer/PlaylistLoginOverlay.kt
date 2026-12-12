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
import java.net.URLEncoder
import java.util.Locale

object PlaylistLoginOverlay {
    fun show(
        context: Context,
        prefs: SharedPreferences,
        startXtream: Boolean = false,
        onSave: (name: String, url: String) -> Unit
    ) {
        fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()
        fun dpf(v: Float) = v * context.resources.displayMetrics.density

        val en = prefs.getString("app_lang", "ar") != "ar"
        fun t(ar: String, eng: String) = if (en) eng else ar
        val dialog = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        var xtreamMode = startXtream

        fun pillBg(fill: String, stroke: String) = GradientDrawable().apply {
            cornerRadius = dpf(24f)
            setColor(Color.parseColor(fill))
            setStroke(dp(1), Color.parseColor(stroke))
        }

        fun field(hintText: String, isPass: Boolean = false) = EditText(context).apply {
            hint = hintText
            textSize = 14f
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#94A3B8"))
            background = pillBg("#141414", "#3F3F46")
            setPadding(dp(18), dp(12), dp(18), dp(12))
            if (isPass) inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(10)) }
        }

        val m3uTab = TextView(context)
        val xtTab = TextView(context)
        val nameBox = field(t("اسم القائمة (اختياري)", "Playlist Name (optional)"))
        val urlBox = field(t("رابط M3U الكامل (http://...)", "M3U URL (http://...)"))
        val hostBox = field(t("السيرفر (http://example.com:80)", "Server URL (http://...)"))
        val userBox = field("Username")
        val passBox = field("Password", true)
        var showPass = false

        val togglePass = TextView(context).apply {
            text = t("إظهار كلمة المرور", "Show password")
            textSize = 12f
            setTextColor(Color.parseColor("#D4AF37"))
            setPadding(dp(8), 0, 0, dp(12))
            setOnClickListener {
                showPass = !showPass
                passBox.inputType = if (showPass) {
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                } else {
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                }
                passBox.setSelection(passBox.text?.length ?: 0)
                text = if (showPass) t("إخفاء كلمة المرور", "Hide password") else t("إظهار كلمة المرور", "Show password")
            }
        }

        fun renderMode() {
            urlBox.visibility = if (xtreamMode) View.GONE else View.VISIBLE
            hostBox.visibility = if (xtreamMode) View.VISIBLE else View.GONE
            userBox.visibility = if (xtreamMode) View.VISIBLE else View.GONE
            passBox.visibility = if (xtreamMode) View.VISIBLE else View.GONE
            togglePass.visibility = if (xtreamMode) View.VISIBLE else View.GONE
            m3uTab.background = pillBg(if (!xtreamMode) "#8A6D3B" else "#141414", "#52525B")
            xtTab.background = pillBg(if (xtreamMode) "#8A6D3B" else "#141414", "#52525B")
        }

        fun styleTab(tv: TextView, label: String, toXtream: Boolean) = tv.apply {
            text = label
            textSize = 12.5f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isClickable = true
            setPadding(dp(14), dp(8), dp(14), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(4), 0, dp(4), 0) }
            setOnClickListener {
                xtreamMode = toXtream
                renderMode()
            }
        }

        styleTab(m3uTab, "M3U URL", false)
        styleTab(xtTab, "Xtream", true)
        renderMode()

        val loginBtn = TextView(context).apply {
            text = "LOGIN"
            textSize = 14.5f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isClickable = true
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = pillBg("#8A6D3B", "#D4AF37")
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(4), 0, dp(10)) }
            setOnClickListener {
                val url = if (!xtreamMode) {
                    urlBox.text.toString().trim()
                } else {
                    val raw = hostBox.text.toString().trim().trimEnd('/')
                    val u = userBox.text.toString().trim()
                    val p = passBox.text.toString().trim()
                    if (raw.isBlank() || u.isBlank() || p.isBlank()) return@setOnClickListener
                    val base = if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) raw else "http://$raw"
                    val enc = { s: String -> URLEncoder.encode(s, "UTF-8") }
                    "$base/get.php?username=${enc(u)}&password=${enc(p)}&type=m3u_plus&output=ts"
                }
                if (url.isBlank()) return@setOnClickListener
                val name = nameBox.text.toString().trim().ifBlank { if (xtreamMode) "Xtream" else "M3U" }
                dialog.dismiss()
                onSave(name, url)
            }
        }

        val devId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            .orEmpty().ifBlank { "emad0001" }.lowercase(Locale.US)

        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(dp(340), -2)
            addView(TextView(context).apply {
                text = t("أدخل بيانات القائمة", "Enter Your Playlist Details")
                textSize = 19f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dp(14))
            })
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(12)) }
                addView(m3uTab)
                addView(xtTab)
            })
            addView(nameBox)
            addView(urlBox)
            addView(hostBox)
            addView(userBox)
            addView(passBox)
            addView(togglePass)
            addView(loginBtn)
            addView(TextView(context).apply {
                text = "Device ID: $devId"
                textSize = 11.5f
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#CBD5E1"))
            })
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            setPadding(dp(36), dp(28), dp(36), dp(28))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#050505"), Color.parseColor("#1D1408"), Color.parseColor("#09090B"))
            )
            addView(form)
        }

        dialog.setContentView(ScrollView(context).apply {
            isFillViewport = true
            addView(root)
        })
        dialog.show()
    }
}
