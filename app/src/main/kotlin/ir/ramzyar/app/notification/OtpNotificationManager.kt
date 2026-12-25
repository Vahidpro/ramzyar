package ir.ramzyar.app.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.ramzyar.app.R
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.core.designsystem.components.formatOtpCode
import ir.ramzyar.core.model.AppSettings
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.localizeDigits
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OtpNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun ensureChannel() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_otp_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_otp_desc)
            enableVibration(true)
            setShowBadge(false)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }
        manager.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun showOtpNotification(otp: OtpMessage, settings: AppSettings) {
        if (!hasNotificationPermission()) return

        ensureChannel()

        val strings = AppStrings.forLanguage(settings.language)
        val formattedCode = "\u2066${formatOtpCode(otp.code).localizeDigits(settings.language)}\u2069"
        val serviceName = otp.service.displayName(settings.language)
        val categoryLabel = strings.categoryLabel(otp.category)
        val title = strings.notifTitleFormat(serviceName, categoryLabel)

        val contentText = if (!otp.amount.isNullOrBlank() && settings.showTransactionAmount) {
            val localizedAmount = otp.amount.orEmpty().localizeDigits(settings.language)
            "$formattedCode  •  ${strings.amountLabel}: \u2066$localizedAmount\u2069"
        } else {
            formattedCode
        }

        val notificationId = computeNotificationId(otp)

        val copyIntent = Intent(context, CopyOtpActionReceiver::class.java).apply {
            action = ACTION_COPY_OTP
            putExtra(EXTRA_CODE, otp.code)
            putExtra(EXTRA_OTP_ID, otp.id)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val copyPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId,
            copyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val launchPendingIntent = createLaunchPendingIntent(notificationId)

        val remainingTimeout = otp.remainingMillis(System.currentTimeMillis())
            .coerceAtLeast(MIN_NOTIFICATION_TIMEOUT_MILLIS)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_ramzyar)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setColor(otp.service.accentColorHex.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setTimeoutAfter(remainingTimeout)
            .addAction(0, strings.notifCopyAction, copyPendingIntent)

        if (launchPendingIntent != null) {
            builder.setContentIntent(launchPendingIntent)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    fun cancelNotification(notificationId: Int) {
        if (notificationId <= 0) return
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun createLaunchPendingIntent(requestCode: Int): PendingIntent? {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: runCatching {
                Intent(context, Class.forName(MAIN_ACTIVITY_CLASS_NAME))
            }.getOrNull()
            ?: return null

        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )

        return PendingIntent.getActivity(
            context,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun computeNotificationId(otp: OtpMessage): Int {
        val raw = if (otp.id > 0L) {
            (otp.id % Int.MAX_VALUE).toInt()
        } else {
            ((otp.receivedAtMillis xor otp.code.hashCode().toLong()).toInt()) and 0x7FFFFFFF
        }
        return raw.coerceAtLeast(1)
    }

    companion object {
        const val CHANNEL_ID: String = "otp_alerts"
        const val ACTION_COPY_OTP: String = "ir.ramzyar.app.action.COPY_OTP"
        const val EXTRA_CODE: String = "extra_otp_code"
        const val EXTRA_OTP_ID: String = "extra_otp_id"
        const val EXTRA_NOTIFICATION_ID: String = "extra_notification_id"

        private const val MAIN_ACTIVITY_CLASS_NAME: String = "ir.ramzyar.app.MainActivity"
        private const val MIN_NOTIFICATION_TIMEOUT_MILLIS: Long = 60_000L
    }
}
