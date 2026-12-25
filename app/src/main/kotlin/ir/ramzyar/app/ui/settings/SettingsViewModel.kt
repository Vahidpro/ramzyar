package ir.ramzyar.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.ramzyar.app.coordinator.OtpPresentationCoordinator
import ir.ramzyar.core.data.repository.OtpRepository
import ir.ramzyar.core.data.settings.SettingsRepository
import ir.ramzyar.core.model.AppLanguage
import ir.ramzyar.core.model.AppSettings
import ir.ramzyar.core.model.HistoryTtl
import ir.ramzyar.core.model.OverlayPosition
import ir.ramzyar.core.model.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SampleSmsPreset(
    val id: String,
    val labelFa: String,
    val labelEn: String,
    val sender: String,
    val body: String
) {
    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.PERSIAN -> labelFa
        AppLanguage.ENGLISH -> labelEn
    }
}

sealed interface SimulatorFeedback {
    data class Success(val code: String) : SimulatorFeedback
    data object NoOtpFound : SimulatorFeedback
    data object HistoryCleared : SimulatorFeedback
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val otpRepository: OtpRepository,
    private val coordinator: OtpPresentationCoordinator
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AppSettings()
    )

    val presets: List<SampleSmsPreset> = DefaultPresets

    private val _simulatorSender = MutableStateFlow(DefaultPresets.first().sender)
    val simulatorSender: StateFlow<String> = _simulatorSender.asStateFlow()

    private val _simulatorText = MutableStateFlow(DefaultPresets.first().body)
    val simulatorText: StateFlow<String> = _simulatorText.asStateFlow()

    private val _simulatorFeedback = MutableSharedFlow<SimulatorFeedback>(extraBufferCapacity = 8)
    val simulatorFeedback: SharedFlow<SimulatorFeedback> = _simulatorFeedback.asSharedFlow()

    fun setAutoCopy(enabled: Boolean) = update { it.copy(autoCopyEnabled = enabled) }

    fun setAutoClearClipboard(enabled: Boolean) = update { it.copy(autoClearClipboardEnabled = enabled) }

    fun setClipboardClearDelay(seconds: Int) = update { it.copy(clipboardClearDelaySeconds = seconds) }

    fun setHapticFeedback(enabled: Boolean) = update { it.copy(hapticFeedbackEnabled = enabled) }

    fun setOverlayDuration(seconds: Int) = update { it.copy(overlayDurationSeconds = seconds) }

    fun setOverlayPosition(position: OverlayPosition) = update { it.copy(overlayPosition = position) }

    fun setShowTransactionAmount(enabled: Boolean) = update { it.copy(showTransactionAmount = enabled) }

    fun setNotificationFallback(enabled: Boolean) = update { it.copy(notificationFallbackEnabled = enabled) }

    fun setNotificationListenerEnabled(enabled: Boolean) =
        update { it.copy(notificationListenerEnabled = enabled) }

    fun setSecurityGuardEnabled(enabled: Boolean) =
        update { it.copy(securityGuardEnabled = enabled) }

    fun setHighAmountThresholdToman(toman: Long) =
        update { it.copy(highAmountThresholdToman = toman.coerceAtLeast(0L)) }

    fun setQuietHoursEnabled(enabled: Boolean) =
        update { it.copy(quietHoursEnabled = enabled) }

    fun setQuietStartMinute(minute: Int) =
        update { it.copy(quietStartMinute = ((minute % 1440) + 1440) % 1440) }

    fun setQuietEndMinute(minute: Int) =
        update { it.copy(quietEndMinute = ((minute % 1440) + 1440) % 1440) }

    fun setBiometricLockEnabled(enabled: Boolean) =
        update { it.copy(biometricLockEnabled = enabled) }

    fun setMaskCodesInHistory(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(maskCodesInHistory = enabled) }
            coordinator.notifyWidgetChanged()
        }
    }

    fun setHistoryTtl(ttl: HistoryTtl) = update { it.copy(historyTtl = ttl) }

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }

    fun setDynamicColor(enabled: Boolean) = update { it.copy(dynamicColorEnabled = enabled) }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(language = language) }
            coordinator.notifyWidgetChanged()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            otpRepository.clearAll()
            coordinator.notifyWidgetChanged()
            _simulatorFeedback.emit(SimulatorFeedback.HistoryCleared)
        }
    }

    fun onSimulatorTextChange(text: String) {
        _simulatorText.value = text
    }

    fun onSimulatorSenderChange(sender: String) {
        _simulatorSender.value = sender
    }

    fun selectPreset(preset: SampleSmsPreset) {
        _simulatorSender.value = preset.sender
        _simulatorText.value = preset.body
    }

    fun runSimulator() {
        val body = _simulatorText.value.trim()
        if (body.isEmpty()) {
            _simulatorFeedback.tryEmit(SimulatorFeedback.NoOtpFound)
            return
        }
        val sender = _simulatorSender.value.ifBlank { "Simulator" }
        viewModelScope.launch {
            val result = coordinator.simulateSms(sender = sender, body = body)
            if (result != null) {
                _simulatorFeedback.emit(SimulatorFeedback.Success(result.code))
            } else {
                _simulatorFeedback.emit(SimulatorFeedback.NoOtpFound)
            }
        }
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepository.updateSettings(transform)
        }
    }

    companion object {
        val DefaultPresets: List<SampleSmsPreset> = listOf(
            SampleSmsPreset(
                id = "mellat",
                labelFa = "ملت",
                labelEn = "Mellat",
                sender = "BankMellat",
                body = "بانک ملت\nرمز پویا: ۴۸۲۹۱۶\nمبلغ: ۲۵۰,۰۰۰ ریال\nکارت: ۶۱۰۴-****-۸۸۴۱\nمدت اعتبار: ۲ دقیقه"
            ),
            SampleSmsPreset(
                id = "transfer",
                labelFa = "انتقال وجه",
                labelEn = "Transfer",
                sender = "BankMellat",
                body = "بانک ملت\nرمز پویا جهت انتقال وجه کارت به کارت: ۶۱۹۴۸۲\nمبلغ: ۸۵,۰۰۰,۰۰۰ ریال\nمدت اعتبار: ۲ دقیقه"
            ),
            SampleSmsPreset(
                id = "blubank",
                labelFa = "بلوبانک",
                labelEn = "BluBank",
                sender = "BluBank",
                body = "بلوبانک\nرمز دوم پویا: ۷۳۹۱۰۴\nمبلغ: ۱,۴۵۰,۰۰۰ ریال\nمدت اعتبار: ۱۲۰ ثانیه"
            ),
            SampleSmsPreset(
                id = "digikala",
                labelFa = "دیجی‌کالا",
                labelEn = "Digikala",
                sender = "Digikala",
                body = "دیجی‌کالا\nکد تایید شما: ۵۹۳۸۱\nاین کد را در اختیار دیگران قرار ندهید."
            ),
            SampleSmsPreset(
                id = "google",
                labelFa = "Google",
                labelEn = "Google",
                sender = "Google",
                body = "G-842619 is your Google verification code. Do not share this code with anyone."
            )
        )
    }
}
