package ir.ramzyar.app.ui.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.app.util.PermissionChecker
import ir.ramzyar.app.util.PermissionState
import ir.ramzyar.core.designsystem.components.OtpCodeText
import ir.ramzyar.core.designsystem.components.OtpCountdownBar
import ir.ramzyar.core.designsystem.components.RamzyarCard
import ir.ramzyar.core.designsystem.components.ServiceAvatar
import ir.ramzyar.core.designsystem.components.StatusPill
import ir.ramzyar.core.designsystem.theme.RamzyarThemeDefaults
import ir.ramzyar.core.model.AppLanguage
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.localizeDigits
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.settings.language) {
        AppStrings.forLanguage(uiState.settings.language)
    }
    val currentStrings by rememberUpdatedState(strings)

    var permissionState by remember {
        mutableStateOf(PermissionChecker.check(context))
    }
    var batteryTipDismissed by rememberSaveable { mutableStateOf(false) }
    var pendingScanAfterSmsGrant by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    val smsPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val updated = PermissionChecker.check(context)
        permissionState = updated
        if (pendingScanAfterSmsGrant) {
            pendingScanAfterSmsGrant = false
            if (updated.hasReadSms) {
                viewModel.onScanRecentSms()
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        permissionState = PermissionChecker.check(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permissionState = PermissionChecker.check(context)
        viewModel.onScreenResumed()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is HomeEvent.Copied -> currentStrings.copiedToast(event.code)
                is HomeEvent.ScanResult -> {
                    if (event.count == 0) {
                        currentStrings.scanNoOtpFound
                    } else {
                        currentStrings.scanFoundCount(event.count)
                    }
                }
                HomeEvent.HistoryCleared -> currentStrings.historyClearedToast
                is HomeEvent.SimulatedResult -> currentStrings.simulatorSuccessToast(event.code)
                is HomeEvent.SenderIgnored -> currentStrings.senderIgnoredToast(event.sender)
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(uiState.otps) {
        nowMillis = System.currentTimeMillis()
        if (uiState.otps.isNotEmpty()) {
            while (true) {
                delay(1_000L)
                nowMillis = System.currentTimeMillis()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        topBar = {
            HomeTopBar(
                strings = strings,
                isActive = permissionState.isReadyForCoreUse,
                isPaused = uiState.settings.isPaused,
                onOpenSettings = onOpenSettings
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.settings.isPaused) {
                item(key = "paused_banner") {
                    PausedBannerCard(
                        strings = strings,
                        onResume = viewModel::onResumeProtection
                    )
                }
            }

            if (!permissionState.isFullyConfigured) {
                item(key = "setup_card") {
                    SetupChecklistCard(
                        strings = strings,
                        permissionState = permissionState,
                        onRequestSms = {
                            pendingScanAfterSmsGrant = false
                            smsPermissionsLauncher.launch(
                                arrayOf(
                                    Manifest.permission.RECEIVE_SMS,
                                    Manifest.permission.READ_SMS
                                )
                            )
                        },
                        onRequestOverlay = {
                            runCatching {
                                context.startActivity(
                                    PermissionChecker.createOverlaySettingsIntent(context)
                                )
                            }
                        },
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            }
                        },
                        onRequestBattery = {
                            runCatching {
                                context.startActivity(
                                    PermissionChecker.createBatterySettingsIntent(context)
                                )
                            }
                        }
                    )
                }
            } else if (!permissionState.isBatteryUnrestricted && !batteryTipDismissed) {
                item(key = "battery_tip") {
                    CompactBatteryTipCard(
                        strings = strings,
                        onOpenBatterySettings = {
                            runCatching {
                                context.startActivity(
                                    PermissionChecker.createBatterySettingsIntent(context)
                                )
                            }
                        },
                        onDismiss = { batteryTipDismissed = true }
                    )
                }
            }

            item(key = "quick_actions") {
                QuickActionRow(
                    strings = strings,
                    isScanningInbox = uiState.isScanningInbox,
                    onTestOverlay = viewModel::onTriggerSampleOverlay,
                    onScanInbox = {
                        if (permissionState.hasReadSms) {
                            viewModel.onScanRecentSms()
                        } else {
                            pendingScanAfterSmsGrant = true
                            smsPermissionsLauncher.launch(
                                arrayOf(
                                    Manifest.permission.RECEIVE_SMS,
                                    Manifest.permission.READ_SMS
                                )
                            )
                        }
                    }
                )
            }

            if (uiState.otps.isNotEmpty()) {
                item(key = "recent_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.recentOtpsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(
                            onClick = viewModel::onClearAll,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = strings.clearAllAction,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(
                    items = uiState.otps,
                    key = { it.id }
                ) { otp ->
                    OtpHistoryCard(
                        otp = otp,
                        language = uiState.settings.language,
                        strings = strings,
                        showAmount = uiState.settings.showTransactionAmount,
                        showRiskWarning = uiState.settings.securityGuardEnabled,
                        maskCodes = uiState.settings.maskCodesInHistory,
                        isJustCopied = uiState.copiedOtpId == otp.id,
                        nowMillis = nowMillis,
                        onCopy = { viewModel.onCopyOtp(otp) },
                        onIgnoreSender = { viewModel.onIgnoreSender(otp) },
                        onDelete = { viewModel.onDeleteOtp(otp.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            } else {
                item(key = "empty_state") {
                    EmptyOtpsCard(strings = strings)
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    strings: AppStrings,
    isActive: Boolean,
    isPaused: Boolean,
    onOpenSettings: () -> Unit
) {
    val semanticColors = RamzyarThemeDefaults.semanticColors

    val statusText: String
    val statusContainer: Color
    val statusContent: Color
    val statusIcon: ImageVector
    when {
        !isActive -> {
            statusText = strings.statusNeedsSetup
            statusContainer = semanticColors.warningContainer
            statusContent = semanticColors.onWarningContainer
            statusIcon = Icons.Rounded.WarningAmber
        }
        isPaused -> {
            statusText = strings.statusPaused
            statusContainer = semanticColors.warningContainer
            statusContent = semanticColors.onWarningContainer
            statusIcon = Icons.Rounded.PauseCircle
        }
        else -> {
            statusText = strings.statusActive
            statusContainer = semanticColors.successContainer
            statusContent = semanticColors.onSuccessContainer
            statusIcon = Icons.Rounded.CheckCircle
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusPill(
                        text = strings.offlineBadge,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        icon = Icons.Rounded.Lock
                    )
                }

                StatusPill(
                    text = statusText,
                    containerColor = statusContainer,
                    contentColor = statusContent,
                    icon = statusIcon
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            FilledTonalIconButton(
                onClick = onOpenSettings,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = strings.settingsContentDesc,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun PausedBannerCard(
    strings: AppStrings,
    onResume: () -> Unit
) {
    val semanticColors = RamzyarThemeDefaults.semanticColors

    RamzyarCard(
        containerColor = semanticColors.warningContainer.copy(alpha = 0.72f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(semanticColors.warning.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PauseCircle,
                    contentDescription = null,
                    tint = semanticColors.onWarningContainer,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = strings.pausedBannerTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = semanticColors.onWarningContainer
                )
                Text(
                    text = strings.pausedBannerDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = semanticColors.onWarningContainer.copy(alpha = 0.85f)
                )
            }

            FilledTonalButton(
                onClick = onResume,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentColor = semanticColors.onWarningContainer
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = strings.resumeAction,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun SetupChecklistCard(
    strings: AppStrings,
    permissionState: PermissionState,
    onRequestSms: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestBattery: () -> Unit
) {
    RamzyarCard(
        contentPadding = PaddingValues(18.dp)
    ) {
        Text(
            text = strings.setupTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = strings.setupSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        PermissionChecklistRow(
            icon = Icons.Rounded.Sms,
            title = strings.permSmsTitle,
            subtitle = strings.permSmsDesc,
            isGranted = permissionState.hasReceiveSms && permissionState.hasReadSms,
            grantedLabel = strings.grantedBadge,
            actionLabel = strings.grantAction,
            onAction = onRequestSms
        )

        ChecklistDivider()

        PermissionChecklistRow(
            icon = Icons.Rounded.Layers,
            title = strings.permOverlayTitle,
            subtitle = strings.permOverlayDesc,
            isGranted = permissionState.hasOverlay,
            grantedLabel = strings.grantedBadge,
            actionLabel = strings.grantAction,
            onAction = onRequestOverlay
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ChecklistDivider()

            PermissionChecklistRow(
                icon = Icons.Rounded.NotificationsActive,
                title = strings.permNotifTitle,
                subtitle = strings.permNotifDesc,
                isGranted = permissionState.hasNotifications,
                grantedLabel = strings.grantedBadge,
                actionLabel = strings.grantAction,
                onAction = onRequestNotifications
            )
        }

        ChecklistDivider()

        PermissionChecklistRow(
            icon = Icons.Rounded.BatterySaver,
            title = strings.permBatteryTitle,
            subtitle = strings.permBatteryDesc,
            isGranted = permissionState.isBatteryUnrestricted,
            grantedLabel = strings.grantedBadge,
            actionLabel = strings.openSettingsAction,
            onAction = onRequestBattery
        )
    }
}

@Composable
private fun ChecklistDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 12.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
}

@Composable
private fun PermissionChecklistRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isGranted: Boolean,
    grantedLabel: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val semanticColors = RamzyarThemeDefaults.semanticColors
    val iconContainer = if (isGranted) {
        semanticColors.successContainer.copy(alpha = 0.75f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    }
    val iconTint = if (isGranted) {
        semanticColors.onSuccessContainer
    } else {
        MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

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

        if (isGranted) {
            StatusPill(
                text = grantedLabel,
                containerColor = semanticColors.successContainer,
                contentColor = semanticColors.onSuccessContainer,
                icon = Icons.Rounded.Check
            )
        } else {
            FilledTonalButton(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun CompactBatteryTipCard(
    strings: AppStrings,
    onOpenBatterySettings: () -> Unit,
    onDismiss: () -> Unit
) {
    RamzyarCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BatterySaver,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = strings.permBatteryTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.permBatteryDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            TextButton(
                onClick = onOpenBatterySettings,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = strings.openSettingsAction,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.dismiss,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    strings: AppStrings,
    isScanningInbox: Boolean,
    onTestOverlay: () -> Unit,
    onScanInbox: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FilledTonalButton(
            onClick = onTestOverlay,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 13.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.testOverlayAction,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        FilledTonalButton(
            onClick = onScanInbox,
            enabled = !isScanningInbox,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 13.dp)
        ) {
            if (isScanningInbox) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Sms,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.scanInboxAction,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OtpHistoryCard(
    otp: OtpMessage,
    language: AppLanguage,
    strings: AppStrings,
    showAmount: Boolean,
    showRiskWarning: Boolean,
    maskCodes: Boolean,
    isJustCopied: Boolean,
    nowMillis: Long,
    onCopy: () -> Unit,
    onIgnoreSender: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = RamzyarThemeDefaults.semanticColors
    val isExpired = otp.isExpired(nowMillis)
    val remainingMillis = otp.remainingMillis(nowMillis)
    val totalDurationMillis = (otp.expiresAtMillis - otp.receivedAtMillis).coerceAtLeast(1L)
    val progress = (remainingMillis.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)

    var isRevealed by remember(otp.id, maskCodes) { mutableStateOf(false) }
    val shouldMask = maskCodes && !isRevealed
    val riskWarning = if (showRiskWarning && otp.riskLevel.isHighRisk) {
        strings.riskWarningLabel(otp.riskLevel)
    } else {
        null
    }

    val rawAccent = Color(otp.service.accentColorHex)
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.25f
    val serviceAccent = if (isDarkSurface && rawAccent.luminance() < 0.24f) {
        lerp(rawAccent, Color.White, 0.44f)
    } else {
        rawAccent
    }

    val copyButtonContainer by animateColorAsState(
        targetValue = if (isJustCopied) {
            semanticColors.success
        } else if (isExpired) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(durationMillis = 220),
        label = "copyButtonContainer"
    )
    val copyButtonContent by animateColorAsState(
        targetValue = if (isJustCopied) {
            Color.White
        } else if (isExpired) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
        animationSpec = tween(durationMillis = 220),
        label = "copyButtonContent"
    )

    RamzyarCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ServiceAvatar(
                service = otp.service,
                size = 44.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = otp.service.displayName(language),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = strings.categoryLabel(otp.category),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (showAmount && !otp.amount.isNullOrBlank()) {
                        StatusPill(
                            text = otp.amount.orEmpty().localizeDigits(language),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (otp.sender.isNotBlank()) {
                    IconButton(
                        onClick = onIgnoreSender,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsOff,
                            contentDescription = strings.ignoreSenderAction,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.deleteContentDesc,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (riskWarning != null) {
            Spacer(modifier = Modifier.height(10.dp))
            StatusPill(
                text = riskWarning,
                containerColor = semanticColors.warningContainer,
                contentColor = semanticColors.onWarningContainer,
                icon = Icons.Rounded.WarningAmber
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OtpCodeText(
                            code = if (shouldMask) "••••••" else otp.code,
                            fontSize = 26.sp,
                            color = if (isExpired) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )

                        if (maskCodes) {
                            IconButton(
                                onClick = { isRevealed = !isRevealed },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRevealed) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = if (isRevealed) {
                                        strings.hideCodeContentDesc
                                    } else {
                                        strings.revealCodeContentDesc
                                    },
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Button(
                        onClick = onCopy,
                        shape = RoundedCornerShape(19.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = copyButtonContainer,
                            contentColor = copyButtonContent
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        AnimatedContent(
                            targetState = isJustCopied,
                            transitionSpec = {
                                fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                            },
                            label = "copyButtonState"
                        ) { copied ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (copied) {
                                        Icons.Rounded.Check
                                    } else {
                                        Icons.Rounded.ContentCopy
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (copied) strings.copied else strings.copyCode,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!isExpired) {
            OtpCountdownBar(
                progress = progress,
                accentColor = serviceAccent
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isExpired) {
                        strings.expired
                    } else {
                        formatRemainingTime(remainingMillis, strings)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (otp.isCopied) {
                StatusPill(
                    text = strings.copied,
                    containerColor = semanticColors.successContainer.copy(alpha = 0.7f),
                    contentColor = semanticColors.onSuccessContainer,
                    icon = Icons.Rounded.Check
                )
            }
        }
    }
}

@Composable
private fun EmptyOtpsCard(
    strings: AppStrings
) {
    RamzyarCard(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 36.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = strings.emptyTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = strings.emptySubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun formatRemainingTime(
    remainingMillis: Long,
    strings: AppStrings
): String {
    val totalSeconds = ((remainingMillis + 999L) / 1_000L).coerceAtLeast(1L)
    return if (totalSeconds <= 120L) {
        strings.secondsLeftFormat(totalSeconds)
    } else {
        val minutes = (totalSeconds + 59L) / 60L
        strings.minutesLeftFormat(minutes)
    }
}
