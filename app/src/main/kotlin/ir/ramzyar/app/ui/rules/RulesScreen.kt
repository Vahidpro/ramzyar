package ir.ramzyar.app.ui.rules

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.ramzyar.app.ui.strings.AppStrings
import ir.ramzyar.app.util.PermissionChecker
import ir.ramzyar.core.designsystem.components.RamzyarCard
import ir.ramzyar.core.designsystem.components.StatusPill
import ir.ramzyar.core.designsystem.theme.RamzyarThemeDefaults
import ir.ramzyar.core.model.AppLanguage
import ir.ramzyar.core.model.CustomOtpRule
import ir.ramzyar.core.model.IgnoredSender
import ir.ramzyar.core.model.localizeDigits

private val DigitLengthOptions = listOf(4, 5, 6, 7, 8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RulesViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language = uiState.settings.language
    val strings = remember(language) { AppStrings.forLanguage(language) }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var hasNotifAccess by remember {
        mutableStateOf(PermissionChecker.hasNotificationListenerAccess(context))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasNotifAccess = PermissionChecker.hasNotificationListenerAccess(context)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.rulesScreenTitle,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
        ) {
            BorderlessTabBar(
                tabs = listOf(
                    strings.tabCustomRules,
                    strings.tabIgnoredSenders,
                    strings.tabNotifApps
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            when (selectedTab) {
                0 -> CustomRulesTab(
                    rules = uiState.customRules,
                    language = language,
                    strings = strings,
                    onSaveRule = viewModel::saveCustomRule,
                    onToggleRule = viewModel::setRuleEnabled,
                    onDeleteRule = viewModel::deleteCustomRule
                )

                1 -> IgnoredSendersTab(
                    ignoredSenders = uiState.ignoredSenders,
                    strings = strings,
                    onAddSender = viewModel::addIgnoredSender,
                    onRemoveSender = viewModel::removeIgnoredSender
                )

                else -> NotificationAppsTab(
                    apps = uiState.apps,
                    searchQuery = uiState.appSearchQuery,
                    isLoading = uiState.isLoadingApps,
                    hasNotifAccess = hasNotifAccess,
                    strings = strings,
                    onSearchChange = viewModel::onAppSearchQueryChange,
                    onToggleApp = viewModel::toggleAllowedPackage,
                    onOpenNotifSettings = {
                        runCatching {
                            context.startActivity(
                                PermissionChecker.createNotificationListenerSettingsIntent()
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun BorderlessTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = index == selectedIndex
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(index) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color.Transparent
                    },
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomRulesTab(
    rules: List<CustomOtpRule>,
    language: AppLanguage,
    strings: AppStrings,
    onSaveRule: (
        name: String,
        senderPattern: String,
        keywordBefore: String,
        minDigits: Int,
        maxDigits: Int,
        regexPattern: String,
        isRegexMode: Boolean
    ) -> Boolean,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var senderPattern by rememberSaveable { mutableStateOf("") }
    var keywordBefore by rememberSaveable { mutableStateOf("") }
    var regexPattern by rememberSaveable { mutableStateOf("") }
    var isRegexMode by rememberSaveable { mutableStateOf(false) }
    var minDigits by rememberSaveable { mutableIntStateOf(4) }
    var maxDigits by rememberSaveable { mutableIntStateOf(8) }
    var regexInvalid by remember { mutableStateOf(false) }

    val minLabel = if (language == AppLanguage.PERSIAN) "حداقل" else "Min"
    val maxLabel = if (language == AppLanguage.PERSIAN) "حداکثر" else "Max"
    val invalidRegexMessage = if (language == AppLanguage.PERSIAN) {
        "الگوی Regex معتبر نیست."
    } else {
        "Invalid Regex pattern."
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "add_rule_card") {
            RamzyarCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = strings.addRuleTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(12.dp))

                BorderlessTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = strings.ruleNameHint
                )

                Spacer(modifier = Modifier.height(10.dp))

                BorderlessTextField(
                    value = senderPattern,
                    onValueChange = { senderPattern = it },
                    placeholder = strings.ruleSenderHint
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.ruleRegexToggle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = isRegexMode,
                        onCheckedChange = {
                            isRegexMode = it
                            regexInvalid = false
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (isRegexMode) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        BorderlessTextField(
                            value = regexPattern,
                            onValueChange = {
                                regexPattern = it
                                regexInvalid = false
                            },
                            placeholder = strings.ruleRegexHint
                        )
                    }
                    AnimatedVisibility(visible = regexInvalid) {
                        Text(
                            text = invalidRegexMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                        )
                    }
                } else {
                    BorderlessTextField(
                        value = keywordBefore,
                        onValueChange = { keywordBefore = it },
                        placeholder = strings.ruleKeywordHint
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = strings.ruleLengthLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    DigitRangeChipRow(
                        label = minLabel,
                        selectedValue = minDigits,
                        language = language,
                        onSelect = { chosen ->
                            minDigits = chosen
                            if (maxDigits < chosen) maxDigits = chosen
                        }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    DigitRangeChipRow(
                        label = maxLabel,
                        selectedValue = maxDigits,
                        language = language,
                        onSelect = { chosen ->
                            maxDigits = chosen
                            if (minDigits > chosen) minDigits = chosen
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                val canSave = name.isNotBlank() && (!isRegexMode || regexPattern.isNotBlank())
                Button(
                    onClick = {
                        val saved = onSaveRule(
                            name,
                            senderPattern,
                            keywordBefore,
                            minDigits,
                            maxDigits,
                            regexPattern,
                            isRegexMode
                        )
                        if (saved) {
                            name = ""
                            senderPattern = ""
                            keywordBefore = ""
                            regexPattern = ""
                            minDigits = 4
                            maxDigits = 8
                            isRegexMode = false
                            regexInvalid = false
                        } else if (isRegexMode) {
                            regexInvalid = true
                        }
                    },
                    enabled = canSave,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.saveRuleAction,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        if (rules.isEmpty()) {
            item(key = "empty_rules") {
                EmptyTabCard(message = strings.noCustomRules)
            }
        } else {
            items(
                items = rules,
                key = { it.id }
            ) { rule ->
                SavedRuleCard(
                    rule = rule,
                    language = language,
                    strings = strings,
                    onToggle = { enabled -> onToggleRule(rule.id, enabled) },
                    onDelete = { onDeleteRule(rule.id) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun DigitRangeChipRow(
    label: String,
    selectedValue: Int,
    language: AppLanguage,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(44.dp)
        )
        DigitLengthOptions.forEach { length ->
            FilterChip(
                selected = selectedValue == length,
                onClick = { onSelect(length) },
                label = { Text(length.localizeDigits(language)) },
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
    }
}

@Composable
private fun SavedRuleCard(
    rule: CustomOtpRule,
    language: AppLanguage,
    strings: AppStrings,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    RamzyarCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = rule.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (rule.senderPattern.isNotBlank()) {
                        StatusPill(
                            text = rule.senderPattern,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (rule.isRegexMode) {
                        StatusPill(
                            text = "Regex: ${rule.regexPattern}",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    } else {
                        if (rule.keywordBefore.isNotBlank()) {
                            StatusPill(
                                text = rule.keywordBefore,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        val rangeText = if (rule.minDigits == rule.maxDigits) {
                            rule.minDigits.localizeDigits(language)
                        } else {
                            "${rule.minDigits.localizeDigits(language)}–${rule.maxDigits.localizeDigits(language)}"
                        }
                        StatusPill(
                            text = rangeText,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Switch(
                checked = rule.isEnabled,
                onCheckedChange = onToggle
            )

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = strings.deleteContentDesc,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun IgnoredSendersTab(
    ignoredSenders: List<IgnoredSender>,
    strings: AppStrings,
    onAddSender: (String) -> Unit,
    onRemoveSender: (Long) -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "add_ignored_card") {
            RamzyarCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BorderlessTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = strings.addIgnoredHint,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddSender(input)
                            input = ""
                        },
                        enabled = input.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = strings.addIgnoredAction,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        if (ignoredSenders.isEmpty()) {
            item(key = "empty_ignored") {
                EmptyTabCard(message = strings.noIgnoredSenders)
            }
        } else {
            items(
                items = ignoredSenders,
                key = { it.id }
            ) { sender ->
                RamzyarCard(
                    modifier = Modifier.animateItem(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = sender.pattern,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (sender.label.isNotBlank()) {
                                Text(
                                    text = sender.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = { onRemoveSender(sender.id) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = strings.deleteContentDesc,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationAppsTab(
    apps: List<NotificationAppItem>,
    searchQuery: String,
    isLoading: Boolean,
    hasNotifAccess: Boolean,
    strings: AppStrings,
    onSearchChange: (String) -> Unit,
    onToggleApp: (String, Boolean) -> Unit,
    onOpenNotifSettings: () -> Unit
) {
    val semanticColors = RamzyarThemeDefaults.semanticColors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!hasNotifAccess) {
            item(key = "notif_access_card") {
                RamzyarCard(
                    containerColor = semanticColors.warningContainer.copy(alpha = 0.65f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = semanticColors.onWarningContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.notifAccessMissing,
                            style = MaterialTheme.typography.bodySmall,
                            color = semanticColors.onWarningContainer,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = onOpenNotifSettings,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = strings.openSettingsAction,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        item(key = "apps_hint_and_search") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.notifAppsHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                TextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = strings.searchAppsHint,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.dismiss,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (isLoading && apps.isEmpty()) {
            item(key = "loading_apps") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp
                    )
                }
            }
        } else {
            items(
                items = apps,
                key = { it.packageName }
            ) { app ->
                RamzyarCard(
                    modifier = Modifier.animateItem(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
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
                                text = app.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Switch(
                            checked = app.isAllowed,
                            onCheckedChange = { checked -> onToggleApp(app.packageName, checked) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BorderlessTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun EmptyTabCard(
    message: String
) {
    RamzyarCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp)) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
