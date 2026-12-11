package com.paper.reader.system

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.paper.reader.PaperApplication

/**
 * Android Quick Settings Tile allowing one-tap toggle of full-phone Paper Mode from anywhere.
 */
class PaperTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val prefs = (application as PaperApplication).preferences
        val current = prefs.settings.value

        if (!SystemDisplayController.canDrawOverlays(this)) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pending = PendingIntent.getActivity(
                    this,
                    201,
                    permIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                startActivityAndCollapse(pending)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(permIntent)
            }
            return
        }

        val nextEnabled = !current.paperModeEnabled
        prefs.update { settings ->
            settings.copy(paperModeEnabled = nextEnabled)
        }

        val updated = prefs.settings.value
        SystemDisplayController.syncSystemMode(this, updated)
        refreshTileState()
    }

    private fun refreshTileState() {
        val tile = qsTile ?: return
        val settings = (application as PaperApplication).preferences.settings.value
        val canOverlay = SystemDisplayController.canDrawOverlays(this)
        val isFullPhoneActive = settings.paperModeEnabled && settings.systemOverlayEnabled && canOverlay

        tile.state = if (isFullPhoneActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Paper Mode"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                !canOverlay -> "Tap to allow overlay"
                isFullPhoneActive -> "${settings.paperTone.label} · Full Screen"
                else -> "Off"
            }
        }
        tile.updateTile()
    }
}
