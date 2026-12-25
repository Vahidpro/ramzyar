package ir.ramzyar.app.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

data class PermissionState(
    val hasReceiveSms: Boolean = false,
    val hasReadSms: Boolean = false,
    val hasOverlay: Boolean = false,
    val hasNotifications: Boolean = true,
    val hasNotificationListener: Boolean = false,
    val isBatteryUnrestricted: Boolean = false
) {
    val hasSmsAccess: Boolean get() = hasReceiveSms
    val isReadyForCoreUse: Boolean get() = hasReceiveSms && (hasOverlay || hasNotifications)
    val isFullyConfigured: Boolean get() = hasReceiveSms && hasReadSms && hasOverlay && hasNotifications
}

object PermissionChecker {

    fun check(context: Context): PermissionState {
        val receiveSms = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED

        val readSms = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED

        val overlay = Settings.canDrawOverlays(context)

        val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val notifListener = hasNotificationListenerAccess(context)

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryUnrestricted = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false

        return PermissionState(
            hasReceiveSms = receiveSms,
            hasReadSms = readSms,
            hasOverlay = overlay,
            hasNotifications = notifications,
            hasNotificationListener = notifListener,
            isBatteryUnrestricted = batteryUnrestricted
        )
    }

    fun hasNotificationListenerAccess(context: Context): Boolean = runCatching {
        NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }.getOrDefault(false)

    fun createOverlaySettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun createNotificationListenerSettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun createBatterySettingsIntent(context: Context): Intent {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (intent.resolveActivity(context.packageManager) != null) {
            intent
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
