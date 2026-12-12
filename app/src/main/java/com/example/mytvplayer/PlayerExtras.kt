package com.example.mytvplayer

import android.app.AlertDialog
import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import org.json.JSONArray
import org.json.JSONObject

object PlayerExtras {
    private const val PREF = "emad_player"
    private const val KEY = "recent_15"

    fun recordRecent(context: Context, item: ChannelItem) {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val out = loadRecent(context).filterNot { it.url == item.url }.toMutableList()
        out.add(0, item)
        val arr = JSONArray()
        out.take(15).forEach {
            arr.put(
                JSONObject()
                    .put("name", it.name)
                    .put("url", it.url)
                    .put("group", it.group)
                    .put("logo", it.logo)
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    fun loadRecent(context: Context): List<ChannelItem> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ChannelItem(
                    name = o.optString("name"),
                    url = o.optString("url"),
                    group = o.optString("group"),
                    logo = o.optString("logo")
                )
            }.filter { it.url.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun showRecent(context: Context, fallback: List<ChannelItem>, onPlay: (ChannelItem) -> Unit) {
        val list = loadRecent(context).ifEmpty { fallback.take(15) }
        if (list.isEmpty()) return
        AlertDialog.Builder(context)
            .setTitle("متابعة المشاهدة")
            .setItems(list.map { it.name }.toTypedArray()) { _, which -> onPlay(list[which]) }
            .setNegativeButton("إغلاق", null)
            .show()
    }

    @OptIn(UnstableApi::class)
    fun pickTracks(context: Context, player: ExoPlayer?, trackType: @C.TrackType Int, title: String) {
        if (player == null) return
        val choices = mutableListOf<Pair<String, () -> Unit>>()
        if (trackType == C.TRACK_TYPE_TEXT) {
            choices.add("إيقاف الترجمة" to {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
            })
        }
        player.currentTracks.groups.forEachIndexed { gi, group ->
            if (group.type != trackType) return@forEachIndexed
            for (ti in 0 until group.length) {
                if (!group.isTrackSupported(ti)) continue
                val f = group.getTrackFormat(ti)
                val label = listOfNotNull(
                    f.label?.takeIf { it.isNotBlank() },
                    f.language?.takeIf { it.isNotBlank() && it != "und" }
                ).joinToString(" • ").ifBlank { "مسار ${gi + 1}.${ti + 1}" }
                val mark = if (group.isTrackSelected(ti)) "● " else ""
                choices.add("$mark$label" to {
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(trackType, false)
                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, ti))
                        .build()
                })
            }
        }
        if (choices.isEmpty()) return
        AlertDialog.Builder(context)
            .setTitle(title)
            .setItems(choices.map { it.first }.toTypedArray()) { _, which -> choices[which].second() }
            .setNegativeButton("إغلاق", null)
            .show()
    }
}
