package ir.ramzyar.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.ramzyar.app.coordinator.OtpPresentationCoordinator
import ir.ramzyar.core.data.repository.OtpRepository
import ir.ramzyar.core.data.repository.RuleRepository
import ir.ramzyar.core.data.settings.SettingsRepository
import ir.ramzyar.core.data.sms.SmsInboxScanner
import ir.ramzyar.core.model.AppSettings
import ir.ramzyar.core.model.OtpMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val otps: List<OtpMessage> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val copiedOtpId: Long? = null,
    val isScanningInbox: Boolean = false
)

sealed interface HomeEvent {
    data class Copied(val code: String) : HomeEvent
    data class ScanResult(val count: Int) : HomeEvent
    data object HistoryCleared : HomeEvent
    data class SimulatedResult(val code: String) : HomeEvent
    data class SenderIgnored(val sender: String) : HomeEvent
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val otpRepository: OtpRepository,
    private val ruleRepository: RuleRepository,
    private val settingsRepository: SettingsRepository,
    private val smsInboxScanner: SmsInboxScanner,
    private val coordinator: OtpPresentationCoordinator
) : ViewModel() {

    private val copiedOtpId = MutableStateFlow<Long?>(null)
    private val isScanningInbox = MutableStateFlow(false)
    private var copyHighlightJob: Job? = null

    private val _events = MutableSharedFlow<HomeEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<HomeEvent> = _events.asSharedFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        otpRepository.observeRecentOtps(),
        settingsRepository.settings,
        copiedOtpId,
        isScanningInbox
    ) { otps, settings, copiedId, scanning ->
        HomeUiState(
            otps = otps,
            settings = settings,
            copiedOtpId = copiedId,
            isScanningInbox = scanning
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    fun onCopyOtp(otp: OtpMessage) {
        coordinator.copyOtp(otp)
        coordinator.notifyWidgetChanged()
        copiedOtpId.value = otp.id
        copyHighlightJob?.cancel()
        copyHighlightJob = viewModelScope.launch {
            delay(COPY_HIGHLIGHT_DURATION_MS)
            if (copiedOtpId.value == otp.id) {
                copiedOtpId.value = null
            }
        }
        _events.tryEmit(HomeEvent.Copied(otp.code))
    }

    fun onDeleteOtp(id: Long) {
        viewModelScope.launch {
            otpRepository.deleteOtp(id)
            coordinator.notifyWidgetChanged()
        }
    }

    fun onClearAll() {
        viewModelScope.launch {
            otpRepository.clearAll()
            coordinator.notifyWidgetChanged()
            _events.emit(HomeEvent.HistoryCleared)
        }
    }

    fun onResumeProtection() {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(isPaused = false) }
        }
    }

    fun onIgnoreSender(otp: OtpMessage) {
        val senderPattern = otp.sender.trim()
        if (senderPattern.isEmpty()) return
        viewModelScope.launch {
            val language = uiState.value.settings.language
            ruleRepository.addIgnoredSender(
                pattern = senderPattern,
                label = otp.service.displayName(language)
            )
            _events.emit(HomeEvent.SenderIgnored(senderPattern))
        }
    }

    fun onScanRecentSms() {
        if (isScanningInbox.value) return
        viewModelScope.launch {
            isScanningInbox.value = true
            try {
                val found = smsInboxScanner.scanRecentSms(INBOX_SCAN_LOOKBACK_MINUTES)
                found.asReversed().forEach { otp ->
                    coordinator.onOtpReceived(otp, triggerOverlay = false)
                }
                _events.emit(HomeEvent.ScanResult(found.size))
            } finally {
                isScanningInbox.value = false
            }
        }
    }

    fun onTriggerSampleOverlay() {
        viewModelScope.launch {
            val simulated = coordinator.simulateSms(
                sender = SAMPLE_SENDER,
                body = SAMPLE_BODY
            )
            if (simulated != null) {
                _events.emit(HomeEvent.SimulatedResult(simulated.code))
            }
        }
    }

    fun onScreenResumed() {
        viewModelScope.launch {
            otpRepository.purgeExpired()
        }
    }

    private companion object {
        const val COPY_HIGHLIGHT_DURATION_MS = 2_000L
        const val INBOX_SCAN_LOOKBACK_MINUTES = 10
        const val SAMPLE_SENDER = "BankMellat"
        const val SAMPLE_BODY =
            "بانک ملت\nرمز پویا: ۴۸۲۹۱۶\nمبلغ: ۲۵۰,۰۰۰ ریال\nکارت: ۶۱۰۴-****-۸۸۴۱\nمدت اعتبار: ۲ دقیقه"
    }
}
