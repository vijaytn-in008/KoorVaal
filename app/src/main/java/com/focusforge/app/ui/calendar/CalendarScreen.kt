package com.focusforge.app.ui.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TaskPriority
import com.focusforge.app.data.local.entity.TaskStatus
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.scheduling.PendingAttendancePrompt
import com.focusforge.app.scheduling.PendingSleepPrompt
import com.focusforge.app.ui.components.ForgeActionPill
import com.focusforge.app.ui.components.ForgeButton
import com.focusforge.app.ui.components.ForgeButtonStyle
import com.focusforge.app.ui.components.ForgeCard
import com.focusforge.app.ui.components.ForgeDialogContainer
import com.focusforge.app.ui.components.ForgeTopBar
import com.focusforge.app.ui.components.SanctuaryAmbientBackground
import com.focusforge.app.ui.components.StrictWeakeningGateDialog
import com.focusforge.app.ui.components.adaptiveAccentTextColor
import com.focusforge.app.ui.theme.Amber500
import com.focusforge.app.ui.theme.Emerald500
import com.focusforge.app.ui.theme.Emerald600
import com.focusforge.app.ui.theme.GlassLevel
import com.focusforge.app.ui.theme.Indigo500
import com.focusforge.app.ui.theme.LocalQuickAddController
import com.focusforge.app.ui.theme.LocalSanctuarySpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    unifiedDayViewModel: UnifiedDayViewModel = androidx.hilt.navigation.compose.hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val dayUiState by unifiedDayViewModel.uiState.collectAsState()
    val pendingWidgetAction by com.focusforge.app.widget.WidgetActionBus.pendingAction.collectAsState()
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                unifiedDayViewModel.refreshLocalSnapshots()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    androidx.compose.runtime.LaunchedEffect(pendingWidgetAction) {
        val draftTitle = com.focusforge.app.widget.WidgetActionBus.pendingDraftTitle.orEmpty()
        val fromQuickAdd = com.focusforge.app.widget.WidgetActionBus.pendingFromQuickAdd
        when (pendingWidgetAction) {
            com.focusforge.app.widget.KoorVaalWidgetUpdater.ACTION_CREATE_BLOCK -> {
                viewModel.openCreateFlow(CreateItemKind.EVENT, initialTitle = draftTitle, fromQuickAdd = fromQuickAdd)
                com.focusforge.app.widget.WidgetActionBus.consume()
            }
            com.focusforge.app.widget.KoorVaalWidgetUpdater.ACTION_CREATE_TASK -> {
                viewModel.setSection(ScheduleSection.TASKS)
                viewModel.openCreateFlow(CreateItemKind.TASK, initialTitle = draftTitle, fromQuickAdd = fromQuickAdd)
                com.focusforge.app.widget.WidgetActionBus.consume()
            }
            com.focusforge.app.widget.KoorVaalWidgetUpdater.ACTION_LOG_ACTIVITY -> {
                viewModel.setSection(ScheduleSection.ACTIVITIES)
                viewModel.openCreateFlow(CreateItemKind.ACTIVITY, initialTitle = draftTitle, fromQuickAdd = fromQuickAdd)
                com.focusforge.app.widget.WidgetActionBus.consume()
            }
        }
    }

    uiState.pendingWeakeningChange?.let { pending ->
        StrictWeakeningGateDialog(
            pending = pending,
            onConfirm = viewModel::confirmPendingWeakening,
            onCancel = viewModel::cancelPendingWeakening
        )
    }

    uiState.completingTask?.let { task ->
        TaskCompletionDialog(
            task = task,
            onSave = { note, status, nextAction, addFollowUp ->
                viewModel.submitTaskCompletion(task, note, status, nextAction, addFollowUp)
            },
            onSkip = viewModel::skipTaskCompletion
        )
    }

    uiState.pendingAttendance?.let { prompt ->
        EventAttendanceDialog(
            prompt = prompt,
            onSubmit = { att, note -> viewModel.submitAttendance(prompt, att, note) },
            onSkip = viewModel::dismissAttendance
        )
    }

    uiState.pendingSleep?.let { prompt ->
        SleepCompletionDialog(
            prompt = prompt,
            is24HourDevice = uiState.is24HourDevice,
            onSave = { completedAsSched, asleepMin, awakeMin, quality, note ->
                viewModel.submitSleepLog(prompt, completedAsSched, asleepMin, awakeMin, quality, note)
            },
            onSkip = viewModel::dismissSleepPrompt
        )
    }

    var taskToDelete by remember { mutableStateOf<TaskEntity?>(null) }
    var activityToDelete by remember { mutableStateOf<com.focusforge.app.data.local.entity.ActivityEntity?>(null) }

    taskToDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { taskToDelete = null },
            title = { Text("Delete Task '${task.title}'?") },
            text = {
                Text("Do you want to keep the completion status & history for this task?")
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.deleteTask(task, keepStatus = false)
                            taskToDelete = null
                        }
                    ) {
                        Text("No", color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = {
                            viewModel.deleteTask(task, keepStatus = true)
                            taskToDelete = null
                        }
                    ) {
                        Text("Yes, Keep")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { taskToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    activityToDelete?.let { act ->
        AlertDialog(
            onDismissRequest = { activityToDelete = null },
            title = { Text("Delete Activity '${act.name}'?") },
            text = {
                Text("Do you want to keep your past status & progress logs for this activity?")
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.deleteActivity(act, keepStatus = false)
                            activityToDelete = null
                        }
                    ) {
                        Text("No", color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = {
                            viewModel.deleteActivity(act, keepStatus = true)
                            activityToDelete = null
                        }
                    ) {
                        Text("Yes, Keep")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { activityToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    val quickAddController = LocalQuickAddController.current
    if (uiState.isEditorOpen) {
        BackHandler { viewModel.closeEditor() }
        DisposableEffect(quickAddController) {
            quickAddController?.pushSuppress()
            onDispose { quickAddController?.popSuppress() }
        }
        BlockEditorScreen(
            createKind = uiState.createKind,
            openedFromQuickAdd = uiState.openedFromQuickAdd,
            eventState = uiState.editor,
            taskState = uiState.taskDraft,
            activityState = uiState.activityDraft,
            customCategories = uiState.customCategories,
            editingCustomCategory = uiState.editingCustomCategory,
            activities = uiState.activityItems.map { it.activity }.filter { it.goalType != ActivityGoalType.AVOID_ZERO.name },
            availableBlocks = uiState.allBlocks,
            allTasks = uiState.allTasks,
            installedApps = uiState.installedApps,
            appCategories = uiState.appCategories,
            is24HourDevice = uiState.is24HourDevice,
            showCustomCategoryDialog = uiState.showCustomCategoryDialog,
            onSelectKind = viewModel::setCreateKind,
            onUpdateEvent = viewModel::updateEditor,
            onUpdateTask = viewModel::updateTaskDraft,
            onUpdateActivity = viewModel::updateActivityDraft,
            onToggleDay = viewModel::toggleDay,
            onSaveEvent = viewModel::saveEditorBlock,
            onSaveTask = viewModel::saveTaskFromFlow,
            onSaveActivity = viewModel::saveActivityFromFlow,
            onDeleteEvent = viewModel::deleteEditingBlock,
            onOpenCustomCategoryDialog = viewModel::setShowCustomCategoryDialog,
            onSaveCustomCategory = viewModel::saveCustomCategory,
            onDeleteCustomCategory = viewModel::deleteCustomCategory,
            onSaveDraft = viewModel::saveCurrentAsDraft,
            onResumeDraft = viewModel::resumeDraft,
            onDeleteDraft = viewModel::deleteDraft,
            onDismiss = viewModel::closeEditor
        )
        return
    }

    val spacing = LocalSanctuarySpacing.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val hostActivity = ctx as? androidx.fragment.app.FragmentActivity
    var showPrivateHabitVault by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                showPrivateHabitVault = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openPrivateHabitVault = remember(hostActivity) {
        {
            if (hostActivity != null) {
                val bm = androidx.biometric.BiometricManager.from(hostActivity)
                val authTypes = androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                if (bm.canAuthenticate(authTypes) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) {
                    val prompt = androidx.biometric.BiometricPrompt(
                        hostActivity,
                        androidx.core.content.ContextCompat.getMainExecutor(hostActivity),
                        object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                                showPrivateHabitVault = true
                            }
                        }
                    )
                    val info = androidx.biometric.BiometricPrompt.PromptInfo.Builder()
                        .setTitle("Private Vault")
                        .setSubtitle("Authenticate to open hidden items")
                        .setAllowedAuthenticators(authTypes)
                        .build()
                    prompt.authenticate(info)
                } else {
                    showPrivateHabitVault = true
                }
            } else {
                showPrivateHabitVault = true
            }
        }
    }

    SanctuaryAmbientBackground {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            ForgeTopBar(
                title = "Schedule",
                subtitle = when (uiState.activeSection) {
                    ScheduleSection.CALENDAR -> "Time blocks & daily focus flow"
                    ScheduleSection.TASKS -> "Open & upcoming tasks"
                    ScheduleSection.ACTIVITIES -> "Daily & weekly habits"
                },
                action = {
                    if (uiState.activeSection == ScheduleSection.CALENDAR) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(
                                        CalendarViewMode.TIMELINE to "Today",
                                        CalendarViewMode.WEEKLY to "Week",
                                        CalendarViewMode.MONTHLY to "Month",
                                        CalendarViewMode.YEARLY to "Year"
                                    ).forEach { (mode, label) ->
                                        val sel = uiState.viewMode == mode || (mode == CalendarViewMode.WEEKLY && uiState.viewMode == CalendarViewMode.DAY_DETAIL)
                                        Surface(
                                            onClick = { viewModel.setViewMode(mode) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (sel) Emerald600 else Color.Transparent,
                                            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            ForgeActionPill(
                                text = "+ New",
                                isPrimary = true,
                                onClick = { viewModel.openCreateFlow(CreateItemKind.EVENT) }
                            )
                        }
                    } else {
                        ForgeActionPill(
                            text = if (uiState.activeSection == ScheduleSection.TASKS) "+ New Task" else "+ New Activity",
                            isPrimary = true,
                            onClick = {
                                val defaultKind = when (uiState.activeSection) {
                                    ScheduleSection.TASKS -> CreateItemKind.TASK
                                    ScheduleSection.ACTIVITIES -> CreateItemKind.ACTIVITY
                                    ScheduleSection.CALENDAR -> uiState.createKind
                                }
                                viewModel.openCreateFlow(initialKind = defaultKind)
                            }
                        )
                    }
                }
            )

            // Segmented control: Calendar | Tasks | Activities
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenPaddingHorizontal, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ScheduleSection.entries.forEach { section ->
                        val selected = uiState.activeSection == section
                        @OptIn(ExperimentalFoundationApi::class)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) Emerald600 else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 40.dp)
                                .combinedClickable(
                                    onClick = { viewModel.setSection(section) },
                                    onDoubleClick = {
                                        if (section == ScheduleSection.ACTIVITIES) {
                                            openPrivateHabitVault()
                                        }
                                    }
                                )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = section.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            when (uiState.activeSection) {
                ScheduleSection.CALENDAR -> {
                    val customCatMap = remember(uiState.customCategories) {
                        uiState.customCategories.associateBy { it.id }
                    }
                    when (uiState.viewMode) {
                        CalendarViewMode.TIMELINE -> {
                            UnifiedDayTimelineView(
                                uiState = dayUiState,
                                onSelectDate = unifiedDayViewModel::selectDate,
                                onJumpToToday = unifiedDayViewModel::jumpToToday,
                                onShiftWeek = unifiedDayViewModel::shiftWeek,
                                onSelectFilter = unifiedDayViewModel::selectFilter,
                                onTickNow = unifiedDayViewModel::tickNow,
                                onStartTimerForBlock = { block ->
                                    viewModel.startTimerForBlock(block)
                                    unifiedDayViewModel.refreshLocalSnapshots()
                                },
                                onEditBlock = viewModel::openEditBlockEditor,
                                onSetBlockStatus = unifiedDayViewModel::setBlockStatusForToday,
                                onLogOneTapStart = unifiedDayViewModel::logOneTapStart,
                                onLogOneTapDone = unifiedDayViewModel::logOneTapDone,
                                onSetBlockFinishedTime = unifiedDayViewModel::logBlockFinishedAt,
                                onSkipBlockWithReason = unifiedDayViewModel::skipBlockWithReason,
                                onRestoreSkippedBlock = unifiedDayViewModel::restoreSkippedBlock,
                                onTickTask = viewModel::onTickTask,
                                onLogTaskStep = unifiedDayViewModel::logTaskStep,
                                onStartTimerForTask = unifiedDayViewModel::startTimerForTask,
                                onEditTask = viewModel::openEditTaskEditor,
                                onRescheduleTaskToTomorrow = unifiedDayViewModel::rescheduleTaskToTomorrow,
                                onLogActivityQuick = { act, mins, amt -> viewModel.logActivityQuick(act, mins, amt) },
                                onUndoActivityLogToday = unifiedDayViewModel::undoLastActivityLogToday,
                                onSetTodayActivityTotal = unifiedDayViewModel::setTodayActivityTotal,
                                onEditActivity = viewModel::openEditActivityEditor,
                                onAddInlineNote = unifiedDayViewModel::addInlineNote,
                                onDeleteNote = unifiedDayViewModel::deleteNote,
                                onAddNewBlockForDay = { isoDay ->
                                    viewModel.openCreateFlow(CreateItemKind.EVENT, isoDay)
                                },
                                onAddNewTask = {
                                    viewModel.openCreateFlow(CreateItemKind.TASK)
                                },
                                onAddNewActivity = {
                                    viewModel.openCreateFlow(CreateItemKind.ACTIVITY)
                                }
                            )
                        }
                        CalendarViewMode.WEEKLY -> {
                            WeeklyCalendarView(
                                todayIso = uiState.todayIso,
                                currentMinuteOfDay = uiState.currentMinuteOfDay,
                                is24HourDevice = uiState.is24HourDevice,
                                activeBlockId = uiState.activeBlock?.block?.id,
                                customCategories = customCatMap,
                                segmentsForDay = { isoDay -> viewModel.segmentsForDay(isoDay) },
                                onDayHeaderClick = { isoDay ->
                                    viewModel.selectDay(isoDay)
                                    viewModel.setViewMode(CalendarViewMode.DAY_DETAIL)
                                },
                                onEmptySlotClick = { isoDay, startMin ->
                                    viewModel.openCreateFlow(CreateItemKind.EVENT, isoDay, startMin)
                                },
                                onBlockClick = viewModel::openEditBlockEditor
                            )
                        }
                        CalendarViewMode.DAY_DETAIL -> {
                            val selectedDateKey = remember(uiState.selectedDayIso, uiState.todayIso) {
                                val c = java.util.Calendar.getInstance()
                                val diff = (uiState.selectedDayIso - uiState.todayIso + 7) % 7
                                c.add(java.util.Calendar.DAY_OF_YEAR, diff)
                                com.focusforge.app.scheduling.ActivityProgressCalculator.dateKey(c.timeInMillis)
                            }
                            val dayTasksForDetail = remember(uiState.allTasks, selectedDateKey, uiState.selectedDayIso, uiState.todayIso) {
                                uiState.allTasks.filter { t ->
                                    if (t.deleted) return@filter false
                                    val doneOnDay = t.status == TaskStatus.DONE.name && t.doneAt?.let { ms ->
                                        ActivityProgressCalculator.dateKey(ms) == selectedDateKey
                                    } == true
                                    val dueOrSchedOnDay = t.dueDate == selectedDateKey || t.scheduledDate == selectedDateKey
                                    val openTodayInbox = uiState.selectedDayIso == uiState.todayIso &&
                                        t.dueDate == null &&
                                        t.status != TaskStatus.DONE.name
                                    doneOnDay || dueOrSchedOnDay || openTodayInbox
                                }.sortedWith(
                                    compareBy<TaskEntity> { it.status == TaskStatus.DONE.name }
                                        .thenBy { TaskPriority.fromStringOrDefault(it.priority).sortOrder }
                                )
                            }
                            DayDetailView(
                                selectedDayIso = uiState.selectedDayIso,
                                todayIso = uiState.todayIso,
                                is24HourDevice = uiState.is24HourDevice,
                                activeBlockId = uiState.activeBlock?.block?.id,
                                customCategories = customCatMap,
                                blocks = viewModel.blocksForDay(uiState.selectedDayIso, selectedDateKey),
                                dayTasks = dayTasksForDetail,
                                tasksForBlock = viewModel::tasksForBlock,
                                onSelectDay = viewModel::selectDay,
                                onAddBlockForDay = { isoDay -> viewModel.openCreateFlow(CreateItemKind.EVENT, isoDay) },
                                onBlockClick = viewModel::openEditBlockEditor,
                                onToggleEnabled = viewModel::toggleBlockEnabled,
                                onStartTimerForBlock = viewModel::startTimerForBlock,
                                onTickTask = viewModel::onTickTask,
                                onSetBlockStatusForToday = viewModel::setBlockStatusForToday,
                                onLogOneTapStart = { blk -> viewModel.logOneTapStart(blk) },
                                onLogOneTapDone = { blk -> viewModel.logOneTapDone(blk) },
                                onLogOneTapStartAt = { blk, min -> viewModel.logOneTapStart(blk, selectedDateKey, min) },
                                onLogOneTapDoneAt = { blk, min -> viewModel.logOneTapDone(blk, selectedDateKey, min) },
                                onSetBlockFinishedTime = { blk, min -> viewModel.logBlockFinishedAt(blk, selectedDateKey, min) },
                                blockRunsById = if (uiState.selectedDayIso == uiState.todayIso) uiState.todayBlockRuns else emptyMap()
                            )
                        }
                        CalendarViewMode.MONTHLY -> {
                            MonthlyCalendarView(
                                is24HourDevice = uiState.is24HourDevice,
                                activeBlockId = uiState.activeBlock?.block?.id,
                                customCategories = customCatMap,
                                allBlocks = uiState.allBlocks,
                                allRuns = uiState.allRuns,
                                blocksForDay = { isoDay, dateKey -> viewModel.blocksForDay(isoDay, dateKey) },
                                onDaySelected = viewModel::selectDay,
                                onBlockClick = viewModel::openEditBlockEditor,
                                onAddBlockForDay = { isoDay -> viewModel.openCreateFlow(CreateItemKind.EVENT, isoDay) },
                                onSetBlockStatusForDate = viewModel::setBlockStatusForDate,
                                onLogOneTapStart = viewModel::logOneTapStart,
                                onLogOneTapDone = viewModel::logOneTapDone,
                                onStartTimerForBlock = viewModel::startTimerForBlock
                            )
                        }
                        CalendarViewMode.YEARLY -> {
                            YearlyCalendarView(
                                allBlocks = uiState.allBlocks,
                                allRuns = uiState.allRuns,
                                allSessions = uiState.allSessions,
                                allTasks = uiState.allTasks,
                                allActivityLogs = uiState.allActivityLogs,
                                onOpenDateInTimeline = { dateKey ->
                                    unifiedDayViewModel.selectDate(dateKey)
                                    viewModel.setViewMode(CalendarViewMode.TIMELINE)
                                }
                            )
                        }
                    }
                }
                ScheduleSection.TASKS -> {
                    TasksListView(
                        tasks = uiState.allTasks,
                        onTickTask = viewModel::onTickTask,
                        onLogTaskStep = viewModel::logTaskStep,
                        onStartTimerForTask = viewModel::startTimerForTask,
                        onEditTask = viewModel::openEditTaskEditor,
                        onDeleteTask = { taskToDelete = it },
                        onAddTask = { viewModel.openCreateFlow(CreateItemKind.TASK) }
                    )
                }
                ScheduleSection.ACTIVITIES -> {
                    ActivitiesListView(
                        items = uiState.activityItems,
                        onLogQuick = { act, mins, amt -> viewModel.logActivityQuick(act, mins, amt) },
                        onUndoToday = { act -> viewModel.undoLastActivityLogToday(act, isResisted = false) },
                        onSetTodayTotal = { act, total -> viewModel.setTodayActivityTotal(act, total) },
                        onChooseNextGoal = viewModel::chooseNextGoal,
                        onDismissNextGoal = viewModel::dismissNextGoal,
                        onEditActivity = viewModel::openEditActivityEditor,
                        onDeleteActivity = { activityToDelete = it },
                        onAddActivity = { viewModel.openCreateFlow(CreateItemKind.ACTIVITY) },
                        onOpenPrivateVault = openPrivateHabitVault
                    )
                }
            }
        }

        if (showPrivateHabitVault) {
            val badItems = uiState.activityItems.filter {
                it.activity.goalType == ActivityGoalType.AVOID_ZERO.name
            }
            PrivateHabitVaultDialog(
                badItems = badItems,
                onLogSlip = { act -> viewModel.logActivityQuick(act) },
                onUndoSlip = { act -> viewModel.undoLastActivityLogToday(act, isResisted = false) },
                onLogResisted = { act -> viewModel.logActivityResisted(act) },
                onUndoResisted = { act -> viewModel.undoLastActivityLogToday(act, isResisted = true) },
                onLogCleanDay = { act -> viewModel.logActivityCleanDay(act) },
                onUndoCleanDay = { act ->
                    viewModel.undoLastActivityLogToday(
                        act,
                        exactSource = com.focusforge.app.data.local.entity.ActivityLogSource.CLEAN_DAY
                    )
                },
                onEditActivity = { act ->
                    showPrivateHabitVault = false
                    viewModel.openEditActivityEditor(act)
                },
                onDeleteActivity = { act ->
                    showPrivateHabitVault = false
                    activityToDelete = act
                },
                onDismiss = { showPrivateHabitVault = false }
            )
        }
    }
}

private enum class TaskOrganizationMode(val label: String) {
    TODAY("Today"),
    BY_PRIORITY("Priority"),
    BY_GROUP("Groups"),
    BY_DATE("Dates"),
    COMPLETED("Completed")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TasksListView(
    tasks: List<TaskEntity>,
    onTickTask: (TaskEntity) -> Unit,
    onLogTaskStep: (TaskEntity) -> Unit,
    onStartTimerForTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onAddTask: () -> Unit
) {
    if (tasks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("No tasks yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Capture a prioritized task in seconds — group related work or track 1-tap steps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onAddTask) { Text("Add Task") }
            }
        }
        return
    }

    val todayKey = remember { ActivityProgressCalculator.dateKey(System.currentTimeMillis()) }
    var orgMode by rememberSaveable { mutableStateOf(TaskOrganizationMode.TODAY) }
    var selectedGroupFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var groupMenuExpanded by remember { mutableStateOf(false) }

    val availableGroups = remember(tasks) {
        tasks.mapNotNull { it.groupName.trim().takeIf { g -> g.isNotEmpty() } }.distinct().sorted()
    }
    val hasUngrouped = remember(tasks) { tasks.any { it.groupName.isBlank() } }
    val filteredTasks = remember(tasks, selectedGroupFilter, searchQuery) {
        val activeFilter = selectedGroupFilter
        val q = searchQuery.trim().lowercase()
        tasks.filter { task ->
            val groupMatch = when {
                activeFilter == null -> true
                activeFilter == "Ungrouped" -> task.groupName.isBlank()
                else -> task.groupName.equals(activeFilter, ignoreCase = true)
            }
            val queryMatch = if (q.isEmpty()) true else {
                task.title.lowercase().contains(q) ||
                    task.groupName.lowercase().contains(q) ||
                    task.location.lowercase().contains(q) ||
                    task.nextSteps.lowercase().contains(q)
            }
            groupMatch && queryMatch
        }
    }
    val activeOnlyTasks = remember(filteredTasks) {
        filteredTasks.filter { it.status != TaskStatus.DONE.name }
    }
    val completedTasks = remember(filteredTasks) {
        filteredTasks.filter { it.status == TaskStatus.DONE.name }
            .sortedByDescending { it.doneAt ?: it.updatedAt }
    }
    val todayAllTasks = remember(filteredTasks, todayKey) {
        filteredTasks.filter { task ->
            val doneToday = task.status == TaskStatus.DONE.name && task.doneAt?.let {
                ActivityProgressCalculator.dateKey(it) == todayKey
            } == true
            val dueToday = task.dueDate == todayKey || task.scheduledDate == todayKey
            val overdueOpen = task.status != TaskStatus.DONE.name && task.dueDate != null && task.dueDate < todayKey
            val inboxOpen = task.status != TaskStatus.DONE.name && task.dueDate == null
            doneToday || dueToday || overdueOpen || inboxOpen
        }.sortedWith(
            compareBy<TaskEntity> { it.status == TaskStatus.DONE.name }
                .thenBy { TaskPriority.fromStringOrDefault(it.priority).sortOrder }
                .thenByDescending { it.createdAt }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "tasks_search_bar") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search tasks by title, group, or place...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search tasks") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "tasks_full_form_cta") {
            ForgeCard(
                level = GlassLevel.SUBTLE,
                borderColor = Emerald500.copy(alpha = 0.35f),
                onClick = onAddTask
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Plan a Task with Priority & Group",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pick Do Now, Plan, Quick or Later • group tasks • log 1-tap steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ForgeActionPill(
                        text = "+ Plan Task",
                        isPrimary = true,
                        onClick = onAddTask
                    )
                }
            }
        }

        item(key = "tasks_org_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TaskOrganizationMode.entries.forEach { mode ->
                        val badgeCount = when (mode) {
                            TaskOrganizationMode.TODAY -> todayAllTasks.size
                            TaskOrganizationMode.COMPLETED -> completedTasks.size
                            else -> null
                        }
                        FilterChip(
                            selected = orgMode == mode,
                            onClick = { orgMode = mode },
                            label = {
                                Text(if (badgeCount != null) "${mode.label} ($badgeCount)" else mode.label)
                            }
                        )
                    }
                }
                if (availableGroups.isNotEmpty() || hasUngrouped) {
                    ExposedDropdownMenuBox(
                        expanded = groupMenuExpanded,
                        onExpandedChange = { groupMenuExpanded = !groupMenuExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val activeGroupLabel = when (selectedGroupFilter) {
                            null -> "All Groups (${tasks.size})"
                            "Ungrouped" -> "Ungrouped (${tasks.count { it.groupName.isBlank() }})"
                            else -> "$selectedGroupFilter (${tasks.count { it.groupName.equals(selectedGroupFilter, ignoreCase = true) }})"
                        }
                        OutlinedTextField(
                            value = activeGroupLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Filter by Group") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupMenuExpanded) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = groupMenuExpanded,
                            onDismissRequest = { groupMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Groups (${tasks.size})") },
                                onClick = {
                                    selectedGroupFilter = null
                                    groupMenuExpanded = false
                                }
                            )
                            if (hasUngrouped) {
                                DropdownMenuItem(
                                    text = { Text("Ungrouped (${tasks.count { it.groupName.isBlank() }})") },
                                    onClick = {
                                        selectedGroupFilter = "Ungrouped"
                                        groupMenuExpanded = false
                                    }
                                )
                            }
                            availableGroups.forEach { grp ->
                                val cnt = tasks.count { it.groupName.equals(grp, ignoreCase = true) }
                                DropdownMenuItem(
                                    text = { Text("$grp ($cnt)") },
                                    onClick = {
                                        selectedGroupFilter = grp
                                        groupMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        when (orgMode) {
            TaskOrganizationMode.TODAY -> {
                val todayOpen = todayAllTasks.filter { it.status != TaskStatus.DONE.name }
                val todayDone = todayAllTasks.filter { it.status == TaskStatus.DONE.name }
                if (todayAllTasks.isEmpty()) {
                    item(key = "today_empty") {
                        Text(
                            text = "No tasks due or completed today.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                } else {
                    if (todayOpen.isNotEmpty()) {
                        item(key = "today_open_header") {
                            Text(
                                text = "Today • Remaining (${todayOpen.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(todayOpen, key = { it.id }) { task ->
                            TaskRowCard(
                                task = task,
                                onTick = { onTickTask(task) },
                                onLogStep = { onLogTaskStep(task) },
                                onStartFocus = { onStartTimerForTask(task) },
                                onEdit = { onEditTask(task) },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }
                    if (todayDone.isNotEmpty()) {
                        item(key = "today_done_header") {
                            Text(
                                text = "Today • Completed (${todayDone.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Emerald500
                            )
                        }
                        items(todayDone, key = { "today_done_${it.id}" }) { task ->
                            TaskRowCard(
                                task = task,
                                onTick = { onTickTask(task) },
                                onLogStep = { onLogTaskStep(task) },
                                onStartFocus = { onStartTimerForTask(task) },
                                onEdit = { onEditTask(task) },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }
                }
            }
            TaskOrganizationMode.BY_PRIORITY -> {
                TaskPriority.entries.forEach { pri ->
                    val bucket = activeOnlyTasks.filter {
                        TaskPriority.fromStringOrDefault(it.priority) == pri
                    }
                    if (bucket.isNotEmpty()) {
                        item(key = "pri_header_${pri.name}") {
                            Text(
                                text = "${pri.shortLabel} (${pri.meaning}) • ${bucket.size}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = when (pri) {
                                    TaskPriority.DO_NOW -> MaterialTheme.colorScheme.error
                                    TaskPriority.PLAN -> Indigo500
                                    TaskPriority.QUICK -> Amber500
                                    TaskPriority.LATER -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        items(bucket, key = { it.id }) { task ->
                            TaskRowCard(
                                task = task,
                                onTick = { onTickTask(task) },
                                onLogStep = { onLogTaskStep(task) },
                                onStartFocus = { onStartTimerForTask(task) },
                                onEdit = { onEditTask(task) },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }
                }
            }
            TaskOrganizationMode.BY_GROUP -> {
                val grouped = activeOnlyTasks.groupBy { it.groupName.trim().ifBlank { "General / Inbox" } }
                    .toSortedMap(compareBy<String> { it == "General / Inbox" }.thenBy { it })
                grouped.forEach { (grpName, grpTasks) ->
                    item(key = "grp_header_$grpName") {
                        Text(
                            text = "$grpName • ${grpTasks.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(
                        grpTasks.sortedBy { TaskPriority.fromStringOrDefault(it.priority).sortOrder },
                        key = { it.id }
                    ) { task ->
                        TaskRowCard(
                            task = task,
                            onTick = { onTickTask(task) },
                            onLogStep = { onLogTaskStep(task) },
                            onStartFocus = { onStartTimerForTask(task) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task) }
                        )
                    }
                }
            }
            TaskOrganizationMode.BY_DATE -> {
                val scheduled = activeOnlyTasks.filter { it.dueDate != null }
                    .sortedBy { TaskPriority.fromStringOrDefault(it.priority).sortOrder }
                val inbox = activeOnlyTasks.filter { it.dueDate == null }
                    .sortedBy { TaskPriority.fromStringOrDefault(it.priority).sortOrder }
                if (scheduled.isNotEmpty()) {
                    item { Text("Today & Upcoming", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                    items(scheduled, key = { it.id }) { task ->
                        TaskRowCard(
                            task = task,
                            onTick = { onTickTask(task) },
                            onLogStep = { onLogTaskStep(task) },
                            onStartFocus = { onStartTimerForTask(task) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task) }
                        )
                    }
                }
                if (inbox.isNotEmpty()) {
                    item { Text("Inbox", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                    items(inbox, key = { it.id }) { task ->
                        TaskRowCard(
                            task = task,
                            onTick = { onTickTask(task) },
                            onLogStep = { onLogTaskStep(task) },
                            onStartFocus = { onStartTimerForTask(task) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task) }
                        )
                    }
                }
            }
            TaskOrganizationMode.COMPLETED -> {
                if (completedTasks.isEmpty()) {
                    item(key = "completed_empty") {
                        Text(
                            text = "No completed tasks match the current filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                } else {
                    item(key = "completed_header") {
                        Text(
                            text = "Completed Tasks • ${completedTasks.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Emerald500
                        )
                    }
                    items(completedTasks, key = { "done_${it.id}" }) { task ->
                        TaskRowCard(
                            task = task,
                            onTick = { onTickTask(task) },
                            onLogStep = { onLogTaskStep(task) },
                            onStartFocus = { onStartTimerForTask(task) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskRowCard(
    task: TaskEntity,
    onTick: () -> Unit,
    onLogStep: () -> Unit,
    onStartFocus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDone = task.status == TaskStatus.DONE.name
    val todayKey = remember { ActivityProgressCalculator.dateKey(System.currentTimeMillis()) }
    val isOverdue = !isDone && task.dueDate != null && task.dueDate < todayKey
    val isDueToday = !isDone && task.dueDate == todayKey
    val priority = TaskPriority.fromStringOrDefault(task.priority)
    val priorityColor = when (priority) {
        TaskPriority.DO_NOW -> MaterialTheme.colorScheme.error
        TaskPriority.PLAN -> Indigo500
        TaskPriority.QUICK -> Amber500
        TaskPriority.LATER -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    ForgeCard(
        onClick = onEdit,
        borderColor = when {
            isOverdue -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            priority == TaskPriority.DO_NOW && !isDone -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            isDueToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onTick) {
                    Icon(
                        imageVector = if (isDone) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = "Toggle task",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = priorityColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = priority.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = priorityColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (task.groupName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = task.groupName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (task.checkInCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Emerald500.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "${task.checkInCount}x step",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Emerald500,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (isDone) TextDecoration.LineThrough else null
                    )
                    if (task.dueDate != null || task.status != TaskStatus.OPEN.name) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (task.dueDate != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = when {
                                        isOverdue -> MaterialTheme.colorScheme.errorContainer
                                        isDueToday -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Text(
                                        text = when {
                                            isOverdue -> "Overdue • ${task.dueDate}"
                                            isDueToday -> "Due Today"
                                            else -> "Due ${task.dueDate}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = when {
                                            isOverdue -> MaterialTheme.colorScheme.error
                                            isDueToday -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (task.status != TaskStatus.OPEN.name) {
                                Text(
                                    text = task.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(androidx.compose.material.icons.Icons.Default.Edit, contentDescription = "Edit task", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(androidx.compose.material.icons.Icons.Default.DeleteOutline, contentDescription = "Delete task", modifier = Modifier.size(18.dp))
                }
            }

            if (!isDone) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ForgeActionPill(
                        text = "+1 Step",
                        isPrimary = false,
                        accentColor = Emerald500,
                        onClick = onLogStep
                    )
                    ForgeActionPill(
                        text = "▶ Start Focus",
                        isPrimary = true,
                        accentColor = priorityColor,
                        onClick = onStartFocus
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ActivitiesListView(
    items: List<ActivityProgressItem>,
    onLogQuick: (com.focusforge.app.data.local.entity.ActivityEntity, Int?, Int) -> Unit,
    onUndoToday: (com.focusforge.app.data.local.entity.ActivityEntity) -> Unit,
    onSetTodayTotal: (com.focusforge.app.data.local.entity.ActivityEntity, Int) -> Unit,
    onChooseNextGoal: (com.focusforge.app.data.local.entity.ActivityEntity, String, Int) -> Unit,
    onDismissNextGoal: (com.focusforge.app.data.local.entity.ActivityEntity, String) -> Unit,
    onEditActivity: (com.focusforge.app.data.local.entity.ActivityEntity) -> Unit,
    onDeleteActivity: (com.focusforge.app.data.local.entity.ActivityEntity) -> Unit,
    onAddActivity: () -> Unit,
    onOpenPrivateVault: () -> Unit
) {
    var adjustingItem by remember { mutableStateOf<ActivityProgressItem?>(null) }
    var customAddItem by remember { mutableStateOf<ActivityProgressItem?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    customAddItem?.let { target ->
        val act = target.activity
        val isMinutes = act.goalType.startsWith("MINUTES_")
        val isSteps = !isMinutes && act.nextSteps.trim().equals("steps", ignoreCase = true)
        val unitLabel = when {
            isMinutes -> "minutes"
            act.nextSteps.isNotBlank() -> act.nextSteps.trim()
            else -> "count"
        }
        var addAmountDraft by remember(target.activity.id) {
            mutableStateOf(
                when {
                    isMinutes -> "90"
                    isSteps -> "2000"
                    else -> "5"
                }
            )
        }
        AlertDialog(
            onDismissRequest = { customAddItem = null },
            title = { Text("Log $unitLabel • ${act.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Today so far: ${target.todayProgress} $unitLabel. Add a session or custom amount below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = addAmountDraft,
                        onValueChange = { raw -> addAmountDraft = raw.filter { it.isDigit() }.take(6) },
                        label = { Text("Amount to add ($unitLabel)") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val presets = when {
                            isMinutes -> listOf(15, 30, 45, 60, 90, 120)
                            isSteps -> listOf(500, 1000, 2500, 5000, 10000)
                            else -> listOf(1, 5, 10, 25, 50, 100)
                        }
                        presets.forEach { preset ->
                            FilterChip(
                                selected = addAmountDraft.toIntOrNull() == preset,
                                onClick = { addAmountDraft = preset.toString() },
                                label = { Text(if (isMinutes) "+${preset}m" else "+$preset") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = (addAmountDraft.toIntOrNull() ?: 0).coerceAtLeast(1)
                        if (isMinutes) {
                            onLogQuick(act, amt, 1)
                        } else {
                            onLogQuick(act, null, amt)
                        }
                        customAddItem = null
                    }
                ) { Text("Add to Today") }
            },
            dismissButton = {
                TextButton(onClick = { customAddItem = null }) { Text("Cancel") }
            }
        )
    }

    adjustingItem?.let { target ->
        val act = target.activity
        val isMinutes = act.goalType.startsWith("MINUTES_")
        val unitLabel = when {
            isMinutes -> "minutes"
            act.nextSteps.isNotBlank() -> act.nextSteps.trim()
            else -> "count"
        }
        var draftVal by remember(target.todayProgress) { mutableStateOf(target.todayProgress.toString()) }
        AlertDialog(
            onDismissRequest = { adjustingItem = null },
            title = { Text("Fix Today's Status • ${act.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Logged today: ${target.todayProgress} $unitLabel. Update or reset if you tapped by mistake.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draftVal,
                        onValueChange = { raw -> draftVal = raw.filter { it.isDigit() }.take(6) },
                        label = { Text("Today's total ($unitLabel)") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onUndoToday(act)
                                adjustingItem = null
                            },
                            enabled = target.todayProgress > 0,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Undo Last")
                        }
                        OutlinedButton(
                            onClick = {
                                onSetTodayTotal(act, 0)
                                adjustingItem = null
                            },
                            enabled = target.todayProgress > 0,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Reset to 0", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetTodayTotal(act, draftVal.toIntOrNull() ?: 0)
                        adjustingItem = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { adjustingItem = null }) { Text("Cancel") }
            }
        )
    }
    // Privacy rule: NEVER display AVOID_ZERO (Bad Activities) anywhere in the regular UI.
    // Even if there are hidden items, show the standard empty state if no regular activities exist.
    val allGoodItems = items.filter {
        it.activity.goalType != ActivityGoalType.AVOID_ZERO.name
    }
    val goodItems = remember(allGoodItems, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allGoodItems
        else allGoodItems.filter {
            it.activity.name.lowercase().contains(q) ||
                it.activity.location.lowercase().contains(q) ||
                it.activity.nextSteps.lowercase().contains(q)
        }
    }
    if (allGoodItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .combinedClickable(
                    onClick = {},
                    onDoubleClick = onOpenPrivateVault
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("No activities yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Track weekly habits like Reading or Exercise with neutral progress and one-tap logging.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onAddActivity) { Text("Add Activity") }
            }
        }
        return
    }

    val notStartedCount = allGoodItems.count { it.weeklyProgress <= 0 }
    val goalHitCount = allGoodItems.count {
        val g = it.activity.goalValue ?: 0
        g > 0 && it.activity.goalType != ActivityGoalType.NONE.name && it.weeklyProgress >= g
    }
    val inProgressCount = (allGoodItems.size - notStartedCount - goalHitCount).coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "activities_search_bar") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search activities by name, unit, or place...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search activities") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "activities_summary_banner") {
            ForgeCard(
                modifier = Modifier.combinedClickable(
                    onClick = {},
                    onDoubleClick = onOpenPrivateVault
                ),
                borderColor = if (notStartedCount > 0 || inProgressCount > 0) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$notStartedCount not started · $inProgressCount in progress · $goalHitCount goal hit",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            notStartedCount > 0 -> "You have $notStartedCount ${if (notStartedCount == 1) "activity" else "activities"} not started yet — tap Start / Log below."
                            inProgressCount > 0 -> "Keep going — $inProgressCount ${if (inProgressCount == 1) "activity still needs" else "activities still need"} progress to hit your goal."
                            else -> "All activity goals hit! Tap Log + anytime to record extra sessions."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        ForgeActionPill(
                            text = "+ Plan Activity",
                            isPrimary = true,
                            onClick = onAddActivity
                        )
                    }
                }
            }
        }

        items(goodItems, key = { it.activity.id }) { item ->
            val act = item.activity
            val goal = act.goalValue ?: 0
            val hasGoal = goal > 0 && act.goalType != ActivityGoalType.NONE.name
            val (_, _, periodLabel) = ActivityProgressCalculator.periodBounds(act.goalType)
            val isMinutes = act.goalType.startsWith("MINUTES_")
            val customUnit = act.nextSteps.trim()
            val unit = when {
                isMinutes -> "min"
                customUnit.isNotEmpty() -> customUnit
                else -> ""
            }
            val isNotStarted = item.weeklyProgress <= 0
            val isCompleted = hasGoal && item.weeklyProgress >= goal
            val remaining = (goal - item.weeklyProgress).coerceAtLeast(0)
            val progressText = if (hasGoal) {
                "${item.weeklyProgress} of $goal${if (unit.isNotEmpty()) " $unit" else ""} $periodLabel"
            } else {
                "${item.weeklyProgress} logged $periodLabel"
            }
            val statusLabel = when {
                isCompleted -> "✓ Goal Hit"
                isNotStarted -> "Not Started"
                else -> "In Progress"
            }
            val statusContainerColor = when {
                isCompleted -> MaterialTheme.colorScheme.primaryContainer
                isNotStarted -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val statusTextColor = when {
                isCompleted -> MaterialTheme.colorScheme.primary
                isNotStarted -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val helperHint = when {
                isCompleted -> "Goal reached!"
                isNotStarted && hasGoal -> "Ready for your first step · $goal${if (unit.isNotEmpty()) " $unit" else ""} goal"
                isNotStarted -> "Ready for your first step — tap Start Now"
                hasGoal -> "$remaining${if (unit.isNotEmpty()) " $unit" else ""} left to hit goal"
                else -> "Active $periodLabel"
            }

            val actContext = androidx.compose.ui.platform.LocalContext.current
            val actIcon = com.focusforge.app.ui.components.PremiumIconCatalog.resolveForActivity(
                context = actContext,
                activityId = act.id,
                name = act.name,
                isQuitHabit = false
            )
            val actFocusType = com.focusforge.app.scheduling.BlockType.fromStringOrDefault(act.focusType)
            val cardAccent = when {
                isCompleted -> Emerald500
                !isNotStarted -> actIcon.tint
                else -> MaterialTheme.colorScheme.outline
            }
            ForgeCard(
                accentColor = cardAccent,
                borderColor = when {
                    isCompleted -> Emerald500.copy(alpha = 0.6f)
                    !isNotStarted -> actIcon.tint.copy(alpha = 0.5f)
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                }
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
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            com.focusforge.app.ui.components.PremiumIconBadge(
                                entry = actIcon,
                                size = 38.dp,
                                iconSize = 20.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = act.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${actFocusType.displayName} • ${actIcon.group.title} • $periodLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = actIcon.tint
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onEditActivity(act) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Default.Edit,
                                    contentDescription = "Edit activity",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteActivity(act) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Default.DeleteOutline,
                                    contentDescription = "Delete activity",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (act.location.isNotBlank()) {
                        Text(
                            text = "Place: ${act.location}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    item.yesterdayProgress?.let { yProg ->
                        val yMet = item.yesterdayGoalMet == true
                        val yText = if (hasGoal) {
                            "Yesterday: $yProg / $goal${if (unit.isNotEmpty()) " $unit" else ""} ${if (yMet) "✓ Hit" else "• Missed"}"
                        } else {
                            "Yesterday: $yProg logged"
                        }
                        Text(
                            text = yText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (yMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusContainerColor
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = statusTextColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = helperHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (hasGoal) {
                        LinearProgressIndicator(
                            progress = { (item.weeklyProgress.toFloat() / goal.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = progressText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Today: ${item.todayProgress}${if (isMinutes) " min" else if (unit.isNotEmpty()) " $unit" else ""}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.todayProgress > 0) {
                                OutlinedButton(
                                    onClick = { adjustingItem = item },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Fix Today", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Button(onClick = { onLogQuick(act, null, 1) }) {
                                Text(
                                    when {
                                        isCompleted -> if (isMinutes) "+15m" else "Log +"
                                        isNotStarted -> "Start Now"
                                        else -> if (isMinutes) "+15m" else "Log Progress"
                                    }
                                )
                            }
                        }
                    }

                    val isStepsUnit = !isMinutes && act.nextSteps.trim().equals("steps", ignoreCase = true)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val quickOptions = when {
                            isMinutes -> listOf(30 to "+30m", 60 to "+60m", 90 to "+90m")
                            isStepsUnit -> listOf(1000 to "+1k", 5000 to "+5k", 10000 to "+10k")
                            (goal >= 50) -> listOf(5 to "+5", 10 to "+10", 25 to "+25")
                            else -> listOf(2 to "+2", 5 to "+5")
                        }
                        quickOptions.forEach { (amt, lbl) ->
                            ForgeActionPill(
                                text = lbl,
                                isPrimary = false,
                                accentColor = actIcon.tint,
                                onClick = {
                                    if (isMinutes) onLogQuick(act, amt, 1)
                                    else onLogQuick(act, null, amt)
                                }
                            )
                        }
                        ForgeActionPill(
                            text = "Custom Amount",
                            isPrimary = false,
                            accentColor = Emerald500,
                            onClick = { customAddItem = item }
                        )
                    }

                    if (item.showNextGoalCard && goal > 0) {
                        val up = ActivityProgressCalculator.suggestedIncrease(act.goalType, goal)
                        val down = ActivityProgressCalculator.suggestedLower(act.goalType, goal)
                        val reviewTitle = when {
                            act.goalType.endsWith("_MONTH") -> "Monthly Review — Goal reached! Next goal?"
                            act.goalType.endsWith("_WEEK") -> "Weekly Review — Goal reached! Next goal?"
                            else -> "Goal reached! Next goal?"
                        }
                        Column(modifier = Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(reviewTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onChooseNextGoal(act, item.weekStart, goal) }) { Text("Keep $goal") }
                                Button(onClick = { onChooseNextGoal(act, item.weekStart, up) }) { Text("Try $up") }
                                OutlinedButton(onClick = { onChooseNextGoal(act, item.weekStart, down) }) { Text("Lower $down") }
                                TextButton(onClick = { onDismissNextGoal(act, item.weekStart) }) { Text("Dismiss") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivateHabitVaultDialog(
    badItems: List<ActivityProgressItem>,
    onLogSlip: (com.focusforge.app.data.local.entity.ActivityEntity) -> Unit,
    onUndoSlip: (com.focusforge.app.data.local.entity.ActivityEntity) -> Unit,
    onLogResisted: (com.focusforge.app.data.local.entity.ActivityEntity) -> Unit,
    onUndoResisted: (com.focusforge.app.data.local.entity.ActivityEntity) -> Unit,
    onLogCleanDay: (com.focusforge.app.data.local.entity.ActivityEntity) -> Unit,
    onUndoCleanDay: (com.focusforge.app.data.local.entity.ActivityEntity) -> Unit,
    onEditActivity: (com.focusforge.app.data.local.entity.ActivityEntity) -> Unit,
    onDeleteActivity: (com.focusforge.app.data.local.entity.ActivityEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val spacing = LocalSanctuarySpacing.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var cravingHelpActivity by remember { mutableStateOf<com.focusforge.app.data.local.entity.ActivityEntity?>(null) }

    val todaySlipsTotal = badItems.sumOf { it.weeklyProgress }
    val todayResistedTotal = badItems.sumOf { it.resistedCount }
    val todayCleanTotal = badItems.sumOf { it.cleanDayCount }
    val allTimeSlipsTotal = badItems.sumOf { it.totalSlips }
    val allTimeResistedTotal = badItems.sumOf { it.totalResisted }
    val allTimeCleanTotal = badItems.sumOf { it.totalCleanDays }

    ForgeDialogContainer(
        onDismissRequest = onDismiss,
        title = "Private Habit Vault",
        subtitle = "Zero-Done tracking • Auto-locks when you leave",
        accentColor = MaterialTheme.colorScheme.error,
        content = {
            if (badItems.isEmpty()) {
                ForgeCard(level = GlassLevel.SUBTLE) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.cardPadding),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No hidden habits yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Create an Activity with goal \"Bad Activity (Zero Done)\" to track slips and resisted urges privately here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.cardGap)
                ) {
                    ForgeCard(level = GlassLevel.SUBTLE, accentColor = Emerald500) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.cardPadding, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Today: $todayCleanTotal clean • $todayResistedTotal resisted • $todaySlipsTotal slip(s)",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = adaptiveAccentTextColor(
                                    if (todaySlipsTotal == 0) Emerald500 else MaterialTheme.colorScheme.error,
                                    isDark
                                )
                            )
                            Text(
                                text = "All time: $allTimeCleanTotal clean day(s) • $allTimeResistedTotal resisted • $allTimeSlipsTotal slip(s)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    badItems.forEach { item ->
                        val act = item.activity
                        val slipsToday = item.weeklyProgress
                        val resistedToday = item.resistedCount
                        val cleanToday = item.cleanDayCount
                        val isClean = slipsToday == 0
                        val accent = if (isClean) Emerald500 else MaterialTheme.colorScheme.error
                        val readableAccent = adaptiveAccentTextColor(accent, isDark)
                        ForgeCard(
                            level = GlassLevel.STANDARD,
                            accentColor = accent,
                            borderColor = accent.copy(alpha = 0.55f)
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
                                    val quitIcon = com.focusforge.app.ui.components.PremiumIconCatalog.resolveForActivity(
                                        context = androidx.compose.ui.platform.LocalContext.current,
                                        activityId = act.id,
                                        name = act.name,
                                        isQuitHabit = true
                                    )
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        com.focusforge.app.ui.components.PremiumIconBadge(
                                            entry = quitIcon,
                                            tintOverride = accent,
                                            size = 36.dp,
                                            iconSize = 18.dp
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = act.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isClean) {
                                                "${if (cleanToday > 0) "Clean Day logged ✓" else "Clean today"} • $resistedToday resisted • 0 slips"
                                            } else {
                                                "$slipsToday slip(s) • $resistedToday resisted today"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = readableAccent
                                        )
                                        Text(
                                            text = "All time: ${item.totalCleanDays} clean day(s) • ${item.totalResisted} resisted • ${item.totalSlips} slip(s)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    }
                                    Row {
                                        IconButton(onClick = { onEditActivity(act) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit ${act.name}")
                                        }
                                        IconButton(onClick = { onDeleteActivity(act) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete ${act.name}")
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ForgeButton(
                                        text = if (cleanToday > 0) "Clean Day ✓" else "Log Clean Day",
                                        onClick = { onLogCleanDay(act) },
                                        style = if (cleanToday > 0) ForgeButtonStyle.SECONDARY else ForgeButtonStyle.PRIMARY,
                                        accentColor = Emerald500,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ForgeButton(
                                        text = "Resisted (+1)",
                                        onClick = { onLogResisted(act) },
                                        style = ForgeButtonStyle.PRIMARY,
                                        accentColor = Emerald500,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                ForgeButton(
                                    text = "Log Slip (+1)",
                                    onClick = { onLogSlip(act) },
                                    style = ForgeButtonStyle.SECONDARY,
                                    accentColor = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (cleanToday > 0 || resistedToday > 0 || slipsToday > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (cleanToday > 0) {
                                            ForgeActionPill(
                                                text = "Undo Clean Day",
                                                onClick = { onUndoCleanDay(act) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (resistedToday > 0) {
                                            ForgeActionPill(
                                                text = "Undo Resisted (-1)",
                                                onClick = { onUndoResisted(act) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (slipsToday > 0) {
                                            ForgeActionPill(
                                                text = "Undo Slip (-1)",
                                                accentColor = MaterialTheme.colorScheme.error,
                                                onClick = { onUndoSlip(act) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                                ForgeActionPill(
                                    text = "Break Craving • Ride the urge",
                                    onClick = { cravingHelpActivity = act },
                                    accentColor = Emerald500,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    Text(
                        text = "Tip: Double-tap the Activities tab pill or summary banner anytime to reopen this vault.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        actions = {
            ForgeButton(
                text = "Lock & Close",
                onClick = onDismiss,
                style = ForgeButtonStyle.SECONDARY,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )

    cravingHelpActivity?.let { targetAct ->
        ForgeDialogContainer(
            onDismissRequest = { cravingHelpActivity = null },
            title = "Break the Craving • ${targetAct.name}",
            accentColor = Emerald500,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Identity Shift: You are not someone controlled by ${targetAct.name}. Every urge you ride out weakens the habit loop.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = adaptiveAccentTextColor(Emerald500, isDark)
                    )
                    Text(
                        text = "Long-Term Cost: One quick slip feels harmless now, but repeating it drains your focus, energy, and self-trust over months and years.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Pause for 3 slow breaths, drink water, or switch to a 15m Deep Focus block.",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            actions = {
                ForgeButton(
                    text = "Log Slip",
                    onClick = {
                        onLogSlip(targetAct)
                        cravingHelpActivity = null
                    },
                    style = ForgeButtonStyle.SECONDARY,
                    accentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                ForgeButton(
                    text = "Resisted ✓",
                    onClick = {
                        onLogResisted(targetAct)
                        cravingHelpActivity = null
                    },
                    accentColor = Emerald500,
                    modifier = Modifier.weight(1f)
                )
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskCompletionDialog(
    task: TaskEntity,
    onSave: (progressNote: String?, status: TaskStatus, nextAction: String?, addFollowUp: Boolean) -> Unit,
    onSkip: () -> Unit
) {
    var progressNote by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(TaskStatus.DONE) }
    var nextAction by remember { mutableStateOf("") }
    var addFollowUp by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onSkip,
        title = { Text("Task Update") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = progressNote,
                    onValueChange = { progressNote = it },
                    label = { Text("What progressed? (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TaskStatus.DONE, TaskStatus.IN_PROGRESS, TaskStatus.BLOCKED, TaskStatus.DROPPED).forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.name.replace("_", " ")) }
                        )
                    }
                }
                OutlinedTextField(
                    value = nextAction,
                    onValueChange = { nextAction = it },
                    label = { Text("Next action (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (nextAction.isNotBlank()) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Add as a new task in Inbox", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = addFollowUp, onCheckedChange = { addFollowUp = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(progressNote, status, nextAction, addFollowUp) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onSkip) { Text("Skip") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventAttendanceDialog(
    prompt: PendingAttendancePrompt,
    onSubmit: (BlockAttendance, String) -> Unit,
    onSkip: () -> Unit
) {
    var selected by remember(prompt.runId) {
        mutableStateOf(
            if (prompt.preselectedAttendance == BlockAttendance.UNANSWERED) BlockAttendance.ATTENDED
            else prompt.preselectedAttendance
        )
    }
    var workNote by remember(prompt.runId) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onSkip,
        title = { Text("Time Block Complete") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${prompt.block.name} just finished. How did it go?", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selected == BlockAttendance.ATTENDED,
                        onClick = { selected = BlockAttendance.ATTENDED },
                        label = { Text("✓ Completed") }
                    )
                    FilterChip(
                        selected = selected == BlockAttendance.PARTLY,
                        onClick = { selected = BlockAttendance.PARTLY },
                        label = { Text("◐ Partial") }
                    )
                    FilterChip(
                        selected = selected == BlockAttendance.NOT_ATTENDED,
                        onClick = { selected = BlockAttendance.NOT_ATTENDED },
                        label = { Text("✕ Skipped") }
                    )
                }
                OutlinedTextField(
                    value = workNote,
                    onValueChange = { workNote = it },
                    label = { Text("How did the work go? (optional)") },
                    placeholder = { Text("e.g., Finished chapter 3, good focus") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(selected, workNote) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onSkip) { Text("Dismiss") }
        }
    )
}

@Composable
private fun SleepCompletionDialog(
    prompt: PendingSleepPrompt,
    is24HourDevice: Boolean,
    onSave: (completedAsScheduled: Boolean, asleepMinuteOfDay: Int, awakeMinuteOfDay: Int, qualityRating: Int, qualityNote: String) -> Unit,
    onSkip: () -> Unit
) {
    var completedAsScheduled by remember { mutableStateOf(true) }
    var asleepMin by remember(prompt.block.id) { mutableIntStateOf(prompt.block.startMinuteOfDay) }
    var awakeMin by remember(prompt.block.id) { mutableIntStateOf(prompt.block.endMinuteOfDay) }
    var qualityRating by remember { mutableIntStateOf(4) }
    var qualityNote by remember { mutableStateOf("") }
    var pickAsleep by remember { mutableStateOf(false) }
    var pickAwake by remember { mutableStateOf(false) }

    if (pickAsleep) {
        TimePickerDialog("Asleep Time", asleepMin, { asleepMin = it; pickAsleep = false }, { pickAsleep = false })
    }
    if (pickAwake) {
        TimePickerDialog("Awake Time", awakeMin, { awakeMin = it; pickAwake = false }, { pickAwake = false })
    }

    val totalMin = ActivityProgressCalculator.computeSleepMinutes(asleepMin, awakeMin)
    val hrs = totalMin / 60
    val mins = totalMin % 60

    AlertDialog(
        onDismissRequest = onSkip,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Outlined.WbSunny,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text("Good morning")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Did you complete your sleep as scheduled?")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = completedAsScheduled, onClick = { completedAsScheduled = true }, label = { Text("Yes") })
                    FilterChip(selected = !completedAsScheduled, onClick = { completedAsScheduled = false }, label = { Text("Adjusted") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickAsleep = true }, modifier = Modifier.weight(1f)) {
                        Text("Asleep: ${CalendarViewModel.formatMinutes(asleepMin, is24HourDevice)}")
                    }
                    OutlinedButton(onClick = { pickAwake = true }, modifier = Modifier.weight(1f)) {
                        Text("Awake: ${CalendarViewModel.formatMinutes(awakeMin, is24HourDevice)}")
                    }
                }
                Text(
                    text = "Calculated sleep: ${hrs}h ${mins}m",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                val qualityLabels = listOf("Poor", "Fair", "Okay", "Good", "Deep Rest")
                Text(
                    text = "Sleep Quality: ${qualityRating}/5 (${qualityLabels[qualityRating - 1]})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { star ->
                        FilterChip(
                            selected = qualityRating == star,
                            onClick = { qualityRating = star },
                            label = { Text("${star}★") }
                        )
                    }
                }
                OutlinedTextField(
                    value = qualityNote,
                    onValueChange = { qualityNote = it },
                    label = { Text("Sleep note (optional)") },
                    placeholder = { Text("e.g., Woke up refreshed") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(completedAsScheduled, asleepMin, awakeMin, qualityRating, qualityNote) }) { Text("Save Sleep") }
        },
        dismissButton = {
            TextButton(onClick = onSkip) { Text("Skip") }
        }
    )
}
