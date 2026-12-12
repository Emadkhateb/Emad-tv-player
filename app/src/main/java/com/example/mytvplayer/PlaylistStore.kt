package com.example.mytvplayer

import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

object PlaylistStore {
    data class Entry(val name: String, val url: String)

    private const val KEY = "m3u_list"

    fun load(prefs: SharedPreferences): MutableList<Entry> {
        val out = mutableListOf<Entry>()
        val raw = prefs.getString(KEY, "").orEmpty()
        if (raw.isNotBlank()) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val u = o.optString("url").trim()
                    if (u.isNotBlank()) {
                        out.add(Entry(o.optString("name").ifBlank { "سيرفر ${i + 1}" }, u))
                    }
                }
            } catch (_: Exception) {
            }
        }
        val current = prefs.getString("m3u_url", "").orEmpty().trim()
        if (out.isEmpty() && current.isNotBlank()) {
            out.add(Entry("السيرفر 1", current))
            save(prefs, out)
        }
        return out
    }

    private fun save(prefs: SharedPreferences, list: List<Entry>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("name", it.name).put("url", it.url)) }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    fun openManager(context: Context, prefs: SharedPreferences, onSelect: (String) -> Unit) {
                val en = prefs.getString("app_lang", "ar") != "ar"
        fun t(ar: String, eng: String) = if (en) eng else ar

        val list = load(prefs)
        val active = prefs.getString("m3u_url", "").orEmpty().trim()
        val labels = list.map { if (it.url == active) "● ${it.name}" else it.name } t("+ إضافة سيرفر", "+ Add Server")


        AlertDialog.Builder(context)
                        .setTitle(t("قوائم M3U", "M3U Playlists"))

            .setItems(labels.toTypedArray()) { _, which ->
                if (which == list.size) {
                    askAdd(context, prefs, onSelect)
                } else {
                    val picked = list[which]
                    prefs.edit().putString("m3u_url", picked.url).apply()
                    onSelect(picked.url)
                }
            }
                                       .setNeutralButton(t("حذف", "Delete"), android.content.DialogInterface.OnClickListener { _, _ -> askDelete(context, prefs) })

                                .setNegativeButton(t("إغلاق", "Close") as CharSequence, null)
      
            .show()
    }

    private fun askAdd(context: Context, prefs: SharedPreferences, onSelect: (String) -> Unit) {
        val items = arrayOf("اسم مستخدم + كلمة مرور (Xtream)", "رابط M3U مباشر")
        AlertDialog.Builder(context)
            .setTitle("طريقة الإضافة")
            .setItems(items) { _, which ->
                if (which == 0) askXtream(context, prefs, onSelect)
                else askDirectUrl(context, prefs, onSelect)
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun askXtream(context: Context, prefs: SharedPreferences, onSelect: (String) -> Unit) {
        val nameBox = EditText(context).apply { hint = "اسم القائمة (اختياري)" }
        val hostBox = EditText(context).apply { hint = "السيرفر (مثال: http://example.com:80)" }
        val userBox = EditText(context).apply { hint = "Username" }
        val passBox = EditText(context).apply {
            hint = "Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (18 * context.resources.displayMetrics.density).toInt()
            setPadding(pad, pad / 2, pad, 0)
            addView(nameBox); addView(hostBox); addView(userBox); addView(passBox)
        }
        AlertDialog.Builder(context)
            .setTitle("بيانات الاشتراك")
            .setView(box)
            .setPositiveButton("دخول") { _, _ ->
                val rawHost = hostBox.text.toString().trim().trimEnd('/')
                val user = userBox.text.toString().trim()
                val pass = passBox.text.toString().trim()
                if (rawHost.isBlank() || user.isBlank() || pass.isBlank()) {
                    Toast.makeText(context, "أكمل السيرفر واسم المستخدم وكلمة المرور", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val host = if (rawHost.startsWith("http://", true) || rawHost.startsWith("https://", true)) rawHost else "http://$rawHost"
                val enc = { s: String -> URLEncoder.encode(s, "UTF-8") }
                val url = "$host/get.php?username=${enc(user)}&password=${enc(pass)}&type=m3u_plus&output=ts"
                saveAndOpen(prefs, nameBox.text.toString().trim().ifBlank { user }, url, onSelect)
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun askDirectUrl(context: Context, prefs: SharedPreferences, onSelect: (String) -> Unit) {
        val nameBox = EditText(context).apply { hint = "اسم السيرفر" }
        val urlBox = EditText(context).apply { hint = "http://..." }
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (18 * context.resources.displayMetrics.density).toInt()
            setPadding(pad, pad / 2, pad, 0)
            addView(nameBox); addView(urlBox)
        }
        AlertDialog.Builder(context)
            .setTitle("إضافة رابط M3U")
            .setView(box)
            .setPositiveButton("حفظ وتشغيل") { _, _ ->
                val url = urlBox.text.toString().trim()
                if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) {
                    Toast.makeText(context, "ابدأ الرابط بـ http:// أو https://", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                saveAndOpen(prefs, nameBox.text.toString().trim(), url, onSelect)
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun saveAndOpen(prefs: SharedPreferences, rawName: String, url: String, onSelect: (String) -> Unit) {
        val list = load(prefs)
        val name = rawName.ifBlank { "سيرفر ${list.size + 1}" }
        list.removeAll { it.url == url }
        list.add(Entry(name, url))
        save(prefs, list)
        prefs.edit().putString("m3u_url", url).apply()
        onSelect(url)
    }

    private fun askDelete(context: Context, prefs: SharedPreferences) {
        val list = load(prefs)
        if (list.isEmpty()) return
        AlertDialog.Builder(context)
            .setTitle("حذف سيرفر")
            .setItems(list.map { it.name }.toTypedArray()) { _, which ->
                list.removeAt(which)
                save(prefs, list)
                Toast.makeText(context, "تم الحذف", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}
