package com.focusforge.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusforge.app.data.local.entity.ActivityEntity
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.BlockTrackingMode
import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TaskPriority
import com.focusforge.app.data.local.entity.TaskStatus
import com.focusforge.app.data.local.entity.TimeBlockEntity
import com.focusforge.app.data.model.SessionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.focusforge.app.scheduling.AnytimeActivityChip
import com.focusforge.app.scheduling.AnytimeTaskItem
import com.focusforge.app.scheduling.DaySummaryHeader
import com.focusforge.app.scheduling.DayTimelineAggregator
import com.focusforge.app.scheduling.DayTimelineItem
import com.focusforge.app.scheduling.TimelineFilter
import com.focusforge.app.scheduling.WeekRibbonDay
import com.focusforge.app.ui.components.ForgeActionPill
import com.focusforge.app.ui.components.ForgeBottomSheet
import com.focusforge.app.ui.components.ForgeButton
import com.focusforge.app.ui.components.ForgeButtonStyle
import com.focusforge.app.ui.components.ForgeCard
import com.focusforge.app.ui.components.ForgeChip
import com.focusforge.app.ui.components.ForgeDialogContainer
import com.focusforge.app.ui.components.ForgeInfoBanner
import com.focusforge.app.ui.components.ForgeStatusPill
import com.focusforge.app.ui.components.ForgeTextField
import com.focusforge.app.ui.components.adaptiveAccentTextColor
import com.focusforge.app.ui.theme.Amber500
import com.focusforge.app.ui.theme.Emerald500
import com.focusforge.app.ui.theme.Emerald600
import com.focusforge.app.ui.theme.GlassLevel
import com.focusforge.app.ui.theme.Indigo500
import com.focusforge.app.ui.theme.LocalHapticsEnabled
import com.focusforge.app.ui.theme.LocalResolvedEffects
import com.focusforge.app.ui.theme.LocalSanctuaryRadii
import com.focusforge.app.ui.theme.LocalSanctuarySpacing
import com.focusforge.app.ui.theme.ResolvedEffects
import com.focusforge.app.ui.theme.Sky500
import com.focusforge.app.util.TimeUtils
import kotlinx.coroutines.delay

private sealed interface SheetTarget {
    data class BlockTarget(val item: DayTimelineItem.TimeBlockItem) : SheetTarget
    data class TaskTarget(val item: AnytimeTaskItem) : SheetTarget
    data class ActivityTarget(val item: AnytimeActivityChip) : SheetTarget
    data class SessionTarget(val item: DayTimelineItem.SessionItem) : SheetTarget
    data class SleepTarget(val item: DayTimelineItem.SleepBand) : SheetTarget
    data class NoteTarget(val item: DayTimelineItem.NoteMarker) : SheetTarget
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun UnifiedDayTimelineView(
    uiState: UnifiedDayUiState,
    onSelectDate: (String) -> Unit,
    onJumpToToday: () -> Unit,
    onShiftWeek: (Int) -> Unit,
    onSelectFilter: (TimelineFilter) -> Unit,
    onTickNow: () -> Unit,
    onStartTimerForBlock: (TimeBlockEntity) -> Unit,
    onEditBlock: (TimeBlockEntity) -> Unit,
    onSetBlockStatus: (TimeBlockEntity, BlockAttendance) -> Unit,
    onLogOneTapStart: (TimeBlockEntity, Int?) -> Unit = { _, _ -> },
    onLogOneTapDone: (TimeBlockEntity, Int?) -> Unit = { _, _ -> },
    onSetBlockFinishedTime: (TimeBlockEntity, Int) -> Unit = { _, _ -> },
    onSkipBlockWithReason: (Long, String) -> Unit,
    onRestoreSkippedBlock: (Long) -> Unit,
    onTickTask: (TaskEntity) -> Unit,
    onLogTaskStep: (TaskEntity) -> Unit = {},
    onStartTimerForTask: (TaskEntity) -> Unit = {},
    onEditTask: (TaskEntity) -> Unit,
    onRescheduleTaskToTomorrow: (TaskEntity) -> Unit,
    onLogActivityQuick: (ActivityEntity, Int?, Int) -> Unit,
    onUndoActivityLogToday: (ActivityEntity) -> Unit,
    onSetTodayActivityTotal: (ActivityEntity, Int) -> Unit,
    onEditActivity: (ActivityEntity) -> Unit,
    onAddInlineNote: (String, String?) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAddNewBlockForDay: (Int) -> Unit,
    onAddNewTask: () -> Unit = {},
    onAddNewActivity: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val spacing = LocalSanctuarySpacing.current
    val radii = LocalSanctuaryRadii.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val listState = rememberLazyListState()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var activeSheet by remember { mutableStateOf<SheetTarget?>(null) }
    var skipTargetBlock by remember { mutableStateOf<TimeBlockEntity?>(null) }
    var actualTimePickerTarget by remember { mutableStateOf<Pair<TimeBlockEntity, Boolean>?>(null) }
    var finishTimePickerBlock by remember { mutableStateOf<TimeBlockEntity?>(null) }
    var editingNote by remember { mutableStateOf<com.focusforge.app.data.repository.DailyNoteEntry?>(null) }
    var showFullNoteEditor by remember { mutableStateOf(false) }
    var showAllNotesVault by remember { mutableStateOf(false) }
    var inlineNoteDraft by remember { mutableStateOf("") }
    var inlineNoteTag by remember { mutableStateOf<String?>("Win") }

    // Update the "Now" marker every 60s only while Today is selected and screen is started
    LaunchedEffect(uiState.snapshot.summary.isToday) {
        if (uiState.snapshot.summary.isToday) {
            while (true) {
                delay(60_000L)
                onTickNow()
            }
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onTickNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val summary = uiState.snapshot.summary
    val isReadOnly = summary.isReadOnlyPastDay

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = spacing.screenPaddingHorizontal),
        contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap)
    ) {
        // 1. Top Summary Line
        item(key = "day_summary_header", contentType = "DaySummaryHeader") {
            DaySummaryStrip(
                summary = summary,
                isDark = isDark
            )
        }

        // 2. Week Ribbon & Date Strip
        item(key = "day_week_ribbon", contentType = "WeekRibbon") {
            WeekRibbonStrip(
                days = uiState.weekRibbon,
                isTodaySelected = summary.isToday,
                onSelectDate = { dateKey ->
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectDate(dateKey)
                },
                onJumpToToday = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onJumpToToday()
                },
                onShiftWeek = { delta ->
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onShiftWeek(delta)
                }
            )
        }

