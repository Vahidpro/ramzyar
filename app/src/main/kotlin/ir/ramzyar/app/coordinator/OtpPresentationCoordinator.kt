package ir.ramzyar.app.coordinator

import ir.ramzyar.app.notification.OtpNotificationManager
import ir.ramzyar.app.overlay.OverlayWindowController
import ir.ramzyar.core.data.clipboard.ClipboardHelper
import ir.ramzyar.core.data.di.ApplicationScope
import ir.ramzyar.core.data.repository.OtpRepository
import ir.ramzyar.core.data.settings.SettingsRepository
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.OtpSourceType
import ir.ramzyar.core.parser.OtpParserEngine
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Singleton
class OtpPresentationCoordinator @Inject constructor(
    private val otpRepository: OtpRepository,
    private val settingsRepository: SettingsRepository,
    private val clipboardHelper: ClipboardHelper,
    private val parserEngine: OtpParserEngine,
    private val overlayWindowController: OverlayWindowController,
    private val notificationManager: OtpNotificationManager,
    @ApplicationScope private val scope: CoroutineScope
) {

    suspend fun onOtpReceived(otp: OtpMessage, triggerOverlay: Boolean = true) {
        val settings = settingsRepository.getCurrentSettings()
        val storedId = otpRepository.saveOtp(otp, settings.historyTtl)
        var savedOtp = if (storedId > 0L) otp.copy(id = storedId) else otp

        var autoCopied = false
        if (settings.autoCopyEnabled) {
            val copied = withContext(Dispatchers.Main.immediate) {
                clipboardHelper.copyOtp(savedOtp.code, settings)
            }
            if (copied) {
                autoCopied = true
                if (savedOtp.id > 0L) {
                    otpRepository.markCopied(savedOtp.id)
                }
                savedOtp = savedOtp.copy(isCopied = true)
            }
        }

        if (triggerOverlay) {
            val targetOtp = savedOtp
            val overlayShown = withContext(Dispatchers.Main.immediate) {
                overlayWindowController.show(
                    otp = targetOtp,
                    settings = settings,
                    autoCopied = autoCopied,
                    onCopyClick = { copyOtp(targetOtp) },
                    onDismiss = {}
                )
            }
            if (!overlayShown && settings.notificationFallbackEnabled) {
                notificationManager.showOtpNotification(targetOtp, settings)
            }
        }
    }

    suspend fun simulateSms(sender: String, body: String): OtpMessage? {
        val parsed = parserEngine.parseRaw(
            sender = sender,
            body = body,
            receivedAtMillis = System.currentTimeMillis(),
            source = OtpSourceType.SIMULATED
        ) ?: return null

        onOtpReceived(parsed, triggerOverlay = true)
        return parsed
    }

    fun copyOtp(otp: OtpMessage) {
        scope.launch {
            val settings = settingsRepository.getCurrentSettings()
            val copied = withContext(Dispatchers.Main.immediate) {
                clipboardHelper.copyOtp(otp.code, settings)
            }
            if (copied && otp.id > 0L) {
                otpRepository.markCopied(otp.id)
            }
        }
    }

    fun dismissOverlay() {
        overlayWindowController.dismiss()
    }
}
