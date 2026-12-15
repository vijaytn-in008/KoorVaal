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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.data.local.entity.TaskPriority
import com.focusforge.app.data.model.SessionType
import com.focusforge.app.scheduling.BlockType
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

data class OnboardingStarterPlan(
    val includeTimeBlock: Boolean,
    val timeBlockTitle: String,
    val timeBlockDurationMinutes: Int,
    val timeBlockTypeName: String,
    val includeTask: Boolean,
    val taskTitle: String,
    val taskPriorityName: String,
    val includeActivity: Boolean,
    val activityName: String,
    val activityGoalType: ActivityGoalType,
    val activityGoalValue: Int,
    val timerSubject: String,
    val timerDurationMinutes: Int,
    val selectedApps: List<FrequentAppSuggestion>
)

private data class OnboardingRoleOption(
    val title: String,
    val subtitle: String
)

private data class StarterRoleDefaults(
    val blockTitle: String,
    val taskTitle: String,
    val activityName: String,
    val activityGoalType: ActivityGoalType,
    val activityGoalValue: Int
)

private val ROLE_OPTIONS = listOf(
    OnboardingRoleOption("Student", "Classes, exam prep & study blocks"),
    OnboardingRoleOption("Deep Builder", "Coding, engineering & problem solving"),
    OnboardingRoleOption("Creator", "Writing, design & studio flow"),
    OnboardingRoleOption("Working Pro", "Focused sprints & work-life balance"),
    OnboardingRoleOption("Discipline", "Habit building & distraction shield")
)

private val GOAL_CHIPS = listOf(
    "Beat phone distraction",
    "Deep focus blocks",
    "Build daily habits",
    "Better sleep & calm"
)

private val BLOCK_DURATION_OPTIONS = listOf(2, 10, 15, 25, 45)
private val TIMER_DURATION_OPTIONS = listOf(2, 5, 15, 25)
private val ACTIVITY_MINUTES_OPTIONS = listOf(10, 15, 25, 30)
private val ACTIVITY_TIMES_OPTIONS = listOf(1, 2, 3)

private fun starterDefaultsForRole(role: String): StarterRoleDefaults {
    return when (role) {
        "Deep Builder" -> StarterRoleDefaults(
            blockTitle = "Deep Build Sprint",
            taskTitle = "Ship core milestone today",
            activityName = "Focused Problem Solving",
            activityGoalType = ActivityGoalType.MINUTES_PER_DAY,
            activityGoalValue = 25
        )
        "Creator" -> StarterRoleDefaults(
            blockTitle = "Creative Flow Session",
            taskTitle = "Draft today's creative piece",
            activityName = "Daily Writing",
            activityGoalType = ActivityGoalType.MINUTES_PER_DAY,
            activityGoalValue = 15
        )
        "Working Pro" -> StarterRoleDefaults(
            blockTitle = "High-Impact Work Block",
            taskTitle = "Finish top priority deliverable",
            activityName = "Screen-Free Break Walk",
            activityGoalType = ActivityGoalType.MINUTES_PER_DAY,
            activityGoalValue = 15
        )
        "Discipline" -> StarterRoleDefaults(
            blockTitle = "Daily Focus Anchor",
            taskTitle = "Complete non-negotiable habit",
            activityName = "Read 10 Pages",
            activityGoalType = ActivityGoalType.TIMES_PER_DAY,
            activityGoalValue = 1
        )
        else -> StarterRoleDefaults(
            blockTitle = "Study Focus Block",
            taskTitle = "Complete first study topic",
            activityName = "Read 10 Pages",
            activityGoalType = ActivityGoalType.MINUTES_PER_DAY,
            activityGoalValue = 15
        )
    }
}

