package ir.ramzyar.app.coordinator

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.ramzyar.app.notification.OtpNotificationManager
import ir.ramzyar.app.overlay.OverlayWindowController
import ir.ramzyar.app.widget.RamzyarWidgetProvider
import ir.ramzyar.core.data.clipboard.ClipboardHelper
import ir.ramzyar.core.data.di.ApplicationScope
import ir.ramzyar.core.data.repository.OtpRepository
import ir.ramzyar.core.data.repository.RuleRepository
import ir.ramzyar.core.data.settings.SettingsRepository
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.OtpSourceType
import ir.ramzyar.core.parser.OtpParserEngine
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Singleton
class OtpPresentationCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val otpRepository: OtpRepository,
    private val ruleRepository: RuleRepository,
    private val settingsRepository: SettingsRepository,
    private val clipboardHelper: ClipboardHelper,
    private val parserEngine: OtpParserEngine,
    private val overlayWindowController: OverlayWindowController,
    private val notificationManager: OtpNotificationManager,
    @ApplicationScope private val scope: CoroutineScope
) {

    suspend fun handleIncomingRaw(
        sender: String,
        body: String,
        receivedAtMillis: Long,
        source: OtpSourceType,
        triggerOverlay: Boolean = true
    ): OtpMessage? {
        val settings = settingsRepository.getCurrentSettings()
        val customRules = ruleRepository.getEnabledCustomRules()
        val ignoredSenders = ruleRepository.getIgnoredSenderPatterns()
        val thresholdToman = if (settings.securityGuardEnabled) {
            settings.highAmountThresholdToman
        } else {
            0L
        }

        val parsed = parserEngine.parseRaw(
            sender = sender,
            body = body,
            receivedAtMillis = receivedAtMillis,
            source = source,
            customRules = customRules,
            ignoredSenders = ignoredSenders,
            highAmountThresholdToman = thresholdToman
        ) ?: return null

        onOtpReceived(parsed, triggerOverlay = triggerOverlay)
        return parsed
    }

    suspend fun onOtpReceived(otp: OtpMessage, triggerOverlay: Boolean = true) {
        val settings = settingsRepository.getCurrentSettings()
        val isDup = otp.source != OtpSourceType.SIMULATED &&
            otpRepository.isRecentDuplicate(otp.code)

        val storedId = otpRepository.saveOtp(otp, settings.historyTtl)
        var savedOtp = if (storedId > 0L) otp.copy(id = storedId) else otp
        notifyWidgetChanged()

        if (isDup) {
            return
        }

        val shouldSuppressPopup = otp.source != OtpSourceType.SIMULATED && (
            settings.isPaused || settings.isWithinQuietHours(currentMinuteOfDay())
        )
        val isHighRisk = settings.securityGuardEnabled && savedOtp.riskLevel.isHighRisk

        var autoCopied = false
        if (settings.autoCopyEnabled && !isHighRisk) {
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

        if (triggerOverlay && !shouldSuppressPopup) {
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

    suspend fun simulateSms(sender: String, body: String): OtpMessage? =
        handleIncomingRaw(
            sender = sender,
            body = body,
            receivedAtMillis = System.currentTimeMillis(),
            source = OtpSourceType.SIMULATED,
            triggerOverlay = true
        )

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

    fun notifyWidgetChanged() {
        RamzyarWidgetProvider.requestUpdate(context)
    }

    private fun currentMinuteOfDay(): Int {
        val calendar = Calendar.getInstance()
        return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    }
}
