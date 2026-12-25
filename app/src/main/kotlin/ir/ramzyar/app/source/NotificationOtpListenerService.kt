package ir.ramzyar.app.source

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dagger.hilt.android.AndroidEntryPoint
import ir.ramzyar.app.coordinator.OtpPresentationCoordinator
import ir.ramzyar.core.data.di.ApplicationScope
import ir.ramzyar.core.data.settings.SettingsRepository
import ir.ramzyar.core.model.OtpSourceType
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class NotificationOtpListenerService : NotificationListenerService(), OtpSource {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var coordinator: OtpPresentationCoordinator

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    @Volatile
    private var listenerConnected: Boolean = false

    override val sourceType: OtpSourceType = OtpSourceType.NOTIFICATION

    override val isEnabled: Boolean
        get() = listenerConnected

    override fun onListenerConnected() {
        super.onListenerConnected()
        listenerConnected = true
    }

    override fun onListenerDisconnected() {
        listenerConnected = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkgName = sbn.packageName ?: return
        if (pkgName == packageName) return
        if (sbn.isOngoing) return

        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

        val body = combineNotificationText(
            title = title,
            text = text,
            bigText = bigText,
            subText = subText
        )
        if (body.isBlank()) return

        val sender = title.ifBlank { pkgName }
        val receivedAtMillis = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

        scope.launch {
            try {
                val settings = settingsRepository.getCurrentSettings()
                if (!settings.notificationListenerEnabled) return@launch
                if (pkgName !in settings.allowedNotificationPackages) return@launch

                coordinator.handleIncomingRaw(
                    sender = sender,
                    body = body,
                    receivedAtMillis = receivedAtMillis,
                    source = OtpSourceType.NOTIFICATION,
                    triggerOverlay = true
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep listener resilient against malformed notifications or transient errors.
            }
        }
    }

    private fun combineNotificationText(
        title: String,
        text: String,
        bigText: String,
        subText: String
    ): String {
        val parts = LinkedHashSet<String>(4)
        if (title.isNotEmpty()) parts.add(title)
        if (bigText.isNotEmpty()) {
            parts.add(bigText)
            if (text.isNotEmpty() && !bigText.contains(text)) {
                parts.add(text)
            }
        } else if (text.isNotEmpty()) {
            parts.add(text)
        }
        if (subText.isNotEmpty() && parts.none { it.contains(subText) }) {
            parts.add(subText)
        }
        return parts.joinToString(separator = "\n").trim()
    }
}
