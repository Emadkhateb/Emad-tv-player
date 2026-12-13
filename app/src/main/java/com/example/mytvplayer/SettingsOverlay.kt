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
        val en = prefs.getString("app_lang", "ar") != "ar"
        fun t(ar: String, eng: String) = if (en) eng else ar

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
            setPadding(dp(10), dp(10), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, dp(108), 1f).apply { setMargins(dp(6), dp(6), dp(6), dp(6)) }
                        addView(SettingsIcons.view(context, icon))

            addView(TextView(context).apply {
                text = label
                textSize = 11.5f
                gravity = Gravity.CENTER
                maxLines = 2
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, dp(6), 0, 0)
            })
            setOnClickListener { onClick() }
        }

        fun spacer() = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(108), 1f).apply { setMargins(dp(6), dp(6), dp(6), dp(6)) }
        }

        fun rowOf(vararg views: View) = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            views.forEach { addView(it) }
        }

              fun modeLabel(key: String) = if (prefs.getString(key, "media3") == "external") t("خارجي", "External") else "Exo"
        fun bindModeTile(title: String, key: String): LinearLayout {
            val tileView = tile("player", "$title (${modeLabel(key)})") {}
            val labelView = tileView.getChildAt(1) as TextView
            tileView.setOnClickListener {
                pickPlayer(context, prefs, title, key) {
                    labelView.text = "$title (${modeLabel(key)})"
                }
            }
            return tileView
        }
        val playerTile = bindModeTile(t("مشغّل البث", "Live Player"), "player_mode")
        val vodTile = bindModeTile(t("مشغّل الفيديو", "VOD Player"), "vod_player_mode")
          
        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(22))
            addView(TextView(context).apply {
                text = "Settings"
                textSize = 24f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dp(16))
            })
                      addView(TextView(context).apply {
                val id = RemoteActivation.deviceId(context)
                val key = RemoteActivation.deviceKey(context)
                text = "Device ID: $id   |   Device Key: $key\nhttps://github.io"
                textSize = 14f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F5C451"))
                background = GradientDrawable().apply {
                    cornerRadius = dpf(12f)
                    setColor(Color.parseColor("#121C2E"))
                    setStroke(dp(1), Color.parseColor("#F5C451"))
                }
                setPadding(dp(14), dp(10), dp(14), dp(10))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(14)) }
            })
  
                   addView(rowOf(
                                tile("xtream", t("الشبكة", "Network")) {
                    PlaylistLoginOverlay.show(context, prefs, startXtream = true) { name, url ->
                        val out = PlaylistStore.load(prefs).filterNot { it.url == url }.toMutableList()
                        out.add(0, PlaylistStore.Entry(name, url))
                        PlaylistStore.save(prefs, out)
                        prefs.edit().putString("m3u_url", url).apply()
                        dialog.dismiss()
                        onLoadUrl(url)
                    }
                },

                tile("lock", t("رقابة الوالدين", "Parental Control")) { soon(t("رقابة الوالدين", "Parental Control")) },
                tile("update", t("التحقق من وجود تحديثات", "Check Updates")) { soon(t("التحقق من وجود تحديثات", "Check Updates")) },
                tile("lang", t("خيارات اللغة", "Language")) {
                    OptionPickerOverlay.show(
                        context,
                        t("اختر لغة التطبيق", "Choose App Language"),
                        listOf(
                            "en" to "English", "ar" to "Arabic", "ru" to "Russian", "pt" to "Portugal", "de" to "German",
                            "tr" to "Turkish", "pl" to "Poland", "sv" to "Sweden", "es" to "Spain", "br" to "Brazil",
                            "sq" to "Albania", "el" to "Greece", "ro" to "Romania", "it" to "Italy", "nl" to "Nederlands"
                        ),
                        prefs.getString("app_lang", "ar").orEmpty()
                    ) { key ->
                        prefs.edit().putString("app_lang", key).apply()
                        val loc = java.util.Locale(key)
                        java.util.Locale.setDefault(loc)
                        val cfg = context.resources.configuration
                        cfg.setLocale(loc)
                        @Suppress("DEPRECATION")
                        context.resources.updateConfiguration(cfg, context.resources.displayMetrics)
                        dialog.dismiss()
                        (context as? android.app.Activity)?.recreate()
                    }
                }
            ))
            addView(rowOf(
                tile("info", t("معلومات التطبيق", "App Info")) { showInfo(context) },
                tile("trash", t("مسح ذاكرة التخزين المؤقت", "Clear Cache")) {
                    prefs.edit().remove("recent_15").apply()
                    Toast.makeText(context, t("تم مسح سجل المتابعة", "History cleared"), Toast.LENGTH_SHORT).show()
                },
                                tile("m3u", t("إدارة القائمة", "Playlists")) {
                    PlaylistLoginOverlay.show(context, prefs, startXtream = false) { name, url ->
                        val out = PlaylistStore.load(prefs).filterNot { it.url == url }.toMutableList()
                        out.add(0, PlaylistStore.Entry(name, url))
                        PlaylistStore.save(prefs, out)
                        prefs.edit().putString("m3u_url", url).apply()
                        dialog.dismiss()
                        onLoadUrl(url)
                    }
                },

                playerTile
            ))
            addView(rowOf(
                                vodTile,
                         tile("wall", t("تغيير خلفية الشاشة الرئيسية", "Wallpaper")) {
                    WallpaperArt.showPicker(context, prefs) {
                        dialog.dismiss()
                        (context as? android.app.Activity)?.recreate()
                    }
                },
                       

                tile("strategy", t("استراتيجية المحتوى", "Content Strategy")) { soon(t("استراتيجية المحتوى", "Content Strategy")) },
                tile("boot", t("التشغيل التلقائي عند البدء", "Auto Start")) { soon(t("التشغيل التلقائي عند البدء", "Auto Start")) }
            ))
            addView(rowOf(
                tile("more", t("المزيد من الخيارات", "Close")) { dialog.dismiss() },
                tile("gear", t("المزيد من الإعدادات", "More Settings")) { soon(t("المزيد من الإعدادات", "More Settings")) },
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
      fun pickPlayer(context: Context, prefs: SharedPreferences, title: String, key: String, onSaved: () -> Unit) {
        fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()
        fun dpf(v: Float) = v * context.resources.displayMetrics.density

        val en = prefs.getString("app_lang", "ar") != "ar"
        fun t(ar: String, eng: String) = if (en) eng else ar
        val dialog = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        var picked = prefs.getString(key, "media3").orEmpty().ifBlank { "media3" }

        fun cardBg(active: Boolean) = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            if (active) intArrayOf(Color.parseColor("#F59E0B"), Color.parseColor("#93C5FD"))
            else intArrayOf(Color.parseColor("#18253E"), Color.parseColor("#111B2E"))
        ).apply {
            cornerRadius = dpf(14f)
            setStroke(dp(if (active) 2 else 1), Color.parseColor(if (active) "#FEF08A" else "#334155"))
        }

        val exoCard = TextView(context)
        val extCard = TextView(context)

        fun render() {
            val exoOn = picked != "external"
            exoCard.text = (if (exoOn) "● " else "○ ") + t("مشغّل Exo", "Exo Player")
            extCard.text = (if (!exoOn) "● " else "○ ") + t("مشغّل خارجي", "External Player")
            exoCard.background = cardBg(exoOn)
            extCard.background = cardBg(!exoOn)
            exoCard.setTextColor(if (exoOn) Color.parseColor("#0F172A") else Color.WHITE)
            extCard.setTextColor(if (!exoOn) Color.parseColor("#0F172A") else Color.WHITE)
        }

        fun styleCard(tv: TextView, mode: String) = tv.apply {
            textSize = 17f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            isFocusable = true
            isClickable = true
            setPadding(dp(18), dp(26), dp(18), dp(26))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(10), 0, dp(10), 0) }
            setOnClickListener {
                picked = mode
                render()
            }
        }

        styleCard(exoCard, "media3")
        styleCard(extCard, "external")
        render()

        val saveBtn = TextView(context).apply {
            text = t("حفظ", "Save")
            textSize = 15f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            isFocusable = true
            isClickable = true
            setPadding(dp(44), dp(12), dp(44), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dpf(10f)
                setColor(Color.parseColor("#64748B"))
                setStroke(dp(1), Color.parseColor("#CBD5E1"))
            }
            setOnClickListener {
                prefs.edit().putString(key, picked).apply()
                dialog.dismiss()
                onSaved()
            }
        }

        dialog.setContentView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(28), dp(24), dp(28), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#0B162C"), Color.parseColor("#172544"))
            )
            addView(TextView(context).apply {
                text = title
                textSize = 22f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dp(28))
            })
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(28)) }
                addView(extCard)
                addView(exoCard)
            })
            addView(saveBtn)
        })
        dialog.show()
    }
  
}
