package com.focusforge.app.ui.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TaskPriority
import com.focusforge.app.data.local.entity.TaskStatus
import com.focusforge.app.data.repository.BadHabitTriggerStorage
import com.focusforge.app.data.repository.TaskGroupPriorityStorage
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.scheduling.PendingAttendancePrompt
import com.focusforge.app.scheduling.PendingSleepPrompt
import com.focusforge.app.scheduling.TaskFilterEngine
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
import com.focusforge.app.ui.theme.Indigo700
import com.focusforge.app.ui.theme.LocalQuickAddController
import com.focusforge.app.ui.theme.LocalSanctuarySpacing
import com.focusforge.app.ui.theme.Rose600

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
                                    if (t.deleted || t.isSomeday) return@filter false
                                    val isDone = t.status == TaskStatus.DONE.name
                                    val doneOnDay = isDone && t.doneAt?.let { ms ->
                                        ActivityProgressCalculator.dateKey(ms) == selectedDateKey
                                    } == true && (t.dueDate == selectedDateKey || t.scheduledDate == selectedDateKey || t.isRecurring)
                                    val dueOrSchedOnDay = t.dueDate == selectedDateKey || t.scheduledDate == selectedDateKey
                                    val otherDayOpenToday = uiState.selectedDayIso == uiState.todayIso &&
                                        !isDone && !t.isRecurring && (t.dueDate != null || t.scheduledDate != null)
                                    val openTodayInbox = uiState.selectedDayIso == uiState.todayIso &&
                                        !isDone && !t.isRecurring && t.dueDate == null &&
                                        (t.groupName.isBlank() || t.groupName.equals("Inbox", ignoreCase = true))
                                    doneOnDay || dueOrSchedOnDay || otherDayOpenToday || openTodayInbox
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
                        onAdvancePriority = viewModel::advanceTaskPriority,
                        onRenameGroup = viewModel::renameTaskGroup,
                        onQuickAddInbox = viewModel::quickAddInboxTask,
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
    COMPLETED("Completed"),
    ALL("All")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TasksListView(
    tasks: List<TaskEntity>,
    onTickTask: (TaskEntity) -> Unit,
    onAdvancePriority: (TaskEntity) -> Unit,
    onRenameGroup: (String, String) -> Unit,
    onQuickAddInbox: (String, String) -> Unit,
    onLogTaskStep: (TaskEntity) -> Unit,
    onStartTimerForTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onAddTask: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = LocalHapticFeedback.current
    val todayKey = remember { ActivityProgressCalculator.dateKey(System.currentTimeMillis()) }
    val todayIso = remember {
        com.focusforge.app.scheduling.DayTimelineAggregator.isoDayFromDateKey(todayKey)
    }
    var orgMode by rememberSaveable { mutableStateOf(TaskOrganizationMode.TODAY) }
    var selectedGroupFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var quickInboxDraft by rememberSaveable { mutableStateOf("") }
    var groupMenuExpanded by remember { mutableStateOf(false) }
    var groupOrderVersion by remember { mutableIntStateOf(0) }
    var taskOrderVersion by remember { mutableIntStateOf(0) }
    var showGroupManager by remember { mutableStateOf(false) }
    var editingNumberGroup by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    var draggingTaskKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val handleDragStart: (String) -> Unit = { itemKey ->
        draggingTaskKey = itemKey
        dragOffsetY = 0f
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val handleDragEnd: () -> Unit = {
        draggingTaskKey = null
        dragOffsetY = 0f
    }
    val handleDragDelta: (Long, String, String, List<Long>, Float) -> Unit =
        { taskId, itemKey, keyPrefix, sectionIds, deltaY ->
            if (draggingTaskKey == itemKey) {
                dragOffsetY += deltaY
                val visible = listState.layoutInfo.visibleItemsInfo
                val currentInfo = visible.firstOrNull { it.key == itemKey }
                if (currentInfo != null) {
                    val currentCenter = currentInfo.offset + dragOffsetY + currentInfo.size / 2f
                    val idx = sectionIds.indexOf(taskId)
                    if (dragOffsetY > 0f && idx in 0 until sectionIds.lastIndex) {
                        val nextId = sectionIds[idx + 1]
                        val nextInfo = visible.firstOrNull { it.key == "$keyPrefix$nextId" }
                        if (nextInfo != null && currentCenter > nextInfo.offset + nextInfo.size / 2f) {
                            TaskGroupPriorityStorage.moveTask(context, taskId, +1, sectionIds)
                            taskOrderVersion++
                            val step = (nextInfo.offset - currentInfo.offset).coerceAtLeast(1)
                            dragOffsetY -= step
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    } else if (dragOffsetY < 0f && idx > 0) {
                        val prevId = sectionIds[idx - 1]
                        val prevInfo = visible.firstOrNull { it.key == "$keyPrefix$prevId" }
                        if (prevInfo != null && currentCenter < prevInfo.offset + prevInfo.size / 2f) {
                            TaskGroupPriorityStorage.moveTask(context, taskId, -1, sectionIds)
                            taskOrderVersion++
                            val step = (currentInfo.offset - prevInfo.offset).coerceAtLeast(1)
                            dragOffsetY += step
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
            }
        }

    val submitQuickInbox = {
        val clean = quickInboxDraft.trim()
        if (clean.isNotEmpty()) {
            val targetGroup = selectedGroupFilter?.takeIf { !it.equals("Inbox", ignoreCase = true) }.orEmpty()
            onQuickAddInbox(clean, targetGroup)
            quickInboxDraft = ""
        }
    }

    if (tasks.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = quickInboxDraft,
                    onValueChange = { quickInboxDraft = it },
                    placeholder = { Text("Quick add to Inbox in 1s...", maxLines = 1) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitQuickInbox() }),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { submitQuickInbox() },
                    enabled = quickInboxDraft.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add to Inbox", modifier = Modifier.size(18.dp))
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("No tasks yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Type above for instant Inbox capture or use + New Task for scheduled & recurring tasks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onAddTask) { Text("Add Detailed Task") }
                }
            }
        }
        return
    }

    val rawGroupNames = remember(tasks) {
        tasks.mapNotNull { it.groupName.trim().takeIf { g -> g.isNotEmpty() && !g.equals("Inbox", ignoreCase = true) } }
            .distinct()
    }
    val orderedGroups = remember(rawGroupNames, groupOrderVersion) {
        TaskGroupPriorityStorage.getOrderedGroups(context, rawGroupNames)
    }
    val explicitGroupNumbers = remember(rawGroupNames, groupOrderVersion) {
        TaskGroupPriorityStorage.getExplicitGroupNumbers(context)
    }
    val manualTaskOrder = remember(taskOrderVersion) {
        TaskGroupPriorityStorage.getTaskOrderIndexMap(context)
    }

    editingNumberGroup?.let { grpToNumber ->
        var numDraft by remember(grpToNumber) {
            mutableStateOf(explicitGroupNumbers[grpToNumber.lowercase()]?.toString() ?: "1")
        }
        AlertDialog(
            onDismissRequest = { editingNumberGroup = null },
            title = { Text("Priority Number • $grpToNumber") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter a number (e.g. 1 or 2) so this group goes first, or clear to hide the number label.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = numDraft,
                        onValueChange = { raw -> numDraft = raw.filter { it.isDigit() }.take(3) },
                        label = { Text("Priority number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val n = numDraft.toIntOrNull()?.takeIf { it > 0 }
                        TaskGroupPriorityStorage.setGroupNumber(context, grpToNumber, n, rawGroupNames)
                        groupOrderVersion++
                        editingNumberGroup = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (explicitGroupNumbers.containsKey(grpToNumber.lowercase())) {
                        TextButton(onClick = {
                            TaskGroupPriorityStorage.setGroupNumber(context, grpToNumber, null, rawGroupNames)
                            groupOrderVersion++
                            editingNumberGroup = null
                        }) {
                            Text("Clear", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { editingNumberGroup = null }) { Text("Cancel") }
                }
            }
        )
    }

    if (showGroupManager) {
        var renamingGroup by remember { mutableStateOf<String?>(null) }
        var renameDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showGroupManager = false },
            title = { Text("Group Order & Custom Numbers") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Only groups you number show a # label. Tap ↑/↓ to move front or back, tap # to set any number (1, 2...), or tap edit to rename.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (orderedGroups.isEmpty()) {
                        Text("All tasks are currently in Inbox.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        orderedGroups.forEach { grp ->
                            val explicitNum = explicitGroupNumbers[grp.lowercase()]
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (explicitNum != null) "#$explicitNum  $grp" else grp,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            onClick = { editingNumberGroup = grp },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (explicitNum != null) Indigo500.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
                                        ) {
                                            Text(
                                                text = if (explicitNum != null) "#$explicitNum" else "Set #",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (explicitNum != null) Indigo500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                renamingGroup = grp
                                                renameDraft = grp
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Rename $grp", modifier = Modifier.size(15.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                TaskGroupPriorityStorage.moveGroupForward(context, grp, rawGroupNames)
                                                groupOrderVersion++
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move $grp forward", modifier = Modifier.size(15.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                TaskGroupPriorityStorage.moveGroupBackward(context, grp, rawGroupNames)
                                                groupOrderVersion++
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move $grp back", modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    renamingGroup?.let { oldG ->
                        OutlinedTextField(
                            value = renameDraft,
                            onValueChange = { renameDraft = it },
                            label = { Text("Rename \"$oldG\"") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (renameDraft.isNotBlank()) {
                                    onRenameGroup(oldG, renameDraft.trim())
                                    if (selectedGroupFilter.equals(oldG, ignoreCase = true)) {
                                        selectedGroupFilter = renameDraft.trim()
                                    }
                                }
                                renamingGroup = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save Name") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupManager = false }) { Text("Done") }
            }
        )
    }

    val filteredTasks = remember(tasks, selectedGroupFilter, searchQuery) {
        tasks.filter { task ->
            !task.deleted &&
                TaskFilterEngine.matchesGroupFilter(task, selectedGroupFilter) &&
                TaskFilterEngine.matchesSearchQuery(task, searchQuery)
        }
    }

    val todayScheduledAndRecurring = remember(filteredTasks, todayKey, todayIso, selectedGroupFilter, manualTaskOrder, explicitGroupNumbers) {
        filteredTasks.filter { task ->
            TaskFilterEngine.isTodayScheduledOrRecurring(task, todayKey, todayIso) ||
                TaskFilterEngine.isTodayGroupOpenBacklog(task, selectedGroupFilter)
        }.let { list ->
            TaskFilterEngine.sortForList(list, todayKey, manualTaskOrder, explicitGroupNumbers)
        }
    }
    val todayInboxTasks = remember(filteredTasks, todayKey, selectedGroupFilter, manualTaskOrder, explicitGroupNumbers) {
        if (selectedGroupFilter != null && !selectedGroupFilter.equals("Inbox", ignoreCase = true)) {
            emptyList()
        } else {
            filteredTasks.filter { task ->
                TaskFilterEngine.isTodayOpenInbox(task)
            }.let { list ->
                TaskFilterEngine.sortForList(list, todayKey, manualTaskOrder, explicitGroupNumbers)
            }
        }
    }
    val completedTasks = remember(filteredTasks, todayKey) {
        filteredTasks.filter { task ->
            TaskFilterEngine.isCompletedTask(task, todayKey)
        }.sortedByDescending { it.doneAt ?: it.updatedAt }
    }
    val allTasksScoped = remember(filteredTasks, todayKey, manualTaskOrder, explicitGroupNumbers) {
        TaskFilterEngine.sortForList(filteredTasks, todayKey, manualTaskOrder, explicitGroupNumbers)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Group & Search strictly aligned on the same straight baseline
        item(key = "tasks_search_and_group_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search tasks...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search tasks", modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.1f)
                )

                ExposedDropdownMenuBox(
                    expanded = groupMenuExpanded,
                    onExpandedChange = { groupMenuExpanded = !groupMenuExpanded },
                    modifier = Modifier.weight(0.9f)
                ) {
                    val activeGroupLabel = when (selectedGroupFilter) {
                        null -> "All Groups"
                        "Inbox" -> "Inbox"
                        else -> {
                            val num = explicitGroupNumbers[selectedGroupFilter!!.lowercase()]
                            if (num != null) "#$num $selectedGroupFilter" else selectedGroupFilter!!
                        }
                    }
                    OutlinedTextField(
                        value = activeGroupLabel,
                        onValueChange = {},
                        readOnly = true,
                        leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp)) },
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
                        DropdownMenuItem(
                            text = {
                                val inboxCnt = tasks.count { TaskFilterEngine.matchesGroupFilter(it, "Inbox") }
                                Text("Inbox ($inboxCnt)")
                            },
                            onClick = {
                                selectedGroupFilter = "Inbox"
                                groupMenuExpanded = false
                            }
                        )
                        orderedGroups.forEach { grp ->
                            val cnt = tasks.count { it.groupName.trim().equals(grp, ignoreCase = true) }
                            val explicitNum = explicitGroupNumbers[grp.lowercase()]
                            DropdownMenuItem(
                                text = { Text("${if (explicitNum != null) "#$explicitNum " else ""}$grp ($cnt)") },
                                onClick = {
                                    selectedGroupFilter = grp
                                    groupMenuExpanded = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "⚙ Number & Order Groups",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                groupMenuExpanded = false
                                showGroupManager = true
                            }
                        )
                    }
                }
            }
        }

        // Quick controls bar when a named group is selected (easy 1/2 number & front/back moving)
        val chosenNamedGroup = selectedGroupFilter?.takeIf { !it.equals("Inbox", ignoreCase = true) }
        if (chosenNamedGroup != null) {
            item(key = "selected_group_controls") {
                val explicitNum = explicitGroupNumbers[chosenNamedGroup.lowercase()]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (explicitNum != null) "#$explicitNum $chosenNamedGroup" else chosenNamedGroup,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            ForgeActionPill(
                                text = if (explicitNum != null) "#$explicitNum" else "Set #",
                                isPrimary = explicitNum != null,
                                accentColor = Indigo500,
                                onClick = { editingNumberGroup = chosenNamedGroup }
                            )
                            if (orderedGroups.size > 1) {
                                IconButton(
                                    onClick = {
                                        TaskGroupPriorityStorage.moveGroupForward(context, chosenNamedGroup, rawGroupNames)
                                        groupOrderVersion++
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move group front", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        TaskGroupPriorityStorage.moveGroupBackward(context, chosenNamedGroup, rawGroupNames)
                                        groupOrderVersion++
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move group back", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Three filters: Today | Completed | All
        item(key = "tasks_three_filters") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TaskOrganizationMode.entries.forEach { mode ->
                    val badgeCount = when (mode) {
                        TaskOrganizationMode.TODAY -> todayScheduledAndRecurring.size + todayInboxTasks.size
                        TaskOrganizationMode.COMPLETED -> completedTasks.size
                        TaskOrganizationMode.ALL -> allTasksScoped.size
                    }
                    FilterChip(
                        selected = orgMode == mode,
                        onClick = { orgMode = mode },
                        label = { Text("${mode.label} ($badgeCount)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Instant <1s Inbox Capture Bar
        item(key = "quick_inbox_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = quickInboxDraft,
                    onValueChange = { quickInboxDraft = it },
                    placeholder = {
                        Text(
                            if (chosenNamedGroup != null) "Quick add to $chosenNamedGroup..."
                            else "Quick add to Inbox...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitQuickInbox() }),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { submitQuickInbox() },
                    enabled = quickInboxDraft.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Instant add", modifier = Modifier.size(18.dp))
                }
            }
        }

        when (orgMode) {
            TaskOrganizationMode.TODAY -> {
                if (todayScheduledAndRecurring.isEmpty() && todayInboxTasks.isEmpty()) {
                    item(key = "today_empty") {
                        ForgeCard(borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)) {
                            Text(
                                text = if (chosenNamedGroup != null) {
                                    "No tasks for Today in $chosenNamedGroup."
                                } else {
                                    "No tasks for Today or Inbox."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    if (todayScheduledAndRecurring.isNotEmpty()) {
                        val todayIds = todayScheduledAndRecurring.map { it.id }
                        item(key = "today_sched_header") {
                            Text(
                                text = if (chosenNamedGroup != null) {
                                    "$chosenNamedGroup • Today (${todayScheduledAndRecurring.size})"
                                } else {
                                    "Today & Recurring (${todayScheduledAndRecurring.size})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(todayScheduledAndRecurring, key = { "ts_${it.id}" }) { task ->
                            val itemKey = "ts_${task.id}"
                            val isDragging = draggingTaskKey == itemKey
                            TaskRowCard(
                                task = task,
                                todayKey = todayKey,
                                explicitGroupNumber = explicitGroupNumbers[task.groupName.trim().lowercase()],
                                itemKey = itemKey,
                                dragEnabled = todayIds.size > 1,
                                isDragging = isDragging,
                                dragOffsetY = if (isDragging) dragOffsetY else 0f,
                                onDragStart = { handleDragStart(itemKey) },
                                onDragDelta = { dy -> handleDragDelta(task.id, itemKey, "ts_", todayIds, dy) },
                                onDragEnd = handleDragEnd,
                                onTick = { onTickTask(task) },
                                onAdvancePriority = { onAdvancePriority(task) },
                                onLogStep = { onLogTaskStep(task) },
                                onStartFocus = { onStartTimerForTask(task) },
                                onEdit = { onEditTask(task) },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }
                    if (todayInboxTasks.isNotEmpty()) {
                        val inboxIds = todayInboxTasks.map { it.id }
                        item(key = "today_inbox_header") {
                            Text(
                                text = "Inbox (${todayInboxTasks.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Indigo500,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(todayInboxTasks, key = { "ti_${it.id}" }) { task ->
                            val itemKey = "ti_${task.id}"
                            val isDragging = draggingTaskKey == itemKey
                            TaskRowCard(
                                task = task,
                                todayKey = todayKey,
                                explicitGroupNumber = null,
                                itemKey = itemKey,
                                dragEnabled = inboxIds.size > 1,
                                isDragging = isDragging,
                                dragOffsetY = if (isDragging) dragOffsetY else 0f,
                                onDragStart = { handleDragStart(itemKey) },
                                onDragDelta = { dy -> handleDragDelta(task.id, itemKey, "ti_", inboxIds, dy) },
                                onDragEnd = handleDragEnd,
                                onTick = { onTickTask(task) },
                                onAdvancePriority = { onAdvancePriority(task) },
                                onLogStep = { onLogTaskStep(task) },
                                onStartFocus = { onStartTimerForTask(task) },
                                onEdit = { onEditTask(task) },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }
                }
            }
            TaskOrganizationMode.COMPLETED -> {
                if (completedTasks.isEmpty()) {
                    item(key = "completed_empty") {
                        ForgeCard(borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)) {
                            Text(
                                text = "No completed tasks match the current filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    val completedDated = completedTasks.filter { !TaskFilterEngine.isInboxBucket(it) }
                    val completedInbox = completedTasks.filter { TaskFilterEngine.isInboxBucket(it) }
                    if (completedDated.isNotEmpty()) {
                        item(key = "completed_dated_header") {
                            Text(
                                text = "Completed (${completedDated.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Emerald500
                            )
                        }
                        items(completedDated, key = { "cd_${it.id}" }) { task ->
                            TaskRowCard(
                                task = task,
                                todayKey = todayKey,
                                explicitGroupNumber = explicitGroupNumbers[task.groupName.trim().lowercase()],
                                forceCompletedDisplay = true,
                                onTick = { onTickTask(task) },
                                onAdvancePriority = { onAdvancePriority(task) },
                                onLogStep = { onLogTaskStep(task) },
                                onStartFocus = { onStartTimerForTask(task) },
                                onEdit = { onEditTask(task) },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }
                    if (completedInbox.isNotEmpty()) {
                        item(key = "completed_inbox_header") {
                            Text(
                                text = "Completed • Inbox (${completedInbox.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Indigo500,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(completedInbox, key = { "ci_${it.id}" }) { task ->
                            TaskRowCard(
                                task = task,
                                todayKey = todayKey,
                                explicitGroupNumber = null,
                                forceCompletedDisplay = true,
                                onTick = { onTickTask(task) },
                                onAdvancePriority = { onAdvancePriority(task) },
                                onLogStep = { onLogTaskStep(task) },
                                onStartFocus = { onStartTimerForTask(task) },
                                onEdit = { onEditTask(task) },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }
                }
            }
            TaskOrganizationMode.ALL -> {
                if (allTasksScoped.isEmpty()) {
                    item(key = "all_empty") {
                        ForgeCard(borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)) {
                            Text(
                                text = "No tasks match the current filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else if (chosenNamedGroup != null) {
                    // Specific group selected in All: show ALL tasks of that group (open + completed) directly
                    val groupTaskIds = allTasksScoped.map { it.id }
                    items(allTasksScoped, key = { "all_sel_${it.id}" }) { task ->
                        val itemKey = "all_sel_${task.id}"
                        val isDragging = draggingTaskKey == itemKey
                        TaskRowCard(
                            task = task,
                            todayKey = todayKey,
                            explicitGroupNumber = explicitGroupNumbers[task.groupName.trim().lowercase()],
                            itemKey = itemKey,
                            dragEnabled = groupTaskIds.size > 1,
                            isDragging = isDragging,
                            dragOffsetY = if (isDragging) dragOffsetY else 0f,
                            onDragStart = { handleDragStart(itemKey) },
                            onDragDelta = { dy -> handleDragDelta(task.id, itemKey, "all_sel_", groupTaskIds, dy) },
                            onDragEnd = handleDragEnd,
                            onTick = { onTickTask(task) },
                            onAdvancePriority = { onAdvancePriority(task) },
                            onLogStep = { onLogTaskStep(task) },
                            onStartFocus = { onStartTimerForTask(task) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task) }
                        )
                    }
                } else {
                    val somedayTasks = allTasksScoped.filter { it.isSomeday }
                    val regularAll = allTasksScoped.filter { !it.isSomeday }
                    val groupedBuckets = regularAll.groupBy {
                        val g = it.groupName.trim()
                        if (g.isEmpty() || g.equals("Inbox", ignoreCase = true)) "Inbox" else g
                    }
                    val orderedBucketNames = buildList {
                        orderedGroups.forEach { g ->
                            if (groupedBuckets.containsKey(g)) add(g)
                        }
                        groupedBuckets.keys.filter { it != "Inbox" && it !in this }.sorted().forEach { add(it) }
                        if (groupedBuckets.containsKey("Inbox")) add("Inbox")
                    }
                    orderedBucketNames.forEach { grpName ->
                        val grpTasks = TaskFilterEngine.sortForList(
                            groupedBuckets[grpName].orEmpty(),
                            todayKey,
                            manualTaskOrder,
                            explicitGroupNumbers
                        )
                        val grpIds = grpTasks.map { it.id }
                        val explicitNum = if (grpName == "Inbox") null else explicitGroupNumbers[grpName.lowercase()]
                        item(key = "all_grp_header_$grpName") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${if (explicitNum != null) "#$explicitNum " else ""}$grpName • ${grpTasks.size}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (grpName == "Inbox") Indigo500 else MaterialTheme.colorScheme.onSurface
                                )
                                if (grpName != "Inbox") {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ForgeActionPill(
                                            text = if (explicitNum != null) "#$explicitNum" else "Set #",
                                            isPrimary = explicitNum != null,
                                            accentColor = Indigo500,
                                            onClick = { editingNumberGroup = grpName }
                                        )
                                        if (orderedGroups.size > 1) {
                                            IconButton(
                                                onClick = {
                                                    TaskGroupPriorityStorage.moveGroupForward(context, grpName, rawGroupNames)
                                                    groupOrderVersion++
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move front", modifier = Modifier.size(15.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    TaskGroupPriorityStorage.moveGroupBackward(context, grpName, rawGroupNames)
                                                    groupOrderVersion++
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move back", modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        items(grpTasks, key = { "all_${it.id}" }) { task ->
                            val itemKey = "all_${task.id}"
                            val isDragging = draggingTaskKey == itemKey
                            TaskRowCard(
                                task = task,
                                todayKey = todayKey,
                                explicitGroupNumber = explicitNum,
                                itemKey = itemKey,
                                dragEnabled = grpIds.size > 1,
                                isDragging = isDragging,
                                dragOffsetY = if (isDragging) dragOffsetY else 0f,
                                onDragStart = { handleDragStart(itemKey) },
                                onDragDelta = { dy -> handleDragDelta(task.id, itemKey, "all_", grpIds, dy) },
                                onDragEnd = handleDragEnd,
                                onTick = { onTickTask(task) },
                                onAdvancePriority = { onAdvancePriority(task) },
                                onLogStep = { onLogTaskStep(task) },
                                onStartFocus = { onStartTimerForTask(task) },
                                onEdit = { onEditTask(task) },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }
                    if (somedayTasks.isNotEmpty()) {
                        val sdIds = somedayTasks.map { it.id }
                        item(key = "all_someday_header") {
                            Text(
                                text = "Someday (${somedayTasks.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(somedayTasks, key = { "sd_${it.id}" }) { task ->
                            val itemKey = "sd_${task.id}"
                            val isDragging = draggingTaskKey == itemKey
                            TaskRowCard(
                                task = task,
                                todayKey = todayKey,
                                explicitGroupNumber = explicitGroupNumbers[task.groupName.trim().lowercase()],
                                itemKey = itemKey,
                                dragEnabled = sdIds.size > 1,
                                isDragging = isDragging,
                                dragOffsetY = if (isDragging) dragOffsetY else 0f,
                                onDragStart = { handleDragStart(itemKey) },
                                onDragDelta = { dy -> handleDragDelta(task.id, itemKey, "sd_", sdIds, dy) },
                                onDragEnd = handleDragEnd,
                                onTick = { onTickTask(task) },
                                onAdvancePriority = { onAdvancePriority(task) },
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskRowCard(
    task: TaskEntity,
    todayKey: String = ActivityProgressCalculator.dateKey(System.currentTimeMillis()),
    explicitGroupNumber: Int? = null,
    forceCompletedDisplay: Boolean = false,
    itemKey: String = "task_${task.id}",
    dragEnabled: Boolean = false,
    isDragging: Boolean = false,
    dragOffsetY: Float = 0f,
    onDragStart: () -> Unit = {},
    onDragDelta: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onTick: () -> Unit,
    onAdvancePriority: () -> Unit = {},
    onLogStep: () -> Unit,
    onStartFocus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDone = forceCompletedDisplay || ActivityProgressCalculator.isTaskDoneOnDate(task, todayKey)
    val isOverdue = !isDone && !task.isRecurring && !task.isSomeday && task.dueDate != null && task.dueDate < todayKey
    val isDueToday = !isDone && task.dueDate == todayKey
    val priority = TaskPriority.fromStringOrDefault(task.priority)
    val priorityColor = when (priority) {
        TaskPriority.DO_NOW -> MaterialTheme.colorScheme.error
        TaskPriority.PLAN -> Indigo500
        TaskPriority.QUICK -> Amber500
        TaskPriority.LATER -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val tags = remember(task.labelsCsv) { task.parsedLabels() }
    val recDays = remember(task.recurringDaysCsv) { task.parsedRecurringDays() }

    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentDragEnabled by rememberUpdatedState(dragEnabled)

    val stripeColor = when {
        isDone -> Emerald500
        isOverdue -> Rose600
        else -> priorityColor
    }

    ForgeCard(
        onClick = onEdit,
        modifier = Modifier
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                translationY = if (isDragging) dragOffsetY else 0f
                scaleX = if (isDragging) 1.02f else 1f
                scaleY = if (isDragging) 1.02f else 1f
            }
            .pointerInput(itemKey) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        if (currentDragEnabled) currentOnDragStart()
                    },
                    onDrag = { change, dragAmount ->
                        if (currentDragEnabled) {
                            change.consume()
                            currentOnDragDelta(dragAmount.y)
                        }
                    },
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragEnd() }
                )
            },
        borderColor = when {
            isDragging -> MaterialTheme.colorScheme.primary
            isDone -> Emerald500.copy(alpha = 0.35f)
            isOverdue -> Rose600.copy(alpha = 0.55f)
            priority == TaskPriority.DO_NOW -> Rose600.copy(alpha = 0.42f)
            isDueToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.52f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left accent stripe for instant visual status & priority scan
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(stripeColor.copy(alpha = if (isDone) 0.55f else 0.9f))
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Vertically centered checkbox
                    IconButton(
                        onClick = onTick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (isDone) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            contentDescription = "Toggle task",
                            tint = if (isDone) Emerald500 else stripeColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    // Clean 2-tier content: Title first, compact pills second
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDone) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (isDone) TextDecoration.LineThrough else null,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = onAdvancePriority,
                                shape = RoundedCornerShape(6.dp),
                                color = priorityColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = priority.numberedLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = priorityColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (task.groupName.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "${if (explicitGroupNumber != null) "#$explicitGroupNumber " else ""}${task.groupName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (task.dueDate == null && !task.isRecurring && !task.isSomeday) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Indigo500.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "Inbox",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Indigo500,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (task.dueDate != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = when {
                                        isOverdue -> Rose600.copy(alpha = 0.14f)
                                        isDueToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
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
                                            isOverdue -> Rose600
                                            isDueToday -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (recDays.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Emerald500.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Default.Loop, contentDescription = null, tint = Emerald500, modifier = Modifier.size(10.dp))
                                        Text(
                                            text = recDays.sorted().joinToString(",") { CalendarViewModel.isoDayShortName(it).take(2) },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Emerald500
                                        )
                                    }
                                }
                            }
                            if (task.isSomeday) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "Someday",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            tags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Amber500.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = Amber500,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (task.checkInCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Emerald500.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${task.checkInCount}x step",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Emerald500,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                            Icon(androidx.compose.material.icons.Icons.Default.Edit, contentDescription = "Edit task", modifier = Modifier.size(15.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                            Icon(androidx.compose.material.icons.Icons.Default.DeleteOutline, contentDescription = "Delete task", modifier = Modifier.size(15.dp))
                        }
                        if (dragEnabled) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .pointerInput(itemKey) {
                                        detectDragGestures(
                                            onDragStart = { currentOnDragStart() },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                currentOnDragDelta(dragAmount.y)
                                            },
                                            onDragEnd = { currentOnDragEnd() },
                                            onDragCancel = { currentOnDragEnd() }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DragIndicator,
                                    contentDescription = "Drag to reorder task",
                                    tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (!isDone) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 42.dp),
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
                            accentColor = stripeColor,
                            onClick = onStartFocus
                        )
                    }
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
    var activeAmountDialogItem by remember { mutableStateOf<ActivityProgressItem?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    activeAmountDialogItem?.let { target ->
        val act = target.activity
        val isMinutes = act.goalType.startsWith("MINUTES_")
        val isSteps = !isMinutes && act.nextSteps.trim().equals("steps", ignoreCase = true)
        val unitLabel = when {
            isMinutes -> "minutes"
            act.nextSteps.isNotBlank() -> act.nextSteps.trim()
            else -> "count"
        }
        var isSetTotalMode by remember(target.activity.id) { mutableStateOf(false) }
        var amountDraft by remember(target.activity.id, isSetTotalMode) {
            mutableStateOf(
                if (isSetTotalMode) target.todayProgress.toString()
                else when {
                    isMinutes -> "90"
                    isSteps -> "2000"
                    else -> "5"
                }
            )
        }
        AlertDialog(
            onDismissRequest = { activeAmountDialogItem = null },
            title = { Text("${act.name} • Log $unitLabel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Today so far: ${target.todayProgress} $unitLabel",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isSetTotalMode,
                            onClick = { isSetTotalMode = false },
                            label = { Text("Add Amount") }
                        )
                        FilterChip(
                            selected = isSetTotalMode,
                            onClick = { isSetTotalMode = true },
                            label = { Text("Set Today's Total") }
                        )
                    }
                    val step = when {
                        isMinutes -> 15
                        isSteps -> 500
                        else -> 1
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cur = amountDraft.toIntOrNull() ?: 0
                                amountDraft = (cur - step).coerceAtLeast(if (isSetTotalMode) 0 else 1).toString()
                            }
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                        }
                        OutlinedTextField(
                            value = amountDraft,
                            onValueChange = { raw -> amountDraft = raw.filter { it.isDigit() }.take(6) },
                            label = { Text(if (isSetTotalMode) "Total ($unitLabel)" else "Add ($unitLabel)") },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val cur = amountDraft.toIntOrNull() ?: 0
                                amountDraft = (cur + step).coerceAtMost(999_999).toString()
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val presets = when {
                            isMinutes -> listOf(15, 30, 45, 60, 90, 120)
                            isSteps -> listOf(500, 1000, 2500, 5000, 10000)
                            else -> listOf(1, 5, 10, 25, 50, 100)
                        }
                        presets.forEach { preset ->
                            FilterChip(
                                selected = amountDraft.toIntOrNull() == preset,
                                onClick = { amountDraft = preset.toString() },
                                label = {
                                    val prefix = if (isSetTotalMode) "" else "+"
                                    Text(if (isMinutes) "$prefix${preset}m" else "$prefix$preset")
                                }
                            )
                        }
                    }
                    if (target.todayProgress > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onUndoToday(act)
                                    activeAmountDialogItem = null
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Undo Last")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSetTodayTotal(act, 0)
                                    activeAmountDialogItem = null
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Reset 0", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountDraft.toIntOrNull() ?: 0
                        if (isSetTotalMode) {
                            onSetTodayTotal(act, amt.coerceAtLeast(0))
                        } else {
                            val addAmt = amt.coerceAtLeast(1)
                            if (isMinutes) onLogQuick(act, addAmt, 1)
                            else onLogQuick(act, null, addAmt)
                        }
                        activeAmountDialogItem = null
                    }
                ) { Text(if (isSetTotalMode) "Save Total" else "Add Progress") }
            },
            dismissButton = {
                TextButton(onClick = { activeAmountDialogItem = null }) { Text("Cancel") }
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
    val daysLeftInWeek = remember { ActivityProgressCalculator.daysRemainingInWeek() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "activities_compact_search_and_status") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search activities...", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search activities", modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (notStartedCount > 0) Amber500.copy(alpha = 0.14f) else Emerald500.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (notStartedCount > 0) Amber500.copy(alpha = 0.4f) else Emerald500.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.combinedClickable(
                            onClick = {},
                            onDoubleClick = onOpenPrivateVault
                        )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = "$goalHitCount/${allGoodItems.size} hit",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (notStartedCount > 0) Amber500 else Emerald500
                            )
                            Text(
                                text = if (notStartedCount > 0) "$notStartedCount at 0" else "All active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (notStartedCount > 0) {
                    val zeroNames = allGoodItems.filter { it.weeklyProgress <= 0 }.take(2).joinToString(" & ") { it.activity.name }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Amber500.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Amber500.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(onClick = {}, onDoubleClick = onOpenPrivateVault)
                    ) {
                        Text(
                            text = if (daysLeftInWeek <= 3) {
                                "$daysLeftInWeek day(s) left this week — $zeroNames is still at 0. One tiny step today turns the week around!"
                            } else {
                                "Break the zero: $zeroNames hasn't started yet. Even 1 small rep today builds tomorrow's streak."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
            val isWeeklyGoal = act.goalType == ActivityGoalType.TIMES_PER_WEEK.name ||
                act.goalType == ActivityGoalType.MINUTES_PER_WEEK.name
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
                "${item.weeklyProgress} out of $goal${if (unit.isNotEmpty()) " $unit" else ""} $periodLabel"
            } else {
                "${item.weeklyProgress} out of goal $periodLabel"
            }
            val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val stateBaseColor = when {
                isCompleted -> Emerald500
                isNotStarted -> Rose600
                else -> Indigo700
            }
            val stateTextColor = adaptiveAccentTextColor(stateBaseColor, isDarkTheme)
            val statusLabel = when {
                isCompleted -> "✓ Goal Hit"
                isNotStarted -> if (isWeeklyGoal) "No Log Yet This Week" else "Needs Kickoff"
                else -> "In Progress"
            }
            val statusContainerColor = stateBaseColor.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
            val statusTextColor = stateTextColor
            val helperHint = when {
                isCompleted -> "Promise kept! Bonus reps build automatic habits."
                item.yesterdayGoalMet == false -> "Yesterday slipped — make today your comeback win!"
                isNotStarted && isWeeklyGoal && daysLeftInWeek <= 3 ->
                    "Still 0 with $daysLeftInWeek day(s) left — reclaim your week with 1 step now!"
                isNotStarted ->
                    "0 logged $periodLabel — don't leave yourself waiting. Just 1 small step breaks inertia!"
                hasGoal && isWeeklyGoal ->
                    "$remaining${if (unit.isNotEmpty()) " $unit" else ""} left · ~${(remaining + daysLeftInWeek - 1) / daysLeftInWeek}${if (unit.isNotEmpty()) " $unit" else ""}/day keeps pace"
                hasGoal -> "$remaining${if (unit.isNotEmpty()) " $unit" else ""} left to hit goal"
                else -> "Active $periodLabel — every rep counts"
            }

            val actContext = androidx.compose.ui.platform.LocalContext.current
            val actIcon = com.focusforge.app.ui.components.PremiumIconCatalog.resolveForActivity(
                context = actContext,
                activityId = act.id,
                name = act.name,
                isQuitHabit = false
            )
            val actFocusType = com.focusforge.app.scheduling.BlockType.fromStringOrDefault(act.focusType)
            val cardAccent = stateBaseColor
            ForgeCard(
                accentColor = cardAccent,
                borderColor = stateBaseColor.copy(alpha = if (isNotStarted) 0.50f else 0.60f)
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
                            color = stateBaseColor,
                            trackColor = if (isNotStarted) Rose600.copy(alpha = 0.20f) else stateBaseColor.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = progressText,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = stateTextColor,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { activeAmountDialogItem = item },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = "Log or edit today", modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (item.todayProgress > 0) "Adjust / Log" else "Enter Amount",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Button(onClick = { onLogQuick(act, null, 1) }) {
                                Text(
                                    when {
                                        isCompleted -> if (isMinutes) "+15m" else "Log +"
                                        isNotStarted -> "Break Zero"
                                        else -> if (isMinutes) "+15m" else "Log +1"
                                    }
                                )
                            }
                        }
                    }

                    val isStepsUnit = !isMinutes && act.nextSteps.trim().equals("steps", ignoreCase = true)
                    val quickOptions = when {
                        isMinutes -> listOf(30 to "+30m", 60 to "+60m", 90 to "+90m")
                        isStepsUnit -> listOf(1000 to "+1k", 5000 to "+5k", 10000 to "+10k")
                        (goal >= 50) -> listOf(5 to "+5", 10 to "+10", 25 to "+25")
                        else -> emptyList()
                    }
                    if (quickOptions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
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
                        }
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

@OptIn(ExperimentalLayoutApi::class)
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
    val context = androidx.compose.ui.platform.LocalContext.current
    var cravingHelpActivity by remember { mutableStateOf<com.focusforge.app.data.local.entity.ActivityEntity?>(null) }
    var triggerFinderActivity by remember { mutableStateOf<com.focusforge.app.data.local.entity.ActivityEntity?>(null) }
    var triggerRefreshVersion by remember { mutableIntStateOf(0) }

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

                                // Yesterday's log reflection + trigger profile summary
                                item.yesterdayProgress?.let { ySlips ->
                                    val yGood = item.yesterdayGoalMet == true && ySlips == 0
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (yGood) Emerald500.copy(alpha = 0.12f) else MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (yGood) Emerald500.copy(alpha = 0.38f) else MaterialTheme.colorScheme.error.copy(alpha = 0.38f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (yGood) {
                                                    "Yesterday: Clean (0 slips" +
                                                        (if (item.yesterdayResistedCount > 0) " • ${item.yesterdayResistedCount} resisted" else "") +
                                                        ")"
                                                } else {
                                                    "Yesterday: $ySlips slip(s)" +
                                                        (if (item.yesterdayResistedCount > 0) " • ${item.yesterdayResistedCount} resisted" else "")
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (yGood) adaptiveAccentTextColor(Emerald500, isDark) else MaterialTheme.colorScheme.error
                                            )
                                            Text(
                                                text = if (yGood) {
                                                    "Strong win yesterday! Spot your cues early and protect the streak today."
                                                } else {
                                                    "Slip happened yesterday — map the craving, cue, and mental/situational conditions below."
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                val savedTriggerPlan = remember(act.id, triggerRefreshVersion) {
                                    BadHabitTriggerStorage.load(context, act.id)
                                }
                                val triggerSummary = savedTriggerPlan.summaryText()
                                if (triggerSummary.isNotBlank()) {
                                    Text(
                                        text = triggerSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Indigo500
                                    )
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
                                        onClick = {
                                            BadHabitTriggerStorage.recordOccurrence(context, act.id, "Resisted")
                                            onLogResisted(act)
                                        },
                                        style = ForgeButtonStyle.PRIMARY,
                                        accentColor = Emerald500,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                ForgeButton(
                                    text = "Log Slip (+1)",
                                    onClick = {
                                        BadHabitTriggerStorage.recordOccurrence(context, act.id, "Slip")
                                        onLogSlip(act)
                                    },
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
                                    text = "Craving, Cue & Conditions Finder",
                                    onClick = { triggerFinderActivity = act },
                                    accentColor = if (item.yesterdayGoalMet == false) MaterialTheme.colorScheme.error else Indigo500,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                ForgeActionPill(
                                    text = "Log Urge Check-In • Track State Now",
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
        val existingPlan = remember(targetAct.id, triggerRefreshVersion) {
            BadHabitTriggerStorage.load(context, targetAct.id)
        }
        var liveConditions by remember(targetAct.id) { mutableStateOf(existingPlan.conditions) }
        var liveMentalStates by remember(targetAct.id) { mutableStateOf(existingPlan.mentalStates) }
        ForgeDialogContainer(
            onDismissRequest = { cravingHelpActivity = null },
            title = "Urge Check-In • ${targetAct.name}",
            subtitle = "Log what is happening right now (feeds future AI trigger insights)",
            accentColor = Emerald500,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "You are not controlled by ${targetAct.name}. Pause for 3 slow breaths, spot the condition & mental state below, and choose how to respond.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Right-Now Conditions", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Alone", "Late Night", "Bedroom / Bed", "With Phone in Hand", "After Hard Task").forEach { cond ->
                            val sel = cond in liveConditions
                            FilterChip(
                                selected = sel,
                                onClick = { liveConditions = if (sel) liveConditions - cond else liveConditions + cond },
                                label = { Text(cond, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text("Mental State Right Now", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Stressed", "Bored", "Lonely", "Tired / Exhausted", "Anxious", "Overwhelmed").forEach { st ->
                            val sel = st in liveMentalStates
                            FilterChip(
                                selected = sel,
                                onClick = { liveMentalStates = if (sel) liveMentalStates - st else liveMentalStates + st },
                                label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            actions = {
                ForgeButton(
                    text = "Log Slip",
                    onClick = {
                        val updated = existingPlan.copy(conditions = liveConditions, mentalStates = liveMentalStates)
                        BadHabitTriggerStorage.save(context, targetAct.id, updated)
                        BadHabitTriggerStorage.recordOccurrence(context, targetAct.id, "Slip", updated)
                        triggerRefreshVersion++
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
                        val updated = existingPlan.copy(conditions = liveConditions, mentalStates = liveMentalStates)
                        BadHabitTriggerStorage.save(context, targetAct.id, updated)
                        BadHabitTriggerStorage.recordOccurrence(context, targetAct.id, "Resisted", updated)
                        triggerRefreshVersion++
                        onLogResisted(targetAct)
                        cravingHelpActivity = null
                    },
                    accentColor = Emerald500,
                    modifier = Modifier.weight(1f)
                )
            }
        )
    }

    triggerFinderActivity?.let { targetAct ->
        var plan by remember(targetAct.id) {
            mutableStateOf(BadHabitTriggerStorage.load(context, targetAct.id))
        }
        val occurrences = remember(targetAct.id, triggerRefreshVersion) {
            BadHabitTriggerStorage.loadOccurrences(context, targetAct.id)
        }
        ForgeDialogContainer(
            onDismissRequest = { triggerFinderActivity = null },
            title = "Craving, Cue & Conditions • ${targetAct.name}",
            subtitle = "Map what drives urges — saved data will power AI trigger analysis soon",
            accentColor = Indigo500,
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "1. What Craving / Reward is behind it?",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BadHabitTriggerStorage.cravingPresets.forEach { crav ->
                            FilterChip(
                                selected = plan.craving.equals(crav, ignoreCase = true),
                                onClick = { plan = plan.copy(craving = if (plan.craving.equals(crav, true)) "" else crav) },
                                label = { Text(crav, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = plan.craving,
                        onValueChange = { v -> plan = plan.copy(craving = v) },
                        label = { Text("Craving (or type your own)") },
                        placeholder = { Text("e.g., Escape stress, instant dopamine") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "2. Trigger Cue (When / Where / What starts it?)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BadHabitTriggerStorage.cuePresets.forEach { cue ->
                            FilterChip(
                                selected = plan.cueTrigger.equals(cue, ignoreCase = true),
                                onClick = { plan = plan.copy(cueTrigger = if (plan.cueTrigger.equals(cue, true)) "" else cue) },
                                label = { Text(cue, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = plan.cueTrigger,
                        onValueChange = { v -> plan = plan.copy(cueTrigger = v) },
                        label = { Text("Trigger cue") },
                        placeholder = { Text("e.g., Checking phone right after work") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "3. Conditions (e.g., Alone, Late Night, In Bed)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BadHabitTriggerStorage.conditionPresets.forEach { cond ->
                            val sel = cond in plan.conditions
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    val next = if (sel) plan.conditions - cond else plan.conditions + cond
                                    plan = plan.copy(conditions = next)
                                },
                                label = { Text(cond, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = plan.customCondition,
                        onValueChange = { v -> plan = plan.copy(customCondition = v) },
                        label = { Text("Other condition (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "4. Mental States (What were you feeling?)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BadHabitTriggerStorage.mentalStatePresets.forEach { state ->
                            val sel = state in plan.mentalStates
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    val next = if (sel) plan.mentalStates - state else plan.mentalStates + state
                                    plan = plan.copy(mentalStates = next)
                                },
                                label = { Text(state, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = plan.customMentalState,
                        onValueChange = { v -> plan = plan.copy(customMentalState = v) },
                        label = { Text("Other mental state (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "5. Friction & Replacement Plan",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    BadHabitTriggerStorage.frictionSteps.forEach { (stepId, stepLabel) ->
                        val checked = stepId in plan.checkedSteps
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val nextSteps = if (checked) plan.checkedSteps - stepId else plan.checkedSteps + stepId
                                    plan = plan.copy(checkedSteps = nextSteps)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (checked) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stepLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    OutlinedTextField(
                        value = plan.ifThenReplacement,
                        onValueChange = { v -> plan = plan.copy(ifThenReplacement = v) },
                        label = { Text("Healthy If-Then Replacement") },
                        placeholder = { Text("e.g., When stressed & alone, walk 5 mins or drink water") },
                        singleLine = false,
                        maxLines = 2,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (occurrences.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Indigo500.copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Captured ${occurrences.size} urge snapshot(s) with conditions & mental states — ready for Phase 5 AI pattern insights.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Indigo500,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    ForgeActionPill(
                        text = "Block Trigger Apps in Activity Rules →",
                        accentColor = MaterialTheme.colorScheme.error,
                        onClick = {
                            BadHabitTriggerStorage.save(context, targetAct.id, plan)
                            triggerRefreshVersion++
                            triggerFinderActivity = null
                            onEditActivity(targetAct)
                        }
                    )
                }
            },
            actions = {
                ForgeButton(
                    text = "Save Trigger Profile",
                    onClick = {
                        BadHabitTriggerStorage.save(context, targetAct.id, plan)
                        triggerRefreshVersion++
                        triggerFinderActivity = null
                    },
                    accentColor = Indigo500,
                    modifier = Modifier.fillMaxWidth()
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
