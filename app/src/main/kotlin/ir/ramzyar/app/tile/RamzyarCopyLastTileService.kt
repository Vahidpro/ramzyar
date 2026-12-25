package ir.ramzyar.app.tile

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import dagger.hilt.android.AndroidEntryPoint
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.core.data.clipboard.ClipboardHelper
import ir.ramzyar.core.data.di.ApplicationScope
import ir.ramzyar.core.data.repository.OtpRepository
import ir.ramzyar.core.data.settings.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class RamzyarCopyLastTileService : TileService() {

    @Inject
    lateinit var otpRepository: OtpRepository

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var clipboardHelper: ClipboardHelper

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            try {
                val settings = settingsRepository.getCurrentSettings()
                val latest = otpRepository.getLatestActiveOtp()
                withContext(Dispatchers.Main.immediate) {
                    val tile = qsTile ?: return@withContext
                    tile.state = Tile.STATE_INACTIVE
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = latest?.service?.displayName(settings.language) ?: ""
                    }
                    tile.updateTile()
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
        val appContext = applicationContext
        scope.launch {
            try {
                val settings = settingsRepository.getCurrentSettings()
                val strings = AppStrings.forLanguage(settings.language)
                val latest = otpRepository.getLatestActiveOtp()

                if (latest != null) {
                    val copied = withContext(Dispatchers.Main.immediate) {
                        clipboardHelper.copyOtp(latest.code, settings)
                    }
                    if (copied) {
                        if (latest.id > 0L) {
                            otpRepository.markCopied(latest.id)
                        }
                        withContext(Dispatchers.Main.immediate) {
                            Toast.makeText(
                                appContext,
                                strings.copiedToast(latest.code),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                } else {
                    withContext(Dispatchers.Main.immediate) {
                        Toast.makeText(
                            appContext,
                            strings.noActiveOtpToast,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep tile resilient against transient system/clipboard failures.
            }
        }
    }
}
