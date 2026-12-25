package ir.ramzyar.app.tile

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dagger.hilt.android.AndroidEntryPoint
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.core.data.di.ApplicationScope
import ir.ramzyar.core.data.settings.SettingsRepository
import ir.ramzyar.core.model.AppSettings
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class RamzyarToggleTileService : TileService() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            try {
                val settings = settingsRepository.getCurrentSettings()
                withContext(Dispatchers.Main.immediate) {
                    applyTileState(settings)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep tile resilient against transient system errors.
            }
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            try {
                var updated: AppSettings? = null
                settingsRepository.updateSettings { current ->
                    current.copy(isPaused = !current.isPaused).also { updated = it }
                }
                val settings = updated ?: settingsRepository.getCurrentSettings()
                withContext(Dispatchers.Main.immediate) {
                    applyTileState(settings)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep tile resilient against transient system errors.
            }
        }
    }

    private fun applyTileState(settings: AppSettings) {
        val tile = qsTile ?: return
        val strings = AppStrings.forLanguage(settings.language)
        tile.label = strings.appName
        tile.state = if (settings.isPaused) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (settings.isPaused) {
                strings.tilePausedSubtitle
            } else {
                strings.tileActiveSubtitle
            }
        }
        tile.updateTile()
    }
}
