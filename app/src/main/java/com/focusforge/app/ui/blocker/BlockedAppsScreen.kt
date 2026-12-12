package com.focusforge.app.ui.blocker

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.runtime.DisposableEffect
import com.focusforge.app.data.model.ScreenTimeOverview
import com.focusforge.app.ui.theme.Amber500
import com.focusforge.app.ui.theme.Emerald500
import com.focusforge.app.ui.theme.Indigo500
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusforge.app.data.model.AppCategoryTag
import com.focusforge.app.data.model.BlockingProfile
import com.focusforge.app.data.model.DailyScreenTimeSummary
import com.focusforge.app.data.model.AppCategoryMedium
import com.focusforge.app.data.local.dao.AppAttemptCount
import com.focusforge.app.data.local.entity.BlockedAppAttemptEntity
import com.focusforge.app.data.local.entity.EmergencyBypassLogEntity
import com.focusforge.app.ui.components.ForgeButton
import com.focusforge.app.ui.components.ForgeButtonStyle
import com.focusforge.app.ui.components.ForgeCard
import com.focusforge.app.ui.components.ForgeInfoBanner
import com.focusforge.app.ui.components.ForgeStatusPill
import com.focusforge.app.ui.components.ForgeSwitch
import com.focusforge.app.ui.components.StrictWeakeningGateDialog
import com.focusforge.app.ui.components.adaptiveAccentTextColor
import com.focusforge.app.ui.theme.GlassLevel
import com.focusforge.app.ui.theme.LocalResolvedEffects
import com.focusforge.app.ui.theme.LocalSanctuaryRadii
import com.focusforge.app.ui.theme.LocalSanctuarySpacing
import com.focusforge.app.ui.theme.ResolvedEffects
import com.focusforge.app.ui.theme.Sky500
import com.focusforge.app.util.TimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockedAppsScreen(
    onNavigateToPermissions: () -> Unit,
    onNavigateToProtection: () -> Unit = {},
    viewModel: BlockedAppsViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Auto-refresh permission status whenever user returns from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val pendingWeakening = uiState.pendingWeakeningChange
    if (pendingWeakening != null) {
        StrictWeakeningGateDialog(
            pending = pendingWeakening,
            onConfirm = { viewModel.confirmPendingWeakening() },
            onCancel = { viewModel.cancelPendingWeakening() }
        )
    }

    var editingLimitTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    editingLimitTarget?.let { (pkgName, appLabel) ->
        AppDailyLimitDialog(
            appName = appLabel,
            currentLimitMinutes = uiState.dailyLimits[pkgName],
            onSaveLimit = { mins ->
                viewModel.setAppDailyLimit(pkgName, mins)
                editingLimitTarget = null
            },
            onDismiss = { editingLimitTarget = null }
        )
    }

    val spacing = com.focusforge.app.ui.theme.LocalSanctuarySpacing.current
    com.focusforge.app.ui.components.SanctuaryAmbientBackground {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            com.focusforge.app.ui.components.ForgeTopBar(
                title = "App Shield",
                subtitle = "Distraction & screen time guard",
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = onNavigateToProtection,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                        ) {
                            Box(
                                modifier = Modifier.size(spacing.minTapTarget),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = "DNS Protection",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onNavigateToPermissions,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                        ) {
                            Box(
                                modifier = Modifier.size(spacing.minTapTarget),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = "Shield Permissions",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            )
            // Master Blocker Switch Header
            BlockerMasterHeader(
                isRunning = uiState.isBlockerRunning,
                activeProfile = uiState.activeProfile,
                isBypassActive = uiState.isBypassActive,
                bypassRemainingSeconds = uiState.bypassRemainingSeconds,
                needsPermissions = uiState.needsPermissions,
                onToggleService = { viewModel.toggleBlockerService() },
                onSelectProfile = { viewModel.setProfile(it) },
                onNavigateToPermissions = onNavigateToPermissions,
                onNavigateToProtection = onNavigateToProtection
            )

            // Tabs: Apps List, Screen Time, Intercepted Attempts, Bypass Logs
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Apps (${uiState.apps.count { it.isBlocked }})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        viewModel.loadScreenTime()
                    },
                    text = { Text("Screen Time") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Attempts (${uiState.totalAttemptsCount})") }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("Bypass") }
                )
            }

            when (selectedTab) {
                0 -> {
                    if (uiState.isLoadingApps) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "shield_search_filters") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = uiState.searchQuery,
                                        onValueChange = { viewModel.onSearchQueryChanged(it) },
                                        placeholder = { Text("Search installed apps...") },
                                        leadingIcon = {
                                            Icon(imageVector = Icons.Default.Search, contentDescription = null)
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    val distractionCount = uiState.apps.count { it.category != AppCategoryTag.OTHER && !it.isExempt }
                                    if (distractionCount > 0) {
                                        androidx.compose.material3.Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "$distractionCount distraction app(s) detected — toggle off to allow during focus.",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = uiState.selectedCategoryFilter == null && !uiState.showDistractionOnly,
                                            onClick = { viewModel.onCategoryFilterSelected(null) },
                                            label = { Text("All") }
                                        )
                                        FilterChip(
                                            selected = uiState.showDistractionOnly,
                                            onClick = { viewModel.onToggleDistractionOnly() },
                                            label = { Text("Distraction ($distractionCount)") }
                                        )
                                        AppCategoryTag.entries.forEach { tag ->
                                            FilterChip(
                                                selected = uiState.selectedCategoryFilter == tag,
                                                onClick = {
                                                    val next = if (uiState.selectedCategoryFilter == tag) null else tag
                                                    viewModel.onCategoryFilterSelected(next)
                                                },
                                                label = { Text(tag.badgeText) }
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { viewModel.blockAllFilteredNonExempt() },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Block All (Non-Exempt)", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.allowAllFiltered() },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Allow Filtered", maxLines = 1)
                                        }
                                    }
                                }
                            }

                            items(
                                items = uiState.filteredApps,
                                key = { it.packageName }
                            ) { app ->
                                AppItemRow(
                                    app = app,
                                    dailyLimitMinutes = uiState.dailyLimits[app.packageName],
                                    onSetLimit = { editingLimitTarget = app.packageName to app.appName },
                                    onToggle = { viewModel.toggleAppBlocked(app) }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    ScreenTimeTrendsView(
                        overview = uiState.screenTimeOverview,
                        dailyLimits = uiState.dailyLimits,
                        isLoading = uiState.isLoadingScreenTime,
                        onSetLimit = { pkg, name -> editingLimitTarget = pkg to name },
                        onRefresh = { viewModel.loadScreenTime() }
                    )
                }
                2 -> {
                    AttemptsLogView(
                        attempts = uiState.attempts,
                        groupedAttempts = uiState.attemptsGrouped
                    )
                }
                3 -> {
                    BypassLogsList(logs = uiState.bypassLogs)
                }
            }
        }
    }
}

