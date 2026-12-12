package com.focusforge.app.ui.protection

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusforge.app.data.model.BlockResponseMode
import com.focusforge.app.data.model.PolicyTier
import com.focusforge.app.data.model.UpstreamResolverProvider
import com.focusforge.app.enforcement.DecisionReason
import com.focusforge.app.ui.components.ForgeActionPill
import com.focusforge.app.ui.components.ForgeButton
import com.focusforge.app.ui.components.ForgeButtonStyle
import com.focusforge.app.ui.components.ForgeCard
import com.focusforge.app.ui.components.ForgeGradientCard
import com.focusforge.app.ui.components.ForgeStatusPill
import com.focusforge.app.ui.components.ForgeSwitch
import com.focusforge.app.ui.components.StrictWeakeningGateDialog
import com.focusforge.app.ui.theme.GlassLevel
import com.focusforge.app.ui.theme.Emerald700
import com.focusforge.app.ui.theme.Indigo700
import com.focusforge.app.ui.theme.Slate850
import com.focusforge.app.ui.theme.Teal700
import com.focusforge.app.ui.theme.Violet600

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProtectionScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPrivateList: () -> Unit = {},
    onNavigateToWhyBlocked: () -> Unit = {},
    viewModel: ProtectionViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showVpnExplanationDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPrivateDnsStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val vpnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.enableVpn()
        }
    }

    val onToggleVpnClick: (Boolean) -> Unit = { wantEnable ->
        if (!wantEnable) {
            viewModel.disableVpn()
        } else {
            val vpnIntent = VpnService.prepare(context)
            if (vpnIntent != null) {
                showVpnExplanationDialog = true
            } else {
                viewModel.enableVpn()
            }
        }
    }

    if (showVpnExplanationDialog) {
        AlertDialog(
            onDismissRequest = { showVpnExplanationDialog = false },
            title = { Text("Local DNS Protection") },
            text = {
                Text(
                    "Local filter only; no traffic leaves your phone through us. " +
                        "Only DNS lookups are checked on-device against local blocklists."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showVpnExplanationDialog = false
                    val vpnIntent = VpnService.prepare(context)
                    if (vpnIntent != null) vpnLauncher.launch(vpnIntent) else viewModel.enableVpn()
                }) {
                    Text("Continue")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showVpnExplanationDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val pendingWeakening = uiState.pendingWeakeningChange
    if (pendingWeakening != null) {
        StrictWeakeningGateDialog(
            pending = pendingWeakening,
            onConfirm = { viewModel.confirmPendingWeakening() },
            onCancel = { viewModel.cancelPendingWeakening() }
        )
    }

    val spacing = com.focusforge.app.ui.theme.LocalSanctuarySpacing.current
    com.focusforge.app.ui.components.SanctuaryAmbientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            com.focusforge.app.ui.components.ForgeTopBar(
                title = "Web & Adult Shield",
                compactTitle = true,
                onBackClick = onNavigateBack
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.screenPaddingHorizontal)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Spacer(modifier = Modifier.height(4.dp))
            // Master Status Card
            ForgeGradientCard(
                brush = if (uiState.isVpnRunning) {
                    Brush.linearGradient(listOf(Emerald700, Teal700, Slate850))
                } else {
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surface
                        )
                    )
                },
                cornerRadius = 22.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (uiState.isVpnRunning) Icons.Default.Shield else Icons.Default.Public,
                        contentDescription = null,
                        tint = if (uiState.isVpnRunning) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (uiState.isVpnRunning) "Web & Adult Shield Active" else "Web & Adult Shield Off",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                                color = if (uiState.isVpnRunning) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            ForgeStatusPill(
                                label = if (uiState.isVpnRunning) "ON" else "OFF",
                                active = uiState.isVpnRunning
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (uiState.isVpnRunning) {
                                "${uiState.todayBlockedCount} sites blocked today • On-device only"
                            } else {
                                "Turn ON to block adult & distracting sites across all browsers"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = if (uiState.isVpnRunning) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    ForgeSwitch(
                        checked = uiState.isVpnRunning,
                        onCheckedChange = { onToggleVpnClick(it) },
                        contentDescription = "Toggle Web and Adult Shield"
                    )
                }
            }

            // Fail-open or 5-min pause banner
            val isPaused = uiState.policySnapshot.isPaused()
            if (uiState.isFailOpenPaused || isPaused) {
                ForgeCard(
                    level = GlassLevel.SUBTLE,
                    accentColor = MaterialTheme.colorScheme.error,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPaused) "Protection paused (5 min)" else "Protection paused: network issue",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            if (!isPaused && uiState.failOpenReason != null) {
                                Text(
                                    text = uiState.failOpenReason!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        ForgeActionPill(
                            text = "Restart",
                            accentColor = MaterialTheme.colorScheme.error,
                            onClick = { viewModel.resumeNow() }
                        )
                    }
                }
            } else if (uiState.isVpnRunning) {
                ForgeButton(
                    text = "Pause protection for 5 minutes",
                    onClick = { viewModel.pauseFor5Minutes() },
                    style = ForgeButtonStyle.SECONDARY,
                    leadingIcon = Icons.Default.Pause,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Private DNS strict mode warning
            if (uiState.isPrivateDnsStrict) {
                ForgeCard(
                    level = GlassLevel.SUBTLE,
                    accentColor = MaterialTheme.colorScheme.error,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Private DNS strict mode active",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Custom Private DNS hostname bypasses local VPN filtering. Switch to Automatic or Off.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ForgeActionPill(
                            text = "DNS Settings",
                            accentColor = MaterialTheme.colorScheme.error,
                            onClick = { openPrivateDnsSettings(context) }
                        )
                    }
                }
            }

            // Dedicated Private DNS Mobile Setup Card (always visible & step-by-step)
            PrivateDnsMobileSetupCard(
                isPrivateDnsActive = uiState.isPrivateDnsStrict,
                onCopyDns = {
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    clipboard?.setPrimaryClip(
                        android.content.ClipData.newPlainText(
                            "CleanBrowsing Adult Filter DNS",
                            "adult-filter-dns.cleanbrowsing.org"
                        )
                    )
                    android.widget.Toast.makeText(
                        context,
                        "Copied adult-filter-dns.cleanbrowsing.org",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                },
                onOpenDnsSettings = { openPrivateDnsSettings(context) }
            )

            // Third-party VPN coexistence notice (Android allows only 1 active VPN at a time)
            if (uiState.hasOtherActiveVpn) {
                ForgeCard(
                    cornerRadius = 16.dp,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Another VPN is currently active",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Android allows only one VPN app at a time. Keep your VPN running and use Android Private DNS above together with KoorVaal App Shield & Time-Blocks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Prominent Custom Block & Allowlist Rules Card
            val customTotal = uiState.policySnapshot.privateBlockedDomainHashes.size +
                uiState.policySnapshot.privateBlockedApps.size +
                uiState.policySnapshot.customAllowedDomainHashes.size
            ForgeCard(
                onClick = onNavigateToPrivateList,
                cornerRadius = 18.dp,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Custom Block & Allowlist ($customTotal)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Add private blocked websites, blocked apps, or safe exceptions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = onNavigateToPrivateList) {
                        Text("Open", maxLines = 1)
                    }
                }
            }

            // Clear summary of what sites & apps are blocked and how Allowlist helps
            com.focusforge.app.ui.components.ForgeInfoBanner(
                text = "Blocked right now: Adult domains, ${uiState.policySnapshot.privateBlockedApps.size} custom distraction app(s), and ${uiState.policySnapshot.privateBlockedDomainHashes.size} custom site(s). Need a blocked app or site for work? Tap Custom Block & Allowlist above to add it as an Allowlist exception.",
                icon = Icons.Default.Shield
            )

            // What KoorVaal Blocks
            Text("What Should KoorVaal Block?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            TierToggleRow(
                title = "Adult Content Filter (Recommended)",
                subtitle = "Blocks adult sites, subdomains, and enforces CleanBrowsing Adult Filter.",
                checked = uiState.tierPreferences[PolicyTier.ADULT_CORE] != false,
                onToggle = { viewModel.toggleTier(PolicyTier.ADULT_CORE) }
            )
            TierToggleRow(
                title = "Aggressive Adult & Mirror Filter",
                subtitle = "Blocks extra mirror/proxy adult sites (turn off if a safe site is blocked).",
                checked = uiState.tierPreferences[PolicyTier.ADULT_EXTENDED] == true,
                onToggle = { viewModel.toggleTier(PolicyTier.ADULT_EXTENDED) }
            )
            TierToggleRow(
                title = "Distracting Websites (Strict Mode)",
                subtitle = if (uiState.isStrictMode) {
                    "Locked ON while App Shield is set to Strict."
                } else {
                    "Blocks social/video sites in browsers when App Shield is Strict."
                },
                checked = if (uiState.isStrictMode) true else uiState.tierPreferences[PolicyTier.DISTRACTION] == true,
                isLockedOn = uiState.isStrictMode,
                onToggle = { viewModel.toggleTier(PolicyTier.DISTRACTION) }
            )
            TierToggleRow(
                title = "Browser Bypass Guard (DoH)",
                subtitle = "Prevents browsers from bypassing your filter with hidden DNS.",
                checked = uiState.tierPreferences[PolicyTier.DOH_ENDPOINTS] != false,
                onToggle = { viewModel.toggleTier(PolicyTier.DOH_ENDPOINTS) }
            )

            // Upstream Resolver
            Text("DNS Filtering Service", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                UpstreamResolverProvider.entries.forEach { provider ->
                    FilterChip(
                        selected = uiState.upstreamProvider == provider,
                        onClick = { viewModel.setUpstreamProvider(provider) },
                        label = { Text(provider.displayName) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Block Response Mode
            Text("Blocked Response Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BlockResponseMode.entries.forEach { mode ->
                    FilterChip(
                        selected = uiState.blockResponseMode == mode,
                        onClick = { viewModel.setBlockResponseMode(mode) },
                        label = { Text(if (mode == BlockResponseMode.NXDOMAIN) "NXDOMAIN" else "0.0.0.0 / ::") }
                    )
                }
            }

            // Custom App-Block Pop-Up Message (Separate from Reminder & Completion)
            var appBlockMsg by remember {
                mutableStateOf(com.focusforge.app.util.ReminderMessageFormatter.getCustomAppBlockOverride(context))
            }
            OutlinedTextField(
                value = appBlockMsg,
                onValueChange = { v ->
                    appBlockMsg = v
                    com.focusforge.app.util.ReminderMessageFormatter.setAppBlockTemplate(context, v)
                },
                label = { Text("Custom App/Site Block Pop-Up Message (Optional)") },
                placeholder = { Text("Leave blank for personalized focus nudge") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Test a domain
            Text("Test a Domain", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = uiState.testDomainInput,
                    onValueChange = { viewModel.onTestDomainInputChanged(it) },
                    placeholder = { Text("example.com") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { viewModel.testDomain() }) { Text("Test") }
            }
            uiState.testDomainResult?.let { res ->
                val reasonLabel = if (res.reason == DecisionReason.PRIVATE_RULE) {
                    "Private rule"
                } else {
                    res.matchedTier?.name ?: res.reason.name
                }
                Text(
                    text = "Decision: ${res.decision.name} ($reasonLabel)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (res.isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            // Debug-only opt-in DNS Decision Buffer & "Why was this blocked?"
            Text("Diagnostics (In-Memory Only)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            TierToggleRow(
                title = "DNS decision buffer (Debug)",
                subtitle = "Keeps last 300 queries in memory only. Cleared when VPN stops.",
                checked = uiState.isDecisionBufferEnabled,
                onToggle = { viewModel.setDecisionBufferEnabled(!uiState.isDecisionBufferEnabled) }
            )
            OutlinedButton(
                onClick = onNavigateToWhyBlocked,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Why was this blocked? (${uiState.decisionBufferCount})")
            }

            Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun TierToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    isLockedOn: Boolean = false,
    onToggle: () -> Unit
) {
    ForgeCard(
        cornerRadius = 16.dp,
        elevation = 1.dp,
        onClick = { if (!isLockedOn) onToggle() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isLockedOn) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked ON",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Locked ON",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Switch(checked = checked, onCheckedChange = { onToggle() })
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun PrivateDnsMobileSetupCard(
    isPrivateDnsActive: Boolean,
    onCopyDns: () -> Unit,
    onOpenDnsSettings: () -> Unit
) {
    ForgeCard(
        cornerRadius = 18.dp,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Mobile Private DNS Setup",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                ForgeStatusPill(
                    label = if (isPrivateDnsActive) "ACTIVE" else "MOBILE ONLY",
                    active = isPrivateDnsActive
                )
            }

            // Mobile-only scope callout
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Important: Android Private DNS works ONLY on this mobile phone (on both mobile data & Wi-Fi). It does not filter other devices on your Wi-Fi network.",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Copyable DNS Hostname Box
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SelectionContainer(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "adult-filter-dns.cleanbrowsing.org",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    ForgeActionPill(
                        text = "Copy Host",
                        onClick = onCopyDns
                    )
                }
            }

            Text(
                text = "Quick setup steps:\n" +
                    "1. Tap Copy Host above to copy the Private DNS address.\n" +
                    "2. Tap Open DNS Settings below, then select Private DNS.\n" +
                    "3. Choose Private DNS provider hostname, paste it, and tap Save.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onCopyDns) {
                    Text("1. Copy Hostname")
                }
                OutlinedButton(onClick = onOpenDnsSettings) {
                    Text("2. Open DNS Settings")
                }
            }
        }
    }
}

private fun openPrivateDnsSettings(context: android.content.Context) {
    val candidates = listOf(
        Intent("android.settings.PRIVATE_DNS_SETTINGS"),
        Intent(Settings.ACTION_WIRELESS_SETTINGS),
        Intent(Settings.ACTION_SETTINGS)
    )
    for (intent in candidates) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        } catch (_: Exception) {
            // Try next fallback action
        }
    }
}
