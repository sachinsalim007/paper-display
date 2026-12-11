package com.paper.reader.system

import android.app.Activity
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.StatusBarManager
import android.app.role.RoleManager
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.input.InputManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.service.quicksettings.TileService
import android.view.KeyEvent
import com.paper.reader.R
import com.paper.reader.data.PaperSettings
import com.paper.reader.data.RefreshStyle

object SystemDisplayController {

    private const val BACKUP_PREFS = "paper_system_backup"
    private const val KEY_BACKUP_SAVED = "backup_saved"
    private const val KEY_PREV_DALTONIZER_ENABLED = "prev_daltonizer_enabled"
    private const val KEY_PREV_DALTONIZER_MODE = "prev_daltonizer_mode"
    private const val KEY_PREV_ANIMATOR_SCALE = "prev_animator_scale"
    private const val KEY_PREV_TRANSITION_SCALE = "prev_transition_scale"
    private const val KEY_PREV_WINDOW_SCALE = "prev_window_scale"

    const val ADB_MONOCHROME_COMMAND =
        "adb shell pm grant com.paper.reader android.permission.WRITE_SECURE_SETTINGS"

    fun canDrawOverlays(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openColorCorrectionSettings(context: Context) {
        val intent = Intent("android.settings.COLOR_CORRECTION_SETTINGS")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fallback = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            runCatching { context.startActivity(fallback) }
        }
    }

    fun hasWriteSecureSettings(context: Context): Boolean {
        return context.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED
    }