@Composable
fun BlockerMasterHeader(
    isRunning: Boolean,
    activeProfile: BlockingProfile,
    isBypassActive: Boolean,
    bypassRemainingSeconds: Int,
    needsPermissions: Boolean,
    onToggleService: () -> Unit,
    onSelectProfile: (BlockingProfile) -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToProtection: () -> Unit
) {
    val spacing = LocalSanctuarySpacing.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    ForgeCard(
        modifier = Modifier.padding(horizontal = spacing.screenPaddingHorizontal, vertical = 10.dp),
        level = if (isRunning) GlassLevel.HERO else GlassLevel.STANDARD,
        accentColor = if (isRunning) Emerald500 else MaterialTheme.colorScheme.outline
    ) {
        Column(
            modifier = Modifier.padding(spacing.cardPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Shield else Icons.Default.Block,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                    tint = if (isRunning) adaptiveAccentTextColor(Emerald500, isDark) else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isRunning) "Shield: ${activeProfile.name}" else "Shield is OFF",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        ForgeStatusPill(
                            label = if (isRunning) "ACTIVE" else "PAUSED",
                            active = isRunning
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            !isRunning -> "Turn ON to block distracting apps while you focus"
                            activeProfile == BlockingProfile.STRICT -> "Strict: blocks selected apps + distracting sites"
                            activeProfile == BlockingProfile.RELAXED -> "Relaxed: blocks only apps you choose below"
                            else -> "Select a mode below to start blocking"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                ForgeSwitch(
                    checked = isRunning,
                    onCheckedChange = { onToggleService() },
                    contentDescription = "Toggle App Shield"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Profile Mode Selector Row (OFF | RELAXED | STRICT)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BlockingProfile.entries.forEach { profile ->
                    val selected = activeProfile == profile
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectProfile(profile) },
                        label = {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            ForgeButton(
                text = "Web & Adult Shield (DNS Filter)",
                onClick = onNavigateToProtection,
                style = ForgeButtonStyle.SECONDARY,
                leadingIcon = Icons.Default.Public,
                modifier = Modifier.fillMaxWidth()
            )

            if (needsPermissions) {
                Spacer(modifier = Modifier.height(12.dp))
                ForgeCard(
                    level = GlassLevel.SUBTLE,
                    accentColor = MaterialTheme.colorScheme.error,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Permissions Required",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Usage Access & Display Over Apps needed for shield to intercept.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        com.focusforge.app.ui.components.ForgeActionPill(
                            text = "Grant",
                            accentColor = MaterialTheme.colorScheme.error,
                            onClick = onNavigateToPermissions
                        )
                    }
                }
            }

            if (isBypassActive) {
                Spacer(modifier = Modifier.height(10.dp))
                ForgeInfoBanner(
                    text = "Emergency bypass active: ${bypassRemainingSeconds}s remaining",
                    accentColor = MaterialTheme.colorScheme.error,
                    icon = Icons.Default.Warning
                )
            }
        }
    }
}

@Composable
fun AppItemRow(
    app: SelectableApp,
    dailyLimitMinutes: Int? = null,
    onSetLimit: () -> Unit = {},
    onToggle: () -> Unit
) {
    ForgeCard(
        level = GlassLevel.SUBTLE,
        accentColor = if (app.isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
        borderColor = if (app.isBlocked) MaterialTheme.colorScheme.error.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // App Icon
            if (app.iconDrawable != null) {
                val bitmap = remember(app.iconDrawable) {
                    app.iconDrawable.toBitmap(120, 120).asImageBitmap()
                }
                Image(
                    bitmap = bitmap,
                    contentDescription = app.appName,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!app.isExempt) {
                        val badgeColor = when (app.category) {
                            AppCategoryTag.SHORT_VIDEO -> Amber500.copy(alpha = 0.16f)
                            AppCategoryTag.GAMES -> MaterialTheme.colorScheme.secondaryContainer
                            AppCategoryTag.SOCIAL -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(badgeColor)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = app.category.badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Text(
                        text = if (app.isExempt) "System Essential (Protected)" else app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (app.isExempt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            if (app.isExempt) {
                Text(
                    text = "EXEMPT",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 8.dp)
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val hasLimit = dailyLimitMinutes != null && dailyLimitMinutes > 0
                    Surface(
                        onClick = onSetLimit,
                        shape = RoundedCornerShape(999.dp),
                        color = if (hasLimit) Amber500.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (hasLimit) Amber500.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassTop,
                                contentDescription = "Set daily screen-time limit",
                                modifier = Modifier.size(13.dp),
                                tint = if (hasLimit) Amber500 else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (hasLimit) TimeUtils.formatMinutesToDuration(dailyLimitMinutes!!) else "Limit",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasLimit) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = app.isBlocked,
                        onCheckedChange = { onToggle() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.error,
                            checkedTrackColor = MaterialTheme.colorScheme.errorContainer,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            uncheckedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun ScreenTimeTrendsView(
    overview: ScreenTimeOverview,
    dailyLimits: Map<String, Int> = emptyMap(),
    isLoading: Boolean,
    onSetLimit: (packageName: String, appName: String) -> Unit = { _, _ -> },
    onRefresh: () -> Unit
) {
    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Emerald500)
        }
        return
    }

    val days = overview.lastSevenDays
    var selectedDayIndex by remember(days.size) {
        mutableIntStateOf((days.size - 1).coerceAtLeast(0))
    }

    val activeDayEntry = days.getOrNull(selectedDayIndex)
    val summary = activeDayEntry?.summary ?: overview.todaySummary

    if (overview.todaySummary.totalScreenTimeMinutes == 0 &&
        overview.todaySummary.appUsageList.isEmpty() &&
        days.all { it.summary.totalScreenTimeMinutes == 0 }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            ForgeCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Emerald500.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.QueryStats,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = Emerald500
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No Screen Time Recorded Yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Grant Usage Access in Permissions or tap Refresh to load today's phone activity.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Refresh")
                    }
                }
            }
        }
        return
    }

    val spacing = LocalSanctuarySpacing.current
    val radii = LocalSanctuaryRadii.current
    val resolvedEffects = LocalResolvedEffects.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val skyText = adaptiveAccentTextColor(Sky500, isDark)
    val emeraldText = adaptiveAccentTextColor(Emerald500, isDark)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = spacing.screenPaddingHorizontal, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap)
    ) {
        // 1. Adaptive Glassmorphic Screen Time Hero Card
        item {
            val today = overview.todaySummary
            ForgeCard(
                level = GlassLevel.HERO,
                accentColor = Sky500,
                cornerRadius = radii.hero
            ) {
                Column(modifier = Modifier.padding(spacing.cardPadding + 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Sky500.copy(alpha = if (isDark) 0.18f else 0.12f),
                            border = BorderStroke(1.dp, Sky500.copy(alpha = 0.40f))
                        ) {
                            Text(
                                text = if (selectedDayIndex == days.lastIndex || activeDayEntry == null) {
                                    "TODAY'S SCREEN TIME"
                                } else {
                                    "${activeDayEntry.dayLabel.uppercase()} • ${activeDayEntry.dateLabel.uppercase()}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = skyText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Screen Time",
                                tint = skyText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = TimeUtils.formatMinutesToDuration(summary.totalScreenTimeMinutes),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (summary.topApp != null) {
                            "Most used: ${summary.topApp.appName} (${TimeUtils.formatMinutesToDuration(summary.topApp.totalMinutes)})"
                        } else {
                            "Total active time on this device"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (selectedDayIndex != days.lastIndex && today.totalScreenTimeMinutes > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Today so far: ${TimeUtils.formatMinutesToDuration(today.totalScreenTimeMinutes)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = emeraldText
                        )
                    }
                }
            }
        }

        // 2. Interactive 7-Day Screen Time Trend Chart (distinct multi-color bars)
        if (days.isNotEmpty()) {
            item {
                val maxSevenDayMin = (days.maxOfOrNull { it.summary.totalScreenTimeMinutes } ?: 0).coerceAtLeast(30)
                val avgSevenDayMin = (days.sumOf { it.summary.totalScreenTimeMinutes } / days.size)
                val selectedDay = days.getOrElse(selectedDayIndex) { days.last() }
                val barPalette = remember {
                    listOf(
                        Indigo500,
                        Sky500,
                        Color(0xFF14B8A6),
                        Emerald500,
                        Amber500,
                        Color(0xFFEC4899),
                        Color(0xFF8B5CF6)
                    )
                }

                ForgeCard(
                    borderColor = Sky500.copy(alpha = 0.28f),
                    cornerRadius = radii.standard
                ) {
                    Column(modifier = Modifier.padding(spacing.cardPadding + 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = "7-DAY SCREEN TIME",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = skyText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "7-day usage trend • tap any bar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(radii.subtle),
                                color = Sky500.copy(alpha = if (isDark) 0.16f else 0.12f),
                                border = BorderStroke(1.dp, Sky500.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = TimeUtils.formatMinutesToDuration(avgSevenDayMin),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = skyText
                                    )
                                    Text(
                                        text = "7d avg",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(124.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            days.forEachIndexed { index, entry ->
                                val mins = entry.summary.totalScreenTimeMinutes
                                val ratio = mins.toFloat() / maxSevenDayMin.toFloat()
                                val isSelected = index == selectedDayIndex
                                val dayBarColor = barPalette[index % barPalette.size]
                                val dayTextColor = adaptiveAccentTextColor(dayBarColor, isDark)
                                val animatedHeight by animateDpAsState(
                                    targetValue = if (mins > 0) (76f * ratio).dp.coerceAtLeast(6.dp) else 0.dp,
                                    animationSpec = if (resolvedEffects == ResolvedEffects.OFF) {
                                        snap()
                                    } else {
                                        spring(stiffness = Spring.StiffnessMediumLow)
                                    },
                                    label = "screenTimeBar_$index"
                                )
                                val highlightBg by animateColorAsState(
                                    targetValue = if (isSelected) dayBarColor.copy(alpha = if (isDark) 0.20f else 0.14f) else Color.Transparent,
                                    label = "screenTimeHighlight_$index"
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(highlightBg)
                                        .clickable { selectedDayIndex = index }
                                        .padding(vertical = 6.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .height(78.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        if (mins > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(animatedHeight)
                                                    .background(
                                                        if (isSelected) dayBarColor else dayBarColor.copy(alpha = 0.72f)
                                                    )
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = entry.dayLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) dayTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        ForgeCard(level = GlassLevel.SUBTLE) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                ) {
                                    Text(
                                        text = "${selectedDay.dayLabel} • ${selectedDay.dateLabel}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = selectedDay.summary.topApp?.let { "Top app: ${it.appName}" } ?: "Screen time recorded",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Sky500.copy(alpha = if (isDark) 0.16f else 0.12f),
                                    border = BorderStroke(1.dp, Sky500.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = TimeUtils.formatMinutesToDuration(selectedDay.summary.totalScreenTimeMinutes),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = skyText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Peak Day & Top App Stat Tiles
        if (overview.maxDayEntry != null || overview.overallMaxApp != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    overview.maxDayEntry?.let { peakDay ->
                        ForgeCard(
                            modifier = Modifier.weight(1f),
                            cornerRadius = 18.dp,
                            borderColor = Amber500.copy(alpha = 0.35f),
                            containerColor = Amber500.copy(alpha = 0.06f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "PEAK DAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Amber500
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = TimeUtils.formatMinutesToDuration(peakDay.summary.totalScreenTimeMinutes),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${peakDay.dayLabel}, ${peakDay.dateLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    overview.overallMaxApp?.let { maxApp ->
                        ForgeCard(
                            modifier = Modifier.weight(1f),
                            cornerRadius = 18.dp,
                            borderColor = Emerald500.copy(alpha = 0.35f),
                            containerColor = Emerald500.copy(alpha = 0.06f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "TOP APP (7D)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Emerald500
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = TimeUtils.formatMinutesToDuration(maxApp.totalMinutes),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = maxApp.appName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Category / Medium Breakdown Card
        if (summary.categoryBreakdown.isNotEmpty()) {
            item {
                ForgeCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "USAGE BY MEDIUM",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Emerald500
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        summary.categoryBreakdown.forEach { categoryStat ->
                            val barColor = when (categoryStat.category) {
                                AppCategoryMedium.SOCIAL -> MaterialTheme.colorScheme.error
                                AppCategoryMedium.MEDIA_ENTERTAINMENT -> Amber500
                                AppCategoryMedium.PRODUCTIVITY_EDUCATION -> Emerald500
                                AppCategoryMedium.GAMING -> MaterialTheme.colorScheme.error.copy(alpha = 0.78f)
                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            }
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = categoryStat.displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "${TimeUtils.formatMinutesToDuration(categoryStat.totalMinutes)} • ${(categoryStat.percentageOfTotal * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = barColor
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = { categoryStat.percentageOfTotal.coerceIn(0.03f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Blocked App Duration (Hours & Minutes)
        if (summary.blockedAppDurations.isNotEmpty()) {
            item {
                ForgeCard(
                    cornerRadius = 20.dp,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BLOCKED APP TIME",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = com.focusforge.app.data.repository.ShieldBlockDurationTracker.formatHoursMinutes(summary.totalBlockedMillis),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        summary.blockedAppDurations.take(10).forEach { blkStat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = blkStat.appName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    if (blkStat.attemptCount > 0) {
                                        Text(
                                            text = "${blkStat.attemptCount} blocked open attempt(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = com.focusforge.app.data.repository.ShieldBlockDurationTracker.formatHoursMinutes(blkStat.blockedMillis),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Top App Usage List with Exact Session Windows
        item {
            Text(
                text = "Apps Breakdown (${summary.appUsageList.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        val totalMinutesForScale = summary.totalScreenTimeMinutes.coerceAtLeast(1)
        items(
            items = summary.appUsageList.take(15),
            key = { it.packageName }
        ) { appStat ->
            var showAllWindows by remember(appStat.packageName) { mutableStateOf(false) }
            val share = (appStat.totalMinutes.toFloat() / totalMinutesForScale.toFloat()).coerceIn(0.02f, 1f)
            val catColor = when (appStat.categoryMedium) {
                AppCategoryMedium.SOCIAL, AppCategoryMedium.GAMING -> MaterialTheme.colorScheme.error
                AppCategoryMedium.MEDIA_ENTERTAINMENT -> Amber500
                AppCategoryMedium.PRODUCTIVITY_EDUCATION -> Emerald500
                else -> MaterialTheme.colorScheme.primary
            }
            ForgeCard(
                cornerRadius = 16.dp,
                onClick = { if (appStat.usageWindows.isNotEmpty()) showAllWindows = !showAllWindows }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (appStat.iconDrawable != null) {
                        val bitmap = remember(appStat.iconDrawable) {
                            appStat.iconDrawable.toBitmap(100, 100).asImageBitmap()
                        }
                        Image(
                            bitmap = bitmap,
                            contentDescription = appStat.appName,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = appStat.appName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            val activeLimitMin = dailyLimits[appStat.packageName]
                            Surface(
                                onClick = { onSetLimit(appStat.packageName, appStat.appName) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (activeLimitMin != null) Amber500.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Text(
                                    text = if (activeLimitMin != null) "Limit ${TimeUtils.formatMinutesToDuration(activeLimitMin)}" else "Set Limit",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeLimitMin != null) Amber500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = if (appStat.totalMinutes == 0 && appStat.totalTimeForegroundMillis > 0L) {
                                    "< 1m"
                                } else {
                                    TimeUtils.formatMinutesToDuration(appStat.totalMinutes)
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = catColor
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when (appStat.categoryMedium) {
                                    AppCategoryMedium.SOCIAL -> "Social"
                                    AppCategoryMedium.MEDIA_ENTERTAINMENT -> "Video / Media"
                                    AppCategoryMedium.PRODUCTIVITY_EDUCATION -> "Productivity"
                                    AppCategoryMedium.GAMING -> "Gaming"
                                    AppCategoryMedium.NEWS -> "News"
                                    AppCategoryMedium.OTHER -> "General"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• ${(share * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (appStat.sessionCount > 0) {
                                Text(
                                    text = "• ${appStat.sessionCount} opens",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = skyText
                                )
                            }
                        }
                        if (appStat.usageWindows.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val shownWindows = if (showAllWindows) appStat.usageWindows else appStat.usageWindows.take(2)
                            Text(
                                text = "Times used: ${shownWindows.joinToString(" • ")}" +
                                    if (!showAllWindows && appStat.usageWindows.size > 2) " (+${appStat.usageWindows.size - 2} more)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { share },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = catColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AttemptsLogView(
    attempts: List<BlockedAppAttemptEntity>,
    groupedAttempts: List<AppAttemptCount>
) {
    if (attempts.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            ForgeCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Emerald500.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = Emerald500
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Zero Distractions Breached",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Any time a blocked app is opened during focus hours, it will be logged here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    } else {
        val totalAttempts = attempts.size
        val maxAppCount = groupedAttempts.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Overall Attempts Summary Card
            item {
                ForgeCard(
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                    cornerRadius = 20.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "OVERALL INTERCEPTED ATTEMPTS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$totalAttempts ${if (totalAttempts == 1) "attempt" else "attempts"} blocked",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            groupedAttempts.firstOrNull()?.let { top ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Top distraction: ${top.appName} (${top.count}×)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 2.dp, end = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Overall Attempts by App",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${groupedAttempts.size} app(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(
                items = groupedAttempts,
                key = { it.packageName }
            ) { group ->
                val sharePct = ((group.count.toFloat() / totalAttempts.toFloat()) * 100).toInt()
                ForgeCard(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Block,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = group.appName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$sharePct% of total attempts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            androidx.compose.material3.Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "${group.count}×",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { (group.count.toFloat() / maxAppCount.toFloat()).coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = MaterialTheme.colorScheme.error,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppDailyLimitDialog(
    appName: String,
    currentLimitMinutes: Int?,
    onSaveLimit: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    var minutesText by remember(currentLimitMinutes) {
        mutableStateOf(currentLimitMinutes?.toString() ?: "30")
    }
    val presets = listOf(15, 30, 45, 60, 90, 120)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Daily Limit • $appName",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Set a daily foreground time budget. KoorVaal will lock $appName automatically once this budget is reached today.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = minutesText.toIntOrNull() == preset
                        FilterChip(
                            selected = selected,
                            onClick = { minutesText = preset.toString() },
                            label = { Text(TimeUtils.formatMinutesToDuration(preset)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { raw ->
                        minutesText = raw.filter { it.isDigit() }.take(4)
                    },
                    label = { Text("Custom minutes per day") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = minutesText.toIntOrNull()?.coerceIn(1, 24 * 60)
                    if (mins != null) {
                        onSaveLimit(mins)
                    }
                },
                enabled = (minutesText.toIntOrNull() ?: 0) in 1..(24 * 60)
            ) {
                Text("Save Limit")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (currentLimitMinutes != null && currentLimitMinutes > 0) {
                    TextButton(onClick = { onSaveLimit(null) }) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
fun BypassLogsList(logs: List<EmergencyBypassLogEntity>) {
    if (logs.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No emergency unlocks recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = logs,
                key = { it.id }
            ) { log ->
                ForgeCard(level = GlassLevel.SUBTLE) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Emergency 60s Unlock",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = TimeUtils.formatEpochToDateTime(log.timestamp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
