package ir.ramzyar.app.source

import ir.ramzyar.core.model.OtpSourceType

/**
 * Extensible contract for OTP ingestion sources.
 *
 * Currently SMS broadcasts are handled by [SmsOtpReceiver]. Future sources—such as a
 * `NotificationOtpSource` backed by `NotificationListenerService` for messenger or app
 * notifications—can implement this interface and forward parsed OTPs into
 * `OtpPresentationCoordinator`.
 */
interface OtpSource {
    val sourceType: OtpSourceType
    val isEnabled: Boolean
}
