package com.r0madeus.diminity

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class DiminityQuickSettingsTile : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val isServiceRunning = DimOverlayService.isRunning.value

        if (isServiceRunning) {
            val intent = Intent(this, DimOverlayService::class.java).apply {
                action = DimOverlayService.ACTION_STOP
            }
            startService(intent)
        } else {
            val hasOverlayPermission = try {
                Settings.canDrawOverlays(this)
            } catch (_: Exception) {
                false
            }

            if (hasOverlayPermission) {
                val intent = Intent(this, DimOverlayService::class.java).apply {
                    action = DimOverlayService.ACTION_START
                }
                startForegroundService(intent)
            } else {
                val intent = Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val pendingIntent = PendingIntent.getActivity(
                        this,
                        0,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    startActivityAndCollapse(pendingIntent)
                } else {
                    startActivityAndCollapseLegacy(intent)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startActivityAndCollapseLegacy(intent: Intent) {
        startActivityAndCollapse(intent)
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val isServiceRunning = DimOverlayService.isRunning.value
        tile.label = getString(R.string.qs_tile_label)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_stat_diminity)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (isServiceRunning) {
                getString(R.string.qs_tile_subtitle_active)
            } else {
                getString(R.string.qs_tile_subtitle_inactive)
            }
        }
        tile.state = if (isServiceRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
