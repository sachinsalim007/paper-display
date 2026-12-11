package com.paper.reader.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.provider.MediaStore
import android.provider.Settings
import android.provider.Telephony
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(
    val packageName: String,
    val label: String,
    val iconBitmap: Bitmap?
)

data class EssentialApps(
    val phone: InstalledApp?,
    val messages: InstalledApp?,
    val camera: InstalledApp?,
    val settings: InstalledApp?,
    val essentialPackages: Set<String>
)

object InstalledAppsRepository {

    suspend fun loadLaunchableApps(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val selfPackage = context.packageName

        resolveInfos
            .asSequence()
            .filter { it.activityInfo?.packageName != null && it.activityInfo.packageName != selfPackage }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                val bitmap = runCatching { drawableToBitmap(info.loadIcon(pm)) }.getOrNull()
                InstalledApp(
                    packageName = pkg,
                    label = label,
                    iconBitmap = bitmap
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun resolveEssentialApps(context: Context, apps: List<InstalledApp>): EssentialApps {
        val pm = context.packageManager

        fun resolveIntentPkg(intent: Intent): String? {
            return runCatching {
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            }.getOrNull()
        }

        val dialPkg = resolveIntentPkg(Intent(Intent.ACTION_DIAL))
        val smsPkg = runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()
        val camPkg = resolveIntentPkg(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
        val settingsPkg = resolveIntentPkg(Intent(Settings.ACTION_SETTINGS)) ?: "com.android.settings"

        val phoneApp = dialPkg?.let { p -> apps.firstOrNull { it.packageName == p } }
            ?: findBestMatch(apps, listOf("dialer", "phone", "contacts"))
        val messagesApp = smsPkg?.let { p -> apps.firstOrNull { it.packageName == p } }
            ?: findBestMatch(apps, listOf("messaging", "messages", "sms"))
        val cameraApp = camPkg?.let { p -> apps.firstOrNull { it.packageName == p } }
            ?: findBestMatch(apps, listOf("camera"))
        val settingsApp = apps.firstOrNull { it.packageName == settingsPkg }
            ?: findBestMatch(apps, listOf("com.android.settings", "settings"))

        val essentialSet = buildSet {
            dialPkg?.let(::add)
            smsPkg?.let(::add)
            camPkg?.let(::add)
            add(settingsPkg)
            phoneApp?.packageName?.let(::add)
            messagesApp?.packageName?.let(::add)
            cameraApp?.packageName?.let(::add)
            settingsApp?.packageName?.let(::add)
            add("com.android.settings")
        }

        return EssentialApps(
            phone = phoneApp,
            messages = messagesApp,
            camera = cameraApp,
            settings = settingsApp,
            essentialPackages = essentialSet
        )
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun launchEssential(context: Context, app: InstalledApp?, fallbackAction: String): Boolean {
        if (app != null && launchApp(context, app.packageName)) return true
        return runCatching {
            context.startActivity(Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    fun findBestMatch(apps: List<InstalledApp>, keywords: List<String>): InstalledApp? {
        for (kw in keywords) {
            val match = apps.firstOrNull {
                it.packageName.contains(kw, ignoreCase = true) ||
                    it.label.contains(kw, ignoreCase = true)
            }
            if (match != null) return match
        }
        return null
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int = 96): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap
    }
}
