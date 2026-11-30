package com.mytvhome.launcher

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mytvhome.launcher.data.AppRepository
import com.mytvhome.launcher.data.PreferencesManager
import com.mytvhome.launcher.data.ProfileManager
import com.mytvhome.launcher.data.WeatherRepository
import com.mytvhome.launcher.ui.SettingsAdapter
import com.mytvhome.launcher.ui.SettingsRow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Spec section 7 (Home Settings) + sections 4/8/10 touchpoints that live under Settings. */
class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: PreferencesManager
    private lateinit var profiles: ProfileManager
    private lateinit var apps: AppRepository
    private lateinit var weather: WeatherRepository
    private lateinit var recycler: RecyclerView

    private val wallpaperPicker =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                lifecycleScope.launch {
                    prefs.setWallpaperUri(uri.toString())
                    renderRows()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        prefs = PreferencesManager(this)
        profiles = ProfileManager(this)
        apps = AppRepository(this)
        weather = WeatherRepository()

        recycler = findViewById(R.id.rvSettings)
        recycler.layoutManager = LinearLayoutManager(this)
        renderRows()
    }

    private fun renderRows() {
        lifecycleScope.launch {
            val nightTheme = prefs.isNightTheme.first()
            val is24h = prefs.is24Hour.first()
            val city = prefs.cityName.first()
            val wallpaper = prefs.wallpaperUri.first()
            val activeProfile = profiles.getProfiles().find { it.id == prefs.activeProfileId.first() }

            val rows = listOf(
                SettingsRow("Appearance", if (nightTheme) "Night mode" else "Classic mode") {
                    lifecycleScope.launch {
                        prefs.setNightTheme(!nightTheme)
                        renderRows()
                    }
                },
                SettingsRow("Clock style", if (is24h) "24-hour" else "12-hour") {
                    lifecycleScope.launch {
                        prefs.set24Hour(!is24h)
                        renderRows()
                    }
                },
                SettingsRow("Location / Weather", city.ifBlank { "Not set — tap to enter a city" }) {
                    showCityDialog()
                },
                SettingsRow("Wallpaper", if (wallpaper.isBlank()) "Default (built-in scene)" else "Custom image set") {
                    wallpaperPicker.launch(arrayOf("image/*"))
                },
                SettingsRow("Applications", "Manage hidden apps") {
                    showHiddenAppsDialog()
                },
                SettingsRow("User profiles", "Active: ${activeProfile?.name ?: "Home"}") {
                    showProfilesDialog()
                },
                SettingsRow("Now Playing access", "Grant notification access for media info") {
                    try {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    } catch (e: Exception) { /* unsupported device, ignore */ }
                },
                SettingsRow("About", "MyTVHome v1.0 — original launcher, not affiliated with Apple or Couch TV") {},
                SettingsRow("Reset settings", "Clear all MyTVHome preferences") {
                    lifecycleScope.launch {
                        prefs.resetAll()
                        renderRows()
                    }
                }
            )
            recycler.adapter = SettingsAdapter(rows)
        }
    }

    private fun showCityDialog() {
        val input = EditText(this)
        AlertDialog.Builder(this)
            .setTitle("Enter city name")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val query = input.text.toString()
                if (query.isNotBlank()) {
                    lifecycleScope.launch {
                        val result = weather.geocodeCity(query)
                        if (result != null) {
                            prefs.setCity(result.name, result.latitude, result.longitude)
                        }
                        renderRows()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showHiddenAppsDialog() {
        val all = apps.loadAllApps()
        val hidden = apps.hiddenPackages()
        val labels = all.map { it.label }.toTypedArray()
        val checked = all.map { hidden.contains(it.packageName) }.toBooleanArray()

        AlertDialog.Builder(this)
            .setTitle("Hidden apps")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                apps.setHidden(all[which].packageName, isChecked)
            }
            .setPositiveButton("Done", null)
            .show()
    }

    private fun showProfilesDialog() {
        val list = profiles.getProfiles()
        val names = (list.map { it.name } + "Add new profile…").toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Profiles")
            .setItems(names) { _, which ->
                if (which == list.size) {
                    val input = EditText(this)
                    AlertDialog.Builder(this)
                        .setTitle("New profile name")
                        .setView(input)
                        .setPositiveButton("Add") { _, _ ->
                            if (input.text.isNotBlank()) {
                                val p = profiles.addProfile(input.text.toString())
                                lifecycleScope.launch {
                                    prefs.setActiveProfileId(p.id)
                                    renderRows()
                                }
                            }
                        }
                        .show()
                } else {
                    val chosen = list[which]
                    lifecycleScope.launch {
                        prefs.setActiveProfileId(chosen.id)
                        renderRows()
                    }
                }
            }
            .show()
    }
}
