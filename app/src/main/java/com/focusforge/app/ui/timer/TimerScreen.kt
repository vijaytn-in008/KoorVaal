package com.focusforge.app.ui.timer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.focusforge.app.data.model.SessionType
import com.focusforge.app.service.TimerStatus
import com.focusforge.app.ui.components.ForgeActionPill
import com.focusforge.app.ui.components.ForgeButton
import com.focusforge.app.ui.components.ForgeButtonStyle
import com.focusforge.app.ui.components.ForgeCard
import com.focusforge.app.ui.components.ForgeChip
import com.focusforge.app.ui.components.ForgeProgress
import com.focusforge.app.ui.components.ForgeTextField
import com.focusforge.app.ui.components.SanctuaryAmbientBackground
import com.focusforge.app.ui.components.adaptiveAccentTextColor
import com.focusforge.app.ui.theme.Amber500
import com.focusforge.app.ui.theme.Emerald500
import com.focusforge.app.ui.theme.Emerald600
import com.focusforge.app.ui.theme.GlassLevel
import com.focusforge.app.ui.theme.LocalHapticsEnabled
import com.focusforge.app.ui.theme.LocalQuietMode
import com.focusforge.app.ui.theme.LocalResolvedEffects
import com.focusforge.app.ui.theme.LocalSanctuaryRadii
import com.focusforge.app.ui.theme.LocalSanctuarySpacing
import com.focusforge.app.ui.theme.ResolvedEffects
import com.focusforge.app.ui.theme.Rose500
import com.focusforge.app.ui.theme.Rose600
import com.focusforge.app.ui.theme.Sky500
import com.focusforge.app.util.TimeUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    viewModel: TimerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val timerState = uiState.timerServiceState
    val isTimerActive = timerState.status == TimerStatus.RUNNING || timerState.status == TimerStatus.PAUSED

    var showStopConfirmation by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val quickAddController = com.focusforge.app.ui.theme.LocalQuickAddController.current
    val spacing = LocalSanctuarySpacing.current
    val radii = LocalSanctuaryRadii.current
    val resolvedEffects = LocalResolvedEffects.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val listState = rememberLazyListState()

    if (isTimerActive || showStopConfirmation || uiState.showRatingDialog) {
        DisposableEffect(quickAddController) {
            quickAddController?.pushSuppress()
            onDispose { quickAddController?.popSuppress() }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPendingJourney()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    com.focusforge.app.ui.components.SanctuaryAmbientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            com.focusforge.app.ui.components.ForgeTopBar(
                title = if (isTimerActive) timerState.subject else "Focus Timer",
                subtitle = if (isTimerActive) {
                    timerState.topic.ifBlank { "Stay steady — distraction guard active" }
                } else {
                    "Cal Newport Deep Work Timer"
                }
            )
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.screenPaddingHorizontal),
                contentPadding = PaddingValues(top = 6.dp, bottom = if (isTimerActive) 24.dp else 96.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.cardGap)
            ) {
                // Active Cycle & Time Readout when running
                if (isTimerActive) {
                    item(key = "active_timer_meta") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val timeFmt = remember { java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()) }
                            if (timerState.cycleLabel.isNotBlank()) {
                                val cycleColor = if (timerState.isBreakPhase) Sky500 else Emerald500
                                Surface(
                                    shape = RoundedCornerShape(radii.pill),
                                    color = cycleColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                                    border = BorderStroke(1.dp, cycleColor.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = timerState.cycleLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = adaptiveAccentTextColor(cycleColor, isDark),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (timerState.startTimeMillis > 0L) {
                                val startedStr = timeFmt.format(java.util.Date(timerState.startTimeMillis))
                                val endStr = if (timerState.phaseEndTimeMillis > 0L) {
                                    timeFmt.format(java.util.Date(timerState.phaseEndTimeMillis))
                                } else {
                                    timeFmt.format(java.util.Date(System.currentTimeMillis() + timerState.remainingSeconds * 1000L))
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Started: $startedStr  •  Ends: $endStr",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Pending Unsaved Journey Banners (preserves all saved-for-later journeys)
                if (!isTimerActive && uiState.pendingJourneys.isNotEmpty()) {
                    items(uiState.pendingJourneys, key = { "${it.startTimeMillis}_${it.subject}" }) { pending ->
                        ForgeCard(
                            level = GlassLevel.SUBTLE,
                            accentColor = Emerald500,
                            borderColor = Emerald500.copy(alpha = 0.45f),
                            onClick = { viewModel.openPendingJourney(pending) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = spacing.minTapTarget)
                                    .padding(horizontal = spacing.listRowPaddingH, vertical = spacing.listRowPaddingV),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "Saved for Later • ${pending.durationMin}m ${pending.subject}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = adaptiveAccentTextColor(Emerald500, isDark),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (pending.note.isNotBlank()) pending.note else "Tap to record & save your journey or discard",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = "Record Journey",
                                    tint = adaptiveAccentTextColor(Emerald500, isDark)
                                )
                            }
                        }
                    }
                }

                // HERO Card: Circular Countdown Ring + Quick Durations + 1 Primary Action
                item(key = "timer_hero_ring") {
                    val activeColor = when {
                        isTimerActive && timerState.isBreakPhase -> Sky500
                        isTimerActive && timerState.sessionType == SessionType.DEEP -> Emerald500
                        isTimerActive -> Amber500
                        uiState.sessionType == SessionType.DEEP -> Emerald500
                        else -> Amber500
                    }
                    ForgeCard(
                        level = GlassLevel.HERO,
                        accentColor = activeColor,
                        borderColor = activeColor.copy(alpha = if (isTimerActive) 0.55f else 0.40f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.cardPadding + 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val ringGlowMod = if (isTimerActive && resolvedEffects == ResolvedEffects.FULL) {
                                Modifier.drawWithCache {
                                    val brush = Brush.radialGradient(
                                        colors = listOf(
                                            activeColor.copy(alpha = if (isDark) 0.24f else 0.12f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = size.minDimension * 0.52f
                                    )
                                    onDrawBehind { drawRect(brush) }
                                }
                            } else Modifier

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(236.dp)
                                    .then(ringGlowMod)
                                    .padding(10.dp)
                            ) {
                                val progress = if (isTimerActive && timerState.totalSeconds > 0) {
                                    (timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat())
                                } else {
                                    1f
                                }

                                val animatedProgress by animateFloatAsState(
                                    targetValue = progress,
                                    animationSpec = if (resolvedEffects == ResolvedEffects.OFF) {
                                        snap()
                                    } else {
                                        spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)
                                    },
                                    label = "timerProgress"
                                )
                                val trackColor = MaterialTheme.colorScheme.surfaceVariant

                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidthPx = 14.dp.toPx()
                                    drawCircle(
                                        color = trackColor,
                                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = activeColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedProgress,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    val displaySeconds = if (isTimerActive) timerState.remainingSeconds else uiState.durationSecondsTotal
                                    Text(
                                        text = TimeUtils.formatSecondsToTime(displaySeconds),
                                        fontSize = 44.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        letterSpacing = 1.sp,
                                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    val statusText = when (timerState.status) {
                                        TimerStatus.RUNNING -> if (timerState.isBreakPhase) {
                                            "BREAK • ${timerState.subject.ifBlank { "RECHARGE" }.uppercase()}"
                                        } else {
                                            timerState.subject.takeIf { it.isNotBlank() }?.uppercase()
                                                ?: if (timerState.sessionType == SessionType.DEEP) "DEEP FOCUS" else "SHALLOW WORK"
                                        }
                                        TimerStatus.PAUSED -> "PAUSED"
                                        TimerStatus.COMPLETED -> "COMPLETED"
                                        TimerStatus.IDLE -> uiState.subjectInput.ifBlank {
                                            if (uiState.sessionType == SessionType.DEEP) "DEEP FOCUS" else "SHALLOW WORK"
                                        }.uppercase()
                                    }

                                    Surface(
                                        color = activeColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                                        shape = RoundedCornerShape(radii.pill),
                                        border = BorderStroke(1.dp, activeColor.copy(alpha = 0.32f))
                                    ) {
                                        Text(
                                            text = statusText,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = adaptiveAccentTextColor(activeColor, isDark),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (!isTimerActive) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                ) {
                                    listOf(
                                        30 to "30s",
                                        120 to "2m",
                                        300 to "5m",
                                        900 to "15m",
                                        1500 to "25m",
                                        3000 to "50m"
                                    ).forEach { (secs, label) ->
                                        ForgeActionPill(
                                            text = label,
                                            isPrimary = uiState.durationSecondsTotal == secs,
                                            accentColor = activeColor,
                                            onClick = { viewModel.onTotalSecondsChanged(secs) }
                                        )
                                    }
                                }

                                ForgeButton(
                                    text = "Begin Focus Session",
                                    leadingIcon = Icons.Default.PlayArrow,
                                    glow = true,
                                    accentColor = activeColor,
                                    onClick = { viewModel.startTimer(context) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showStopConfirmation = true
                                        },
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(Rose500.copy(alpha = 0.15f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Stop,
                                            contentDescription = "Stop",
                                            tint = Rose600,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(32.dp))

                                    Button(
                                        onClick = {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (timerState.status == TimerStatus.RUNNING) {
                                                viewModel.pauseTimer(context)
                                            } else {
                                                viewModel.resumeTimer(context)
                                            }
                                        },
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (timerState.status == TimerStatus.RUNNING) Amber500 else Emerald600
                                        ),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (timerState.status == TimerStatus.RUNNING) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (timerState.status == TimerStatus.RUNNING) "Pause" else "Resume",
                                            tint = Color.White,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Mode Presets + Custom Wheel/Type Picker Card (when idle)
                if (!isTimerActive) {
                    item(key = "timer_mode_and_picker") {
                        var useTypedInput by remember { mutableStateOf(false) }

                        ForgeCard(level = GlassLevel.STANDARD) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.cardPadding),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "MODE & DURATION",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ForgeActionPill(
                                            text = "Wheel",
                                            isPrimary = !useTypedInput,
                                            onClick = { useTypedInput = false }
                                        )
                                        ForgeActionPill(
                                            text = "Type",
                                            isPrimary = useTypedInput,
                                            onClick = { useTypedInput = true }
                                        )
                                    }
                                }

                                if (useTypedInput) {
                                    ManualTimeInputRow(
                                        totalSeconds = uiState.durationSecondsTotal,
                                        onTotalSecondsChanged = viewModel::onTotalSecondsChanged
                                    )
                                } else {
                                    TimerWheelPicker(
                                        totalSeconds = uiState.durationSecondsTotal,
                                        onTotalSecondsChanged = viewModel::onTotalSecondsChanged
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.cardGap)
                                ) {
                                    FocusTypeGlassCard(
                                        title = "Deep Focus",
                                        subtitle = "25m • Zero distraction",
                                        icon = Icons.Default.Bolt,
                                        accentColor = Emerald500,
                                        selectedTextColor = adaptiveAccentTextColor(Emerald500, isDark),
                                        isSelected = uiState.subjectInput.equals("Deep Focus", ignoreCase = true),
                                        onClick = {
                                            viewModel.onSubjectChanged("Deep Focus")
                                            viewModel.onTotalSecondsChanged(25 * 60)
                                            viewModel.onSessionTypeChanged(SessionType.DEEP)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FocusTypeGlassCard(
                                        title = "Shallow Focus",
                                        subtitle = "15m • Routine tasks",
                                        icon = Icons.Default.Coffee,
                                        accentColor = Amber500,
                                        selectedTextColor = adaptiveAccentTextColor(Amber500, isDark),
                                        isSelected = uiState.subjectInput.equals("Shallow Focus", ignoreCase = true),
                                        onClick = {
                                            viewModel.onSubjectChanged("Shallow Focus")
                                            viewModel.onTotalSecondsChanged(15 * 60)
                                            viewModel.onSessionTypeChanged(SessionType.SHALLOW)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.cardGap)
                                ) {
                                    FocusTypeGlassCard(
                                        title = "Deep Breaks",
                                        subtitle = "5m • Recharge",
                                        icon = Icons.Default.Coffee,
                                        accentColor = Sky500,
                                        selectedTextColor = adaptiveAccentTextColor(Sky500, isDark),
                                        isSelected = uiState.subjectInput.equals("Deep Breaks", ignoreCase = true),
                                        onClick = {
                                            viewModel.onSubjectChanged("Deep Breaks")
                                            viewModel.onTotalSecondsChanged(5 * 60)
                                            viewModel.onSessionTypeChanged(SessionType.SHALLOW)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FocusTypeGlassCard(
                                        title = "Short Break",
                                        subtitle = "30s • Quick reset",
                                        icon = Icons.Default.Bolt,
                                        accentColor = Emerald500,
                                        selectedTextColor = adaptiveAccentTextColor(Emerald500, isDark),
                                        isSelected = uiState.subjectInput.equals("Short Break", ignoreCase = true),
                                        onClick = {
                                            viewModel.onSubjectChanged("Short Break")
                                            viewModel.onTotalSecondsChanged(30)
                                            viewModel.onSessionTypeChanged(SessionType.SHALLOW)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Focus + Break Intervals (Pomodoro) Card
                    item(key = "timer_pomodoro_card") {
                        ForgeCard(level = GlassLevel.STANDARD) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.cardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "FOCUS + BREAK INTERVALS",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ForgeActionPill(
                                        text = "Single",
                                        isPrimary = uiState.pomodoroBreakMinutes == 0 && uiState.pomodoroFocusSessions == 1,
                                        onClick = {
                                            viewModel.setPomodoroConfig(breakMinutes = 0, focusSessions = 1, breaksCount = 0)
                                        }
                                    )
                                    listOf(
                                        Triple("15m + 2m", 15, 2),
                                        Triple("25m + 5m", 25, 5),
                                        Triple("45m + 10m", 45, 10),
                                        Triple("50m + 10m", 50, 10)
                                    ).forEach { (label, focusMin, breakMin) ->
                                        val isSelected = uiState.durationSecondsTotal == focusMin * 60 &&
                                            uiState.pomodoroBreakMinutes == breakMin
                                        ForgeActionPill(
                                            text = label,
                                            isPrimary = isSelected,
                                            onClick = {
                                                viewModel.onTotalSecondsChanged(focusMin * 60)
                                                val defaultSessions = if (uiState.pomodoroFocusSessions <= 1) 4 else uiState.pomodoroFocusSessions
                                                viewModel.setPomodoroConfig(
                                                    breakMinutes = breakMin,
                                                    focusSessions = defaultSessions,
                                                    breaksCount = (defaultSessions - 1).coerceAtLeast(0)
                                                )
                                            }
                                        )
                                    }
                                }

                                if (uiState.pomodoroBreakMinutes > 0 || uiState.pomodoroFocusSessions > 1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(spacing.cardGap)
                                    ) {
                                        ForgeCard(level = GlassLevel.SUBTLE, modifier = Modifier.weight(1f)) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("Focus Sessions", style = MaterialTheme.typography.labelSmall)
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    TextButton(
                                                        onClick = {
                                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            val s = (uiState.pomodoroFocusSessions - 1).coerceAtLeast(1)
                                                            viewModel.setPomodoroConfig(uiState.pomodoroBreakMinutes, s, (s - 1).coerceAtLeast(0))
                                                        },
                                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                    ) { Text("-") }
                                                    Text(
                                                        text = "${uiState.pomodoroFocusSessions}",
                                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    TextButton(
                                                        onClick = {
                                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            val s = (uiState.pomodoroFocusSessions + 1).coerceAtMost(12)
                                                            viewModel.setPomodoroConfig(uiState.pomodoroBreakMinutes, s, (s - 1).coerceAtLeast(0))
                                                        },
                                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                    ) { Text("+") }
                                                }
                                            }
                                        }
                                        ForgeCard(level = GlassLevel.SUBTLE, modifier = Modifier.weight(1f)) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("Breaks (${uiState.pomodoroBreakMinutes}m)", style = MaterialTheme.typography.labelSmall)
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    TextButton(
                                                        onClick = {
                                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            val b = (uiState.pomodoroBreaksCount - 1).coerceAtLeast(0)
                                                            viewModel.setPomodoroConfig(uiState.pomodoroBreakMinutes, uiState.pomodoroFocusSessions, b)
                                                        },
                                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                    ) { Text("-") }
                                                    Text(
                                                        text = "${uiState.pomodoroBreaksCount}",
                                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    TextButton(
                                                        onClick = {
                                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            val b = (uiState.pomodoroBreaksCount + 1).coerceAtMost(12)
                                                            viewModel.setPomodoroConfig(uiState.pomodoroBreakMinutes, uiState.pomodoroFocusSessions, b)
                                                        },
                                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                    ) { Text("+") }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Session Configuration & Alert Sound Card
                    item(key = "timer_session_config") {
                        ForgeCard(level = GlassLevel.STANDARD) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.cardPadding),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "SESSION CONFIGURATION",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                ForgeTextField(
                                    value = uiState.subjectInput,
                                    onValueChange = viewModel::onSubjectChanged,
                                    label = "Subject / Discipline",
                                    placeholder = "e.g. Physics, Law, Operating Systems",
                                    singleLine = true
                                )

                                ForgeTextField(
                                    value = uiState.topicInput,
                                    onValueChange = viewModel::onTopicChanged,
                                    label = "Topic / Specific Goal",
                                    placeholder = "e.g. Practice Chapter 4 problems",
                                    singleLine = true
                                )

                                val soundPrefs = remember(context) {
                                    context.getSharedPreferences("focusforge_reminder_sound", android.content.Context.MODE_PRIVATE)
                                }
                                var alertSoundMode by remember {
                                    mutableStateOf(soundPrefs.getString("sound_mode", "DEFAULT") ?: "DEFAULT")
                                }
                                var alertSoundUri by remember {
                                    mutableStateOf(soundPrefs.getString("sound_uri", null))
                                }
                                val audioPicker = androidx.activity.compose.rememberLauncherForActivityResult(
                                    contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
                                ) { uri ->
                                    if (uri != null) {
                                        try {
                                            context.contentResolver.takePersistableUriPermission(
                                                uri,
                                                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                                            )
                                        } catch (_: Exception) {}
                                        alertSoundMode = "CUSTOM"
                                        alertSoundUri = uri.toString()
                                        com.focusforge.app.ReminderPopupActivity.saveGlobalSoundPreference(
                                            context, "CUSTOM", uri.toString(), true
                                        )
                                    }
                                }
                                Text(
                                    text = "Completion & Reminder Alert",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ForgeActionPill(
                                        text = "Default Sound",
                                        isPrimary = alertSoundMode == "DEFAULT",
                                        onClick = {
                                            alertSoundMode = "DEFAULT"
                                            com.focusforge.app.ReminderPopupActivity.saveGlobalSoundPreference(
                                                context, "DEFAULT", alertSoundUri, true
                                            )
                                        }
                                    )
                                    ForgeActionPill(
                                        text = if (alertSoundMode == "CUSTOM" && alertSoundUri != null) "Custom Music ✓" else "Custom Music",
                                        isPrimary = alertSoundMode == "CUSTOM",
                                        onClick = { audioPicker.launch(arrayOf("audio/*")) }
                                    )
                                    ForgeActionPill(
                                        text = "Vibration",
                                        isPrimary = alertSoundMode == "VIBRATION",
                                        onClick = {
                                            alertSoundMode = "VIBRATION"
                                            com.focusforge.app.ReminderPopupActivity.saveGlobalSoundPreference(
                                                context, "VIBRATION", alertSoundUri, true
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // In-App Partial-Completion Journey Page (records whether goals were achieved or not)
    if (showStopConfirmation) {
        val elapsedSec = (timerState.totalSeconds - timerState.remainingSeconds).coerceAtLeast(1)
        var earlyRating by remember { androidx.compose.runtime.mutableIntStateOf(4) }
        TimerCompletionFullScreen(
            subject = timerState.subject.ifBlank { "General Focus" },
            durationSeconds = elapsedSec,
            targetSeconds = timerState.totalSeconds,
            sessionType = timerState.sessionType,
            initialNote = "",
            currentRating = earlyRating,
            isPartialCompletion = true,
            onRatingSelected = { earlyRating = it.coerceIn(1, 5) },
            onSaveNow = { note ->
                showStopConfirmation = false
                viewModel.stopAndSaveSession(context, rating = earlyRating, reflectionNote = note)
            },
            onSaveLater = { note ->
                showStopConfirmation = false
                viewModel.stopAndSaveForLater(context, reflectionNote = note)
            },
            onDiscard = {
                showStopConfirmation = false
                viewModel.stopTimer(context, shouldSavePartial = false)
            }
        )
    }

    // Full-Screen Completion Alert (Record & Save Journey / Save Later / Discard)
    if (uiState.showRatingDialog) {
        TimerCompletionFullScreen(
            subject = uiState.completedSubject,
            durationSeconds = uiState.completedDurationSeconds,
            sessionType = uiState.completedSessionType,
            initialNote = uiState.activePendingJourney?.note ?: "",
            currentRating = uiState.selectedRating,
            onRatingSelected = viewModel::onRatingChanged,
            onSaveNow = { note -> viewModel.saveCompletedSession(uiState.selectedRating, note) },
            onSaveLater = { note -> viewModel.saveForLater(note) },
            onDiscard = viewModel::dismissRatingDialog
        )
    }
}

@Composable
private fun FocusTypeGlassCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    selectedTextColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedEffects = LocalResolvedEffects.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val radii = LocalSanctuaryRadii.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = resolvedEffects == ResolvedEffects.OFF

    val targetScale = when {
        reduceMotion -> 1f
        isPressed -> 0.95f
        isSelected -> 1.0f
        else -> 0.975f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "glassCardScale"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (!reduceMotion && isSelected) 1.12f else 1.0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.55f, stiffness = 380f),
        label = "glassIconScale"
    )
    val tintAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = 320f),
        label = "glassTintAlpha"
    )

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val glassBackground = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                if (isSelected) accentColor.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                if (isSelected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.08f + 0.22f * tintAlpha),
                Color.White.copy(alpha = 0.82f),
                MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
            )
        )
    }

    val glassBorder = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                if (isSelected) accentColor.copy(alpha = 0.90f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                if (isSelected) accentColor.copy(alpha = 0.40f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.20f + 0.60f * tintAlpha),
                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            )
        )
    }

    Box(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 96.dp)
            .clip(RoundedCornerShape(radii.subtle))
            .background(glassBackground)
            .border(
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, glassBorder),
                shape = RoundedCornerShape(radii.subtle)
            )
            .semantics(mergeDescendants = true) {}
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .scale(iconScale)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (isSelected) accentColor.copy(alpha = 0.24f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) accentColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(11.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) selectedTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }

                AnimatedVisibility(
                    visible = isSelected,
                    enter = if (reduceMotion) fadeIn() else scaleIn(spring(dampingRatio = 0.55f, stiffness = 400f)) + fadeIn(),
                    exit = if (reduceMotion) fadeOut() else scaleOut() + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.25f))
                            .border(1.dp, accentColor.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = selectedTextColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall,
                color = if (isSelected) selectedTextColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerCompletionFullScreen(
    subject: String,
    durationSeconds: Int,
    sessionType: SessionType,
    initialNote: String,
    currentRating: Int,
    targetSeconds: Int = durationSeconds,
    isPartialCompletion: Boolean = false,
    onRatingSelected: (Int) -> Unit,
    onSaveNow: (String) -> Unit,
    onSaveLater: (String) -> Unit,
    onDiscard: () -> Unit
) {
    val spacing = LocalSanctuarySpacing.current
    val radii = LocalSanctuaryRadii.current
    val resolvedEffects = LocalResolvedEffects.current
    val quietMode = LocalQuietMode.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var reflectionNote by remember(initialNote) { mutableStateOf(initialNote) }
    var journeyState by remember(isPartialCompletion) {
        mutableStateOf(if (isPartialCompletion) "In Progress" else "Completed")
    }
    var nextAction by remember { mutableStateOf("") }
    var showJourneyOptions by remember { mutableStateOf(false) }

    val accentColor = if (sessionType == SessionType.DEEP) Emerald500 else Amber500
    val readableAccent = adaptiveAccentTextColor(accentColor, isDark)
    val readableAmber = adaptiveAccentTextColor(Amber500, isDark)

    val ratingDescriptions = listOf(
        1 to "Distracted • Tough session, still showed up",
        2 to "Fragmented • Frequent interruptions",
        3 to "Steady • Solid progress made",
        4 to "High Focus • Smooth study flow",
        5 to "Deep Flow • Peak concentration achieved"
    )
    val stateOptions = if (isPartialCompletion) {
        listOf("In Progress", "Completed", "Paused")
    } else {
        listOf("Completed", "In Progress", "Needs Review")
    }
    val nextActionChips = listOf("Continue next block", "Review notes", "Wrap up")
    val quickTags = listOf("Deep flow", "Zero distractions", "Milestone hit")
    val buildFinalNote: () -> String = {
        val prefix = if (isPartialCompletion) "Partial • $journeyState" else journeyState
        val parts = buildList {
            add(prefix)
            if (nextAction.isNotBlank()) add("Next: ${nextAction.trim()}")
            if (reflectionNote.isNotBlank()) add(reflectionNote.trim())
        }
        parts.joinToString(" • ")
    }

    val completionCtx = LocalContext.current
    val completionMsg = com.focusforge.app.util.ReminderMessageFormatter.formatCompletionHook(completionCtx, subject)
    val durationLabel = if (isPartialCompletion && targetSeconds > durationSeconds) {
        "${TimeUtils.formatSecondsToReadable(durationSeconds)} of ${TimeUtils.formatSecondsToReadable(targetSeconds)}"
    } else {
        TimeUtils.formatSecondsToReadable(durationSeconds)
    }

    val baseStreak = remember { com.focusforge.app.util.ReminderMessageFormatter.getSavedStreakDays(completionCtx) }
    val celebratedStreak = baseStreak.coerceAtLeast(1)
    val disableCelebrationMotion = quietMode || resolvedEffects == ResolvedEffects.OFF
    var streakTarget by remember(disableCelebrationMotion, baseStreak) {
        androidx.compose.runtime.mutableIntStateOf(
            if (disableCelebrationMotion) celebratedStreak else (if (baseStreak > 0) baseStreak - 1 else 0)
        )
    }
    var flamePopped by remember(disableCelebrationMotion) { mutableStateOf(disableCelebrationMotion) }
    androidx.compose.runtime.LaunchedEffect(disableCelebrationMotion) {
        if (!disableCelebrationMotion) {
            kotlinx.coroutines.delay(140)
            flamePopped = true
            streakTarget = celebratedStreak
        }
    }
    val flameScale by animateFloatAsState(
        targetValue = if (disableCelebrationMotion || flamePopped) 1.0f else 0.72f,
        animationSpec = if (disableCelebrationMotion) {
            snap()
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "completionFlameScale"
    )
    val animatedStreakNum by androidx.compose.animation.core.animateIntAsState(
        targetValue = streakTarget,
        animationSpec = if (disableCelebrationMotion) {
            snap()
        } else {
            androidx.compose.animation.core.tween(durationMillis = 700)
        },
        label = "completionStreakAnim"
    )
    val todayIso = remember {
        com.focusforge.app.scheduling.OccurrenceEngine.calendarDayToIso(
            java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)
        )
    }
    val milestone = remember(celebratedStreak) {
        com.focusforge.app.util.StreakMilestoneHelper.resolve(celebratedStreak)
    }
    val milestoneReadableAccent = adaptiveAccentTextColor(milestone.accentColor, isDark)

    Dialog(
        onDismissRequest = { onSaveLater(buildFinalNote()) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        SanctuaryAmbientBackground(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenPaddingHorizontal, vertical = spacing.sectionGap),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.cardGap)
            ) {
                // Hero summary card: answer what just finished in one glance
                ForgeCard(
                    level = GlassLevel.HERO,
                    accentColor = accentColor
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.cardPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = if (isDark) 0.22f else 0.14f))
                                .border(1.2.dp, accentColor.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = readableAccent,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = if (isPartialCompletion) "Partial Journey" else "Focus Complete!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = com.focusforge.app.util.ReminderMessageFormatter.styleWithUserName(
                                context = completionCtx,
                                message = completionMsg,
                                highlightColor = readableAccent
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accentColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.40f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = if (sessionType == SessionType.DEEP) Icons.Default.Bolt else Icons.Default.Coffee,
                                    contentDescription = null,
                                    tint = readableAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "$durationLabel • ${if (sessionType == SessionType.DEEP) "Deep Work" else "Shallow Work"} • $subject",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = readableAccent,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Streak summary: celebratory in normal mode, calm single-row card in Quiet mode
                if (quietMode) {
                    ForgeCard(
                        level = GlassLevel.SUBTLE,
                        accentColor = milestone.accentColor
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.cardPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$celebratedStreak-Day Streak",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = milestoneReadableAccent
                                )
                                Text(
                                    text = milestone.tierTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ForgeProgress(
                                progress = milestone.progressToNext,
                                accentColor = milestone.accentColor,
                                height = 6.dp
                            )
                        }
                    }
                } else {
                    ForgeCard(
                        level = GlassLevel.STANDARD,
                        accentColor = milestone.accentColor,
                        modifier = Modifier.scale(flameScale)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.cardPadding),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = milestone.accentColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                                border = BorderStroke(1.dp, milestone.accentColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "${milestone.shortBadge} • ${milestone.tierTitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = milestoneReadableAccent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            com.focusforge.app.ui.components.GlowingGreenFlameBadge(
                                days = celebratedStreak,
                                size = 72.dp,
                                animate = true
                            )
                            Text(
                                text = "$animatedStreakNum-Day Streak",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = milestoneReadableAccent
                            )
                            Text(
                                text = milestone.nextMilestoneLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            ForgeProgress(
                                progress = if (flamePopped) milestone.progressToNext else 0f,
                                accentColor = milestone.accentColor,
                                height = 7.dp
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { idx, letter ->
                                    val iso = idx + 1
                                    val isToday = iso == todayIso
                                    val isLit = isToday || (iso < todayIso && (todayIso - iso) < celebratedStreak)
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isLit) milestone.accentColor.copy(alpha = if (isDark) 0.22f else 0.14f)
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                            .border(
                                                width = if (isLit) 1.5.dp else 0.dp,
                                                color = if (isLit) milestone.accentColor else Color.Transparent,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isLit) {
                                            com.focusforge.app.ui.components.GlowingGreenFlameBadge(
                                                days = celebratedStreak,
                                                size = 18.dp
                                            )
                                        } else {
                                            Text(
                                                text = letter,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Focus Rating card (48dp touch targets + haptics)
                ForgeCard(
                    level = GlassLevel.STANDARD,
                    accentColor = Amber500
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.cardPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = readableAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "RATE YOUR FOCUS QUALITY",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            (1..5).forEach { star ->
                                val isFilled = star <= currentRating
                                val starScale by animateFloatAsState(
                                    targetValue = when {
                                        resolvedEffects == ResolvedEffects.OFF -> 1f
                                        isFilled -> 1.08f
                                        else -> 0.94f
                                    },
                                    animationSpec = if (resolvedEffects == ResolvedEffects.OFF) {
                                        snap()
                                    } else {
                                        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
                                    },
                                    label = "starScale_$star"
                                )
                                Box(
                                    modifier = Modifier
                                        .sizeIn(minWidth = spacing.minTapTarget, minHeight = spacing.minTapTarget)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRatingSelected(star)
                                        }
                                        .semantics {
                                            this.contentDescription = "Rate $star out of 5 stars"
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isFilled) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = null,
                                        tint = if (isFilled) Amber500 else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .size(34.dp)
                                            .scale(starScale)
                                    )
                                }
                            }
                        }
                        val description = ratingDescriptions.firstOrNull { it.first == currentRating }?.second ?: ""
                        if (description.isNotEmpty()) {
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                color = readableAccent
                            )
                        }
                    }
                }

                // Quick reflection & optional Journey State / Next Step disclosure
                ForgeCard(
                    level = GlassLevel.STANDARD,
                    accentColor = accentColor
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.cardPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "REFLECTION & NEXT STEP",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            ForgeActionPill(
                                text = buildString {
                                    append(journeyState)
                                    if (nextAction.isNotBlank()) append(" • Next")
                                    append(if (showJourneyOptions) " ▲" else " ▾")
                                },
                                isPrimary = showJourneyOptions,
                                accentColor = accentColor,
                                onClick = { showJourneyOptions = !showJourneyOptions }
                            )
                        }

                        AnimatedVisibility(visible = showJourneyOptions) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    stateOptions.forEach { option ->
                                        ForgeChip(
                                            label = option,
                                            selected = journeyState == option,
                                            accentColor = accentColor,
                                            onClick = { journeyState = option }
                                        )
                                    }
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    nextActionChips.forEach { actionChip ->
                                        val isChosen = nextAction == actionChip
                                        ForgeChip(
                                            label = "Next: $actionChip",
                                            selected = isChosen,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            onClick = { nextAction = if (isChosen) "" else actionChip }
                                        )
                                    }
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickTags.forEach { tag ->
                                val isAdded = reflectionNote.contains(tag, ignoreCase = true)
                                ForgeChip(
                                    label = tag,
                                    selected = isAdded,
                                    accentColor = accentColor,
                                    onClick = {
                                        reflectionNote = if (isAdded) {
                                            reflectionNote.replace(tag, "").replace("  ", " ").trim(',', ' ')
                                        } else {
                                            if (reflectionNote.isBlank()) tag else "${reflectionNote.trim()}, $tag"
                                        }
                                    }
                                )
                            }
                        }

                        ForgeTextField(
                            value = reflectionNote,
                            onValueChange = { reflectionNote = it },
                            label = "Record your journey (optional)",
                            placeholder = "What did you accomplish or notice?",
                            leadingIcon = Icons.Default.EditNote,
                            singleLine = false,
                            minLines = 2,
                            maxLines = 3
                        )
                    }
                }

                // Bottom actions: Record & Save Journey (Primary hero CTA) / Save Later / Discard
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ForgeButton(
                        text = "Record & Save Journey",
                        onClick = { onSaveNow(buildFinalNote()) },
                        style = ForgeButtonStyle.PRIMARY,
                        glow = !quietMode,
                        accentColor = Emerald600,
                        leadingIcon = Icons.Default.CheckCircle,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ForgeButton(
                            text = "Save Later",
                            onClick = { onSaveLater(buildFinalNote()) },
                            style = ForgeButtonStyle.SECONDARY,
                            accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            leadingIcon = Icons.Default.BookmarkAdd,
                            modifier = Modifier.weight(1f)
                        )

                        ForgeButton(
                            text = "Discard",
                            onClick = onDiscard,
                            style = ForgeButtonStyle.SECONDARY,
                            accentColor = Rose600,
                            leadingIcon = Icons.Default.DeleteOutline,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualTimeInputRow(
    totalSeconds: Int,
    onTotalSecondsChanged: (Int) -> Unit
) {
    val safeTotal = totalSeconds.coerceAtLeast(1)
    val initialHours = (safeTotal / 3600).coerceIn(0, 12)
    val initialMinutes = ((safeTotal % 3600) / 60).coerceIn(0, 59)
    val initialSeconds = (safeTotal % 60).coerceIn(0, 59)

    var hoursText by remember { mutableStateOf(initialHours.toString()) }
    var minutesText by remember { mutableStateOf(initialMinutes.toString()) }
    var secondsText by remember { mutableStateOf(initialSeconds.toString()) }

    androidx.compose.runtime.LaunchedEffect(totalSeconds) {
        val curH = hoursText.toIntOrNull() ?: 0
        val curM = minutesText.toIntOrNull() ?: 0
        val curS = secondsText.toIntOrNull() ?: 0
        val curTotal = curH * 3600 + curM * 60 + curS
        if (curTotal != safeTotal && (hoursText.isNotEmpty() || minutesText.isNotEmpty() || secondsText.isNotEmpty())) {
            hoursText = initialHours.toString()
            minutesText = initialMinutes.toString()
            secondsText = initialSeconds.toString()
        }
    }

    fun emitUpdated(hStr: String, mStr: String, sStr: String) {
        val h = (hStr.toIntOrNull() ?: 0).coerceIn(0, 12)
        val m = (mStr.toIntOrNull() ?: 0).coerceIn(0, 59)
        val s = (sStr.toIntOrNull() ?: 0).coerceIn(0, 59)
        val sum = h * 3600 + m * 60 + s
        if (sum > 0) {
            onTotalSecondsChanged(sum)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val radii = LocalSanctuaryRadii.current
        OutlinedTextField(
            value = hoursText,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() }.take(2)
                hoursText = filtered
                emitUpdated(filtered, minutesText, secondsText)
            },
            label = { Text("HRS") },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(radii.subtle),
            modifier = Modifier.weight(1f)
        )
        Text(":", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = minutesText,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() }.take(2)
                minutesText = filtered
                emitUpdated(hoursText, filtered, secondsText)
            },
            label = { Text("MIN") },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(radii.subtle),
            modifier = Modifier.weight(1f)
        )
        Text(":", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = secondsText,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() }.take(2)
                secondsText = filtered
                emitUpdated(hoursText, minutesText, filtered)
            },
            label = { Text("SEC") },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(radii.subtle),
            modifier = Modifier.weight(1f)
        )
    }
}
