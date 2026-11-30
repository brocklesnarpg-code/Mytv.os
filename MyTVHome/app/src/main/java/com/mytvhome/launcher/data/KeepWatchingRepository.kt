package com.mytvhome.launcher.data

import android.content.Context
import com.mytvhome.launcher.model.KeepWatchingEntry
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tracks real recently-launched apps per profile (spec section 3). Never
 * seeds or fakes entries — the shelf starts empty until the user actually
 * opens something, matching "Do not display fake viewing history".
 */
class KeepWatchingRepository(context: Context) {

    private val prefs = context.getSharedPreferences("mytvhome_keep_watching", Context.MODE_PRIVATE)

    fun recordLaunch(profileId: String, packageName: String) {
        val list = getEntries(profileId).toMutableList()
        list.removeAll { it.packageName == packageName }
        list.add(0, KeepWatchingEntry(packageName, System.currentTimeMillis()))
        save(profileId, list.take(MAX_ENTRIES))
    }

    fun getEntries(profileId: String): List<KeepWatchingEntry> {
        val raw = prefs.getString(key(profileId), null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                KeepWatchingEntry(o.getString("pkg"), o.getLong("ts"))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun save(profileId: String, list: List<KeepWatchingEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("pkg", it.packageName)
                put("ts", it.lastUsedMillis)
            })
        }
        prefs.edit().putString(key(profileId), arr.toString()).apply()
    }

    private fun key(profileId: String) = "entries_$profileId"

    companion object {
        private const val MAX_ENTRIES = 10
    }
}