    /**
     * Returns the safe window opacity for SYSTEM_ALERT_WINDOW so Android 12+ does not
     * block touches to apps underneath the Paper overlay.
     */
    fun maxSafeOverlayAlpha(context: Context): Float {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val inputManager = context.getSystemService(InputManager::class.java)
            (inputManager?.maximumObscuringOpacityForTouch ?: 0.8f).coerceAtMost(0.78f)
        } else {
            0.85f
        }
    }

    fun syncSystemMode(context: Context, settings: PaperSettings) {
        val overlayActive = settings.paperModeEnabled && settings.systemOverlayEnabled
        if (overlayActive && canDrawOverlays(context)) {
            PaperOverlayService.startOrUpdate(context)
        } else {
            PaperOverlayService.stop(context)
        }

        if (settings.powerSaverEnabled && hasUsageStatsPermission(context)) {
            PowerSaverGuardService.start(context)
        } else {
            PowerSaverGuardService.stop(context)
        }

        if (settings.useSystemGrayscaleIfGranted && hasWriteSecureSettings(context)) {
            applySecureDisplayTweaks(context, settings.paperModeEnabled)
        }

        runCatching {
            TileService.requestListeningState(
                context,
                ComponentName(context, PaperTileService::class.java)
            )
        }
    }

    fun forceRestoreNormalDisplay(context: Context) {
        if (hasWriteSecureSettings(context)) {
            applySecureDisplayTweaks(context, enablePaper = false)
        }
        PaperOverlayService.stop(context)
        PowerSaverGuardService.stop(context)
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openBatterySaverSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun isSystemPowerSaveMode(context: Context): Boolean {
        return context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
    }

    private fun applySecureDisplayTweaks(context: Context, enablePaper: Boolean) {
        runCatching {
            val cr = context.contentResolver
            val backup = context.applicationContext.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE)

            if (enablePaper) {
                if (!backup.getBoolean(KEY_BACKUP_SAVED, false)) {
                    val prevEnabled = Settings.Secure.getInt(cr, "accessibility_display_daltonizer_enabled", 0)
                    val prevMode = Settings.Secure.getInt(cr, "accessibility_display_daltonizer", 12)
                    val prevAnim = Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
                    val prevTrans = Settings.Global.getFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)
                    val prevWin = Settings.Global.getFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, 1f)
                    backup.edit()
                        .putBoolean(KEY_BACKUP_SAVED, true)
                        .putInt(KEY_PREV_DALTONIZER_ENABLED, prevEnabled)
                        .putInt(KEY_PREV_DALTONIZER_MODE, prevMode)
                        .putFloat(KEY_PREV_ANIMATOR_SCALE, prevAnim)
                        .putFloat(KEY_PREV_TRANSITION_SCALE, prevTrans)
                        .putFloat(KEY_PREV_WINDOW_SCALE, prevWin)
                        .apply()
                }
                Settings.Secure.putInt(cr, "accessibility_display_daltonizer_enabled", 1)
                Settings.Secure.putInt(cr, "accessibility_display_daltonizer", 0) // Monochromacy
                Settings.Global.putFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
                Settings.Global.putFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, 0f)
                Settings.Global.putFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, 0f)
            } else {
                var restoreEnabled = backup.getInt(KEY_PREV_DALTONIZER_ENABLED, 0)
                val restoreMode = backup.getInt(KEY_PREV_DALTONIZER_MODE, 12)
                // Avoid restoring stuck monochrome state
                if (restoreEnabled == 1 && (restoreMode == 0 || restoreMode == 12)) {
                    restoreEnabled = 0
                }
                var restoreAnim = backup.getFloat(KEY_PREV_ANIMATOR_SCALE, 1f)
                if (restoreAnim == 0f) restoreAnim = 1f
                var restoreTrans = backup.getFloat(KEY_PREV_TRANSITION_SCALE, 1f)
                if (restoreTrans == 0f) restoreTrans = 1f
                var restoreWin = backup.getFloat(KEY_PREV_WINDOW_SCALE, 1f)
                if (restoreWin == 0f) restoreWin = 1f

                Settings.Secure.putInt(cr, "accessibility_display_daltonizer_enabled", restoreEnabled)
                Settings.Secure.putInt(cr, "accessibility_display_daltonizer", restoreMode)
                Settings.Global.putFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, restoreAnim)
                Settings.Global.putFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, restoreTrans)
                Settings.Global.putFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, restoreWin)

                backup.edit().putBoolean(KEY_BACKUP_SAVED, false).apply()
            }
        }
    }

    /**
     * Hints to the OS display composer to use the lowest supported refresh rate while reading
     * static pages in Paper Mode (especially effective on LTPO OLED panels).
     */
    fun applyWindowRefreshPreference(activity: Activity, settings: PaperSettings) {
        val window = activity.window ?: return
        val params = window.attributes
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val targetHz = when {
                !settings.paperModeEnabled -> 0f
                settings.refreshStyle == RefreshStyle.PAGE_TURN_ONLY -> 10f
                else -> 30f
            }
            if (params.preferredRefreshRate != targetHz) {
                params.preferredRefreshRate = targetHz
                window.attributes = params
            }
        }
    }

    fun readBatterySnapshot(context: Context): BatterySnapshot {
        val bm = context.getSystemService(BatteryManager::class.java)
        val levelPct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val currentMicroAmps = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
        val status = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS) ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return BatterySnapshot(
            levelPercent = levelPct,
            currentMa = currentMicroAmps / 1000f,
            isCharging = isCharging
        )
    }

    fun requestAddQuickSettingsTile(context: Context, onResult: (Boolean) -> Unit = {}) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val statusBarManager = context.getSystemService(StatusBarManager::class.java)
            statusBarManager?.requestAddTileService(
                ComponentName(context, PaperTileService::class.java),
                "Paper Mode",
                Icon.createWithResource(context, R.drawable.ic_paper_tile),
                context.mainExecutor
            ) { code ->
                val ok = code == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                    code == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                onResult(ok)
            }
        } else {
            onResult(false)
        }
    }

    data class BatterySnapshot(
        val levelPercent: Int,
        val currentMa: Float,
        val isCharging: Boolean = false
    )

    data class SystemControlState(
        val wifiConnected: Boolean,
        val bluetoothEnabled: Boolean,
        val airplaneMode: Boolean,
        val quietHoursActive: Boolean,
        val volumePercent: Int,
        val musicActive: Boolean,
        val batteryPercent: Int,
        val isDefaultHome: Boolean
    )

    fun readSystemControlState(context: Context): SystemControlState {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        val wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        val btManager = context.getSystemService(BluetoothManager::class.java)
        val btEnabled = runCatching { btManager?.adapter?.isEnabled == true }.getOrDefault(false)

        val airplane = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        val nm = context.getSystemService(NotificationManager::class.java)
        val dndActive = runCatching {
            val filter = nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
            filter != NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)

        val audio = context.getSystemService(AudioManager::class.java)
        val maxVol = (audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
        val curVol = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 7
        val volPct = ((curVol.toFloat() / maxVol.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val musicActive = audio?.isMusicActive == true

        val battery = readBatterySnapshot(context).levelPercent

        return SystemControlState(
            wifiConnected = wifiConnected,
            bluetoothEnabled = btEnabled,
            airplaneMode = airplane,
            quietHoursActive = dndActive,
            volumePercent = volPct,
            musicActive = musicActive,
            batteryPercent = battery,
            isDefaultHome = isDefaultHomeLauncher(context)
        )
    }

    fun isDefaultHomeLauncher(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    fun createSetHomeLauncherIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openHomeLauncherSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openInternetPanel(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openBluetoothSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openAirplaneSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openNotificationSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun openSoundSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun toggleQuietHours(context: Context): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!nm.isNotificationPolicyAccessGranted) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return false
        }
        val currentlyQuiet = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        val nextFilter = if (currentlyQuiet) {
            NotificationManager.INTERRUPTION_FILTER_ALL
        } else {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        }
        nm.setInterruptionFilter(nextFilter)
        return !currentlyQuiet
    }

    fun toggleFlashlight(context: Context, currentlyOn: Boolean): Boolean {
        val cam = context.getSystemService(CameraManager::class.java) ?: return false
        return runCatching {
            val id = cam.cameraIdList.firstOrNull { camId ->
                cam.getCameraCharacteristics(camId)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            val next = !currentlyOn
            cam.setTorchMode(id, next)
            next
        }.getOrDefault(currentlyOn)
    }

    fun setMediaVolumePercent(context: Context, percent: Int) {
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * maxVol).toInt().coerceIn(0, maxVol)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }

    fun dispatchMediaKey(context: Context, keyCode: Int) {
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    fun applyWindowBrightness(activity: Activity, brightnessPercent: Int) {
        val window = activity.window ?: return
        val params = window.attributes
        params.screenBrightness = (brightnessPercent.coerceIn(5, 100) / 100f)
        window.attributes = params
    }
}