        // 3. One-Tap Filter Chips
        item(key = "day_filter_chips", contentType = "FilterChips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimelineFilter.entries.forEach { filter ->
                    ForgeActionPill(
                        text = filter.label,
                        isPrimary = uiState.activeFilter == filter,
                        onClick = { onSelectFilter(filter) }
                    )
                }
            }
        }

        // 4. Read-only Past Day Banner (Planned vs Actual)
        if (isReadOnly) {
            item(key = "past_day_banner", contentType = "InfoBanner") {
                ForgeInfoBanner(
                    text = "Past day (read-only) • Planned ${TimeUtils.formatMinutesToDuration(summary.plannedBlockMinutes)} vs Actual ${TimeUtils.formatMinutesToDuration(summary.focusMinutes)} logged.",
                    accentColor = Indigo500,
                    icon = Icons.Default.Schedule
                )
            }
        }

        // 5. "Anytime" Lane (Unscheduled tasks + Activity progress chips + quick full-form triggers)
        val hasAnytime = uiState.snapshot.anytimeTasks.isNotEmpty() || uiState.snapshot.anytimeActivities.isNotEmpty()
        if (hasAnytime || !isReadOnly) {
            item(key = "anytime_header", contentType = "SectionHeader") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ANYTIME",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.8.sp
                        )
                        if (hasAnytime) {
                            Text(
                                text = "${uiState.snapshot.anytimeTasks.size} tasks • ${uiState.snapshot.anytimeActivities.size} habits",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!isReadOnly) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ForgeActionPill(text = "+ Task", onClick = onAddNewTask)
                            ForgeActionPill(text = "+ Activity", onClick = onAddNewActivity)
                        }
                    }
                }
            }

            if (uiState.snapshot.anytimeActivities.isNotEmpty()) {
                item(key = "anytime_activities_row", contentType = "AnytimeActivities") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.snapshot.anytimeActivities.forEach { chip ->
                            AnytimeActivityProgressChip(
                                item = chip,
                                isReadOnly = isReadOnly,
                                isDark = isDark,
                                onQuickLog = {
                                    if (!isReadOnly) {
                                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onLogActivityQuick(chip.activity, if (chip.isMinutes) 15 else null, 1)
                                    } else {
                                        activeSheet = SheetTarget.ActivityTarget(chip)
                                    }
                                },
                                onOpenDetail = { activeSheet = SheetTarget.ActivityTarget(chip) }
                            )
                        }
                    }
                }
            }

            items(
                items = uiState.snapshot.anytimeTasks,
                key = { "anytime_task_${it.task.id}" },
                contentType = { "AnytimeTask" }
            ) { item ->
                AnytimeTaskRow(
                    item = item,
                    isReadOnly = isReadOnly,
                    isDark = isDark,
                    onComplete = { onTickTask(item.task) },
                    onTomorrow = { onRescheduleTaskToTomorrow(item.task) },
                    onLogStep = { onLogTaskStep(item.task) },
                    onStartFocus = { onStartTimerForTask(item.task) },
                    onTapDetail = { activeSheet = SheetTarget.TaskTarget(item) }
                )
            }
        }

        // 6. Timeline Section Header
        item(key = "timeline_section_header", contentType = "SectionHeader") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TIMELINE",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp
                )
                if (!isReadOnly) {
                    val selectedIso = DayTimelineAggregator.isoDayFromDateKey(uiState.selectedDateKey)
                    ForgeActionPill(
                        text = "+ Block",
                        onClick = { onAddNewBlockForDay(selectedIso) }
                    )
                }
            }
        }

        // Empty timeline state
        val nonNowItems = uiState.snapshot.timelineItems.filterNot { it is DayTimelineItem.NowMarker }
        if (nonNowItems.isEmpty()) {
            item(key = "timeline_empty", contentType = "EmptyState") {
                ForgeCard(level = GlassLevel.SUBTLE) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.cardPadding + 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = if (isReadOnly) "Nothing logged on this day" else "Calm open day",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isReadOnly) {
                                "Switch days in the ribbon above or inspect Week/Month views."
                            } else {
                                "Tap + Block or + Quick Add to shape your focus rhythm."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 7. Chronological Timeline Items
        items(
            items = uiState.snapshot.timelineItems,
            key = { it.id },
            contentType = { it.contentType }
        ) { item ->
            when (item) {
                is DayTimelineItem.SleepBand -> {
                    SleepBandCard(
                        item = item,
                        is24Hour = uiState.is24HourDevice,
                        isDark = isDark,
                        onClick = { activeSheet = SheetTarget.SleepTarget(item) }
                    )
                }
                is DayTimelineItem.NowMarker -> {
                    NowMarkerRow(formattedTime = item.formattedTime)
                }
                is DayTimelineItem.TimeBlockItem -> {
                    TimelineBlockRow(
                        item = item,
                        is24Hour = uiState.is24HourDevice,
                        isReadOnly = isReadOnly,
                        isDark = isDark,
                        onStart = { onStartTimerForBlock(item.segment.block) },
                        onSetStatus = { attendance ->
                            if (item.isSkipped) onRestoreSkippedBlock(item.segment.block.id)
                            onSetBlockStatus(item.segment.block, attendance)
                        },
                        onLogStartTap = { onLogOneTapStart(item.segment.block, null) },
                        onLogDoneTap = { onLogOneTapDone(item.segment.block, null) },
                        onPickActualTime = { isDoneMode ->
                            actualTimePickerTarget = item.segment.block to isDoneMode
                        },
                        onRequestSkip = {
                            if (item.isSkipped) {
                                onRestoreSkippedBlock(item.segment.block.id)
                            } else {
                                skipTargetBlock = item.segment.block
                            }
                        },
                        onClick = { activeSheet = SheetTarget.BlockTarget(item) }
                    )
                }
                is DayTimelineItem.SessionItem -> {
                    TimelineSessionCard(
                        item = item,
                        is24Hour = uiState.is24HourDevice,
                        isDark = isDark,
                        onClick = { activeSheet = SheetTarget.SessionTarget(item) }
                    )
                }
                is DayTimelineItem.NoteMarker -> {
                    TimelineNoteCard(
                        item = item,
                        is24Hour = uiState.is24HourDevice,
                        isDark = isDark,
                        onOpen = { editingNote = item.note },
                        onCopy = { com.focusforge.app.ui.components.copyNoteToClipboard(context, item.note) },
                        onTogglePin = { com.focusforge.app.data.repository.DailyNotesStorage.togglePin(context, item.note.id) },
                        onDelete = { onDeleteNote(item.note.id) }
                    )
                }
            }
        }

        // 8. Inline "Add a note" Field at Bottom (plus Full Editor & All Notes Vault)
        if (!isReadOnly) {
            item(key = "inline_add_note", contentType = "InlineNote") {
                ForgeCard(level = GlassLevel.STANDARD) {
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
                                text = "NOTES",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = adaptiveAccentTextColor(Emerald500, isDark)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ForgeActionPill(
                                    text = "All Notes",
                                    onClick = { showAllNotesVault = true }
                                )
                                ForgeActionPill(
                                    text = "Write & Format →",
                                    isPrimary = true,
                                    onClick = { showFullNoteEditor = true }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("General", "Win", "Idea", "Study", "Reflection", "Reminder").forEach { tag ->
                                ForgeActionPill(
                                    text = tag,
                                    isPrimary = inlineNoteTag == tag,
                                    onClick = {
                                        inlineNoteTag = if (inlineNoteTag == tag) null else tag
                                    }
                                )
                            }
                        }
                        ForgeTextField(
                            value = inlineNoteDraft,
                            onValueChange = { inlineNoteDraft = it },
                            label = "Quick note",
                            placeholder = "Capture a quick thought, or tap Write & Format for a full page...",
                            singleLine = false,
                            minLines = 1,
                            maxLines = 4
                        )
                        ForgeButton(
                            text = "Save Note",
                            enabled = inlineNoteDraft.trim().isNotEmpty(),
                            onClick = {
                                onAddInlineNote(inlineNoteDraft, inlineNoteTag)
                                inlineNoteDraft = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showAllNotesVault) {
        com.focusforge.app.ui.components.AllNotesVaultDialog(
            onOpenNote = { note -> editingNote = note },
            onNewNote = { showFullNoteEditor = true },
            onDismiss = { showAllNotesVault = false }
        )
    }

    if (showFullNoteEditor) {
        com.focusforge.app.ui.components.NoteReaderEditorDialog(
            initialNote = null,
            defaultDateKey = uiState.selectedDateKey,
            initialDraftText = inlineNoteDraft,
            onSave = { title, body, topic, tags, pinned, dateKey ->
                com.focusforge.app.data.repository.DailyNotesStorage.addNote(
                    context = context,
                    text = body,
                    dateKey = dateKey,
                    title = title,
                    topic = topic,
                    tags = tags,
                    isPinned = pinned
                )
                inlineNoteDraft = ""
                showFullNoteEditor = false
            },
            onDismiss = { showFullNoteEditor = false }
        )
    }

    editingNote?.let { target ->
        com.focusforge.app.ui.components.NoteReaderEditorDialog(
            initialNote = target,
            defaultDateKey = uiState.selectedDateKey,
            onSave = { title, body, topic, tags, pinned, dateKey ->
                com.focusforge.app.data.repository.DailyNotesStorage.updateNote(
                    context = context,
                    noteId = target.id,
                    title = title,
                    text = body,
                    topic = topic,
                    tags = tags,
                    isPinned = pinned,
                    dateKey = dateKey
                )
                editingNote = null
            },
            onToggleChecklist = { noteId, lineIdx ->
                com.focusforge.app.data.repository.DailyNotesStorage.toggleChecklistLine(context, noteId, lineIdx)
            },
            onDelete = { noteId ->
                onDeleteNote(noteId)
                editingNote = null
            },
            onDismiss = { editingNote = null }
        )
    }

    // Mandatory Skip Reason Dialog (matches existing Schedule rules)
    skipTargetBlock?.let { block ->
        SkipReasonDialog(
            blockName = block.name,
            onConfirm = { reason ->
                onSkipBlockWithReason(block.id, reason)
                skipTargetBlock = null
            },
            onDismiss = { skipTargetBlock = null }
        )
    }

    actualTimePickerTarget?.let { (targetBlock, isDoneMode) ->
        val defaultMinute = remember(targetBlock.id, isDoneMode) {
            if (isDoneMode) {
                val cal = java.util.Calendar.getInstance()
                cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
            } else {
                targetBlock.startMinuteOfDay
            }
        }
        TimePickerDialog(
            title = if (isDoneMode) "Log Actual Done Time" else "Log Actual Start Time",
            initialMinuteOfDay = defaultMinute,
            onConfirm = { mins ->
                actualTimePickerTarget = null
                if (isDoneMode) {
                    onLogOneTapDone(targetBlock, mins)
                } else {
                    onLogOneTapStart(targetBlock, mins)
                }
            },
            onDismiss = { actualTimePickerTarget = null }
        )
    }

    finishTimePickerBlock?.let { targetBlock ->
        val defaultFinishMinute = remember(targetBlock.id) {
            val cal = java.util.Calendar.getInstance()
            cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        }
        TimePickerDialog(
            title = "Finished Time • ${targetBlock.name}",
            initialMinuteOfDay = defaultFinishMinute,
            onConfirm = { mins ->
                finishTimePickerBlock = null
                onSetBlockFinishedTime(targetBlock, mins)
            },
            onDismiss = { finishTimePickerBlock = null }
        )
    }

    // Unified Detail Glass Bottom Sheet
    activeSheet?.let { target ->
        TimelineDetailBottomSheet(
            target = target,
            is24Hour = uiState.is24HourDevice,
            isReadOnly = isReadOnly,
            isDark = isDark,
            onDismiss = { activeSheet = null },
            onStartBlock = { block ->
                activeSheet = null
                onStartTimerForBlock(block)
            },
            onEditBlock = { block ->
                activeSheet = null
                onEditBlock(block)
            },
            onSetBlockStatus = { block, attendance ->
                activeSheet = null
                onSetBlockStatus(block, attendance)
            },
            onLogOneTapStart = { block ->
                activeSheet = null
                onLogOneTapStart(block, null)
            },
            onLogOneTapDone = { block ->
                activeSheet = null
                onLogOneTapDone(block, null)
            },
            onPickActualTime = { block, isDoneMode ->
                activeSheet = null
                actualTimePickerTarget = block to isDoneMode
            },
            onPickFinishTime = { block ->
                activeSheet = null
                finishTimePickerBlock = block
            },
            onSkipBlock = { block ->
                activeSheet = null
                skipTargetBlock = block
            },
            onRestoreSkip = { block ->
                activeSheet = null
                onRestoreSkippedBlock(block.id)
            },
            onCompleteTask = { task ->
                activeSheet = null
                onTickTask(task)
            },
            onLogTaskStep = { task ->
                activeSheet = null
                onLogTaskStep(task)
            },
            onStartTimerForTask = { task ->
                activeSheet = null
                onStartTimerForTask(task)
            },
            onEditTask = { task ->
                activeSheet = null
                onEditTask(task)
            },
            onRescheduleTask = { task ->
                activeSheet = null
                onRescheduleTaskToTomorrow(task)
            },
            onLogActivity = { act, mins, amt ->
                activeSheet = null
                onLogActivityQuick(act, mins, amt)
            },
            onUndoActivityToday = { act ->
                activeSheet = null
                onUndoActivityLogToday(act)
            },
            onSetTodayActivityTotal = { act, total ->
                activeSheet = null
                onSetTodayActivityTotal(act, total)
            },
            onEditActivity = { act ->
                activeSheet = null
                onEditActivity(act)
            },
            onDeleteNote = { noteId ->
                activeSheet = null
                onDeleteNote(noteId)
            },
            onAddNoteForItem = { text ->
                onAddInlineNote(text, "Reflection")
                activeSheet = null
            }
        )
    }
}

@Composable
private fun DaySummaryStrip(
    summary: DaySummaryHeader,
    isDark: Boolean
) {
    val spacing = LocalSanctuarySpacing.current
    val emeraldText = adaptiveAccentTextColor(Emerald500, isDark)
    ForgeCard(level = GlassLevel.SUBTLE) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.listRowPaddingH, vertical = spacing.listRowPaddingV),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SummaryMetric(
                label = "Focus",
                value = TimeUtils.formatMinutesToDuration(summary.focusMinutes),
                accent = emeraldText
            )
            SummaryMetric(
                label = "Tasks",
                value = "${summary.tasksDone}/${summary.tasksTotal}",
                accent = MaterialTheme.colorScheme.onSurface
            )
            SummaryMetric(
                label = "Goals",
                value = "${summary.activityGoalsMet}/${summary.activityGoalsTotal}",
                accent = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Emerald500.copy(alpha = if (isDark) 0.16f else 0.11f),
                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "${summary.streakDays}d streak",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = emeraldText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun WeekRibbonStrip(
    days: List<WeekRibbonDay>,
    isTodaySelected: Boolean,
    onSelectDate: (String) -> Unit,
    onJumpToToday: () -> Unit,
    onShiftWeek: (Int) -> Unit
) {
    val radii = LocalSanctuaryRadii.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = { onShiftWeek(-1) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week", modifier = Modifier.size(20.dp))
                }
            }
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                days.forEach { day ->
                    val bgColor = when {
                        day.isSelected -> Emerald600
                        day.isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    }
                    val fgColor = when {
                        day.isSelected -> Color.White
                        day.isToday -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Surface(
                        onClick = { onSelectDate(day.dateKey) },
                        shape = RoundedCornerShape(radii.subtle),
                        color = bgColor,
                        border = if (day.isToday && !day.isSelected) {
                            BorderStroke(1.dp, Emerald500.copy(alpha = 0.6f))
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = day.dayLetter,
                                style = MaterialTheme.typography.labelSmall,
                                color = fgColor.copy(alpha = if (day.isSelected) 0.9f else 0.7f),
                                maxLines = 1
                            )
                            Text(
                                text = day.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = fgColor,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            day.hasFocus -> if (day.isSelected) Color.White else Emerald500
                                            day.hasBlocks -> fgColor.copy(alpha = 0.45f)
                                            else -> Color.Transparent
                                        }
                                    )
                            )
                        }
                    }
                }
            }
            Surface(
                onClick = { onShiftWeek(1) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week", modifier = Modifier.size(20.dp))
                }
            }
        }

        if (!isTodaySelected) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ForgeActionPill(
                    text = "Jump to Today",
                    onClick = onJumpToToday
                )
            }
        }
    }
}

