package com.paper.reader.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.paper.reader.MainActivity
import com.paper.reader.PaperApplication
import com.paper.reader.R
import com.paper.reader.data.InstalledAppsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Enforces Power Saver Mode app restrictions while the screen is on (requires Usage Access).
 * Redirects any launched app outside (Phone, Messages, Camera, Settings, Paper, and up to 6 user-selected apps)
 * back to Paper's Power Saver Home screen. Pauses polling completely when screen turns off.
 */
class PowerSaverGuardService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private var essentialPackages: Set<String> = emptySet()

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> startMonitorLoop()
                Intent.ACTION_SCREEN_OFF -> stopMonitorLoop()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        startForegroundCompat()

        registerReceiver(
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            }
        )

        scope.launch {
            val apps = InstalledAppsRepository.loadLaunchableApps(this@PowerSaverGuardService)
            essentialPackages = InstalledAppsRepository.resolveEssentialApps(this@PowerSaverGuardService, apps)
                .essentialPackages
        }

        val prefs = (application as PaperApplication).preferences
        scope.launch {
            prefs.settings.collect { settings ->
                if (!settings.powerSaverEnabled || !SystemDisplayController.hasUsageStatsPermission(this@PowerSaverGuardService)) {
                    stopSelf()
                }
            }
        }

        val pm = getSystemService(PowerManager::class.java)
        if (pm?.isInteractive != false) {
            startMonitorLoop()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_EXIT_POWER_SAVER) {
            val prefs = (application as PaperApplication).preferences
            prefs.update { it.withPowerSaverToggled(false) }
            SystemDisplayController.syncSystemMode(this, prefs.settings.value)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun startMonitorLoop() {
        if (monitorJob?.isActive == true) return
        monitorJob = scope.launch {
            val usm = getSystemService(UsageStatsManager::class.java)
            val prefs = (application as PaperApplication).preferences
            var lastCheckedTime = System.currentTimeMillis() - 2_000L

            while (isActive) {
                delay(1_800L)
                val settings = prefs.settings.value
                if (!settings.powerSaverEnabled || usm == null) break

                val now = System.currentTimeMillis()
                val events = usm.queryEvents((lastCheckedTime - 1_000L).coerceAtLeast(0L), now)
                lastCheckedTime = now

                var latestForegroundPkg: String? = null
                val event = UsageEvents.Event()
                while (events.hasNextEvent()) {
                    events.getNextEvent(event)
                    val isResume = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                    } else {
                        @Suppress("DEPRECATION")
                        event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                    }
                    if (isResume) {
                        latestForegroundPkg = event.packageName
                    }
                }

                val pkg = latestForegroundPkg ?: continue
                if (!isPackageAllowed(pkg, settings.powerSaverAllowedPackages)) {
                    val blockIntent = Intent(this@PowerSaverGuardService, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        putExtra(EXTRA_BLOCKED_PACKAGE, pkg)
                    }
                    startActivity(blockIntent)
                }
            }
        }
    }

    private fun stopMonitorLoop() {
        monitorJob?.cancel()
        monitorJob = null
    }

    private fun isPackageAllowed(packageName: String, customAllowed: List<String>): Boolean {
        if (packageName == this.packageName) return true
        if (packageName in SYSTEM_EXEMPT_PACKAGES) return true
        if (packageName in essentialPackages) return true
        if (packageName in customAllowed) return true
        return false
    }

    private fun startForegroundCompat() {
        val openHomeIntent = PendingIntent.getActivity(
            this,
            30,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val exitIntent = PendingIntent.getService(
            this,
            31,
            Intent(this, PowerSaverGuardService::class.java).setAction(ACTION_EXIT_POWER_SAVER),
            PendingIntent.FLAG_IMMUTABLE
        )
        val count = (application as PaperApplication).preferences.settings.value.powerSaverAllowedPackages.size

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Paper Power Saver Active")
            .setContentText("Restricted to 4 essentials + $count/6 selected apps.")
            .setSmallIcon(R.drawable.ic_paper_tile)
            .setContentIntent(openHomeIntent)
            .addAction(Notification.Action.Builder(null, "Turn off", exitIntent).build())
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Paper Power Saver Guard",
            NotificationManager.IMPORTANCE_LOW
        )
        nm.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        stopMonitorLoop()
        runCatching { unregisterReceiver(screenReceiver) }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "paper_power_saver_channel"
        private const val NOTIFICATION_ID = 1043
        private const val ACTION_EXIT_POWER_SAVER = "com.paper.reader.action.EXIT_POWER_SAVER"
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"

        private val SYSTEM_EXEMPT_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.incallui",
            "com.samsung.android.incallui",
            "com.google.android.dialer",
            "com.android.server.telecom",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
            "com.samsung.android.app.telephonyui"
        )

        fun start(context: Context) {
            context.startForegroundService(Intent(context, PowerSaverGuardService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PowerSaverGuardService::class.java))
        }
    }
}
