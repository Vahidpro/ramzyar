package ir.ramzyar.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import dagger.hilt.android.AndroidEntryPoint
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.core.data.clipboard.ClipboardHelper
import ir.ramzyar.core.data.di.ApplicationScope
import ir.ramzyar.core.data.repository.OtpRepository
import ir.ramzyar.core.data.settings.SettingsRepository
import ir.ramzyar.core.designsystem.components.formatOtpCode
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class CopyOtpActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var clipboardHelper: ClipboardHelper

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var otpRepository: OtpRepository

    @Inject
    lateinit var notificationManager: OtpNotificationManager

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent?) {
        val code = intent?.getStringExtra(OtpNotificationManager.EXTRA_CODE)
        if (code.isNullOrBlank()) return

        val otpId = intent.getLongExtra(OtpNotificationManager.EXTRA_OTP_ID, 0L)
        val notificationId = intent.getIntExtra(OtpNotificationManager.EXTRA_NOTIFICATION_ID, 0)
        val appContext = context.applicationContext

        val pendingResult = goAsync()
        scope.launch {
            try {
                val settings = settingsRepository.getCurrentSettings()
                val copied = withContext(Dispatchers.Main.immediate) {
                    clipboardHelper.copyOtp(code, settings)
                }
                if (copied) {
                    if (otpId > 0L) {
                        otpRepository.markCopied(otpId)
                    }
                    if (notificationId > 0) {
                        notificationManager.cancelNotification(notificationId)
                    }
                    val strings = AppStrings.forLanguage(settings.language)
                    withContext(Dispatchers.Main.immediate) {
                        Toast.makeText(
                            appContext,
                            strings.copiedToast(formatOtpCode(code)),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep receiver resilient against transient system/clipboard failures.
            } finally {
                pendingResult.finish()
            }
        }
    }
}
