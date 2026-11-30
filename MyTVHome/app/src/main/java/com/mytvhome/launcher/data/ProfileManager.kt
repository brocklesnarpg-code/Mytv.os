package com.mytvhome.launcher.data

import android.content.Context
import com.mytvhome.launcher.model.Profile
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Lightweight profile CRUD (spec section 8). Kept on plain SharedPreferences
 * (rather than DataStore) because it's a small JSON blob of profiles, not a
 * single key/value setting.
 */
class ProfileManager(context: Context) {

    private val prefs = context.getSharedPreferences("mytvhome_profiles", Context.MODE_PRIVATE)

    fun getProfiles(): List<Profile> {
        val raw = prefs.getString(KEY_PROFILES, null) ?: return listOf(defaultProfile())
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Profile(o.getString("id"), o.getString("name"))
            }.ifEmpty { listOf(defaultProfile()) }
        } catch (e: Exception) {
            listOf(defaultProfile())
        }
    }

    fun addProfile(name: String): Profile {
        val profiles = getProfiles().toMutableList()
        val profile = Profile(UUID.randomUUID().toString(), name)
        profiles.add(profile)
        save(profiles)
        return profile
    }

    fun renameProfile(id: String, newName: String) {
        val profiles = getProfiles().toMutableList()
        profiles.find { it.id == id }?.name = newName
        save(profiles)
    }

    fun removeProfile(id: String) {
        val profiles = getProfiles().toMutableList()
        profiles.removeAll { it.id == id }
        if (profiles.isEmpty()) profiles.add(defaultProfile())
        save(profiles)
    }

    private fun save(profiles: List<Profile>) {
        val arr = JSONArray()
        profiles.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
            })
        }
        prefs.edit().putString(KEY_PROFILES, arr.toString()).apply()
    }

    private fun defaultProfile() = Profile("default", "Home")

    companion object {
        private const val KEY_PROFILES = "profiles_json"
    }
}