@Composable
private fun AnytimeActivityProgressChip(
    item: AnytimeActivityChip,
    isReadOnly: Boolean,
    isDark: Boolean,
    onQuickLog: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val accent = if (item.isGoalMet) Emerald500 else MaterialTheme.colorScheme.primary
    val textColor = adaptiveAccentTextColor(accent, isDark)
    val countText = buildString {
        append(item.progress)
        if ((item.goalValue ?: 0) > 0) {
            append(" of ")
            append(item.goalValue)
        }
        if (item.isMinutes) append("m")
    }
    Surface(
        onClick = onQuickLog,
        shape = RoundedCornerShape(999.dp),
        color = if (item.isGoalMet) Emerald500.copy(alpha = if (isDark) 0.20f else 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(
            1.dp,
            if (item.isGoalMet) Emerald500.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .semantics { contentDescription = "${item.activity.name} $countText" }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val actIcon = com.focusforge.app.ui.components.PremiumIconCatalog.resolveForActivity(
                context = LocalContext.current,
                activityId = item.activity.id,
                name = item.activity.name,
                isQuitHabit = false
            )
            Icon(
                imageVector = actIcon.vector,
                contentDescription = actIcon.label,
                tint = actIcon.tint,
                modifier = Modifier.size(16.dp)
            )
            if (!isReadOnly) {
                Text(
                    text = if (item.isMinutes) "+15m" else "+1",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = textColor
                )
            }
            Text(
                text = "${item.activity.name} $countText",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Details",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onOpenDetail() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AnytimeTaskRow(
    item: AnytimeTaskItem,
    isReadOnly: Boolean,
    isDark: Boolean,
    onComplete: () -> Unit,
    onTomorrow: () -> Unit,
    onLogStep: () -> Unit,
    onStartFocus: () -> Unit,
    onTapDetail: () -> Unit
) {
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val spacing = LocalSanctuarySpacing.current
    val task = item.task
    val priority = TaskPriority.fromStringOrDefault(task.priority)
    val priorityColor = when (priority) {
        TaskPriority.DO_NOW -> MaterialTheme.colorScheme.error
        TaskPriority.PLAN -> Indigo500
        TaskPriority.QUICK -> Amber500
        TaskPriority.LATER -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val isDone = item.isDone || task.status == TaskStatus.DONE.name
    val rowContent: @Composable () -> Unit = {
        ForgeCard(
            level = GlassLevel.SUBTLE,
            onClick = onTapDetail
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = spacing.minTapTarget)
                    .padding(horizontal = spacing.listRowPaddingH, vertical = spacing.listRowPaddingV),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isReadOnly) {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onComplete()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = if (isDone) "Reopen ${task.title}" else "Complete ${task.title}",
                        tint = adaptiveAccentTextColor(Emerald500, isDark),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = priorityColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = priority.numberedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = adaptiveAccentTextColor(priorityColor, isDark),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                        if (task.groupName.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = task.groupName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        } else if (task.dueDate == null && !task.isRecurring) {
                            Surface(
                                color = Indigo500.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Inbox",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Indigo500,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (task.isRecurring) {
                            Surface(
                                color = Emerald500.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Recurring",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Emerald500,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        task.parsedLabels().take(2).forEach { tag ->
                            Surface(
                                color = Amber500.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Amber500,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (task.checkInCount > 0) {
                            Text(
                                text = "${task.checkInCount}x",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = adaptiveAccentTextColor(Emerald500, isDark)
                            )
                        }
                    }
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (isDone) TextDecoration.LineThrough else null,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDone) 0.62f else 1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = when {
                        isDone -> "Completed • tap check to reopen"
                        item.isOverdue -> "Carried over • tap to complete"
                        item.isInbox -> "Inbox • anytime"
                        else -> "Due ${task.dueDate}"
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isDone -> adaptiveAccentTextColor(Emerald500, isDark)
                            item.isOverdue -> adaptiveAccentTextColor(Amber500, isDark)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
                if (!isReadOnly && !isDone) {
                    ForgeActionPill(
                        text = "+1",
                        isPrimary = false,
                        accentColor = Emerald500,
                        onClick = {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onLogStep()
                        }
                    )
                    ForgeActionPill(
                        text = "▶",
                        isPrimary = true,
                        accentColor = priorityColor,
                        onClick = onStartFocus
                    )
                }
            }
        }
    }

    if (isReadOnly) {
        rowContent()
        return
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onComplete()
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTomorrow()
                }
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            SwipeActionBackdrop(direction = dismissState.dismissDirection, rightLabel = "Done", leftLabel = "Tomorrow")
        },
        content = { rowContent() }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TimelineBlockRow(
    item: DayTimelineItem.TimeBlockItem,
    is24Hour: Boolean,
    isReadOnly: Boolean,
    isDark: Boolean,
    onStart: () -> Unit,
    onSetStatus: (BlockAttendance) -> Unit,
    onLogStartTap: () -> Unit,
    onLogDoneTap: () -> Unit,
    onPickActualTime: (Boolean) -> Unit,
    onRequestSkip: () -> Unit,
    onClick: () -> Unit
) {
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val spacing = LocalSanctuarySpacing.current
    val block = item.segment.block
    val accent = item.blockType.colorToken
    val timeLabel = when (item.trackingMode) {
        BlockTrackingMode.START_ONLY -> "Anchor ${DayTimelineAggregator.formatMinute(item.segment.startMinute, is24Hour)}"
        BlockTrackingMode.DONE_ONLY -> "Target ${DayTimelineAggregator.formatMinute(item.segment.startMinute, is24Hour)}"
        BlockTrackingMode.WINDOW -> "${DayTimelineAggregator.formatMinute(item.segment.startMinute, is24Hour)} – ${DayTimelineAggregator.formatMinute(item.segment.endMinute, is24Hour)}"
    }
    val cardLevel = when {
        item.isNow -> GlassLevel.HERO
        item.isSkipped -> GlassLevel.SUBTLE
        else -> GlassLevel.STANDARD
    }

    val cardContent: @Composable () -> Unit = {
        ForgeCard(
            level = cardLevel,
            accentColor = accent,
            borderColor = when {
                item.isNow -> accent.copy(alpha = 0.72f)
                item.isNext -> accent.copy(alpha = 0.55f)
                item.isSkipped -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                else -> accent.copy(alpha = 0.35f)
            },
            onClick = onClick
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val iconEntry = com.focusforge.app.ui.components.PremiumIconCatalog.resolveIcon(
                            storedKeyOrEmoji = item.categoryEmoji,
                            fallbackLabel = item.categoryName,
                            fallbackType = item.blockType
                        )
                        com.focusforge.app.ui.components.PremiumIconBadge(
                            entry = iconEntry,
                            tintOverride = if (item.categoryName == item.blockType.displayName) accent else iconEntry.tint,
                            size = 24.dp,
                            iconSize = 14.dp
                        )
                        Text(
                            text = item.categoryName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = adaptiveAccentTextColor(accent, isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (item.isNow) {
                            ForgeStatusPill(label = "NOW", active = true, activeColor = accent)
                        } else if (item.isNext) {
                            ForgeStatusPill(label = "NEXT", active = true, activeColor = accent)
                        }
                        when {
                            item.trackingMode == BlockTrackingMode.START_ONLY -> {
                                val sAt = item.run?.startedAt ?: 0L
                                if (sAt > 0L) {
                                    ForgeStatusPill(label = "STARTED ${formatTapTime(sAt, is24Hour)}", active = true, activeColor = Amber500)
                                } else {
                                    ForgeStatusPill(label = "START TAP", active = false)
                                }
                            }
                            item.trackingMode == BlockTrackingMode.DONE_ONLY -> {
                                val eAt = item.run?.endedAt
                                if (eAt != null) {
                                    ForgeStatusPill(label = "DONE ${formatTapTime(eAt, is24Hour)}", active = true, activeColor = Emerald500)
                                } else {
                                    ForgeStatusPill(label = "DONE TAP", active = false)
                                }
                            }
                            item.isSkipped -> ForgeStatusPill(label = "SKIPPED", active = true, activeColor = MaterialTheme.colorScheme.error)
                            item.attendance == BlockAttendance.ATTENDED -> ForgeStatusPill(label = "DONE", active = true, activeColor = Emerald500)
                            item.attendance == BlockAttendance.PARTLY -> ForgeStatusPill(label = "PARTIAL", active = true, activeColor = Amber500)
                            item.attendance == BlockAttendance.NOT_ATTENDED -> ForgeStatusPill(label = "SKIPPED", active = true, activeColor = MaterialTheme.colorScheme.error)
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = block.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (item.isSkipped) 0.65f else 1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.isSkipped && !item.skipReason.isNullOrBlank()) {
                    Text(
                        text = "Skipped • ${item.skipReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = adaptiveAccentTextColor(Amber500, isDark),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (block.purpose.isNotBlank()) {
                    Text(
                        text = block.purpose,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (item.attachedTasks.isNotEmpty() || !isReadOnly) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isReadOnly) {
                            when (item.trackingMode) {
                                BlockTrackingMode.START_ONLY -> {
                                    val started = (item.run?.startedAt ?: 0L) > 0L
                                    ForgeActionPill(
                                        text = if (started) "Started Today • Tap Now" else "Tap Start Now",
                                        isPrimary = !started,
                                        accentColor = Amber500,
                                        onClick = {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onLogStartTap()
                                        }
                                    )
                                    ForgeActionPill(
                                        text = "Actual Time",
                                        isPrimary = false,
                                        accentColor = accent,
                                        onClick = { onPickActualTime(false) }
                                    )
                                    ForgeActionPill(
                                        text = "Start Timer",
                                        isPrimary = false,
                                        accentColor = accent,
                                        onClick = onStart
                                    )
                                    ForgeActionPill(
                                        text = if (item.isSkipped) "Skipped" else "Skip",
                                        isPrimary = item.isSkipped,
                                        accentColor = MaterialTheme.colorScheme.error,
                                        onClick = onRequestSkip
                                    )
                                }
                                BlockTrackingMode.DONE_ONLY -> {
                                    val doneLogged = item.run?.endedAt != null
                                    ForgeActionPill(
                                        text = if (doneLogged) "Done Today • Re-log" else "Tap Done Now",
                                        isPrimary = !doneLogged,
                                        accentColor = Emerald500,
                                        onClick = {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onLogDoneTap()
                                        }
                                    )
                                    ForgeActionPill(
                                        text = "Actual Time",
                                        isPrimary = false,
                                        accentColor = accent,
                                        onClick = { onPickActualTime(true) }
                                    )
                                    ForgeActionPill(
                                        text = "Start Timer",
                                        isPrimary = false,
                                        accentColor = accent,
                                        onClick = onStart
                                    )
                                    if (block.allowPartialAndSkip) {
                                        ForgeActionPill(
                                            text = "Partial",
                                            isPrimary = !item.isSkipped && item.attendance == BlockAttendance.PARTLY,
                                            accentColor = Amber500,
                                            onClick = { onSetStatus(BlockAttendance.PARTLY) }
                                        )
                                    }
                                    ForgeActionPill(
                                        text = if (item.isSkipped) "Skipped" else "Skip",
                                        isPrimary = item.isSkipped,
                                        accentColor = MaterialTheme.colorScheme.error,
                                        onClick = onRequestSkip
                                    )
                                }
                                BlockTrackingMode.WINDOW -> {
                                    ForgeActionPill(
                                        text = "Done",
                                        isPrimary = !item.isSkipped && item.attendance == BlockAttendance.ATTENDED,
                                        accentColor = Emerald500,
                                        onClick = {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetStatus(BlockAttendance.ATTENDED)
                                        }
                                    )
                                    ForgeActionPill(
                                        text = "Partial",
                                        isPrimary = !item.isSkipped && item.attendance == BlockAttendance.PARTLY,
                                        accentColor = Amber500,
                                        onClick = {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetStatus(BlockAttendance.PARTLY)
                                        }
                                    )
                                    ForgeActionPill(
                                        text = if (item.isSkipped || item.attendance == BlockAttendance.NOT_ATTENDED) "Skipped" else "Skip",
                                        isPrimary = item.isSkipped || item.attendance == BlockAttendance.NOT_ATTENDED,
                                        accentColor = MaterialTheme.colorScheme.error,
                                        onClick = {
                                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRequestSkip()
                                        }
                                    )
                                    if (item.isNow) {
                                        ForgeActionPill(
                                            text = "Start Timer",
                                            isPrimary = true,
                                            accentColor = accent,
                                            onClick = onStart
                                        )
                                    }
                                }
                            }
                        }
                        if (item.attachedTasks.isNotEmpty()) {
                            Text(
                                text = "${item.attachedTasks.size} task(s)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }
                }
            }
        }
    }

    if (isReadOnly) {
        cardContent()
        return
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onStart()
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRequestSkip()
                }
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            SwipeActionBackdrop(
                direction = dismissState.dismissDirection,
                rightLabel = "Start",
                leftLabel = if (item.isSkipped) "Restore" else "Skip"
            )
        },
        content = { cardContent() }
    )
}

@Composable
private fun SleepBandCard(
    item: DayTimelineItem.SleepBand,
    is24Hour: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val spacing = LocalSanctuarySpacing.current
    val timeLabel = "${DayTimelineAggregator.formatMinute(item.sortMinuteOfDay, is24Hour)} – ${DayTimelineAggregator.formatMinute(item.endMinuteOfDay, is24Hour)}"
    ForgeCard(
        level = GlassLevel.SUBTLE,
        accentColor = Indigo500,
        borderColor = Indigo500.copy(alpha = 0.45f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.listRowPaddingH, vertical = spacing.listRowPaddingV),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Indigo500.copy(alpha = if (isDark) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.NightsStay,
                    contentDescription = null,
                    tint = Indigo500,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$timeLabel • ${TimeUtils.formatMinutesToDuration(item.sleepMinutes)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            item.qualityRating?.let { rating ->
                ForgeStatusPill(label = "★ $rating/5", active = true, activeColor = Indigo500)
            } ?: ForgeStatusPill(label = "SLEEP", active = true, activeColor = Indigo500)
        }
    }
}

@Composable
private fun NowMarkerRow(formattedTime: String) {
    val resolvedEffects = LocalResolvedEffects.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val showGlow = resolvedEffects == ResolvedEffects.FULL
    val glowModifier = if (showGlow) {
        Modifier.drawWithCache {
            val brush = Brush.radialGradient(
                colors = listOf(
                    Emerald500.copy(alpha = if (isDark) 0.34f else 0.18f),
                    Color.Transparent
                ),
                center = Offset(40.dp.toPx(), size.height / 2f),
                radius = 48.dp.toPx()
            )
            onDrawBehind { drawRect(brush) }
        }
    } else Modifier

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(glowModifier)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Emerald600
        ) {
            Text(
                text = "NOW • $formattedTime",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Emerald500.copy(alpha = 0.75f))
        )
    }
}

@Composable
private fun TimelineSessionCard(
    item: DayTimelineItem.SessionItem,
    is24Hour: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val spacing = LocalSanctuarySpacing.current
    val session = item.session
    val isDeep = session.type == SessionType.DEEP
    val isBreak = session.subject.contains("Break", ignoreCase = true)
    val accent = when {
        isBreak -> Sky500
        isDeep -> Emerald500
        else -> Amber500
    }
    val textAccent = adaptiveAccentTextColor(accent, isDark)
    val range = "${DayTimelineAggregator.formatMinute(item.sortMinuteOfDay, is24Hour)} – ${DayTimelineAggregator.formatMinute(item.endMinuteOfDay, is24Hour)}"

    ForgeCard(
        level = GlassLevel.SUBTLE,
        accentColor = accent,
        borderColor = accent.copy(alpha = 0.35f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.listRowPaddingH, vertical = spacing.listRowPaddingV),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isDeep) Icons.Default.Bolt else Icons.Default.Coffee,
                contentDescription = null,
                tint = textAccent,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.subject,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val cleanTopic = com.focusforge.app.util.ReminderMessageFormatter.cleanDisplayTopic(session.topic)
                Text(
                    text = if (cleanTopic.isNotBlank()) "$range • $cleanTopic" else range,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${session.durationMin}m",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = textAccent
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Amber500, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "${session.focusRating}/5",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineNoteCard(
    item: DayTimelineItem.NoteMarker,
    is24Hour: Boolean,
    isDark: Boolean,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    com.focusforge.app.ui.components.NotePreviewCard(
        note = item.note,
        isDark = isDark,
        onOpen = onOpen,
        onCopy = onCopy,
        onTogglePin = onTogglePin,
        onDelete = onDelete
    )
}

@Composable
private fun SwipeActionBackdrop(
    direction: SwipeToDismissBoxValue,
    rightLabel: String,
    leftLabel: String
) {
    val radii = LocalSanctuaryRadii.current
    val isRight = direction == SwipeToDismissBoxValue.StartToEnd
    val bgColor = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> Emerald500.copy(alpha = 0.22f)
        SwipeToDismissBoxValue.EndToStart -> Amber500.copy(alpha = 0.22f)
        SwipeToDismissBoxValue.Settled -> Color.Transparent
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(radii.standard))
            .background(bgColor)
            .padding(horizontal = 20.dp),
        contentAlignment = if (isRight) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        if (direction != SwipeToDismissBoxValue.Settled) {
            Text(
                text = if (isRight) rightLabel else leftLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isRight) Emerald500 else Amber500
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkipReasonDialog(
    blockName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("Rescheduled to later") }
    val presets = listOf("Rescheduled to later", "Health / Emergency", "Completed earlier")
    ForgeDialogContainer(
        onDismissRequest = onDismiss,
        title = "Skip '$blockName'?",
        subtitle = "Record a short note to keep your timeline honest.",
        accentColor = Amber500,
        content = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    ForgeActionPill(
                        text = preset,
                        isPrimary = reason == preset,
                        accentColor = Amber500,
                        onClick = { reason = preset }
                    )
                }
            }
            ForgeTextField(
                value = reason,
                onValueChange = { reason = it },
                label = "Reason (min 5 chars)",
                singleLine = true
            )
        },
        actions = {
            ForgeButton(
                text = "Cancel",
                style = ForgeButtonStyle.SECONDARY,
                onClick = onDismiss,
                modifier = Modifier.weight(0.4f)
            )
            ForgeButton(
                text = "Confirm Skip",
                accentColor = Amber500,
                enabled = reason.trim().length >= 5,
                onClick = { onConfirm(reason.trim()) },
                modifier = Modifier.weight(0.6f)
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimelineDetailBottomSheet(
    target: SheetTarget,
    is24Hour: Boolean,
    isReadOnly: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onStartBlock: (TimeBlockEntity) -> Unit,
    onEditBlock: (TimeBlockEntity) -> Unit,
    onSetBlockStatus: (TimeBlockEntity, BlockAttendance) -> Unit,
    onLogOneTapStart: (TimeBlockEntity) -> Unit,
    onLogOneTapDone: (TimeBlockEntity) -> Unit,
    onPickActualTime: (TimeBlockEntity, Boolean) -> Unit,
    onPickFinishTime: (TimeBlockEntity) -> Unit,
    onSkipBlock: (TimeBlockEntity) -> Unit,
    onRestoreSkip: (TimeBlockEntity) -> Unit,
    onCompleteTask: (TaskEntity) -> Unit,
    onLogTaskStep: (TaskEntity) -> Unit,
    onStartTimerForTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onRescheduleTask: (TaskEntity) -> Unit,
    onLogActivity: (ActivityEntity, Int?, Int) -> Unit,
    onUndoActivityToday: (ActivityEntity) -> Unit,
    onSetTodayActivityTotal: (ActivityEntity, Int) -> Unit,
    onEditActivity: (ActivityEntity) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAddNoteForItem: (String) -> Unit
) {
    var quickNote by remember { mutableStateOf("") }

    val (title, subtitle, accent) = when (target) {
        is SheetTarget.BlockTarget -> Triple(
            target.item.segment.block.name,
            "${target.item.categoryName} • ${DayTimelineAggregator.formatMinute(target.item.segment.startMinute, is24Hour)} – ${DayTimelineAggregator.formatMinute(target.item.segment.endMinute, is24Hour)}",
            target.item.blockType.colorToken
        )
        is SheetTarget.TaskTarget -> Triple(
            target.item.task.title,
            if (target.item.isInbox) "Inbox Task" else "Due ${target.item.task.dueDate}",
            Emerald500
        )
        is SheetTarget.ActivityTarget -> Triple(
            target.item.activity.name,
            "Progress: ${target.item.progress}${target.item.goalValue?.let { " / $it" } ?: ""}${if (target.item.isMinutes) "m" else ""} (${target.item.periodLabel})",
            Emerald500
        )
        is SheetTarget.SessionTarget -> Triple(
            target.item.session.subject,
            "Logged Session • ${target.item.session.durationMin}m • ★ ${target.item.session.focusRating}/5",
            if (target.item.session.type == SessionType.DEEP) Emerald500 else Amber500
        )
        is SheetTarget.SleepTarget -> Triple(
            target.item.title,
            "${TimeUtils.formatMinutesToDuration(itemDuration(target.item))} • ${if (target.item.isPlannedOnly) "Scheduled" else "Logged"}",
            Indigo500
        )
        is SheetTarget.NoteTarget -> Triple(
            "Daily Note",
            DayTimelineAggregator.formatMinute(target.item.sortMinuteOfDay, is24Hour),
            Emerald500
        )
    }

    ForgeBottomSheet(
        onDismissRequest = onDismiss,
        title = title,
        subtitle = subtitle,
        accentColor = accent
    ) {
        if (isReadOnly) {
            ForgeInfoBanner(
                text = "Past day is read-only (Planned vs Actual review).",
                accentColor = Indigo500
            )
        }

        when (target) {
            is SheetTarget.BlockTarget -> {
                val block = target.item.segment.block
                if (block.purpose.isNotBlank()) {
                    Text(block.purpose, style = MaterialTheme.typography.bodyMedium)
                }
                if (target.item.isSkipped && !target.item.skipReason.isNullOrBlank()) {
                    ForgeInfoBanner(
                        text = "Skipped: ${target.item.skipReason}",
                        accentColor = Amber500
                    )
                }
                if (target.item.attachedTasks.isNotEmpty()) {
                    Text(
                        text = "Tasks: ${target.item.attachedTasks.joinToString(" • ") { it.title }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isReadOnly) {
                    if (target.item.trackingMode == BlockTrackingMode.START_ONLY) {
                        val sAt = target.item.run?.startedAt ?: 0L
                        ForgeButton(
                            text = if (sAt > 0L) "Update Start Time (${formatTapTime(sAt, is24Hour)})" else "Log Start Time Now",
                            glow = sAt == 0L,
                            accentColor = Amber500,
                            onClick = { onLogOneTapStart(block) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        ForgeActionPill(
                            text = "Pick Actual Time Started",
                            accentColor = accent,
                            onClick = { onPickActualTime(block, false) }
                        )
                    } else if (target.item.trackingMode == BlockTrackingMode.DONE_ONLY) {
                        val eAt = target.item.run?.endedAt
                        ForgeButton(
                            text = if (eAt != null) "Done Today (${formatTapTime(eAt, is24Hour)}) • Re-log" else "Mark Done Today (1-Tap)",
                            glow = eAt == null,
                            accentColor = Emerald500,
                            onClick = { onLogOneTapDone(block) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        ForgeActionPill(
                            text = "Pick Actual Done Time",
                            accentColor = accent,
                            onClick = { onPickActualTime(block, true) }
                        )
                    } else {
                        Text(
                            text = "Status Today (tap anytime to fix)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val curAttendance = target.item.attendance ?: BlockAttendance.UNANSWERED
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                BlockAttendance.ATTENDED to "✓ Done",
                                BlockAttendance.PARTLY to "◐ Partial",
                                BlockAttendance.NOT_ATTENDED to "✕ Skipped",
                                BlockAttendance.UNANSWERED to "Reset Pending"
                            ).forEach { (att, label) ->
                                val isSelected = !target.item.isSkipped && curAttendance == att
                                ForgeActionPill(
                                    text = label,
                                    isPrimary = isSelected,
                                    accentColor = when (att) {
                                        BlockAttendance.ATTENDED -> Emerald500
                                        BlockAttendance.PARTLY -> Amber500
                                        BlockAttendance.NOT_ATTENDED -> MaterialTheme.colorScheme.error
                                        BlockAttendance.UNANSWERED -> MaterialTheme.colorScheme.primary
                                    },
                                    onClick = { onSetBlockStatus(block, att) }
                                )
                            }
                        }
                        ForgeActionPill(
                            text = if (target.item.run?.endedAt != null) "Finish Time: ${formatTapTime(target.item.run.endedAt, is24Hour)}" else "Set Exact Finish Time",
                            accentColor = accent,
                            onClick = { onPickFinishTime(block) }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ForgeButton(
                            text = "Start Timer",
                            leadingIcon = Icons.Default.PlayArrow,
                            glow = target.item.trackingMode == BlockTrackingMode.WINDOW,
                            accentColor = accent,
                            onClick = { onStartBlock(block) },
                            modifier = Modifier.weight(1f)
                        )
                        ForgeButton(
                            text = if (target.item.isSkipped) "Restore" else "Skip",
                            style = ForgeButtonStyle.SECONDARY,
                            leadingIcon = Icons.Default.SkipNext,
                            accentColor = Amber500,
                            onClick = {
                                if (target.item.isSkipped) onRestoreSkip(block) else onSkipBlock(block)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ForgeButton(
                        text = "Edit Block & Rules",
                        style = ForgeButtonStyle.SECONDARY,
                        leadingIcon = Icons.Default.Edit,
                        onClick = { onEditBlock(block) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            is SheetTarget.TaskTarget -> {
                val task = target.item.task
                val pri = TaskPriority.fromStringOrDefault(task.priority)
                Text(
                    text = "${pri.shortLabel} (${pri.meaning})" +
                        (if (task.groupName.isNotBlank()) " • Group: ${task.groupName}" else "") +
                        (if (task.checkInCount > 0) " • ${task.checkInCount} check-ins" else ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isReadOnly) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ForgeButton(
                            text = "+1 Step",
                            glow = true,
                            accentColor = Emerald500,
                            onClick = { onLogTaskStep(task) },
                            modifier = Modifier.weight(1f)
                        )
                        ForgeButton(
                            text = "▶ Focus",
                            style = ForgeButtonStyle.SECONDARY,
                            accentColor = Indigo500,
                            onClick = { onStartTimerForTask(task) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ForgeButton(
                            text = "Mark Done",
                            leadingIcon = Icons.Default.CheckCircle,
                            onClick = { onCompleteTask(task) },
                            modifier = Modifier.weight(1f)
                        )
                        ForgeButton(
                            text = "Tomorrow",
                            style = ForgeButtonStyle.SECONDARY,
                            onClick = { onRescheduleTask(task) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ForgeButton(
                        text = "Edit Task",
                        style = ForgeButtonStyle.SECONDARY,
                        leadingIcon = Icons.Default.Edit,
                        onClick = { onEditTask(task) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            is SheetTarget.ActivityTarget -> {
                val act = target.item.activity
                var todayInput by remember(target.item.todayProgress) {
                    mutableStateOf(target.item.todayProgress.toString())
                }
                Text(
                    text = "Logged today: ${target.item.todayProgress}${if (target.item.isMinutes) "m" else ""}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = adaptiveAccentTextColor(Emerald500, isDark)
                )
                if (!isReadOnly) {
                    val isStepsUnit = !target.item.isMinutes && act.nextSteps.trim().equals("steps", ignoreCase = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ForgeButton(
                            text = if (target.item.isMinutes) "Log +15m" else "Log +1",
                            glow = true,
                            onClick = { onLogActivity(act, if (target.item.isMinutes) 15 else null, 1) },
                            modifier = Modifier.weight(1f)
                        )
                        ForgeButton(
                            text = "Undo Last",
                            style = ForgeButtonStyle.SECONDARY,
                            enabled = target.item.todayProgress > 0,
                            onClick = { onUndoActivityToday(act) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quickAmounts = when {
                            target.item.isMinutes -> listOf(30 to "+30m", 45 to "+45m", 60 to "+60m", 90 to "+90m")
                            isStepsUnit -> listOf(1000 to "+1,000", 2500 to "+2,500", 5000 to "+5,000", 10000 to "+10,000")
                            else -> listOf(5 to "+5", 10 to "+10", 25 to "+25", 50 to "+50")
                        }
                        quickAmounts.forEach { (amt, lbl) ->
                            ForgeActionPill(
                                text = lbl,
                                isPrimary = false,
                                accentColor = Emerald500,
                                onClick = {
                                    if (target.item.isMinutes) {
                                        onLogActivity(act, amt, 1)
                                    } else {
                                        onLogActivity(act, null, amt)
                                    }
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ForgeTextField(
                            value = todayInput,
                            onValueChange = { raw -> todayInput = raw.filter { it.isDigit() }.take(6) },
                            label = if (target.item.isMinutes) "Set Today (min)" else "Set Today (${act.nextSteps.trim().ifBlank { "count" }})",
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        ForgeActionPill(
                            text = "Apply",
                            isPrimary = true,
                            onClick = {
                                val parsed = todayInput.toIntOrNull() ?: 0
                                onSetTodayActivityTotal(act, parsed)
                            }
                        )
                        if (target.item.todayProgress > 0) {
                            ForgeActionPill(
                                text = "Reset 0",
                                onClick = { onSetTodayActivityTotal(act, 0) }
                            )
                        }
                    }
                    ForgeButton(
                        text = "Edit Activity Details",
                        style = ForgeButtonStyle.SECONDARY,
                        leadingIcon = Icons.Default.Edit,
                        onClick = { onEditActivity(act) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            is SheetTarget.SessionTarget -> {
                val cleanTopic = com.focusforge.app.util.ReminderMessageFormatter.cleanDisplayTopic(target.item.session.topic)
                if (cleanTopic.isNotBlank()) {
                    Text(cleanTopic, style = MaterialTheme.typography.bodyMedium)
                }
            }
            is SheetTarget.SleepTarget -> {
                if (target.item.qualityNote.isNotBlank()) {
                    Text(target.item.qualityNote, style = MaterialTheme.typography.bodyMedium)
                }
                if (!isReadOnly && target.item.sourceBlock != null) {
                    ForgeButton(
                        text = "Edit Sleep Block",
                        style = ForgeButtonStyle.SECONDARY,
                        leadingIcon = Icons.Default.Edit,
                        accentColor = Indigo500,
                        onClick = { onEditBlock(target.item.sourceBlock) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            is SheetTarget.NoteTarget -> {
                Text(target.item.note.text, style = MaterialTheme.typography.bodyLarge)
                if (!isReadOnly) {
                    ForgeButton(
                        text = "Delete Note",
                        style = ForgeButtonStyle.SECONDARY,
                        accentColor = MaterialTheme.colorScheme.error,
                        onClick = { onDeleteNote(target.item.note.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (!isReadOnly && target !is SheetTarget.NoteTarget) {
            ForgeTextField(
                value = quickNote,
                onValueChange = { quickNote = it },
                label = "Add note about this",
                placeholder = "Optional reflection..."
            )
            if (quickNote.trim().isNotEmpty()) {
                ForgeButton(
                    text = "Save Note",
                    onClick = { onAddNoteForItem("$title: ${quickNote.trim()}") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun itemDuration(item: DayTimelineItem.SleepBand): Int = item.sleepMinutes

private fun formatTapTime(epochMillis: Long, is24Hour: Boolean): String {
    val pattern = if (is24Hour) "HH:mm" else "h:mm a"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochMillis))
}
