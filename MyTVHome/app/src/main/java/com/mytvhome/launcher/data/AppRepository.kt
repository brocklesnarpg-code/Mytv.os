package com.mytvhome.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.mytvhome.launcher.model.AppInfo
import java.util.Locale

/**
 * Discovers launchable apps (spec section 4) and persists the hidden-apps
 * set and custom sort order so "Hide from Home" / "Move" survive restarts.
 */
class AppRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("mytvhome_apps", Context.MODE_PRIVATE)

    fun loadAllApps(): List<AppInfo> {
        val pm = context.packageManager
        val leanback = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        }
        var resolved = pm.queryIntentActivities(leanback, 0)

        if (resolved.isEmpty()) {
            val fallback = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            resolved = pm.queryIntentActivities(fallback, 0)
        }

        val hidden = hiddenPackages()
        val order = sortOrder()

        return resolved
            .mapNotNull { info ->
                try {
                    val pkg = info.activityInfo.packageName
                    AppInfo(
                        label = info.loadLabel(pm).toString(),
                        packageName = pkg,
                        icon = info.loadIcon(pm),
                        hidden = hidden.contains(pkg),
                        sortIndex = order[pkg] ?: Int.MAX_VALUE
                    )
                } catch (e: PackageManager.NameNotFoundException) {
                    null
                }
            }
            .distinctBy { it.packageName }
            .sortedWith(compareBy({ it.sortIndex }, { it.label.lowercase(Locale.getDefault()) }))
    }

    fun setHidden(packageName: String, hidden: Boolean) {
        val set = hiddenPackages().toMutableSet()
        if (hidden) set.add(packageName) else set.remove(packageName)
        prefs.edit().putStringSet(KEY_HIDDEN, set).apply()
    }

    fun hiddenPackages(): Set<String> = prefs.getStringSet(KEY_HIDDEN, emptySet()) ?: emptySet()

    /** Persists a new manual order after a "Move" drag/placement. */
    fun saveOrder(packagesInOrder: List<String>) {
        val editor = prefs.edit()
        val joined = packagesInOrder.joinToString(",")
        editor.putString(KEY_ORDER, joined)
        editor.apply()
    }

    private fun sortOrder(): Map<String, Int> {
        val raw = prefs.getString(KEY_ORDER, null) ?: return emptyMap()
        return raw.split(",").filter { it.isNotBlank() }
            .mapIndexed { index, pkg -> pkg to index }
            .toMap()
    }

    fun launchIntentFor(packageName: String): Intent? =
        context.packageManager.getLaunchIntentForPackage(packageName)

    fun uninstallIntentFor(packageName: String): Intent =
        Intent(Intent.ACTION_DELETE).apply {
            data = android.net.Uri.parse("package:$packageName")
        }

    fun appInfoIntentFor(packageName: String): Intent =
        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.parse("package:$packageName")
        }

    companion object {
        private const val KEY_HIDDEN = "hidden_packages"
        private const val KEY_ORDER = "sort_order"
    }
}
