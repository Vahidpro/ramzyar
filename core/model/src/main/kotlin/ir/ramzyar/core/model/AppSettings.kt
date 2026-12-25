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
    val language: AppLanguage = AppLanguage.PERSIAN
)