/**
 * Interactive multi-step onboarding journey.
 * When [isMandatoryOnboarding] is true, users cannot dismiss or skip until they personalize
 * their profile, configure their starter plan (time-block, task, or activity), and start the timer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForgeBotGuideDialog(
    initialUserName: String,
    initialUserRole: String = "Student",
    isMandatoryOnboarding: Boolean = true,
    topFrequentApps: List<FrequentAppSuggestion> = emptyList(),
    onRefreshScreenTime: () -> Unit = {},
    onSaveUserName: (String) -> Unit,
    onSaveUserRole: (String) -> Unit = {},
    onSaveCurrentWorking: (String) -> Unit = {},
    onSaveUserGoal: (String) -> Unit = {},
    onLaunchStarterPlan: (OnboardingStarterPlan) -> Unit = {},
    onDismiss: () -> Unit,
    onNavigateToTimer: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var step by remember { mutableIntStateOf(1) }
    var inputName by remember { mutableStateOf(initialUserName) }
    var selectedRole by remember { mutableStateOf(initialUserRole.ifBlank { "Student" }) }
    var customRoleText by remember { mutableStateOf("") }
    var useCustomRole by remember { mutableStateOf(false) }
    var selectedGoal by remember { mutableStateOf(GOAL_CHIPS.first()) }

    var hasNotifications by remember { mutableStateOf(checkNotificationsPermission(context)) }
    var hasUsageStats by remember { mutableStateOf(checkUsageStatsPermission(context)) }
    var hasOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasBatteryUnrestricted by remember { mutableStateOf(checkBatteryUnrestricted(context)) }

    val selectedBlockApps = remember { mutableStateListOf<FrequentAppSuggestion>() }

    // Step 4: Starter Plan items (Time-Block, Task, Activity)
    val initialDefaults = remember { starterDefaultsForRole(initialUserRole.ifBlank { "Student" }) }
    var includeTimeBlock by remember { mutableStateOf(true) }
    var timeBlockTitle by remember { mutableStateOf(initialDefaults.blockTitle) }
    var timeBlockEdited by remember { mutableStateOf(false) }
    var timeBlockDurationMin by remember { mutableIntStateOf(15) }
    var timeBlockTypeName by remember { mutableStateOf(BlockType.DEEP_WORK.name) }

    var includeTask by remember { mutableStateOf(true) }
    var taskTitle by remember { mutableStateOf(initialDefaults.taskTitle) }
    var taskEdited by remember { mutableStateOf(false) }
    var taskPriority by remember { mutableStateOf(TaskPriority.DO_NOW) }

    var includeActivity by remember { mutableStateOf(false) }
    var activityName by remember { mutableStateOf(initialDefaults.activityName) }
    var activityEdited by remember { mutableStateOf(false) }
    var activityGoalType by remember { mutableStateOf(initialDefaults.activityGoalType) }
    var activityGoalValue by remember { mutableIntStateOf(initialDefaults.activityGoalValue) }

    // Step 5: Starter Timer settings
    var timerDurationMin by remember { mutableIntStateOf(2) }
    var timerSubjectOverride by remember { mutableStateOf("") }
    var timerSubjectEdited by remember { mutableStateOf(false) }

    fun applyRoleDefaultsIfUntouched(roleName: String) {
        val defaults = starterDefaultsForRole(roleName)
        if (!timeBlockEdited) timeBlockTitle = defaults.blockTitle
        if (!taskEdited) taskTitle = defaults.taskTitle
        if (!activityEdited) {
            activityName = defaults.activityName
            activityGoalType = defaults.activityGoalType
            activityGoalValue = defaults.activityGoalValue
        }
    }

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
    val trimmedName = inputName.trim()
    val displayName = trimmedName.ifBlank { "Friend" }

    val fallbackApps = remember(context) { loadFallbackDistractionApps(context) }
    val candidateApps = remember(topFrequentApps, fallbackApps) {
        (if (topFrequentApps.isNotEmpty()) topFrequentApps else fallbackApps).take(6)
    }

    val hasValidTimeBlock = includeTimeBlock && timeBlockTitle.isNotBlank()
    val hasValidTask = includeTask && taskTitle.isNotBlank()
    val hasValidActivity = includeActivity && activityName.isNotBlank()
    val starterItemsCount = listOf(hasValidTimeBlock, hasValidTask, hasValidActivity).count { it }

    val derivedTimerSubject = when {
        hasValidTimeBlock -> timeBlockTitle.trim()
        hasValidTask -> taskTitle.trim()
        hasValidActivity -> activityName.trim()
        else -> "$resolvedRole Focus Win"
    }
    val effectiveTimerSubject = if (timerSubjectEdited && timerSubjectOverride.isNotBlank()) {
        timerSubjectOverride.trim()
    } else {
        derivedTimerSubject
    }

    val canAdvance = when (step) {
        1 -> trimmedName.isNotEmpty()
        4 -> starterItemsCount >= 1
        else -> true
    }

    Dialog(
        onDismissRequest = {
            if (!isMandatoryOnboarding) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !isMandatoryOnboarding,
            dismissOnClickOutside = !isMandatoryOnboarding,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(enabled = isMandatoryOnboarding) {
            if (step > 1) {
                step--
            }
        }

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
                // Header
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
                                text = "KOORVAAL JOURNEY • $step OF 5",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500
                            )
                            Text(
                                text = when (step) {
                                    1 -> "Personalize Your Space"
                                    2 -> "Enable Focus Permissions"
                                    3 -> "Shield Your Top Distractions"
                                    4 -> "Build Your Starter Plan"
                                    else -> "Launch Your First Timer"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!isMandatoryOnboarding) {
                        TextButton(onClick = onDismiss) {
                            Text("Close", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            when (currentStep) {
                                1 -> OnboardingStepOneIdentity(
                                    inputName = inputName,
                                    onNameChange = { inputName = it },
                                    selectedRole = selectedRole,
                                    useCustomRole = useCustomRole,
                                    customRoleText = customRoleText,
                                    selectedGoal = selectedGoal,
                                    onSelectRole = { role ->
                                        useCustomRole = false
                                        selectedRole = role
                                        applyRoleDefaultsIfUntouched(role)
                                    },
                                    onToggleCustomRole = { useCustomRole = !useCustomRole },
                                    onCustomRoleChange = { customRoleText = it },
                                    onSelectGoal = { selectedGoal = it }
                                )

                                2 -> OnboardingStepTwoPermissions(
                                    displayName = displayName,
                                    hasNotifications = hasNotifications,
                                    hasUsageStats = hasUsageStats,
                                    hasOverlay = hasOverlay,
                                    hasBatteryUnrestricted = hasBatteryUnrestricted,
                                    onRequestNotifications = {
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
                                    },
                                    onOpenUsageAccess = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                        }
                                    },
                                    onOpenOverlay = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                    Uri.parse("package:${context.packageName}")
                                                )
                                            )
                                        }
                                    },
                                    onOpenBattery = {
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

                                3 -> OnboardingStepThreeShieldApps(
                                    topFrequentApps = topFrequentApps,
                                    candidateApps = candidateApps,
                                    selectedBlockApps = selectedBlockApps,
                                    onToggleApp = { app ->
                                        if (selectedBlockApps.any { it.packageName == app.packageName }) {
                                            selectedBlockApps.removeAll { it.packageName == app.packageName }
                                        } else {
                                            selectedBlockApps.add(app)
                                        }
                                    }
                                )

                                4 -> OnboardingStepFourStarterPlan(
                                    includeTimeBlock = includeTimeBlock,
                                    onToggleTimeBlock = { includeTimeBlock = it },
                                    timeBlockTitle = timeBlockTitle,
                                    onTimeBlockTitleChange = {
                                        timeBlockEdited = true
                                        timeBlockTitle = it
                                    },
                                    timeBlockDurationMin = timeBlockDurationMin,
                                    onTimeBlockDurationChange = { timeBlockDurationMin = it },
                                    timeBlockTypeName = timeBlockTypeName,
                                    onTimeBlockTypeChange = { timeBlockTypeName = it },
                                    includeTask = includeTask,
                                    onToggleTask = { includeTask = it },
                                    taskTitle = taskTitle,
                                    onTaskTitleChange = {
                                        taskEdited = true
                                        taskTitle = it
                                    },
                                    taskPriority = taskPriority,
                                    onTaskPriorityChange = { taskPriority = it },
                                    includeActivity = includeActivity,
                                    onToggleActivity = { includeActivity = it },
                                    activityName = activityName,
                                    onActivityNameChange = {
                                        activityEdited = true
                                        activityName = it
                                    },
                                    activityGoalType = activityGoalType,
                                    onActivityGoalTypeChange = { type ->
                                        activityGoalType = type
                                        activityGoalValue = if (type == ActivityGoalType.TIMES_PER_DAY) 1 else 15
                                    },
                                    activityGoalValue = activityGoalValue,
                                    onActivityGoalValueChange = { activityGoalValue = it },
                                    starterItemsCount = starterItemsCount
                                )

                                else -> OnboardingStepFiveLaunchTimer(
                                    displayName = displayName,
                                    selectedGoal = selectedGoal,
                                    hasValidTimeBlock = hasValidTimeBlock,
                                    timeBlockTitle = timeBlockTitle.trim(),
                                    timeBlockDurationMin = timeBlockDurationMin,
                                    hasValidTask = hasValidTask,
                                    taskTitle = taskTitle.trim(),
                                    taskPriority = taskPriority,
                                    hasValidActivity = hasValidActivity,
                                    activityName = activityName.trim(),
                                    activityGoalType = activityGoalType,
                                    activityGoalValue = activityGoalValue,
                                    selectedBlockApps = selectedBlockApps,
                                    timerSubject = if (timerSubjectEdited) timerSubjectOverride else derivedTimerSubject,
                                    onTimerSubjectChange = {
                                        timerSubjectEdited = true
                                        timerSubjectOverride = it
                                    },
                                    timerDurationMin = timerDurationMin,
                                    onTimerDurationChange = { timerDurationMin = it }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 1) {
                        OutlinedButton(
                            onClick = { step-- },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.34f)
                                .height(52.dp)
                        ) {
                            Text("Back", maxLines = 1)
                        }
                    }

                    if (step < 5) {
                        Button(
                            enabled = canAdvance,
                            onClick = {
                                when (step) {
                                    1 -> {
                                        onSaveUserName(displayName)
                                        onSaveUserRole(resolvedRole)
                                        onSaveCurrentWorking(derivedTimerSubject)
                                        onSaveUserGoal(selectedGoal)
                                        step = 2
                                    }
                                    2 -> step = 3
                                    3 -> step = 4
                                    4 -> {
                                        if (!timerSubjectEdited) {
                                            timerSubjectOverride = derivedTimerSubject
                                        }
                                        step = 5
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(if (step > 1) 0.66f else 1f)
                                .height(52.dp)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (step) {
                                    1 -> "Next: Focus Permissions"
                                    2 -> "Next: Distraction Shield"
                                    3 -> "Next: Build Starter Plan"
                                    else -> "Next: Start Focus Timer"
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                onSaveUserName(displayName)
                                onSaveUserRole(resolvedRole)
                                onSaveCurrentWorking(effectiveTimerSubject)
                                onSaveUserGoal(selectedGoal)
                                val plan = OnboardingStarterPlan(
                                    includeTimeBlock = hasValidTimeBlock,
                                    timeBlockTitle = timeBlockTitle.trim(),
                                    timeBlockDurationMinutes = timeBlockDurationMin,
                                    timeBlockTypeName = timeBlockTypeName,
                                    includeTask = hasValidTask,
                                    taskTitle = taskTitle.trim(),
                                    taskPriorityName = taskPriority.name,
                                    includeActivity = hasValidActivity,
                                    activityName = activityName.trim(),
                                    activityGoalType = activityGoalType,
                                    activityGoalValue = activityGoalValue,
                                    timerSubject = effectiveTimerSubject,
                                    timerDurationMinutes = timerDurationMin,
                                    selectedApps = selectedBlockApps.toList()
                                )
                                onLaunchStarterPlan(plan)
                                if (TimerService.timerState.value.status == TimerStatus.IDLE) {
                                    TimerService.startTimer(
                                        context = context,
                                        subject = effectiveTimerSubject,
                                        topic = "First Focus Session",
                                        durationSeconds = timerDurationMin * 60,
                                        sessionType = SessionType.DEEP
                                    )
                                }
                                onNavigateToTimer?.invoke()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.66f)
                                .height(52.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Create Plan & Start Timer",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingStepOneIdentity(
    inputName: String,
    onNameChange: (String) -> Unit,
    selectedRole: String,
    useCustomRole: Boolean,
    customRoleText: String,
    selectedGoal: String,
    onSelectRole: (String) -> Unit,
    onToggleCustomRole: () -> Unit,
    onCustomRoleChange: (String) -> Unit,
    onSelectGoal: (String) -> Unit
) {
    GuideContentBubble(
        title = "Welcome to KoorVaal",
        message = "Let's personalize your focus workspace in under 60 seconds — 100% private on your phone with zero cloud accounts."
    )

    OutlinedTextField(
        value = inputName,
        onValueChange = onNameChange,
        placeholder = { Text("Enter your first name") },
        label = { Text("Your Name") },
        supportingText = if (inputName.isBlank()) {
            { Text("Required to start your setup journey") }
        } else null,
        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    )

    Text("What fits your daily work best?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ROLE_OPTIONS.forEach { opt ->
            ForgeActionPill(
                text = opt.title,
                isPrimary = !useCustomRole && selectedRole == opt.title,
                onClick = { onSelectRole(opt.title) }
            )
        }
        ForgeActionPill(
            text = "Other",
            isPrimary = useCustomRole,
            onClick = onToggleCustomRole
        )
    }

    AnimatedVisibility(visible = useCustomRole) {
        OutlinedTextField(
            value = customRoleText,
            onValueChange = onCustomRoleChange,
            label = { Text("Your Role / Profession") },
            placeholder = { Text("e.g., Founder, Designer, Doctor") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
    }

    Text("Primary focus goal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GOAL_CHIPS.forEach { goal ->
            ForgeActionPill(
                text = goal,
                isPrimary = selectedGoal == goal,
                onClick = { onSelectGoal(goal) }
            )
        }
    }

    ForgeInfoBanner(
        text = "Your role pre-fills tailored starter templates for Time-Blocks, Tasks, and Habits ahead.",
        icon = Icons.Default.Shield
    )
}

@Composable
private fun OnboardingStepTwoPermissions(
    displayName: String,
    hasNotifications: Boolean,
    hasUsageStats: Boolean,
    hasOverlay: Boolean,
    hasBatteryUnrestricted: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenBattery: () -> Unit
) {
    val nextIndex = when {
        !hasNotifications -> 0
        !hasUsageStats -> 1
        !hasOverlay -> 2
        !hasBatteryUnrestricted -> 3
        else -> -1
    }
    val readyCount = listOf(hasNotifications, hasUsageStats, hasOverlay, hasBatteryUnrestricted).count { it }

    GuideContentBubble(
        title = "Follow the Highlight: Permissions ($readyCount/4)",
        message = if (nextIndex == -1) {
            "Awesome, $displayName! All 4 Android permissions are ON so timers, alarms, and App Shield run reliably."
        } else {
            "Tap the highlighted button below so KoorVaal can fire exact timer reminders, track screen time, and block distracting apps."
        }
    )

    GuidedHandSettingRow(
        icon = Icons.Default.Notifications,
        title = "1. Notifications",
        tapPath = "Tap 'Turn On' then choose 'Allow' for timer alerts",
        isGranted = hasNotifications,
        isCurrentFocus = nextIndex == 0,
        actionLabel = "Turn On",
        onClick = onRequestNotifications
    )

    GuidedHandSettingRow(
        icon = Icons.Default.QueryStats,
        title = "2. Usage Access",
        tapPath = "Tap 'Open', find KoorVaal, and allow usage access",
        isGranted = hasUsageStats,
        isCurrentFocus = nextIndex == 1,
        actionLabel = "Open",
        onClick = onOpenUsageAccess
    )

    GuidedHandSettingRow(
        icon = Icons.Default.Layers,
        title = "3. Display Over Other Apps",
        tapPath = "Tap 'Open' and enable overlay so the block shield appears",
        isGranted = hasOverlay,
        isCurrentFocus = nextIndex == 2,
        actionLabel = "Open",
        onClick = onOpenOverlay
    )

    GuidedHandSettingRow(
        icon = Icons.Default.BatteryChargingFull,
        title = "4. Battery Unrestricted",
        tapPath = "Tap 'Allow' so Android never pauses your active focus timer",
        isGranted = hasBatteryUnrestricted,
        isCurrentFocus = nextIndex == 3,
        actionLabel = "Allow",
        onClick = onOpenBattery
    )
}

@Composable
private fun OnboardingStepThreeShieldApps(
    topFrequentApps: List<FrequentAppSuggestion>,
    candidateApps: List<FrequentAppSuggestion>,
    selectedBlockApps: List<FrequentAppSuggestion>,
    onToggleApp: (FrequentAppSuggestion) -> Unit
) {
    GuideContentBubble(
        title = if (topFrequentApps.isNotEmpty()) {
            "Your Most-Used Apps Today"
        } else {
            "Pick Distracting Apps to Shield"
        },
        message = "Select any apps you want KoorVaal to block during your first focus session. You can adjust this anytime in Shield."
    )

    if (candidateApps.isEmpty()) {
        ForgeInfoBanner(
            text = "No distracting apps detected yet — Relaxed Shield will still stay ready, and you can add apps anytime in Shield.",
            icon = Icons.Default.Shield
        )
    } else {
        candidateApps.forEach { app ->
            val isSelected = selectedBlockApps.any { it.packageName == app.packageName }
            ForgeCard(
                onClick = { onToggleApp(app) },
                borderColor = if (isSelected) Emerald500 else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                containerColor = if (isSelected) Emerald500.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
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
                                text = if (app.minutesToday > 0) "${app.minutesToday}m used today" else "Tap to block during focus",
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
                            text = if (isSelected) "Shielded" else "Select",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingStepFourStarterPlan(
    includeTimeBlock: Boolean,
    onToggleTimeBlock: (Boolean) -> Unit,
    timeBlockTitle: String,
    onTimeBlockTitleChange: (String) -> Unit,
    timeBlockDurationMin: Int,
    onTimeBlockDurationChange: (Int) -> Unit,
    timeBlockTypeName: String,
    onTimeBlockTypeChange: (String) -> Unit,
    includeTask: Boolean,
    onToggleTask: (Boolean) -> Unit,
    taskTitle: String,
    onTaskTitleChange: (String) -> Unit,
    taskPriority: TaskPriority,
    onTaskPriorityChange: (TaskPriority) -> Unit,
    includeActivity: Boolean,
    onToggleActivity: (Boolean) -> Unit,
    activityName: String,
    onActivityNameChange: (String) -> Unit,
    activityGoalType: ActivityGoalType,
    onActivityGoalTypeChange: (ActivityGoalType) -> Unit,
    activityGoalValue: Int,
    onActivityGoalValueChange: (Int) -> Unit,
    starterItemsCount: Int
) {
    GuideContentBubble(
        title = "Build Your First Plan for Today",
        message = "Toggle and customize a Time-Block, a Task, an Activity — or all three. Include at least 1 item to continue to the timer."
    )

    // 1. Time-Block Card
    StarterPlanToggleCard(
        icon = Icons.Default.Schedule,
        title = "Create a Time-Block",
        subtitle = "Starts now on today's schedule",
        enabled = includeTimeBlock,
        onToggle = onToggleTimeBlock
    ) {
        OutlinedTextField(
            value = timeBlockTitle,
            onValueChange = onTimeBlockTitleChange,
            label = { Text("Time-Block Title") },
            placeholder = { Text("e.g., Deep Study Session") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        Text("Block Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(BlockType.DEEP_WORK, BlockType.SHALLOW_WORK).forEach { type ->
                ForgeActionPill(
                    text = type.displayName,
                    isPrimary = timeBlockTypeName == type.name,
                    onClick = { onTimeBlockTypeChange(type.name) }
                )
            }
        }
        Text("Duration", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BLOCK_DURATION_OPTIONS.forEach { mins ->
                ForgeActionPill(
                    text = "${mins}m",
                    isPrimary = timeBlockDurationMin == mins,
                    onClick = { onTimeBlockDurationChange(mins) }
                )
            }
        }
    }

    // 2. Task Card
    StarterPlanToggleCard(
        icon = Icons.Default.TaskAlt,
        title = "Create a Task",
        subtitle = "Added to Today's priority queue",
        enabled = includeTask,
        onToggle = onToggleTask
    ) {
        OutlinedTextField(
            value = taskTitle,
            onValueChange = onTaskTitleChange,
            label = { Text("Task Name") },
            placeholder = { Text("e.g., Finish Chapter 3 exercises") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        Text("Priority", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(TaskPriority.DO_NOW, TaskPriority.PLAN, TaskPriority.QUICK).forEach { pri ->
                ForgeActionPill(
                    text = pri.numberedLabel,
                    isPrimary = taskPriority == pri,
                    onClick = { onTaskPriorityChange(pri) }
                )
            }
        }
    }

    // 3. Daily Activity Card
    StarterPlanToggleCard(
        icon = Icons.Default.FitnessCenter,
        title = "Create an Activity",
        subtitle = "Track daily habits with 1-tap logging",
        enabled = includeActivity,
        onToggle = onToggleActivity
    ) {
        OutlinedTextField(
            value = activityName,
            onValueChange = onActivityNameChange,
            label = { Text("Activity Name") },
            placeholder = { Text("e.g., Read 10 pages, Walk, Meditate") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        Text("Daily Target", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ForgeActionPill(
                text = "Minutes / day",
                isPrimary = activityGoalType == ActivityGoalType.MINUTES_PER_DAY,
                onClick = { onActivityGoalTypeChange(ActivityGoalType.MINUTES_PER_DAY) }
            )
            ForgeActionPill(
                text = "Times / day",
                isPrimary = activityGoalType == ActivityGoalType.TIMES_PER_DAY,
                onClick = { onActivityGoalTypeChange(ActivityGoalType.TIMES_PER_DAY) }
            )
        }
        val targetOptions = if (activityGoalType == ActivityGoalType.MINUTES_PER_DAY) {
            ACTIVITY_MINUTES_OPTIONS
        } else {
            ACTIVITY_TIMES_OPTIONS
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            targetOptions.forEach { target ->
                val suffix = if (activityGoalType == ActivityGoalType.MINUTES_PER_DAY) "m" else "x"
                ForgeActionPill(
                    text = "$target$suffix",
                    isPrimary = activityGoalValue == target,
                    onClick = { onActivityGoalValueChange(target) }
                )
            }
        }
    }

    if (starterItemsCount == 0) {
        ForgeInfoBanner(
            text = "Enable and name at least one Time-Block, Task, or Activity above to unlock the timer step.",
            icon = Icons.Default.Flag
        )
    }
}

@Composable
private fun StarterPlanToggleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    ForgeCard(
        borderColor = if (enabled) Emerald500.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
        containerColor = if (enabled) Emerald500.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (enabled) Emerald500.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (enabled) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Emerald500)
                )
            }

            AnimatedVisibility(visible = enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    content()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingStepFiveLaunchTimer(
    displayName: String,
    selectedGoal: String,
    hasValidTimeBlock: Boolean,
    timeBlockTitle: String,
    timeBlockDurationMin: Int,
    hasValidTask: Boolean,
    taskTitle: String,
    taskPriority: TaskPriority,
    hasValidActivity: Boolean,
    activityName: String,
    activityGoalType: ActivityGoalType,
    activityGoalValue: Int,
    selectedBlockApps: List<FrequentAppSuggestion>,
    timerSubject: String,
    onTimerSubjectChange: (String) -> Unit,
    timerDurationMin: Int,
    onTimerDurationChange: (Int) -> Unit
) {
    ForgeCard(
        borderColor = Emerald500.copy(alpha = 0.65f),
        containerColor = Emerald500.copy(alpha = 0.10f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlowingGreenFlameBadge(days = 1, size = 70.dp)
            Text(
                text = "You're All Set, $displayName!",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Emerald500
            )
            Text(
                text = "Tap the button below to save your starter plan and begin your first live focus timer session.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    ForgeCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "YOUR STARTER PLAN",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Emerald500
            )
            if (hasValidTimeBlock) {
                LaunchSummaryRow(
                    icon = Icons.Default.Schedule,
                    label = "Time-Block: $timeBlockTitle ($timeBlockDurationMin min, today)"
                )
            }
            if (hasValidTask) {
                LaunchSummaryRow(
                    icon = Icons.Default.TaskAlt,
                    label = "Task: $taskTitle (${taskPriority.shortLabel}, today)"
                )
            }
            if (hasValidActivity) {
                val unit = if (activityGoalType == ActivityGoalType.MINUTES_PER_DAY) "min/day" else "times/day"
                LaunchSummaryRow(
                    icon = Icons.Default.FitnessCenter,
                    label = "Activity: $activityName ($activityGoalValue $unit)"
                )
            }
            LaunchSummaryRow(
                icon = Icons.Default.Shield,
                label = if (selectedBlockApps.isNotEmpty()) {
                    "Shielding: ${selectedBlockApps.joinToString { it.appName }}"
                } else {
                    "Shield Mode: Relaxed Shield ready"
                }
            )
            LaunchSummaryRow(
                icon = Icons.Default.Flag,
                label = "Focus Goal: $selectedGoal"
            )
        }
    }

    ForgeCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = Emerald500, modifier = Modifier.size(18.dp))
                Text("First Focus Timer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            OutlinedTextField(
                value = timerSubject,
                onValueChange = onTimerSubjectChange,
                label = { Text("Session Subject") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Text("Timer Length", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TIMER_DURATION_OPTIONS.forEach { mins ->
                    val label = if (mins == 2) "2m Quick Win" else "${mins}m"
                    ForgeActionPill(
                        text = label,
                        isPrimary = timerDurationMin == mins,
                        onClick = { onTimerDurationChange(mins) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LaunchSummaryRow(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Emerald500, modifier = Modifier.size(16.dp))
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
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
