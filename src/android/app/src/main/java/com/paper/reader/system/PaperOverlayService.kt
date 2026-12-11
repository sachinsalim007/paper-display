package com.paper.reader.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.paper.reader.MainActivity
import com.paper.reader.PaperApplication
import com.paper.reader.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PaperOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var overlayView: PaperOverlayView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onCreate() {
        activeInstance = this
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        ensureNotificationChannel()
        startForegroundCompat()
        attachOverlayIfPermitted()

        val prefs = (application as PaperApplication).preferences
        serviceScope.launch {
            prefs.settings.collect { settings ->
                if (!settings.paperModeEnabled || !settings.systemOverlayEnabled) {
                    stopSelf()
                } else {
                    overlayView?.updateFromSettings(settings)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            val prefs = (application as PaperApplication).preferences
            prefs.update { it.copy(paperModeEnabled = false) }
            SystemDisplayController.syncSystemMode(this, prefs.settings.value)
            stopSelf()
            return START_NOT_STICKY
        }
        if (overlayView == null) {
            attachOverlayIfPermitted()
        }
        val current = (application as PaperApplication).preferences.settings.value
        overlayView?.updateFromSettings(current)
        overlayView?.visibility = if (appInForeground) View.GONE else View.VISIBLE
        return START_STICKY
    }

    private fun attachOverlayIfPermitted() {
        if (!SystemDisplayController.canDrawOverlays(this) || overlayView != null) return

        val view = PaperOverlayView(this)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            alpha = SystemDisplayController.maxSafeOverlayAlpha(this@PaperOverlayService)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        windowManager?.addView(view, params)
        view.visibility = if (appInForeground) View.GONE else View.VISIBLE
        overlayView = view
        layoutParams = params
    }

    private fun startForegroundCompat() {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, PaperOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_body))
            .setSmallIcon(R.drawable.ic_paper_tile)
            .setContentIntent(openAppIntent)
            .addAction(Notification.Action.Builder(null, "Turn off", stopIntent).build())
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        nm.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        if (activeInstance === this) activeInstance = null
        serviceScope.cancel()
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        overlayView = null
        layoutParams = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "paper_overlay_channel"
        private const val NOTIFICATION_ID = 1042
        private const val ACTION_STOP = "com.paper.reader.action.STOP_OVERLAY"

        @Volatile
        private var appInForeground: Boolean = false

        @Volatile
        private var activeInstance: PaperOverlayService? = null

        fun setAppInForeground(inForeground: Boolean) {
            appInForeground = inForeground
            activeInstance?.let { svc ->
                svc.overlayView?.post {
                    svc.overlayView?.visibility = if (inForeground) View.GONE else View.VISIBLE
                }
            }
        }

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, PaperOverlayService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PaperOverlayService::class.java))
        }
    }
}
