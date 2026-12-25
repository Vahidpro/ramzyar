package ir.ramzyar.app.source

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.SmsMessage
import dagger.hilt.android.AndroidEntryPoint
import ir.ramzyar.app.coordinator.OtpPresentationCoordinator
import ir.ramzyar.core.data.di.ApplicationScope
import ir.ramzyar.core.model.OtpSourceType
import ir.ramzyar.core.parser.OtpParserEngine
import javax.inject.Inject
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SmsOtpReceiver : BroadcastReceiver() {

    @Inject
    lateinit var parserEngine: OtpParserEngine

    @Inject
    lateinit var coordinator: OtpPresentationCoordinator

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val mergedMessages = mergeMultiPartMessages(messages)
        if (mergedMessages.isEmpty()) return

        val pendingResult = goAsync()
        scope.launch {
            try {
                for (sms in mergedMessages) {
                    if (sms.body.isBlank()) continue
                    val parsed = parserEngine.parseRaw(
                        sender = sms.sender,
                        body = sms.body,
                        receivedAtMillis = sms.timestampMillis,
                        source = OtpSourceType.SMS
                    )
                    if (parsed != null) {
                        coordinator.onOtpReceived(parsed, triggerOverlay = true)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Swallow unexpected errors so broadcast completion never crashes the process.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun mergeMultiPartMessages(messages: Array<SmsMessage>): List<MergedSms> {
        val grouped = LinkedHashMap<String, MutableList<SmsMessage>>()
        for (part in messages) {
            val sender = part.displayOriginatingAddress
                ?: part.originatingAddress
                ?: ""
            grouped.getOrPut(sender) { mutableListOf() }.add(part)
        }

        val now = System.currentTimeMillis()
        return grouped.map { (sender, parts) ->
            val mergedBody = buildString {
                for (part in parts) {
                    val text = part.displayMessageBody ?: part.messageBody
                    if (!text.isNullOrEmpty()) {
                        append(text)
                    }
                }
            }
            val smsTimestamp = parts.maxOfOrNull { it.timestampMillis }
                ?.takeIf { it > 0L && abs(now - it) <= MAX_CLOCK_SKEW_MILLIS }
                ?: now

            MergedSms(
                sender = sender,
                body = mergedBody,
                timestampMillis = smsTimestamp
            )
        }
    }

    private data class MergedSms(
        val sender: String,
        val body: String,
        val timestampMillis: Long
    )

    companion object {
        private const val MAX_CLOCK_SKEW_MILLIS: Long = 60_000L
    }
}
