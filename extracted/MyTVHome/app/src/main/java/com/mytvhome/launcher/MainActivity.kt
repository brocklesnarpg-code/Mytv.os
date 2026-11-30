package com.mytvhome.launcher

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mytvhome.launcher.data.AppRepository
import com.mytvhome.launcher.data.KeepWatchingRepository
import com.mytvhome.launcher.data.PreferencesManager
import com.mytvhome.launcher.data.ProfileManager
import com.mytvhome.launcher.data.WeatherRepository
import com.mytvhome.launcher.model.AppInfo
import com.mytvhome.launcher.ui.AppAdapter
import com.mytvhome.launcher.ui.KeepWatchingAdapter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PreferencesManager
    private lateinit var profiles: ProfileManager
    private lateinit var appRepo: AppRepository
    private lateinit var keepWatchingRepo: KeepWatchingRepository
    private lateinit var weatherRepo: WeatherRepository

    private lateinit var tvClock: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvWeather: TextView
    private lateinit var tvProfileName: TextView
    private lateinit var rvApps: RecyclerView
    private lateinit var rvKeepWatching: RecyclerView
    private lateinit var tvKeepWatchingEmpty: TextView
    private lateinit var ivWallpaper: ImageView
    private lateinit var sleepOverlay: FrameLayout

    private lateinit var appAdapter: AppAdapter
    private lateinit var keepWatchingAdapter: KeepWatchingAdapter

    private var allAppsCache: List<AppInfo> = emptyList()
    private var activeProfileId: String = "default"

    private val clockHandler = Handler(Looper.getMainLooper())
    private var sleepTimerEndMillis: Long = 0L

    private val clockTick = object : Runnable {
        override fun run() {
            updateClock()
            checkSleepTimer()
            clockHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = PreferencesManager(this)
        profiles = ProfileManager(this)
        appRepo = AppRepository(this)
        keepWatchingRepo = KeepWatchingRepository(this)
        weatherRepo = WeatherRepository()

        tvClock = findViewById(R.id.tvClock)
        tvDate = findViewById(R.id.tvDate)
        tvWeather = findViewById(R.id.tvWeather)
        tvProfileName = findViewById(R.id.tvProfileName)
        rvApps = findViewById(R.id.rvApps)
        rvKeepWatching = findViewById(R.id.rvKeepWatching)
        tvKeepWatchingEmpty = findViewById(R.id.tvKeepWatchingEmpty)
        ivWallpaper = findViewById(R.id.ivWallpaper)
        sleepOverlay = findViewById(R.id.sleepOverlay)

        rvApps.layoutManager = GridLayoutManager(this, 6)
        rvKeepWatching.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        appAdapter = AppAdapter(
            apps = emptyList(),
            onClick = { app -> launchApp(app) },
            onLongClick = { app, anchor -> showAppContextMenu(app) }
        )
        rvApps.adapter = appAdapter

        keepWatchingAdapter = KeepWatchingAdapter(emptyList()) { app -> launchApp(app) }
        rvKeepWatching.adapter = keepWatchingAdapter

        findViewById<View>(R.id.ivSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        findViewById<View>(R.id.profileSelector).setOnClickListener {
            showProfileSwitcher()
        }

        sleepOverlay.setOnClickListener { wakeFromSleep() }

        loadAppearanceAndContent()
    }

    override fun onResume() {
        super.onResume()
        clockHandler.post(clockTick)
        loadAppearanceAndContent() // app list / keep-watching / hidden set may have changed in Settings
    }

    override fun onPause() {
        super.onPause()
        clockHandler.removeCallbacks(clockTick)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (sleepOverlay.visibility == View.VISIBLE) {
            wakeFromSleep()
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            QuickControlsDialog(this) { durationMillis ->
                sleepTimerEndMillis = System.currentTimeMillis() + durationMillis
            }.show()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun loadAppearanceAndContent() {
        lifecycleScope.launch {
            activeProfileId = prefs.activeProfileId.first()
            val activeProfile = profiles.getProfiles().find { it.id == activeProfileId }
            tvProfileName.text = activeProfile?.name ?: getString(R.string.profile_default)

            applyWallpaper()
            refreshApps()
            refreshKeepWatching()
            refreshWeather()
        }
    }

    private suspend fun applyWallpaper() {
        val uriString = prefs.wallpaperUri.first()
        if (uriString.isBlank()) {
            ivWallpaper.visibility = View.GONE
        } else {
            try {
                ivWallpaper.setImageURI(Uri.parse(uriString))
                ivWallpaper.visibility = View.VISIBLE
            } catch (e: Exception) {
                ivWallpaper.visibility = View.GONE
            }
        }
    }

    private fun refreshApps() {
        allAppsCache = appRepo.loadAllApps()
        appAdapter.submit(allAppsCache.filter { !it.hidden })
    }

    private fun refreshKeepWatching() {
        val entries = keepWatchingRepo.getEntries(activeProfileId)
        val apps = entries.mapNotNull { entry ->
            allAppsCache.find { it.packageName == entry.packageName }
        }
        keepWatchingAdapter.submit(apps)
        tvKeepWatchingEmpty.visibility = if (apps.isEmpty()) View.VISIBLE else View.GONE
        rvKeepWatching.visibility = if (apps.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun refreshWeather() {
        lifecycleScope.launch {
            val lat = prefs.latitude.first()
            val lon = prefs.longitude.first()
            val city = prefs.cityName.first()
            if (lat.isNaN() || lon.isNaN() || city.isBlank()) {
                tvWeather.text = getString(R.string.weather_unavailable)
                return@launch
            }
            val weather = weatherRepo.fetchCurrentWeather(lat, lon, city)
            tvWeather.text = if (weather != null) {
                "${weather.temperatureC.toInt()}°  ·  ${weather.conditionLabel()}  ·  ${weather.cityName}"
            } else {
                getString(R.string.weather_unavailable)
            }
        }
    }

    private fun updateClock() {
        lifecycleScope.launch {
            val is24h = prefs.is24Hour.first()
            val pattern = if (is24h) "HH:mm" else "hh:mm a"
            val now = Calendar.getInstance().time
            tvClock.text = SimpleDateFormat(pattern, Locale.getDefault()).format(now)
            tvDate.text = SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(now)
        }
    }

    private fun launchApp(app: AppInfo) {
        val intent = appRepo.launchIntentFor(app.packageName)
        if (intent != null) {
            keepWatchingRepo.recordLaunch(activeProfileId, app.packageName)
            startActivity(intent)
        }
    }

    private fun showAppContextMenu(app: AppInfo) {
        val options = arrayOf(
            getString(R.string.menu_move),
            getString(R.string.menu_hide),
            getString(R.string.menu_uninstall),
            getString(R.string.menu_app_info)
        )
        AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showMoveDialog(app)
                    1 -> {
                        appRepo.setHidden(app.packageName, true)
                        refreshApps()
                    }
                    2 -> startActivity(appRepo.uninstallIntentFor(app.packageName))
                    3 -> startActivity(appRepo.appInfoIntentFor(app.packageName))
                }
            }
            .show()
    }

    /** Minimal "Move": type a 1-based position, app is reinserted there and order is persisted. */
    private fun showMoveDialog(app: AppInfo) {
        val visible = allAppsCache.filter { !it.hidden }
        val input = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            hint = "Position 1-${visible.size}"
        }
        AlertDialog.Builder(this)
            .setTitle("Move ${app.label}")
            .setView(input)
            .setPositiveButton("Move") { _, _ ->
                val pos = input.text.toString().toIntOrNull()?.minus(1) ?: return@setPositiveButton
                val reordered = visible.toMutableList()
                reordered.remove(app)
                val clamped = pos.coerceIn(0, reordered.size)
                reordered.add(clamped, app)
                appRepo.saveOrder(reordered.map { it.packageName })
                refreshApps()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showProfileSwitcher() {
        val list = profiles.getProfiles()
        val names = list.map { it.name }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Switch profile")
            .setItems(names) { _, which ->
                lifecycleScope.launch {
                    prefs.setActiveProfileId(list[which].id)
                    loadAppearanceAndContent()
                }
            }
            .show()
    }

    private fun checkSleepTimer() {
        if (sleepTimerEndMillis in 1 until System.currentTimeMillis()) {
            sleepOverlay.visibility = View.VISIBLE
            sleepTimerEndMillis = 0L
        }
    }

    private fun wakeFromSleep() {
        sleepOverlay.visibility = View.GONE
    }
}
