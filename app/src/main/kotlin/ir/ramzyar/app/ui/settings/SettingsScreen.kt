package ir.ramzyar.app.ui.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.ramzyar.app.ui.security.BiometricHelper
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.app.util.PermissionChecker
import ir.ramzyar.core.designsystem.components.RamzyarCard
import ir.ramzyar.core.designsystem.theme.RamzyarThemeDefaults
import ir.ramzyar.core.model.AppLanguage
import ir.ramzyar.core.model.HistoryTtl
import ir.ramzyar.core.model.OverlayPosition
import ir.ramzyar.core.model.ThemeMode
import ir.ramzyar.core.model.localizeDigits
import kotlinx.coroutines.launch
import java.util.Locale

private val ClipboardDelayOptions = listOf(60, 120, 300)
private val OverlayDurationOptions = listOf(15, 30, 60, 120)
private val HighAmountPresetToman = listOf(
    0L,
    1_000_000L,
    5_000_000L,
    10_000_000L,
    50_000_000L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onOpenRules: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val simulatorText by viewModel.simulatorText.collectAsStateWithLifecycle()
    val simulatorSender by viewModel.simulatorSender.collectAsStateWithLifecycle()

    val strings = remember(settings.language) {
        AppStrings.forLanguage(settings.language)
    }
    val currentStrings by rememberUpdatedState(strings)
    val semanticColors = RamzyarThemeDefaults.semanticColors
    val snackbarHostState = remember { SnackbarHostState() }

    var hasNotifListenerAccess by remember {
        mutableStateOf(PermissionChecker.hasNotificationListenerAccess(context))
    }
    var customThresholdInput by remember(settings.highAmountThresholdToman, settings.language) {
        mutableStateOf(
            if (settings.highAmountThresholdToman > 0L) {
                settings.highAmountThresholdToman.localizeDigits(settings.language)
            } else {
                ""
            }
        )
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasNotifListenerAccess = PermissionChecker.hasNotificationListenerAccess(context)
    }

    fun showTransientMessage(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.simulatorFeedback.collect { feedback ->
            val message = when (feedback) {
                is SimulatorFeedback.Success -> currentStrings.simulatorSuccessToast(feedback.code)
                SimulatorFeedback.NoOtpFound -> currentStrings.simulatorNoOtpFound
                SimulatorFeedback.HistoryCleared -> currentStrings.historyClearedToast
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
            )
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backContentDesc
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Section 1: OTP Sources & Rules
            item(key = "section_sources_rules") {
                SettingsSection(title = strings.sectionSourcesAndRules) {
                    SettingsSwitchRow(
                        title = strings.notifReaderTitle,
                        subtitle = strings.notifReaderDesc,
                        checked = settings.notificationListenerEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.setNotificationListenerEnabled(enabled)
                            if (enabled && !hasNotifListenerAccess) {
                                showTransientMessage(strings.notifAccessMissing)
                                runCatching {
                                    context.startActivity(
                                        PermissionChecker.createNotificationListenerSettingsIntent()
                                    )
                                }
                            }
                        }
                    )

                    AnimatedVisibility(
                        visible = settings.notificationListenerEnabled && !hasNotifListenerAccess
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = semanticColors.warningContainer.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = semanticColors.onWarningContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.notifAccessMissing,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semanticColors.onWarningContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                PermissionChecker.createNotificationListenerSettingsIntent()
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = strings.openSettingsAction,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }

                    SettingsDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenRules)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.manageRulesAndAppsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.manageRulesAndAppsDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Section 2: Smart Anti-Phishing & Security
            item(key = "section_security") {
                SettingsSection(title = strings.sectionSecurity) {
                    SettingsSwitchRow(
                        title = strings.securityGuardTitle,
                        subtitle = strings.securityGuardDesc,
                        checked = settings.securityGuardEnabled,
                        onCheckedChange = viewModel::setSecurityGuardEnabled
                    )

                    AnimatedVisibility(visible = settings.securityGuardEnabled) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Text(
                                text = strings.highAmountThresholdTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            ChipSelectorRow {
                                HighAmountPresetToman.forEach { presetAmount ->
                                    val label = if (presetAmount == 0L) {
                                        strings.thresholdOff
                                    } else {
                                        strings.thresholdMillionToman(presetAmount / 1_000_000L)
                                    }
                                    RamzyarChoiceChip(
                                        selected = settings.highAmountThresholdToman == presetAmount,
                                        onClick = { viewModel.setHighAmountThresholdToman(presetAmount) },
                                        label = label
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextField(
                                    value = customThresholdInput,
                                    onValueChange = { customThresholdInput = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    placeholder = {
                                        Text(
                                            text = strings.customThresholdHint,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        disabledIndicatorColor = Color.Transparent
                                    ),
                                    textStyle = MaterialTheme.typography.bodyMedium
                                )

                                FilledTonalButton(
                                    onClick = {
                                        val parsed = parseLocalizedLong(customThresholdInput) ?: 0L
                                        viewModel.setHighAmountThresholdToman(parsed)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Text(
                                        text = strings.customThresholdApply,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    SettingsDivider()

                    SettingsSwitchRow(
                        title = strings.biometricLockTitle,
                        subtitle = strings.biometricLockDesc,
                        checked = settings.biometricLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                if (BiometricHelper.canAuthenticate(context)) {
                                    viewModel.setBiometricLockEnabled(true)
                                } else {
                                    showTransientMessage(strings.biometricNotAvailable)
                                }
                            } else {
                                viewModel.setBiometricLockEnabled(false)
                            }
                        }
                    )

                    SettingsDivider()

                    SettingsSwitchRow(
                        title = strings.maskHistoryTitle,
                        subtitle = strings.maskHistoryDesc,
                        checked = settings.maskCodesInHistory,
                        onCheckedChange = viewModel::setMaskCodesInHistory
                    )
                }
            }

            // Section 3: Floating Card & Quiet Hours
            item(key = "section_overlay") {
                SettingsSection(title = strings.sectionOverlay) {
                    Text(
                        text = strings.overlayDurationTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ChipSelectorRow {
                        OverlayDurationOptions.forEach { seconds ->
                            RamzyarChoiceChip(
                                selected = settings.overlayDurationSeconds == seconds,
                                onClick = { viewModel.setOverlayDuration(seconds) },
                                label = strings.secondsChip(seconds)
                            )
                        }
                    }

                    SettingsDivider()

                    Text(
                        text = strings.overlayPositionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ChipSelectorRow {
                        OverlayPosition.entries.forEach { pos ->
                            RamzyarChoiceChip(
                                selected = settings.overlayPosition == pos,
                                onClick = { viewModel.setOverlayPosition(pos) },
                                label = strings.positionLabel(pos)
                            )
                        }
                    }

                    SettingsDivider()

                    SettingsSwitchRow(
                        title = strings.showAmountTitle,
                        subtitle = strings.showAmountDesc,
                        checked = settings.showTransactionAmount,
                        onCheckedChange = viewModel::setShowTransactionAmount
                    )

                    SettingsDivider()

                    SettingsSwitchRow(
                        title = strings.notifFallbackTitle,
                        subtitle = strings.notifFallbackDesc,
                        checked = settings.notificationFallbackEnabled,
                        onCheckedChange = viewModel::setNotificationFallback
                    )

                    SettingsDivider()

                    SettingsSwitchRow(
                        title = strings.quietHoursTitle,
                        subtitle = strings.quietHoursDesc,
                        checked = settings.quietHoursEnabled,
                        onCheckedChange = viewModel::setQuietHoursEnabled
                    )

                    AnimatedVisibility(visible = settings.quietHoursEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuietHourStepperCard(
                                label = strings.quietStartLabel,
                                minuteOfDay = settings.quietStartMinute,
                                language = settings.language,
                                onDecrement = {
                                    viewModel.setQuietStartMinute(settings.quietStartMinute - 60)
                                },
                                onIncrement = {
                                    viewModel.setQuietStartMinute(settings.quietStartMinute + 60)
                                },
                                modifier = Modifier.weight(1f)
                            )

                            QuietHourStepperCard(
                                label = strings.quietEndLabel,
                                minuteOfDay = settings.quietEndMinute,
                                language = settings.language,
                                onDecrement = {
                                    viewModel.setQuietEndMinute(settings.quietEndMinute - 60)
                                },
                                onIncrement = {
                                    viewModel.setQuietEndMinute(settings.quietEndMinute + 60)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Section 4: Copy & Clipboard
            item(key = "section_copy") {
                SettingsSection(title = strings.sectionCopy) {
                    SettingsSwitchRow(
                        title = strings.autoCopyTitle,
                        subtitle = strings.autoCopyDesc,
                        checked = settings.autoCopyEnabled,
                        onCheckedChange = viewModel::setAutoCopy
                    )

                    SettingsDivider()

                    SettingsSwitchRow(
                        title = strings.autoClearTitle,
                        subtitle = strings.autoClearDesc,
                        checked = settings.autoClearClipboardEnabled,
                        onCheckedChange = viewModel::setAutoClearClipboard
                    )

                    AnimatedVisibility(visible = settings.autoClearClipboardEnabled) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Text(
                                text = strings.clearDelayTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            ChipSelectorRow {
                                ClipboardDelayOptions.forEach { seconds ->
                                    RamzyarChoiceChip(
                                        selected = settings.clipboardClearDelaySeconds == seconds,
                                        onClick = { viewModel.setClipboardClearDelay(seconds) },
                                        label = strings.secondsChip(seconds)
                                    )
                                }
                            }
                        }
                    }

                    SettingsDivider()

                    SettingsSwitchRow(
                        title = strings.hapticTitle,
                        subtitle = strings.hapticDesc,
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = viewModel::setHapticFeedback
                    )
                }
            }

            // Section 5: Privacy & History
            item(key = "section_privacy") {
                SettingsSection(title = strings.sectionPrivacy) {
                    Text(
                        text = strings.historyTtlTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ChipSelectorRow {
                        HistoryTtl.entries.forEach { ttl ->
                            RamzyarChoiceChip(
                                selected = settings.historyTtl == ttl,
                                onClick = { viewModel.setHistoryTtl(ttl) },
                                label = strings.ttlLabel(ttl)
                            )
                        }
                    }

                    SettingsDivider()

                    FilledTonalButton(
                        onClick = viewModel::clearHistory,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.clearAllAction,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = semanticColors.successContainer.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = semanticColors.onSuccessContainer,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = strings.offlinePrivacyNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = semanticColors.onSuccessContainer
                            )
                        }
                    }
                }
            }

            // Section 6: Appearance & Language
            item(key = "section_appearance") {
                SettingsSection(title = strings.sectionAppearance) {
                    Text(
                        text = strings.themeTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ChipSelectorRow {
                        ThemeMode.entries.forEach { mode ->
                            RamzyarChoiceChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = strings.themeLabel(mode)
                            )
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingsDivider()

                        SettingsSwitchRow(
                            title = strings.dynamicColorTitle,
                            subtitle = strings.dynamicColorDesc,
                            checked = settings.dynamicColorEnabled,
                            onCheckedChange = viewModel::setDynamicColor
                        )
                    }

                    SettingsDivider()

                    Text(
                        text = strings.languageTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ChipSelectorRow {
                        RamzyarChoiceChip(
                            selected = settings.language == AppLanguage.PERSIAN,
                            onClick = { viewModel.setLanguage(AppLanguage.PERSIAN) },
                            label = "فارسی"
                        )
                        RamzyarChoiceChip(
                            selected = settings.language == AppLanguage.ENGLISH,
                            onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) },
                            label = "English"
                        )
                    }
                }
            }

            // Section 7: Parser & Overlay Simulator
            item(key = "section_simulator") {
                SettingsSection(title = strings.sectionSimulator) {
                    Text(
                        text = strings.simulatorDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ChipSelectorRow {
                        viewModel.presets.forEach { preset ->
                            val isSelected =
                                simulatorSender == preset.sender && simulatorText == preset.body
                            RamzyarChoiceChip(
                                selected = isSelected,
                                onClick = { viewModel.selectPreset(preset) },
                                label = preset.label(settings.language)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = simulatorText,
                        onValueChange = viewModel::onSimulatorTextChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = strings.simulatorInputHint,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(16.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent
                        ),
                        textStyle = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = viewModel::runSimulator,
                        enabled = simulatorText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.simulatorRunAction,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuietHourStepperCard(
    label: String,
    minuteOfDay: Int,
    language: AppLanguage,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FilledTonalIconButton(
                        onClick = onDecrement,
                        modifier = Modifier.size(32.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = formatMinuteOfDay(minuteOfDay, language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    FilledTonalIconButton(
                        onClick = onIncrement,
                        modifier = Modifier.size(32.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        RamzyarCard(contentPadding = PaddingValues(16.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 14.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
}

@Composable
private fun RamzyarChoiceChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(12.dp),
        border = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
private fun ChipSelectorRow(
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

private fun parseLocalizedLong(raw: String): Long? {
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
        when (ch) {
            in '0'..'9' -> sb.append(ch)
            in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
            in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
        }
    }
    return sb.toString().toLongOrNull()
}

private fun formatMinuteOfDay(minuteOfDay: Int, language: AppLanguage): String {
    val normalized = ((minuteOfDay % 1440) + 1440) % 1440
    val hours = normalized / 60
    val minutes = normalized % 60
    val raw = "%02d:%02d".format(Locale.US, hours, minutes)
    return raw.localizeDigits(language)
}
