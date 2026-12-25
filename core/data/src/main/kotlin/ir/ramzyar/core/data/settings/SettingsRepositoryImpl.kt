package ir.ramzyar.core.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ir.ramzyar.core.model.AppLanguage
import ir.ramzyar.core.model.AppSettings
import ir.ramzyar.core.model.HistoryTtl
import ir.ramzyar.core.model.OverlayPosition
import ir.ramzyar.core.model.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal val Context.ramzyarSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ramzyar_settings"
)

class SettingsRepositoryImpl(
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences -> preferences.toAppSettings() }

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { preferences ->
            val current = preferences.toAppSettings()
            val updated = transform(current)
            preferences[Keys.AUTO_COPY_ENABLED] = updated.autoCopyEnabled
            preferences[Keys.AUTO_CLEAR_CLIPBOARD_ENABLED] = updated.autoClearClipboardEnabled
            preferences[Keys.CLIPBOARD_CLEAR_DELAY_SECONDS] = updated.clipboardClearDelaySeconds
            preferences[Keys.OVERLAY_DURATION_SECONDS] = updated.overlayDurationSeconds
            preferences[Keys.SHOW_TRANSACTION_AMOUNT] = updated.showTransactionAmount
            preferences[Keys.NOTIFICATION_FALLBACK_ENABLED] = updated.notificationFallbackEnabled
            preferences[Keys.HAPTIC_FEEDBACK_ENABLED] = updated.hapticFeedbackEnabled
            preferences[Keys.HISTORY_TTL] = updated.historyTtl.name
            preferences[Keys.THEME_MODE] = updated.themeMode.name
            preferences[Keys.DYNAMIC_COLOR_ENABLED] = updated.dynamicColorEnabled
            preferences[Keys.LANGUAGE] = updated.language.name
            preferences[Keys.IS_PAUSED] = updated.isPaused
            preferences[Keys.NOTIFICATION_LISTENER_ENABLED] = updated.notificationListenerEnabled
            preferences[Keys.ALLOWED_NOTIFICATION_PACKAGES] = updated.allowedNotificationPackages
            preferences[Keys.SECURITY_GUARD_ENABLED] = updated.securityGuardEnabled
            preferences[Keys.HIGH_AMOUNT_THRESHOLD_TOMAN] = updated.highAmountThresholdToman
            preferences[Keys.OVERLAY_POSITION] = updated.overlayPosition.name
            preferences[Keys.QUIET_HOURS_ENABLED] = updated.quietHoursEnabled
            preferences[Keys.QUIET_START_MINUTE] = updated.quietStartMinute
            preferences[Keys.QUIET_END_MINUTE] = updated.quietEndMinute
            preferences[Keys.BIOMETRIC_LOCK_ENABLED] = updated.biometricLockEnabled
            preferences[Keys.MASK_CODES_IN_HISTORY] = updated.maskCodesInHistory
        }
    }

    override suspend fun getCurrentSettings(): AppSettings = settings.first()

    private fun Preferences.toAppSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            autoCopyEnabled = this[Keys.AUTO_COPY_ENABLED] ?: defaults.autoCopyEnabled,
            autoClearClipboardEnabled = this[Keys.AUTO_CLEAR_CLIPBOARD_ENABLED]
                ?: defaults.autoClearClipboardEnabled,
            clipboardClearDelaySeconds = this[Keys.CLIPBOARD_CLEAR_DELAY_SECONDS]
                ?: defaults.clipboardClearDelaySeconds,
            overlayDurationSeconds = this[Keys.OVERLAY_DURATION_SECONDS]
                ?: defaults.overlayDurationSeconds,
            showTransactionAmount = this[Keys.SHOW_TRANSACTION_AMOUNT]
                ?: defaults.showTransactionAmount,
            notificationFallbackEnabled = this[Keys.NOTIFICATION_FALLBACK_ENABLED]
                ?: defaults.notificationFallbackEnabled,
            hapticFeedbackEnabled = this[Keys.HAPTIC_FEEDBACK_ENABLED]
                ?: defaults.hapticFeedbackEnabled,
            historyTtl = parseEnumOrDefault(this[Keys.HISTORY_TTL], defaults.historyTtl),
            themeMode = parseEnumOrDefault(this[Keys.THEME_MODE], defaults.themeMode),
            dynamicColorEnabled = this[Keys.DYNAMIC_COLOR_ENABLED]
                ?: defaults.dynamicColorEnabled,
            language = parseEnumOrDefault(this[Keys.LANGUAGE], defaults.language),
            isPaused = this[Keys.IS_PAUSED] ?: defaults.isPaused,
            notificationListenerEnabled = this[Keys.NOTIFICATION_LISTENER_ENABLED]
                ?: defaults.notificationListenerEnabled,
            allowedNotificationPackages = this[Keys.ALLOWED_NOTIFICATION_PACKAGES]
                ?: defaults.allowedNotificationPackages,
            securityGuardEnabled = this[Keys.SECURITY_GUARD_ENABLED]
                ?: defaults.securityGuardEnabled,
            highAmountThresholdToman = this[Keys.HIGH_AMOUNT_THRESHOLD_TOMAN]
                ?: defaults.highAmountThresholdToman,
            overlayPosition = parseEnumOrDefault(
                this[Keys.OVERLAY_POSITION],
                defaults.overlayPosition
            ),
            quietHoursEnabled = this[Keys.QUIET_HOURS_ENABLED] ?: defaults.quietHoursEnabled,
            quietStartMinute = this[Keys.QUIET_START_MINUTE] ?: defaults.quietStartMinute,
            quietEndMinute = this[Keys.QUIET_END_MINUTE] ?: defaults.quietEndMinute,
            biometricLockEnabled = this[Keys.BIOMETRIC_LOCK_ENABLED]
                ?: defaults.biometricLockEnabled,
            maskCodesInHistory = this[Keys.MASK_CODES_IN_HISTORY] ?: defaults.maskCodesInHistory
        )
    }

    private inline fun <reified T : Enum<T>> parseEnumOrDefault(
        raw: String?,
        default: T
    ): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    private object Keys {
        val AUTO_COPY_ENABLED = booleanPreferencesKey("auto_copy_enabled")
        val AUTO_CLEAR_CLIPBOARD_ENABLED = booleanPreferencesKey("auto_clear_clipboard_enabled")
        val CLIPBOARD_CLEAR_DELAY_SECONDS = intPreferencesKey("clipboard_clear_delay_seconds")
        val OVERLAY_DURATION_SECONDS = intPreferencesKey("overlay_duration_seconds")
        val SHOW_TRANSACTION_AMOUNT = booleanPreferencesKey("show_transaction_amount")
        val NOTIFICATION_FALLBACK_ENABLED = booleanPreferencesKey("notification_fallback_enabled")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val HISTORY_TTL = stringPreferencesKey("history_ttl")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val IS_PAUSED = booleanPreferencesKey("is_paused")
        val NOTIFICATION_LISTENER_ENABLED = booleanPreferencesKey("notification_listener_enabled")
        val ALLOWED_NOTIFICATION_PACKAGES = stringSetPreferencesKey("allowed_notification_packages")
        val SECURITY_GUARD_ENABLED = booleanPreferencesKey("security_guard_enabled")
        val HIGH_AMOUNT_THRESHOLD_TOMAN = longPreferencesKey("high_amount_threshold_toman")
        val OVERLAY_POSITION = stringPreferencesKey("overlay_position")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_MINUTE = intPreferencesKey("quiet_start_minute")
        val QUIET_END_MINUTE = intPreferencesKey("quiet_end_minute")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val MASK_CODES_IN_HISTORY = booleanPreferencesKey("mask_codes_in_history")
    }
}
