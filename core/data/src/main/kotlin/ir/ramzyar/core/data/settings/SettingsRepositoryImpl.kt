package ir.ramzyar.core.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ir.ramzyar.core.model.AppLanguage
import ir.ramzyar.core.model.AppSettings
import ir.ramzyar.core.model.HistoryTtl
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
            language = parseEnumOrDefault(this[Keys.LANGUAGE], defaults.language)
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
    }
}
