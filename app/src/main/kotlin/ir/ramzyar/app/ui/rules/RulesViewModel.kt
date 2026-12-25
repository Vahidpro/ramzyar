package ir.ramzyar.app.ui.rules

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.ramzyar.core.data.repository.RuleRepository
import ir.ramzyar.core.data.settings.SettingsRepository
import ir.ramzyar.core.model.AppSettings
import ir.ramzyar.core.model.CustomOtpRule
import ir.ramzyar.core.model.IgnoredSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class NotificationAppItem(
    val packageName: String,
    val label: String,
    val isInstalled: Boolean,
    val isAllowed: Boolean
)

data class RulesUiState(
    val settings: AppSettings = AppSettings(),
    val customRules: List<CustomOtpRule> = emptyList(),
    val ignoredSenders: List<IgnoredSender> = emptyList(),
    val apps: List<NotificationAppItem> = emptyList(),
    val appSearchQuery: String = "",
    val isLoadingApps: Boolean = true
)

private data class RawAppEntry(
    val packageName: String,
    val label: String,
    val isInstalled: Boolean
)

@HiltViewModel
class RulesViewModel @Inject constructor(
    private val ruleRepository: RuleRepository,
    private val settingsRepository: SettingsRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val rawApps = MutableStateFlow<List<RawAppEntry>>(emptyList())
    private val isLoadingApps = MutableStateFlow(true)
    private val appSearchQuery = MutableStateFlow("")

    val uiState: StateFlow<RulesUiState> = combine(
        settingsRepository.settings,
        ruleRepository.observeCustomRules(),
        ruleRepository.observeIgnoredSenders(),
        rawApps,
        combine(appSearchQuery, isLoadingApps, ::Pair)
    ) { settings, customRules, ignoredSenders, installedAndCurated, queryAndLoading ->
        val (query, loading) = queryAndLoading
        val allowedSet = settings.allowedNotificationPackages
        val trimmedQuery = query.trim()

        val mergedMap = LinkedHashMap<String, RawAppEntry>(installedAndCurated.size + allowedSet.size)
        for (entry in installedAndCurated) {
            mergedMap[entry.packageName] = entry
        }
        for (pkg in allowedSet) {
            if (pkg !in mergedMap && pkg != context.packageName) {
                mergedMap[pkg] = RawAppEntry(
                    packageName = pkg,
                    label = CuratedApps[pkg] ?: pkg,
                    isInstalled = false
                )
            }
        }

        val filteredApps = mergedMap.values
            .asSequence()
            .filter { entry ->
                trimmedQuery.isEmpty() ||
                    entry.label.contains(trimmedQuery, ignoreCase = true) ||
                    entry.packageName.contains(trimmedQuery, ignoreCase = true)
            }
            .map { entry ->
                NotificationAppItem(
                    packageName = entry.packageName,
                    label = entry.label,
                    isInstalled = entry.isInstalled,
                    isAllowed = entry.packageName in allowedSet
                )
            }
            .sortedWith(
                compareByDescending<NotificationAppItem> { it.isAllowed }
                    .thenByDescending { it.isInstalled }
                    .thenBy { it.label.lowercase() }
            )
            .toList()

        RulesUiState(
            settings = settings,
            customRules = customRules,
            ignoredSenders = ignoredSenders,
            apps = filteredApps,
            appSearchQuery = query,
            isLoadingApps = loading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = RulesUiState()
    )

    init {
        loadApps()
    }

    private fun loadApps() {
        viewModelScope.launch {
            isLoadingApps.value = true
            val loaded = withContext(Dispatchers.IO) {
                queryInstalledAndCuratedApps()
            }
            rawApps.value = loaded
            isLoadingApps.value = false
        }
    }

    private fun queryInstalledAndCuratedApps(): List<RawAppEntry> {
        val pm = context.packageManager
        val ownPackage = context.packageName
        val entries = LinkedHashMap<String, RawAppEntry>()

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }.getOrDefault(emptyList())

        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == ownPackage) continue
            val label = runCatching { info.loadLabel(pm)?.toString() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: CuratedApps[pkg]
                ?: pkg
            entries[pkg] = RawAppEntry(
                packageName = pkg,
                label = label,
                isInstalled = true
            )
        }

        for ((pkg, curatedLabel) in CuratedApps) {
            if (pkg == ownPackage || pkg in entries) continue
            val installedLabel = runCatching {
                @Suppress("DEPRECATION")
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo)?.toString()?.takeIf { it.isNotBlank() }
            }.getOrNull()

            entries[pkg] = RawAppEntry(
                packageName = pkg,
                label = installedLabel ?: curatedLabel,
                isInstalled = installedLabel != null
            )
        }

        return entries.values.toList()
    }

    fun onAppSearchQueryChange(query: String) {
        appSearchQuery.value = query
    }

    fun toggleAllowedPackage(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { current ->
                val updated = if (enabled) {
                    current.allowedNotificationPackages + packageName
                } else {
                    current.allowedNotificationPackages - packageName
                }
                current.copy(allowedNotificationPackages = updated)
            }
        }
    }

    fun saveCustomRule(
        name: String,
        senderPattern: String,
        keywordBefore: String,
        minDigits: Int,
        maxDigits: Int,
        regexPattern: String,
        isRegexMode: Boolean
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return false

        val cleanRegex = regexPattern.trim()
        if (isRegexMode) {
            if (cleanRegex.isEmpty()) return false
            val isValidRegex = runCatching { Regex(cleanRegex) }.isSuccess
            if (!isValidRegex) return false
        }

        val safeMin = minDigits.coerceIn(4, 8)
        val safeMax = maxDigits.coerceIn(safeMin, 8)

        viewModelScope.launch {
            ruleRepository.saveCustomRule(
                CustomOtpRule(
                    name = cleanName,
                    senderPattern = senderPattern.trim(),
                    keywordBefore = if (isRegexMode) "" else keywordBefore.trim(),
                    minDigits = safeMin,
                    maxDigits = safeMax,
                    regexPattern = if (isRegexMode) cleanRegex else "",
                    isRegexMode = isRegexMode,
                    isEnabled = true,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
        return true
    }

    fun setRuleEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            ruleRepository.setRuleEnabled(id, enabled)
        }
    }

    fun deleteCustomRule(id: Long) {
        viewModelScope.launch {
            ruleRepository.deleteCustomRule(id)
        }
    }

    fun addIgnoredSender(pattern: String) {
        val trimmed = pattern.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            ruleRepository.addIgnoredSender(trimmed)
        }
    }

    fun removeIgnoredSender(id: Long) {
        viewModelScope.launch {
            ruleRepository.removeIgnoredSender(id)
        }
    }

    private companion object {
        val CuratedApps: Map<String, String> = linkedMapOf(
            "org.telegram.messenger" to "Telegram",
            "org.telegram.messenger.web" to "Telegram (Direct)",
            "org.thunderdog.challegram" to "Telegram X",
            "com.whatsapp" to "WhatsApp",
            "com.whatsapp.w4b" to "WhatsApp Business",
            "ir.nasim" to "Bale (بله)",
            "ir.eitaa.messenger" to "Eitaa (ایتا)",
            "app.rbmain.a" to "Rubika (روبیکا)",
            "mobi.mmdt.ottplus" to "Soroush+ (سروش پلاس)",
            "net.iGap" to "iGap (آی‌گپ)",
            "com.google.android.gm" to "Gmail",
            "com.microsoft.office.outlook" to "Outlook",
            "com.google.android.apps.messaging" to "Google Messages",
            "com.samsung.android.messaging" to "Samsung Messages",
            "com.discord" to "Discord"
        )
    }
}
