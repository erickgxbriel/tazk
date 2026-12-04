package com.aionfy.app.ui.focus

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.aionfy.app.AionfyApplication
import com.aionfy.app.R

class FocusQuickSettingsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val engine = (application as AionfyApplication).container.focusTimerEngine
        when (engine.state.value.phase) {
            FocusPhase.IDLE,
            FocusPhase.PAUSED,
            FocusPhase.BREAK_PAUSED,
            FocusPhase.RUNNING,
            FocusPhase.BREAK_RUNNING -> engine.togglePlayPause()
            FocusPhase.FOCUS_COMPLETED -> engine.startBreakFromAlert()
            FocusPhase.BREAK_COMPLETED -> engine.startNextPomodoroFromAlert()
        }
        FocusForegroundService.sync(this)
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val state = (application as AionfyApplication).container.focusTimerEngine.state.value
        val formattedTime = formatTimerSeconds(state.displaySeconds)

        tile.label = getString(R.string.qs_tile_focus_label)
        when (state.phase) {
            FocusPhase.RUNNING, FocusPhase.BREAK_RUNNING -> {
                tile.state = Tile.STATE_ACTIVE
                tile.subtitle = formattedTime
            }
            FocusPhase.PAUSED, FocusPhase.BREAK_PAUSED -> {
                tile.state = Tile.STATE_INACTIVE
                tile.subtitle = "${getString(R.string.focus_phase_paused)} · $formattedTime"
            }
            FocusPhase.FOCUS_COMPLETED -> {
                tile.state = Tile.STATE_ACTIVE
                tile.subtitle = getString(R.string.focus_done_title)
            }
            FocusPhase.BREAK_COMPLETED -> {
                tile.state = Tile.STATE_ACTIVE
                tile.subtitle = getString(R.string.break_done_title)
            }
            FocusPhase.IDLE -> {
                tile.state = Tile.STATE_INACTIVE
                tile.subtitle = formatTimerSeconds(state.focusDurationMinutes * 60)
            }
        }
        tile.updateTile()
    }
}
