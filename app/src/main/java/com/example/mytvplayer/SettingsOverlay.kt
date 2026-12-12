package com.example.mytvplayer

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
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
        val soon = { name: String -> Toast.makeText(context, "$name: قريباً", Toast.LENGTH_SHORT).show() }

        fun tileBg(): StateListDrawable {
            val focused = GradientDrawable().apply {
                cornerRadius = dpf(14f)
                setColor(Color.parseColor("#8A6B32"))
                setStroke(dp(2), Color.parseColor("#F5C451"))
            }
            val normal = GradientDrawable().apply {
                cornerRadius = dpf(14f)
                setColor(Color.parseColor("#73475569"))
                setStroke(dp(1), Color.parseColor("#80CBD5E1"))
            }
            return StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), focused)
                addState(intArrayOf(), normal)
            }
        }

        fun tile(icon: String, label: String, onClick: () -> Unit) = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isClickable = true
            background = tileBg()
            setPadding(dp(10), dp(16), dp(10), dp(16))
            layoutParams = LinearLayout.LayoutParams(0, dp(96), 1f).apply { setMargins(dp(6), dp(6), dp(6), dp(6)) }
            addView(TextView(context).apply {
                text = icon
                textSize = 22f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
            })
            addView(TextView(context).apply {
                text = label
                textSize = 12.5f
                gravity = Gravity.CENTER
                maxLines = 2
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, dp(6), 0, 0)
            })
            setOnClickListener { onClick() }
        }

        fun spacer() = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(96), 1f).apply { setMargins(dp(6), dp(6), dp(6), dp(6)) }
        }

        fun rowOf(vararg views: View) = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            views.forEach { addView(it) }
        }

        fun modeLabel() = if (prefs.getString("player_mode", "media3") == "external") "خارجي" else "Exo"
        val playerTile = tile("▶", "المشغّل: ${modeLabel()}") {}
        val playerTitle = playerTile.getChildAt(1) as TextView
        playerTile.setOnClickListener {
            val next = if (prefs.getString("player_mode", "media3") == "external") "media3" else "external"
            prefs.edit().putString("player_mode", next).apply()
            playerTitle.text = "المشغّل: ${modeLabel()}"
        }

        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(22))
            addView(TextView(context).apply {
                text = "⚙ Settings"
                textSize = 24f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dp(16))
            })
            addView(rowOf(
                tile("🌐", "خيارات اللغة") { soon("خيارات اللغة") },
                tile("↻", "التحقق من التحديثات") { soon("التحديثات") },
                tile("🔒", "رقابة الوالدين") { soon("رقابة الوالدين") },
                tile("🔑", "دخول Xtream") { openXtream(context, prefs) { dialog.dismiss(); onLoadUrl(it) } }
            ))
            addView(rowOf(
                tile("📺", "قوائم M3U") { PlaylistStore.openManager(context, prefs) { dialog.dismiss(); onLoadUrl(it) } },
                playerTile,
                tile("🗑", "مسح سجل المتابعة") {
                    prefs.edit().remove("recent_15").apply()
                    Toast.makeText(context, "تم مسح سجل المتابعة", Toast.LENGTH_SHORT).show()
                },
                tile("ℹ", "معلومات التطبيق") { showInfo(context) }
            ))
            addView(rowOf(
                tile("⚡", "التشغيل عند البدء") { soon("التشغيل عند البدء") },
                tile("▦", "استراتيجية المحتوى") { soon("استراتيجية المحتوى") },
                tile("🖼", "خلفية الرئيسية") { soon("خلفية الرئيسية") },
                tile("✕", "إغلاق") { dialog.dismiss() }
            ))
            addView(rowOf(
                tile("⚙", "المزيد من الإعدادات") { soon("المزيد من الإعدادات") },
                tile("☰", "المزيد من الخيارات") { soon("المزيد من الخيارات") },
                spacer(),
                spacer()
            ))
        }

        dialog.setContentView(ScrollView(context).apply {
            isFillViewport = true
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#070B14"), Color.parseColor("#24190A"), Color.parseColor("#0B1628"))
            )
            addView(grid)
        })
        dialog.show()
    }

    private fun openXtream(context: Context, prefs: SharedPreferences, onLoadUrl: (String) -> Unit) {
        val box = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 20, 40, 10) }
        val host = EditText(context).apply { hint = "http://example.com:80" }
        val user = EditText(context).apply { hint = "Username" }
        val pass = EditText(context).apply {
            hint = "Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        box.addView(host); box.addView(user); box.addView(pass)
        AlertDialog.Builder(context)
            .setTitle("دخول Xtream")
            .setView(box)
            .setPositiveButton("دخول") { _, _ ->
                val raw = host.text.toString().trim().trimEnd('/')
                val u = user.text.toString().trim()
                val p = pass.text.toString().trim()
                if (raw.isBlank() || u.isBlank() || p.isBlank()) return@setPositiveButton
                val base = if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) raw else "http://$raw"
                val enc = { s: String -> URLEncoder.encode(s, "UTF-8") }
                val url = "$base/get.php?username=${enc(u)}&password=${enc(p)}&type=m3u_plus&output=ts"
                prefs.edit().putString("m3u_url", url).apply()
                onLoadUrl(url)
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun showInfo(context: Context) {
        val id = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            .orEmpty().ifBlank { "emad0001" }.lowercase(Locale.US)
        AlertDialog.Builder(context)
            .setTitle("EMAD 8K")
            .setMessage("Device ID: $id\nالمشغّل المدمج: Exo (Media3)")
            .setPositiveButton("حسناً", null)
            .show()
    }
}
