package com.northfield.pourscale.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.northfield.pourscale.MainActivity
import com.northfield.pourscale.data.local.PourScaleDatabase
import com.northfield.pourscale.data.preferences.AppPreferencesRepository
import com.northfield.pourscale.domain.EventScalerEngine
import com.northfield.pourscale.domain.EventScalerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PourTileService : TileService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        refreshTileSummary(cyclePhase = false)
    }

    override fun onClick() {
        super.onClick()
        refreshTileSummary(cyclePhase = true)
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            action = "com.northfield.pourscale.ACTION_OPEN_QUOTE"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pending)
        } else {
            launchLegacyTile(launchIntent)
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun launchLegacyTile(launchIntent: Intent) {
        startActivityAndCollapse(launchIntent)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun refreshTileSummary(cyclePhase: Boolean) {
        serviceScope.launch {
            val prefsRepo = AppPreferencesRepository(applicationContext)
            val phase = if (cyclePhase) prefsRepo.cycleTilePhase() else prefsRepo.getSnapshot().tileChecklistPhase
            val prefs = prefsRepo.getSnapshot()
            val dao = PourScaleDatabase.getInstance(applicationContext).eventPlanDao()
            val event = dao.getById(prefs.activeEventId)?.toDomain()
                ?: dao.getAll().firstOrNull()?.toDomain()
                ?: EventScalerInput()
            val result = EventScalerEngine.calculate(event)

            val subtitle = when (phase) {
                0 -> "${event.guestCount}g · ${result.equipment.totalBottles750ml} btls"
                1 -> "${result.equipment.totalIceLbs} lb ice · ${result.equipment.coolers60Qt} coolers"
                else -> "${result.equipment.glasswareRacks25} racks · ${result.equipment.fullChafingPans} pans"
            }

            qsTile?.apply {
                state = Tile.STATE_ACTIVE
                label = "PourScale"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    this.subtitle = subtitle
                }
                updateTile()
            }
        }
    }
}
