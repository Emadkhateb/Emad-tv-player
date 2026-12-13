package com.example.mytvplayer

import android.content.Context
import android.provider.Settings
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import kotlin.math.abs

object RemoteActivation {
    private const val DB_URL = "https://" + "emad-8k-player-default-rtdb" + ".europe-west1.firebasedatabase.app"


    fun deviceId(context: Context): String {
        val raw = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            ?: "EMAD8K00"
        val clean = raw.uppercase().filter { it.isLetterOrDigit() }.takeLast(8).padStart(8, '0')
        return "${clean.substring(0, 4)}-${clean.substring(4, 8)}"
    }

    fun deviceKey(context: Context): String {
        val id = deviceId(context)
        val num = abs(id.hashCode()) % 9000 + 1000
        return num.toString()
    }

    fun sync(context: Context, onUrlFound: (String) -> Unit) {
        val id = deviceId(context)
        val key = deviceKey(context)
        thread {
            try {
                val url = URL("$DB_URL/devices/$id.json")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 10000
                }
                val text = conn.inputStream.bufferedReader().readText()
                if (text == "null" || text.isBlank()) {
                    registerDevice(id, key)
                    return@thread
                }
                val obj = JSONObject(text)
                if (obj.optString("key").isBlank()) registerDevice(id, key)
                val remoteUrl = obj.optString("url").trim()
                if (remoteUrl.startsWith("http", true)) {
                    onUrlFound(remoteUrl)
                }
            } catch (_: Exception) { }
        }
    }

    private fun registerDevice(id: String, key: String) {
        try {
            val url = URL("$DB_URL/devices/$id.json")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "PATCH"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            val body = JSONObject().put("key", key).toString()
            conn.outputStream.use { it.write(body.toByteArray()) }
            conn.responseCode
        } catch (_: Exception) { }
    }
}
