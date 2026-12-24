package com.ibrahimdalxa.targetuninstaller

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri

/** One installed, launchable app. */
data class AppEntry(
    val label: String,
    val packageName: String
)

object AppCatalog {

    /**
     * All launchable apps except this one, sorted by label.
     * Includes updated system apps that have a launcher entry;
     * system apps without a launcher entry never appear.
     */
    fun launchableApps(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val resolved = pm.queryIntentActivities(intent, 0)
        val byPackage = LinkedHashMap<String, AppEntry>()
        for (info in resolved) {
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName) continue
            if (byPackage.containsKey(pkg)) continue
            val label = info.loadLabel(pm).toString().trim()
            if (label.isEmpty()) continue
            byPackage[pkg] = AppEntry(label, pkg)
        }
        return byPackage.values.sortedBy { it.label.lowercase() }
    }

    fun iconFor(context: Context, packageName: String): Drawable? =
        try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }

    /**
     * Match a home-screen icon label to an installed app.
     * Tries, in order: exact, case-insensitive, then prefix either way.
     * [excludePackage] is the launcher itself, never a target.
     */
    fun matchLabel(
        context: Context,
        rawLabel: String,
        excludePackage: String?
    ): AppEntry? {
        val candidates = labelVariants(rawLabel)
        if (candidates.isEmpty()) return null
        val apps = launchableApps(context).filter { it.packageName != excludePackage }
        if (apps.isEmpty()) return null

        for (candidate in candidates) {
            apps.firstOrNull { it.label == candidate }?.let { return it }
        }
        for (candidate in candidates) {
            apps.firstOrNull { it.label.equals(candidate, ignoreCase = true) }
                ?.let { return it }
        }
        for (candidate in candidates) {
            if (candidate.length < 3) continue
            apps.firstOrNull {
                it.label.startsWith(candidate, ignoreCase = true) ||
                    candidate.startsWith(it.label, ignoreCase = true)
            }?.let { return it }
        }
        return null
    }

    /**
     * Launcher content descriptions often look like
     * "WhatsApp, 3 notifications" or "WhatsApp. Double tap to open".
     * Produce the full string plus the part before the first
     * comma / full stop so matching still finds the app.
     */
    private fun labelVariants(raw: String): List<String> {
        val full = raw.trim()
        if (full.isEmpty()) return emptyList()
        val variants = linkedSetOf(full)
        val cut = full.indexOfFirst { it == ',' || it == '.' || it == '\n' }
        if (cut > 0) variants.add(full.substring(0, cut).trim())
        return variants.filter { it.isNotEmpty() }
    }

    /** Fire Android's own uninstall confirmation dialog. */
    fun requestUninstall(context: Context, packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
