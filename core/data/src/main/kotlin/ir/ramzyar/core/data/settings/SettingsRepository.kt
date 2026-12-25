package ir.ramzyar.core.data.settings

import ir.ramzyar.core.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings)
    suspend fun getCurrentSettings(): AppSettings
}
