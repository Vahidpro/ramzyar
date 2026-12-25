package ir.ramzyar.core.model

enum class HistoryTtl(val durationMillis: Long) {
    OFF(0L),
    FIFTEEN_MINUTES(15L * 60L * 1000L),
    ONE_HOUR(60L * 60L * 1000L),
    TWENTY_FOUR_HOURS(24L * 60L * 60L * 1000L)
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage(val tag: String, val isRtl: Boolean) {
    PERSIAN("fa", true),
    ENGLISH("en", false)
}

data class AppSettings(
    val autoCopyEnabled: Boolean = false,
    val autoClearClipboardEnabled: Boolean = true,
    val clipboardClearDelaySeconds: Int = 120,
    val overlayDurationSeconds: Int = 60,
    val showTransactionAmount: Boolean = true,
    val notificationFallbackEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val historyTtl: HistoryTtl = HistoryTtl.ONE_HOUR,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val language: AppLanguage = AppLanguage.PERSIAN,
    // v1.2 additions
    val isPaused: Boolean = false,
    val notificationListenerEnabled: Boolean = false,
    val allowedNotificationPackages: Set<String> = DefaultAllowedNotificationPackages,
    val securityGuardEnabled: Boolean = true,
    val highAmountThresholdToman: Long = DEFAULT_HIGH_AMOUNT_THRESHOLD_TOMAN,
    val overlayPosition: OverlayPosition = OverlayPosition.TOP,
    val quietHoursEnabled: Boolean = false,
    val quietStartMinute: Int = DEFAULT_QUIET_START_MINUTE,
    val quietEndMinute: Int = DEFAULT_QUIET_END_MINUTE,
    val biometricLockEnabled: Boolean = false,
    val maskCodesInHistory: Boolean = false
) {
    fun isWithinQuietHours(currentMinuteOfDay: Int): Boolean {
        if (!quietHoursEnabled) return false
        val minute = currentMinuteOfDay.coerceIn(0, 1439)
        return if (quietStartMinute == quietEndMinute) {
            false
        } else if (quietStartMinute < quietEndMinute) {
            minute in quietStartMinute until quietEndMinute
        } else {
            minute >= quietStartMinute || minute < quietEndMinute
        }
    }

    companion object {
        const val DEFAULT_HIGH_AMOUNT_THRESHOLD_TOMAN: Long = 5_000_000L
        const val DEFAULT_QUIET_START_MINUTE: Int = 23 * 60 // 23:00
        const val DEFAULT_QUIET_END_MINUTE: Int = 7 * 60    // 07:00

        val DefaultAllowedNotificationPackages: Set<String> = setOf(
            "org.telegram.messenger",
            "org.telegram.messenger.web",
            "org.thunderdog.challegram",
            "com.whatsapp",
            "com.whatsapp.w4b",
            "ir.nasim",                  // Bale
            "ir.eitaa.messenger",        // Eitaa
            "app.rbmain.a",              // Rubika
            "mobi.mmdt.ottplus",         // Soroush+
            "net.iGap",                  // iGap
            "com.google.android.gm",     // Gmail
            "com.microsoft.office.outlook",
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.discord"
        )
    }
}
