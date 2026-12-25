package ir.ramzyar.app.ui.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.core.designsystem.components.RamzyarCard
import ir.ramzyar.core.designsystem.theme.RamzyarThemeDefaults
import ir.ramzyar.core.model.AppLanguage
import ir.ramzyar.core.model.HistoryTtl
import ir.ramzyar.core.model.ThemeMode

private val ClipboardDelayOptions = listOf(60, 120, 300)
private val OverlayDurationOptions = listOf(15, 30, 60, 120)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val simulatorText by viewModel.simulatorText.collectAsStateWithLifecycle()
    val simulatorSender by viewModel.simulatorSender.collectAsStateWithLifecycle()

    val strings = remember(settings.language) {
        AppStrings.forLanguage(settings.language)
    }
    val currentStrings by rememberUpdatedState(strings)
    val semanticColors = RamzyarThemeDefaults.semanticColors
    val snackbarHostState = remember { SnackbarHostState() }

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
            // Section 1: Copy & Clipboard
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
                                    FilterChip(
                                        selected = settings.clipboardClearDelaySeconds == seconds,
                                        onClick = { viewModel.setClipboardClearDelay(seconds) },
                                        label = { Text(strings.secondsChip(seconds)) }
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

            // Section 2: Floating Card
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
                            FilterChip(
                                selected = settings.overlayDurationSeconds == seconds,
                                onClick = { viewModel.setOverlayDuration(seconds) },
                                label = { Text(strings.secondsChip(seconds)) }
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
                }
            }

            // Section 3: Privacy & History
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
                            FilterChip(
                                selected = settings.historyTtl == ttl,
                                onClick = { viewModel.setHistoryTtl(ttl) },
                                label = { Text(strings.ttlLabel(ttl)) }
                            )
                        }
                    }

                    SettingsDivider()

                    OutlinedButton(
                        onClick = viewModel::clearHistory,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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

            // Section 4: Appearance & Language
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
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(strings.themeLabel(mode)) }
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
                        FilterChip(
                            selected = settings.language == AppLanguage.PERSIAN,
                            onClick = { viewModel.setLanguage(AppLanguage.PERSIAN) },
                            label = { Text("فارسی") }
                        )
                        FilterChip(
                            selected = settings.language == AppLanguage.ENGLISH,
                            onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) },
                            label = { Text("English") }
                        )
                    }
                }
            }

            // Section 5: Parser & Overlay Simulator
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
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.selectPreset(preset) },
                                label = { Text(preset.label(settings.language)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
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
                        shape = RoundedCornerShape(14.dp),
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
