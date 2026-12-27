package com.zonehunterx.kaanch.widget

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.zonehunterx.kaanch.MusicApp
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.CrashLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Quick Settings tile: shows the current track and toggles play/pause without opening the app. */
class QuickTile : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext
        scope.launch {
            togglePlaybackFromSystem(app)
            delay(250L)
            refreshNow()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun refresh() {
        scope.launch { refreshNow() }
    }

    private suspend fun refreshNow() {
        runCatching {
            val (key, playing) = WidgetState.read(applicationContext)
            var title = ""
            if (key != null) {
                val app = applicationContext as? MusicApp
                title = app?.container?.let { container ->
                    runCatching { container.libraryRepository.songDao.findByKey(key) }.getOrNull()?.let { song ->
                        song.title.ifBlank { song.fileName }
                    }
                }.orEmpty()
            }
            val tile = qsTile ?: return@runCatching
            tile.label = getString(R.string.tile_label)
            tile.subtitle = title.ifBlank { getString(R.string.widget_nothing_playing) }
            tile.state = if (playing) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.icon = Icon.createWithResource(this@QuickTile, R.drawable.ic_tile_music)
            tile.updateTile()
        }.onFailure { CrashLog.log("QuickTile", "refresh", it) }
    }
}
