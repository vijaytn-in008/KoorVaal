package com.focusforge.app.ui.bot

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusforge.app.data.model.SessionType
import com.focusforge.app.service.TimerService
import com.focusforge.app.service.TimerStatus
import com.focusforge.app.ui.components.ForgeActionPill
import com.focusforge.app.ui.components.ForgeCard
import com.focusforge.app.ui.components.ForgeInfoBanner
import com.focusforge.app.ui.components.GlowingGreenFlameBadge
import com.focusforge.app.ui.home.FrequentAppSuggestion
import com.focusforge.app.ui.theme.Amber500
import com.focusforge.app.ui.theme.Emerald500
import com.focusforge.app.ui.theme.Emerald600

private data class OnboardingRoleOption(
    val title: String,
    val subtitle: String
)

private val ROLE_OPTIONS = listOf(
    OnboardingRoleOption("Student", "Classes, exam prep & study blocks"),
    OnboardingRoleOption("Deep Builder", "Coding, engineering & problem solving"),
    OnboardingRoleOption("Creator", "Writing, design & studio flow"),
    OnboardingRoleOption("Working Pro", "Focused sprints & work-life balance"),
    OnboardingRoleOption("Discipline", "Habit building & distraction shield")
)

private val WORKING_CHIPS = listOf("Exam Prep", "App / Coding", "Thesis / Writing", "Work Project", "Daily Routine")
private val GOAL_CHIPS = listOf("Beat phone distraction", "Deep focus blocks", "Build daily habits", "Better sleep & calm")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForgeBotGuideDialog(
    initialUserName: String,
    initialUserRole: String = "Student",
    topFrequentApps: List<FrequentAppSuggestion> = emptyList(),
    onRefreshScreenTime: () -> Unit = {},
    onSaveUserName: (String) -> Unit,
    onSaveUserRole: (String) -> Unit = {},
    onSaveCurrentWorking: (String) -> Unit = {},
    onSaveUserGoal: (String) -> Unit = {},
    onStartTwoMinuteQuest: (List<FrequentAppSuggestion>, String) -> Unit = { _, _ -> },
    onCompleteOnboarding: () -> Unit,
    onDismiss: () -> Unit,
    onNavigateToTimer: (() -> Unit)? = null,
    onNavigateToSchedule: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var step by remember { mutableIntStateOf(1) }
    var inputName by remember { mutableStateOf(initialUserName) }
    var selectedRole by remember { mutableStateOf(initialUserRole.ifBlank { "Student" }) }
    var customRoleText by remember { mutableStateOf("") }
    var useCustomRole by remember { mutableStateOf(false) }
    var currentWorking by remember { mutableStateOf("") }
    var selectedGoal by remember { mutableStateOf(GOAL_CHIPS.first()) }

    var hasNotifications by remember { mutableStateOf(checkNotificationsPermission(context)) }
    var hasUsageStats by remember { mutableStateOf(checkUsageStatsPermission(context)) }
    var hasOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasBatteryUnrestricted by remember { mutableStateOf(checkBatteryUnrestricted(context)) }

    val selectedBlockApps = remember { mutableStateListOf<FrequentAppSuggestion>() }

    fun refreshSystemSettings() {
        hasNotifications = checkNotificationsPermission(context)
        val usageNow = checkUsageStatsPermission(context)
        if (usageNow && !hasUsageStats) {
            onRefreshScreenTime()
        }
        hasUsageStats = usageNow
        hasOverlay = Settings.canDrawOverlays(context)
        hasBatteryUnrestricted = checkBatteryUnrestricted(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshSystemSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotifications = isGranted || checkNotificationsPermission(context)
    }

    val resolvedRole = if (useCustomRole && customRoleText.isNotBlank()) customRoleText.trim() else selectedRole
    val displayName = inputName.trim().ifBlank { "Scholar" }

    val fallbackApps = remember(context) { loadFallbackDistractionApps(context) }
    val candidateApps = remember(topFrequentApps, fallbackApps) {
        (if (topFrequentApps.isNotEmpty()) topFrequentApps else fallbackApps).take(5)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Emerald500.copy(alpha = 0.14f),
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Emerald500.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = "KoorVaal Setup",
                                tint = Emerald500,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "WELCOME SETUP • $step/5",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500
                            )
                            Text(
                                text = when (step) {
                                    1 -> "First, What's Your Name?"
                                    2 -> "Your Work & Goal"
                                    3 -> "Turn On Settings (Guided)"
                                    4 -> "Block Your Top Distraction"
                                    else -> "Your First 2m Win & Reward"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            onSaveUserName(displayName)
                            onSaveUserRole(resolvedRole)
                            onCompleteOnboarding()
                            onDismiss()
                        }
                    ) {
                        Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 5-Step Progress Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (i in 1..5) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (i <= step) Emerald500 else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    AnimatedContent(targetState = step, label = "onboardingStep") { currentStep ->
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            when (currentStep) {
                                1 -> {
                                    GuideContentBubble(
                                        title = "Welcome to KoorVaal",
                                        message = "Let's start with your name. KoorVaal uses it in your reminders, focus celebrations, and distraction shield nudges — 100% private on this device."
                                    )
                                    OutlinedTextField(
                                        value = inputName,
                                        onValueChange = { inputName = it },
                                        placeholder = { Text("Enter your name") },
                                        label = { Text("Your Name") },
                                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    ForgeInfoBanner(
                                        text = "No account, no cloud tracking. Everything stays locally on your phone.",
                                        icon = Icons.Default.Shield
                                    )
                                }

                                2 -> {
                                    GuideContentBubble(
                                        title = "Nice to meet you, $displayName!",
                                        message = "Tell us your profession, what you're currently working on, and your main goal so we set up the right 2-minute starter win for you."
                                    )

                                    Text("Profession", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ROLE_OPTIONS.forEach { opt ->
                                            val sel = !useCustomRole && selectedRole == opt.title
                                            ForgeActionPill(
                                                text = opt.title,
                                                isPrimary = sel,
                                                onClick = {
                                                    useCustomRole = false
                                                    selectedRole = opt.title
                                                }
                                            )
                                        }
                                        ForgeActionPill(
                                            text = "Other",
                                            isPrimary = useCustomRole,
                                            onClick = { useCustomRole = !useCustomRole }
                                        )
                                    }

                                    if (useCustomRole) {
                                        OutlinedTextField(
                                            value = customRoleText,
                                            onValueChange = { customRoleText = it },
                                            label = { Text("Your Profession") },
                                            placeholder = { Text("e.g., Doctor, Designer, Founder") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                    }

                                    Text("Currently Working On", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        WORKING_CHIPS.forEach { chip ->
                                            ForgeActionPill(
                                                text = chip,
                                                isPrimary = currentWorking.equals(chip, ignoreCase = true),
                                                onClick = { currentWorking = chip }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = currentWorking,
                                        onValueChange = { currentWorking = it },
                                        label = { Text("Current Focus / Project") },
                                        placeholder = { Text("e.g., Math Finals, Building KoorVaal") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    )

                                    Text("Your Goal with KoorVaal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        GOAL_CHIPS.forEach { goal ->
                                            ForgeActionPill(
                                                text = goal,
                                                isPrimary = selectedGoal == goal,
                                                onClick = { selectedGoal = goal }
                                            )
                                        }
                                    }
                                }

                                3 -> {
                                    val nextIndex = when {
                                        !hasNotifications -> 0
                                        !hasUsageStats -> 1
                                        !hasOverlay -> 2
                                        !hasBatteryUnrestricted -> 3
                                        else -> -1
                                    }
                                    val readyCount = listOf(hasNotifications, hasUsageStats, hasOverlay, hasBatteryUnrestricted).count { it }

                                    GuideContentBubble(
                                        title = "Follow the Hand: Turn On Settings ($readyCount/4)",
                                        message = if (nextIndex == -1) {
                                            "Awesome, $displayName! All 4 settings are ON. Tap Next to see your most-used apps."
                                        } else {
                                            "Tap the highlighted button below and follow the exact steps on Android so KoorVaal can block distractions and fire exact reminders."
                                        }
                                    )

                                    GuidedHandSettingRow(
                                        icon = Icons.Default.Notifications,
                                        title = "1. Notifications",
                                        tapPath = "Tap 'Turn On' → Tap 'Allow' in the popup",
                                        isGranted = hasNotifications,
                                        isCurrentFocus = nextIndex == 0,
                                        actionLabel = "Turn On",
                                        onClick = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    )

                                    GuidedHandSettingRow(
                                        icon = Icons.Default.QueryStats,
                                        title = "2. Usage Access",
                                        tapPath = "Tap 'Open' → Find 'KoorVaal' → Toggle 'Permit usage access' ON",
                                        isGranted = hasUsageStats,
                                        isCurrentFocus = nextIndex == 1,
                                        actionLabel = "Open",
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                            }
                                        }
                                    )

                                    GuidedHandSettingRow(
                                        icon = Icons.Default.Layers,
                                        title = "3. Display Over Other Apps",
                                        tapPath = "Tap 'Open' → Toggle 'Allow display over other apps' ON",
                                        isGranted = hasOverlay,
                                        isCurrentFocus = nextIndex == 2,
                                        actionLabel = "Open",
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(
                                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                        Uri.parse("package:${context.packageName}")
                                                    )
                                                )
                                            }
                                        }
                                    )

                                    GuidedHandSettingRow(
                                        icon = Icons.Default.BatteryChargingFull,
                                        title = "4. Battery Unrestricted",
                                        tapPath = "Tap 'Allow' → Tap 'Allow' on the battery dialog",
                                        isGranted = hasBatteryUnrestricted,
                                        isCurrentFocus = nextIndex == 3,
                                        actionLabel = "Allow",
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(
                                                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                                        Uri.parse("package:${context.packageName}")
                                                    )
                                                )
                                            }
                                        }
                                    )
                                }

                                4 -> {
                                    GuideContentBubble(
                                        title = if (topFrequentApps.isNotEmpty()) {
                                            "Your Most-Used Apps Today"
                                        } else {
                                            "Pick Distracting Apps to Block"
                                        },
                                        message = "You're spending the most time on these apps. Select 1 or more to block for just 2 minutes — zero pressure, instant shield test!"
                                    )

                                    if (candidateApps.isEmpty()) {
                                        ForgeInfoBanner(
                                            text = "No distracting apps detected yet — you can add any app anytime in Shield → App Blocker.",
                                            icon = Icons.Default.Shield
                                        )
                                    } else {
                                        candidateApps.forEach { app ->
                                            val isSelected = selectedBlockApps.any { it.packageName == app.packageName }
                                            ForgeCard(
                                                onClick = {
                                                    if (isSelected) {
                                                        selectedBlockApps.removeAll { it.packageName == app.packageName }
                                                    } else {
                                                        selectedBlockApps.add(app)
                                                    }
                                                },
                                                borderColor = if (isSelected) Emerald500 else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                                containerColor = if (isSelected) Emerald500.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                        Icon(
                                                            imageVector = Icons.Default.Block,
                                                            contentDescription = null,
                                                            tint = if (isSelected) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Column {
                                                            Text(app.appName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                            Text(
                                                                text = if (app.minutesToday > 0) "${app.minutesToday}m used today" else "Tap to block for 2m test",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = if (app.minutesToday > 0) Amber500 else MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = if (isSelected) Emerald500 else MaterialTheme.colorScheme.surfaceVariant
                                                    ) {
                                                        Text(
                                                            text = if (isSelected) "Blocked (2m)" else "Select",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                5 -> {
                                    val questSubject = currentWorking.trim().ifBlank { "$resolvedRole 2m Win" }
                                    ForgeCard(
                                        borderColor = Emerald500.copy(alpha = 0.65f),
                                        containerColor = Emerald500.copy(alpha = 0.10f)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            GlowingGreenFlameBadge(days = 1, size = 72.dp)
                                            Text(
                                                text = "2-Minute First Win + Reward",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Emerald500
                                            )
                                            Text(
                                                text = "Finish this quick 2-minute session on '$questSubject' to unlock your Welcome Focus Reward & celebration!",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    ForgeCard {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text("Ready to Launch:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Emerald500)
                                            Text("• Time-Block: $questSubject (2 min)", style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                text = if (selectedBlockApps.isNotEmpty()) {
                                                    "• Shield Blocking: ${selectedBlockApps.joinToString { it.appName }}"
                                                } else {
                                                    "• Shield Ready: Relaxed Mode"
                                                },
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text("• Goal: $selectedGoal", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            onSaveUserName(displayName)
                                            onSaveUserRole(resolvedRole)
                                            onSaveCurrentWorking(currentWorking)
                                            onSaveUserGoal(selectedGoal)
                                            onStartTwoMinuteQuest(selectedBlockApps.toList(), questSubject)
                                            if (TimerService.timerState.value.status == TimerStatus.IDLE) {
                                                TimerService.startTimer(
                                                    context = context,
                                                    subject = questSubject,
                                                    topic = "First 2m Welcome Quest",
                                                    durationSeconds = 2 * 60,
                                                    sessionType = SessionType.DEEP
                                                )
                                            }
                                            onCompleteOnboarding()
                                            onDismiss()
                                            onNavigateToTimer?.invoke()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth().height(54.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Create 2m Block & Start Focus →", fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 1) {
                        OutlinedButton(
                            onClick = { step-- },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.38f).height(50.dp)
                        ) {
                            Text("Back", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = {
                            when (step) {
                                1 -> {
                                    onSaveUserName(displayName)
                                    step = 2
                                }
                                2 -> {
                                    onSaveUserRole(resolvedRole)
                                    onSaveCurrentWorking(currentWorking)
                                    onSaveUserGoal(selectedGoal)
                                    step = 3
                                }
                                3, 4 -> step++
                                else -> {
                                    onSaveUserName(displayName)
                                    onSaveUserRole(resolvedRole)
                                    onCompleteOnboarding()
                                    onDismiss()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(if (step > 1) 0.62f else 1f).height(50.dp)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (step) {
                                1 -> "Next: Your Work & Goal"
                                2 -> "Next: Turn On Settings"
                                3 -> "Next: Top Distractions"
                                4 -> "Next: 2m Starter Win"
                                else -> "Enter KoorVaal"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidedHandSettingRow(
    icon: ImageVector,
    title: String,
    tapPath: String,
    isGranted: Boolean,
    isCurrentFocus: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "handBounce")
    val bounceOffset by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "handOffset"
    )

    ForgeCard(
        borderColor = when {
            isGranted -> Emerald500.copy(alpha = 0.55f)
            isCurrentFocus -> Amber500.copy(alpha = 0.85f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        },
        containerColor = when {
            isGranted -> Emerald500.copy(alpha = 0.08f)
            isCurrentFocus -> Amber500.copy(alpha = 0.08f)
            else -> MaterialTheme.colorScheme.surface
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isGranted -> Emerald500.copy(alpha = 0.18f)
                            isCurrentFocus -> Amber500.copy(alpha = 0.2f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCurrentFocus && !isGranted) Icons.Default.TouchApp else icon,
                    contentDescription = null,
                    tint = when {
                        isGranted -> Emerald500
                        isCurrentFocus -> Amber500
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .size(21.dp)
                        .then(if (isCurrentFocus && !isGranted) Modifier.offset(y = bounceOffset.dp) else Modifier)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = tapPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isCurrentFocus && !isGranted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isGranted -> Emerald600
                        isCurrentFocus -> Amber500
                        else -> MaterialTheme.colorScheme.primary
                    }
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
            ) {
                if (isGranted) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ON", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                } else {
                    Text(actionLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                }
            }
        }
    }
}

/**
 * Interactive Feature Guide / What's New Tour for existing users and in-app help.
 */
@Composable
fun FeatureGuideTourDialog(
    userName: String,
    onNavigateToTimer: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onNavigateToShield: () -> Unit,
    onNavigateToProtection: () -> Unit,
    onDismiss: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    val steps = listOf(
        Triple("Home, Streak Vault & Notes", "Tap your Streak Pill to open the Focus & Streak Vault, capture daily wins in Daily Notes, or double-tap the Activities tab pill / summary banner anytime to open your Private Habit Vault (Biometric / PIN).", "Got it"),
        Triple("Schedule & 10-Block Weekly Grid", "Create Time-Blocks with Advanced Policy (including DNS Filter VPN), switch Week/Day/Month, and tap '+N' badges on busy hours to inspect all overlapping blocks.", "Open Schedule →"),
        Triple("App Shield, DNS VPN & Allowlist", "See which distracting apps & sites are blocked, view 5-day Screen Time analytics, and add essential sites/apps to your Allowlist anytime.", "Open Shield →"),
        Triple("koorvaal.json & Backup Time", "Tap your name on Home to pick an exact daily backup time, encrypt koorvaal.json with AES-256, update it in place, or restore/delete it.", "Finish Tour")
    )
    val current = steps[page]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, Emerald500.copy(alpha = 0.5f)),
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "KOORVAAL GUIDE • ${page + 1}/${steps.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Emerald500
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
                Text(
                    text = current.first,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = current.second,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 21.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (page > 0) {
                        OutlinedButton(
                            onClick = { page-- },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.35f).height(46.dp)
                        ) {
                            Text("Back", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = {
                            when (page) {
                                1 -> {
                                    onDismiss()
                                    onNavigateToSchedule()
                                }
                                2 -> {
                                    onDismiss()
                                    onNavigateToShield()
                                }
                                steps.lastIndex -> onDismiss()
                                else -> page++
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(if (page > 0) 0.65f else 1f).height(46.dp)
                    ) {
                        Text(current.third, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                if (page < steps.lastIndex) {
                    TextButton(
                        onClick = { page++ },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Next Tip →", color = Emerald500, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideContentBubble(title: String, message: String) {
    ForgeCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 21.sp
            )
        }
    }
}

private fun checkNotificationsPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

private fun checkUsageStatsPermission(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
    } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
    }
    return mode == AppOpsManager.MODE_ALLOWED
}

private fun checkBatteryUnrestricted(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun loadFallbackDistractionApps(context: Context): List<FrequentAppSuggestion> {
    val candidates = listOf(
        "com.instagram.android" to "Instagram",
        "com.google.android.youtube" to "YouTube",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.twitter.android" to "X",
        "com.reddit.frontpage" to "Reddit",
        "com.whatsapp" to "WhatsApp"
    )
    val pm = context.packageManager
    return candidates.mapNotNull { (pkg, fallbackLabel) ->
        runCatching {
            val info = pm.getApplicationInfo(pkg, 0)
            val label = pm.getApplicationLabel(info).toString().ifBlank { fallbackLabel }
            FrequentAppSuggestion(pkg, label, 0)
        }.getOrNull()
    }
}
