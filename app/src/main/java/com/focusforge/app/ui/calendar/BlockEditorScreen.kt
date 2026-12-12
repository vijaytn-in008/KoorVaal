package com.focusforge.app.ui.calendar

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.focusforge.app.data.local.entity.ActivityEntity
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.data.local.entity.BlockTrackingMode
import com.focusforge.app.data.local.entity.CustomBlockCategoryEntity
import com.focusforge.app.data.local.entity.TaskPriority
import com.focusforge.app.data.local.entity.TimeBlockEntity
import com.focusforge.app.data.model.BlockingProfile
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.scheduling.BlockType
import com.focusforge.app.scheduling.OccurrenceEngine
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BlockEditorScreen(
    createKind: CreateItemKind,
    openedFromQuickAdd: Boolean = false,
    eventState: BlockEditorState,
    taskState: TaskDraftState,
    activityState: ActivityDraftState,
    customCategories: List<CustomBlockCategoryEntity>,
    editingCustomCategory: CustomBlockCategoryEntity?,
    activities: List<ActivityEntity>,
    availableBlocks: List<TimeBlockEntity>,
    allTasks: List<com.focusforge.app.data.local.entity.TaskEntity> = emptyList(),
    installedApps: List<Pair<String, String>>,
    appCategories: Map<String, com.focusforge.app.data.model.AppCategoryTag> = emptyMap(),
    is24HourDevice: Boolean,
    showCustomCategoryDialog: Boolean,
    onSelectKind: (CreateItemKind) -> Unit,
    onUpdateEvent: ((BlockEditorState) -> BlockEditorState) -> Unit,
    onUpdateTask: ((TaskDraftState) -> TaskDraftState) -> Unit,
    onUpdateActivity: ((ActivityDraftState) -> ActivityDraftState) -> Unit,
    onToggleDay: (Int) -> Unit,
    onSaveEvent: () -> Unit,
    onSaveTask: () -> Unit,
    onSaveActivity: () -> Unit,
    onDeleteEvent: () -> Unit,
    onOpenCustomCategoryDialog: (Boolean, CustomBlockCategoryEntity?) -> Unit,
    onSaveCustomCategory: (Long, String, String, BlockingProfile, Boolean, Boolean, Boolean) -> Unit,
    onDeleteCustomCategory: (Long) -> Unit,
    onSaveDraft: () -> Unit = {},
    onResumeDraft: (com.focusforge.app.data.repository.SavedItemDraft) -> Unit = {},
    onDeleteDraft: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val isEditingEvent = createKind == CreateItemKind.EVENT && eventState.editingBlockId != 0L
    val isEditingTask = createKind == CreateItemKind.TASK && taskState.editingTaskId != 0L
    val isEditingActivity = createKind == CreateItemKind.ACTIVITY && activityState.editingActivityId != 0L
    val isEditingAny = isEditingEvent || isEditingTask || isEditingActivity

    if (showCustomCategoryDialog) {
        CreateOrEditCustomCategoryDialog(
            editing = editingCustomCategory,
            onConfirm = { editingId, name, emoji, profile, dnsDist, timerSuggest, dnd ->
                onSaveCustomCategory(editingId, name, emoji, profile, dnsDist, timerSuggest, dnd)
            },
            onDelete = { id -> onDeleteCustomCategory(id) },
            onDismiss = { onOpenCustomCategoryDialog(false, null) }
        )
    }

    val spacing = com.focusforge.app.ui.theme.LocalSanctuarySpacing.current
    com.focusforge.app.ui.components.SanctuaryAmbientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            com.focusforge.app.ui.components.ForgeTopBar(
                title = when {
                    isEditingEvent -> "Edit Time Block"
                    isEditingTask -> "Edit Task"
                    isEditingActivity -> "Edit Activity"
                    else -> "New ${createKind.label}"
                },
                compactTitle = true,
                onBackClick = onDismiss,
                action = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isEditingAny) {
                            com.focusforge.app.ui.components.ForgeActionPill(
                                text = "Draft",
                                isPrimary = false,
                                onClick = onSaveDraft
                            )
                        }
                        com.focusforge.app.ui.components.ForgeActionPill(
                            text = "Save",
                            isPrimary = true,
                            onClick = {
                                when (createKind) {
                                    CreateItemKind.TASK -> onSaveTask()
                                    CreateItemKind.EVENT -> onSaveEvent()
                                    CreateItemKind.ACTIVITY -> onSaveActivity()
                                }
                            }
                        )
                    }
                }
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenPaddingHorizontal)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            Spacer(modifier = Modifier.height(2.dp))

            if (!isEditingAny) {
                val ctx = LocalContext.current
                val draftRevision by com.focusforge.app.data.repository.ItemDraftStorage.revision.collectAsState()
                val savedDrafts = remember(draftRevision, createKind) {
                    com.focusforge.app.data.repository.ItemDraftStorage.listDrafts(ctx, createKind.name)
                }
                if (savedDrafts.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Saved Drafts (${savedDrafts.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                savedDrafts.forEach { d ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onResumeDraft(d) },
                                        label = {
                                            Text(
                                                if (d.subtitle.isNotBlank()) "${d.title} • ${d.subtitle}" else d.title,
                                                maxLines = 1
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Delete draft",
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clickable { onDeleteDraft(d.id) }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CreateItemKind.entries.forEach { kind ->
                            val selected = createKind == kind
                            Surface(
                                onClick = { onSelectKind(kind) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) com.focusforge.app.ui.theme.Emerald600 else androidx.compose.ui.graphics.Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                androidx.compose.foundation.layout.Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = kind.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (createKind) {
                CreateItemKind.TASK -> TaskCreationForm(
                    state = taskState,
                    activities = activities,
                    availableBlocks = availableBlocks,
                    allTasks = allTasks,
                    installedApps = installedApps,
                    appCategories = appCategories,
                    is24HourDevice = is24HourDevice,
                    onUpdate = onUpdateTask
                )
                CreateItemKind.EVENT -> EventCreationForm(
                    state = eventState,
                    customCategories = customCategories,
                    activities = activities,
                    allTasks = allTasks,
                    installedApps = installedApps,
                    appCategories = appCategories,
                    is24HourDevice = is24HourDevice,
                    onUpdate = onUpdateEvent,
                    onToggleDay = onToggleDay,
                    onOpenCustomCategoryDialog = { cat -> onOpenCustomCategoryDialog(true, cat) },
                    onDelete = onDeleteEvent
                )
                CreateItemKind.ACTIVITY -> ActivityCreationForm(
                    state = activityState,
                    installedApps = installedApps,
                    appCategories = appCategories,
                    is24HourDevice = is24HourDevice,
                    onUpdate = onUpdateActivity
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TaskCreationForm(
    state: TaskDraftState,
    activities: List<ActivityEntity>,
    availableBlocks: List<TimeBlockEntity>,
    allTasks: List<com.focusforge.app.data.local.entity.TaskEntity> = emptyList(),
    installedApps: List<Pair<String, String>>,
    appCategories: Map<String, com.focusforge.app.data.model.AppCategoryTag> = emptyMap(),
    is24HourDevice: Boolean,
    onUpdate: ((TaskDraftState) -> TaskDraftState) -> Unit
) {
    var showMore by remember { mutableStateOf(false) }
    var showReminderPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showReminderPicker) {
        TimePickerDialog(
            title = "Full-Screen Reminder Time",
            initialMinuteOfDay = state.reminderMinuteOfDay ?: 9 * 60,
            onConfirm = { mins ->
                showReminderPicker = false
                onUpdate { it.copy(reminderMinuteOfDay = mins) }
            },
            onDismiss = { showReminderPicker = false }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        onUpdate { it.copy(dueDate = ActivityProgressCalculator.dateKey(millis)) }
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    state.errorMessage?.let { err -> ErrorBanner(err) }

    // Visual Task Cue Preview Card
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when (state.priority) {
            TaskPriority.DO_NOW -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            TaskPriority.PLAN -> com.focusforge.app.ui.theme.Indigo500.copy(alpha = 0.14f)
            TaskPriority.QUICK -> com.focusforge.app.ui.theme.Amber500.copy(alpha = 0.14f)
            TaskPriority.LATER -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Flag,
                contentDescription = null,
                tint = when (state.priority) {
                    TaskPriority.DO_NOW -> MaterialTheme.colorScheme.error
                    TaskPriority.PLAN -> com.focusforge.app.ui.theme.Indigo500
                    TaskPriority.QUICK -> com.focusforge.app.ui.theme.Amber500
                    TaskPriority.LATER -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.objective.ifBlank { "New Task" } +
                        if (state.groupName.isNotBlank()) " • ${state.groupName}" else "",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${state.priority.shortLabel} (${state.priority.meaning})" +
                        (state.dueDate?.let { " • Due $it" } ?: " • Inbox"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    OutlinedTextField(
        value = state.objective,
        onValueChange = { valStr -> onUpdate { it.copy(objective = valStr) } },
        label = { Text("Objective") },
        placeholder = { Text("What do you want to get done?") },
        trailingIcon = {
            if (state.objective.isNotBlank()) {
                IconButton(
                    onClick = {
                        val trimmed = state.objective.trim()
                        if (trimmed.isNotEmpty()) {
                            onUpdate { it.copy(extraObjectives = it.extraObjectives + trimmed, objective = "") }
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add another task")
                }
            }
        },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )

    if (state.extraObjectives.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            state.extraObjectives.forEachIndexed { idx, item ->
                FilterChip(
                    selected = true,
                    onClick = {
                        onUpdate {
                            it.copy(extraObjectives = it.extraObjectives.filterIndexed { i, _ -> i != idx })
                        }
                    },
                    label = { Text("$item ✕", maxLines = 1) }
                )
            }
        }
    }

    Text("Eisenhower Matrix Priority", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    val matrixRows = remember {
        listOf(
            TaskPriority.DO_NOW to TaskPriority.PLAN,
            TaskPriority.QUICK to TaskPriority.LATER
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        matrixRows.forEach { (leftPri, rightPri) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(leftPri, rightPri).forEach { pri ->
                    val selected = state.priority == pri
                    val quadColor = when (pri) {
                        TaskPriority.DO_NOW -> MaterialTheme.colorScheme.error
                        TaskPriority.PLAN -> com.focusforge.app.ui.theme.Indigo500
                        TaskPriority.QUICK -> com.focusforge.app.ui.theme.Amber500
                        TaskPriority.LATER -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        onClick = { onUpdate { it.copy(priority = pri) } },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) quadColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) quadColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = pri.numberedLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) quadColor else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = pri.meaning,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    Text("Group (Optional)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    val presetGroups = listOf("Inbox", "Work", "Study", "Personal", "Health", "Errands")
    val existingGroups = remember(allTasks) {
        allTasks.filter { !it.deleted && it.groupName.isNotBlank() }.map { it.groupName.trim() }
    }
    val dropdownGroups = remember(existingGroups) {
        (presetGroups + existingGroups).distinct().sorted()
    }
    var groupMenuExpanded by remember { mutableStateOf(false) }
    var useCustomGroupInput by remember(state.groupName, dropdownGroups) {
        mutableStateOf(
            state.groupName.isNotBlank() &&
                dropdownGroups.none { it.equals(state.groupName.trim(), ignoreCase = true) }
        )
    }

    ExposedDropdownMenuBox(
        expanded = groupMenuExpanded,
        onExpandedChange = { groupMenuExpanded = !groupMenuExpanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = when {
                useCustomGroupInput -> "+ Custom Group"
                state.groupName.isBlank() -> "Inbox"
                else -> state.groupName
            },
            onValueChange = {},
            readOnly = true,
            label = { Text("Select Group") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupMenuExpanded) },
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
                text = { Text("Inbox (Default)") },
                onClick = {
                    useCustomGroupInput = false
                    groupMenuExpanded = false
                    onUpdate { it.copy(groupName = "") }
                }
            )
            dropdownGroups.forEach { grp ->
                DropdownMenuItem(
                    text = { Text(grp) },
                    onClick = {
                        useCustomGroupInput = false
                        groupMenuExpanded = false
                        onUpdate { it.copy(groupName = if (grp.equals("Inbox", ignoreCase = true)) "" else grp) }
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("+ Create New Group...", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                onClick = {
                    useCustomGroupInput = true
                    groupMenuExpanded = false
                    if (dropdownGroups.any { it.equals(state.groupName.trim(), ignoreCase = true) }) {
                        onUpdate { it.copy(groupName = "") }
                    }
                }
            )
        }
    }

    if (useCustomGroupInput) {
        OutlinedTextField(
            value = state.groupName,
            onValueChange = { valStr -> onUpdate { it.copy(groupName = valStr) } },
            label = { Text("Custom Group Name") },
            placeholder = { Text("e.g., 1. Priority Exam, Home Repairs, Sprint") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }

    Text("Labels / Tags (Optional)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    val presetLabels = listOf("Focus", "Quick Win", "Calls", "Reading", "Admin", "Home", "Health")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        presetLabels.forEach { lbl ->
            val selected = state.labels.any { it.equals(lbl, ignoreCase = true) }
            FilterChip(
                selected = selected,
                onClick = {
                    onUpdate { cur ->
                        val next = if (selected) {
                            cur.labels.filterNot { it.equals(lbl, ignoreCase = true) }
                        } else {
                            cur.labels + lbl
                        }
                        cur.copy(labels = next)
                    }
                },
                label = { Text(lbl) }
            )
        }
    }
    OutlinedTextField(
        value = state.labelDraft,
        onValueChange = { valStr -> onUpdate { it.copy(labelDraft = valStr) } },
        label = { Text("Custom Tag / Label") },
        placeholder = { Text("e.g., urgent-call, deep-study (tap + to add)") },
        trailingIcon = {
            if (state.labelDraft.isNotBlank()) {
                IconButton(
                    onClick = {
                        val trimmed = state.labelDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onUpdate { cur ->
                                val next = (cur.labels + trimmed).distinctBy { it.lowercase() }
                                cur.copy(labels = next, labelDraft = "")
                            }
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add label")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
    if (state.labels.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            state.labels.forEach { tag ->
                FilterChip(
                    selected = true,
                    onClick = {
                        onUpdate { cur -> cur.copy(labels = cur.labels.filterNot { it == tag }) }
                    },
                    label = { Text("$tag ✕", maxLines = 1) }
                )
            }
        }
    }

    OutlinedTextField(
        value = state.location,
        onValueChange = { valStr -> onUpdate { it.copy(location = valStr) } },
        label = { Text("Place (Optional)") },
        placeholder = { Text("e.g., Study desk, Office") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        value = state.nextSteps,
        onValueChange = { valStr -> onUpdate { it.copy(nextSteps = valStr) } },
        label = { Text("Next Steps / Notes (Optional)") },
        placeholder = { Text("e.g., Review notes, solve 5 problems") },
        singleLine = false,
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )

    Text("Schedule & Recurrence", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    val todayKey = remember { ActivityProgressCalculator.dateKey(System.currentTimeMillis()) }
    val tomorrowKey = remember {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        ActivityProgressCalculator.dateKey(cal.timeInMillis)
    }
    val isRecurringMode = state.recurringDays.isNotEmpty()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = state.dueDate == null && !state.isSomeday && !isRecurringMode,
            onClick = { onUpdate { it.copy(dueDate = null, isSomeday = false, recurringDays = emptySet()) } },
            label = { Text("Inbox") }
        )
        FilterChip(
            selected = state.dueDate == todayKey && !state.isSomeday && !isRecurringMode,
            onClick = { onUpdate { it.copy(dueDate = todayKey, isSomeday = false, recurringDays = emptySet()) } },
            label = { Text("Today") }
        )
        FilterChip(
            selected = state.dueDate == tomorrowKey && !state.isSomeday && !isRecurringMode,
            onClick = { onUpdate { it.copy(dueDate = tomorrowKey, isSomeday = false, recurringDays = emptySet()) } },
            label = { Text("Tomorrow") }
        )
        FilterChip(
            selected = isRecurringMode,
            onClick = {
                onUpdate { cur ->
                    val nextDays = if (cur.recurringDays.isNotEmpty()) emptySet() else setOf(1, 2, 3, 4, 5)
                    cur.copy(recurringDays = nextDays, isSomeday = false, dueDate = null)
                }
            },
            label = { Text("Recurring") }
        )
        FilterChip(
            selected = state.isSomeday,
            onClick = { onUpdate { it.copy(isSomeday = !it.isSomeday, dueDate = null, recurringDays = emptySet()) } },
            label = { Text("Someday") }
        )
        FilterChip(
            selected = !state.isSomeday && !isRecurringMode && state.dueDate != null && state.dueDate != todayKey && state.dueDate != tomorrowKey,
            onClick = { showDatePicker = true },
            leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp)) },
            label = { Text(state.dueDate?.takeIf { it != todayKey && it != tomorrowKey } ?: "Pick date") }
        )
    }
    if (isRecurringMode) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = state.recurringDays == setOf(1, 2, 3, 4, 5, 6, 7),
                onClick = { onUpdate { it.copy(recurringDays = setOf(1, 2, 3, 4, 5, 6, 7)) } },
                label = { Text("Every day") }
            )
            FilterChip(
                selected = state.recurringDays == setOf(1, 2, 3, 4, 5),
                onClick = { onUpdate { it.copy(recurringDays = setOf(1, 2, 3, 4, 5)) } },
                label = { Text("Weekdays") }
            )
            FilterChip(
                selected = state.recurringDays == setOf(6, 7),
                onClick = { onUpdate { it.copy(recurringDays = setOf(6, 7)) } },
                label = { Text("Weekends") }
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (isoDay in 1..7) {
                val sel = isoDay in state.recurringDays
                FilterChip(
                    selected = sel,
                    onClick = {
                        onUpdate { cur ->
                            val next = if (sel) cur.recurringDays - isoDay else cur.recurringDays + isoDay
                            cur.copy(recurringDays = next)
                        }
                    },
                    label = { Text(CalendarViewModel.isoDayShortName(isoDay).take(1), fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { showMore = !showMore },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("More (focus type, block, apps, reminder)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Icon(if (showMore) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
            }
            AnimatedVisibility(visible = showMore) {
                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FocusTypeSelector(
                        selected = state.focusType,
                        onSelect = { ft -> onUpdate { it.copy(focusType = ft) } }
                    )

                    if (availableBlocks.isNotEmpty()) {
                        Text("Schedule into Time Block", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.scheduledBlockId == null,
                                onClick = { onUpdate { it.copy(scheduledBlockId = null) } },
                                label = { Text("None") }
                            )
                            availableBlocks.forEach { blk ->
                                FilterChip(
                                    selected = state.scheduledBlockId == blk.id,
                                    onClick = { onUpdate { it.copy(scheduledBlockId = blk.id) } },
                                    label = { Text(blk.name) }
                                )
                            }
                        }
                    }

                    if (activities.isNotEmpty()) {
                        Text("Link to Activities (multi-select)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            activities.forEach { act ->
                                val sel = act.id in state.selectedActivityIds
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        val next = if (sel) state.selectedActivityIds - act.id else state.selectedActivityIds + act.id
                                        onUpdate { it.copy(selectedActivityIds = next) }
                                    },
                                    label = { Text(act.name) }
                                )
                            }
                        }
                    }

                    BlockSpecificAppsPicker(
                        installedApps = installedApps,
                        appCategories = appCategories,
                        selectedApps = state.selectedBlockedApps,
                        onToggleApp = { pkg ->
                            val next = if (pkg in state.selectedBlockedApps) state.selectedBlockedApps - pkg else state.selectedBlockedApps + pkg
                            onUpdate { it.copy(selectedBlockedApps = next) }
                        }
                    )

                    ReminderPickerRow(
                        reminderMinuteOfDay = state.reminderMinuteOfDay,
                        autoStartTimerOnReminder = state.autoStartTimerOnReminder,
                        soundMode = state.reminderSoundMode,
                        soundUri = state.reminderSoundUri,
                        applySoundToAll = state.applySoundToAll,
                        is24HourDevice = is24HourDevice,
                        onPick = { showReminderPicker = true },
                        onClear = { onUpdate { it.copy(reminderMinuteOfDay = null, autoStartTimerOnReminder = false) } },
                        onToggleAutoStart = { enabled -> onUpdate { it.copy(autoStartTimerOnReminder = enabled) } },
                        onSoundModeChanged = { m -> onUpdate { it.copy(reminderSoundMode = m) } },
                        onSoundUriChanged = { u -> onUpdate { it.copy(reminderSoundMode = "CUSTOM", reminderSoundUri = u) } },
                        onApplyToAllChanged = { all -> onUpdate { it.copy(applySoundToAll = all) } },
                        notificationOnly = state.reminderNotificationOnly,
                        onToggleNotificationOnly = { notifOnly -> onUpdate { it.copy(reminderNotificationOnly = notifOnly) } }
                    )

                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Schedule as Time Block", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = state.scheduleAsTimeBlock,
                            onCheckedChange = { on -> onUpdate { it.copy(scheduleAsTimeBlock = on) } }
                        )
                    }
                    if (state.scheduleAsTimeBlock) {
                        InlineTimeRangeRow(
                            startMin = state.blockStartMinute,
                            endMin = state.blockEndMinute,
                            is24HourDevice = is24HourDevice,
                            onStartChanged = { m -> onUpdate { it.copy(blockStartMinute = m) } },
                            onEndChanged = { m -> onUpdate { it.copy(blockEndMinute = m) } }
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30 to "+30m", 60 to "+1h", 120 to "+2h").forEach { (mins, lbl) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onUpdate { it.copy(blockEndMinute = (it.blockStartMinute + mins) % 1440) } },
                                    label = { Text(lbl) }
                                )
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
private fun ActivityCreationForm(
    state: ActivityDraftState,
    installedApps: List<Pair<String, String>>,
    appCategories: Map<String, com.focusforge.app.data.model.AppCategoryTag> = emptyMap(),
    is24HourDevice: Boolean,
    onUpdate: ((ActivityDraftState) -> ActivityDraftState) -> Unit
) {
    var showReminderPicker by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showHabitLibrary by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val resolvedActIcon = remember(state.iconKey, state.name, state.goalType) {
        com.focusforge.app.ui.components.PremiumIconCatalog.resolveIcon(
            storedKeyOrEmoji = state.iconKey.takeIf { it.isNotBlank() },
            fallbackLabel = state.name
        ).let { base ->
            if (state.iconKey.isBlank() && state.goalType == ActivityGoalType.AVOID_ZERO) {
                com.focusforge.app.ui.components.PremiumIconCatalog.resolveIcon("quit_block", state.name)
            } else base
        }
    }

    if (showIconPicker) {
        com.focusforge.app.ui.components.PremiumIconPickerDialog(
            initialIconKey = resolvedActIcon.key,
            onSelect = { entry ->
                showIconPicker = false
                onUpdate { it.copy(iconKey = entry.key) }
            },
            onDismiss = { showIconPicker = false }
        )
    }

    if (showHabitLibrary) {
        com.focusforge.app.ui.components.HabitLibraryPickerDialog(
            onPickTemplate = { tpl ->
                showHabitLibrary = false
                onUpdate {
                    it.copy(
                        name = tpl.title,
                        iconKey = tpl.iconKey,
                        goalType = tpl.goalType,
                        goalValue = tpl.goalValue,
                        focusType = if (tpl.isQuitHabit) BlockType.DEEP_WORK else it.focusType
                    )
                }
            },
            onDismiss = { showHabitLibrary = false }
        )
    }

    if (showReminderPicker) {
        TimePickerDialog(
            title = "Activity Reminder Time",
            initialMinuteOfDay = state.reminderMinuteOfDay ?: 18 * 60,
            onConfirm = { mins ->
                showReminderPicker = false
                onUpdate { it.copy(reminderMinuteOfDay = mins) }
            },
            onDismiss = { showReminderPicker = false }
        )
    }

    state.errorMessage?.let { err -> ErrorBanner(err) }

    // Visual Activity Cue Banner
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (state.goalType == ActivityGoalType.AVOID_ZERO) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
        } else {
            com.focusforge.app.ui.theme.Emerald500.copy(alpha = 0.14f)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            com.focusforge.app.ui.components.PremiumIconBadge(
                entry = resolvedActIcon,
                size = 38.dp,
                iconSize = 20.dp,
                modifier = Modifier.clickable { showIconPicker = true }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.name.ifBlank { "New Activity" },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (state.goalType == ActivityGoalType.AVOID_ZERO) {
                        "Private Vault Habit • Clean Day, Resisted & Slip logs"
                    } else {
                        "${state.focusType.displayName} • Goal: ${state.goalValue} (${state.goalType.name.lowercase().replace('_', ' ')})"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { showHabitLibrary = true }) {
                Text("Library")
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = { showIconPicker = true },
            shape = RoundedCornerShape(12.dp),
            color = resolvedActIcon.tint.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, resolvedActIcon.tint.copy(alpha = 0.35f)),
            modifier = Modifier.size(54.dp)
        ) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = resolvedActIcon.vector,
                    contentDescription = "Choose icon",
                    tint = resolvedActIcon.tint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        OutlinedTextField(
            value = state.name,
            onValueChange = { valStr -> onUpdate { it.copy(name = valStr) } },
            label = { Text("Name") },
            placeholder = { Text("e.g., Reading, Exercise, Gym") },
            trailingIcon = {
                if (state.name.isNotBlank()) {
                    IconButton(
                        onClick = {
                            val trimmed = state.name.trim()
                            if (trimmed.isNotEmpty()) {
                                onUpdate { it.copy(extraNames = it.extraNames + trimmed, name = "") }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add another activity")
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f)
        )
    }

    if (state.extraNames.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            state.extraNames.forEachIndexed { idx, item ->
                FilterChip(
                    selected = true,
                    onClick = {
                        onUpdate {
                            it.copy(extraNames = it.extraNames.filterIndexed { i, _ -> i != idx })
                        }
                    },
                    label = { Text("$item ✕", maxLines = 1) }
                )
            }
        }
    }

    FocusTypeSelector(
        selected = state.focusType,
        onSelect = { ft -> onUpdate { it.copy(focusType = ft) } }
    )

    OutlinedTextField(
        value = state.location,
        onValueChange = { valStr -> onUpdate { it.copy(location = valStr) } },
        label = { Text("Where will you do this? (Place — Optional)") },
        placeholder = { Text("e.g., Study desk, Gym, Library") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Study Desk", "Home", "Gym", "Library", "Outside").forEach { place ->
            FilterChip(
                selected = state.location.equals(place, ignoreCase = true),
                onClick = {
                    val next = if (state.location.equals(place, ignoreCase = true)) "" else place
                    onUpdate { it.copy(location = next) }
                },
                label = { Text(place) }
            )
        }
    }

    Text("Goal (Optional — Daily / Weekly / Monthly)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    val isDaily = state.goalType == ActivityGoalType.TIMES_PER_DAY || state.goalType == ActivityGoalType.MINUTES_PER_DAY
    val isWeekly = state.goalType == ActivityGoalType.TIMES_PER_WEEK || state.goalType == ActivityGoalType.MINUTES_PER_WEEK
    val isMonthly = state.goalType == ActivityGoalType.TIMES_PER_MONTH || state.goalType == ActivityGoalType.MINUTES_PER_MONTH
    val isMinutes = state.goalType.name.startsWith("MINUTES_")

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = isDaily,
            onClick = {
                onUpdate {
                    it.copy(
                        goalType = if (isMinutes) ActivityGoalType.MINUTES_PER_DAY else ActivityGoalType.TIMES_PER_DAY,
                        goalValue = if (isMinutes) 30 else 1
                    )
                }
            },
            label = { Text("Daily") }
        )
        FilterChip(
            selected = isWeekly,
            onClick = {
                onUpdate {
                    it.copy(
                        goalType = if (isMinutes) ActivityGoalType.MINUTES_PER_WEEK else ActivityGoalType.TIMES_PER_WEEK,
                        goalValue = if (isMinutes) 120 else 3
                    )
                }
            },
            label = { Text("Weekly") }
        )
        FilterChip(
            selected = isMonthly,
            onClick = {
                onUpdate {
                    it.copy(
                        goalType = if (isMinutes) ActivityGoalType.MINUTES_PER_MONTH else ActivityGoalType.TIMES_PER_MONTH,
                        goalValue = if (isMinutes) 600 else 12
                    )
                }
            },
            label = { Text("Monthly") }
        )
        FilterChip(
            selected = state.goalType == ActivityGoalType.NONE,
            onClick = { onUpdate { it.copy(goalType = ActivityGoalType.NONE) } },
            label = { Text("Skip goal") }
        )
        FilterChip(
            selected = state.goalType == ActivityGoalType.AVOID_ZERO,
            onClick = { onUpdate { it.copy(goalType = ActivityGoalType.AVOID_ZERO, goalValue = 0) } },
            label = { Text("Bad Activity (Zero Done)") }
        )
    }

    if (state.goalType == ActivityGoalType.AVOID_ZERO) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "ZERO DONE GOAL: Track clean days (0 slips) with craving-breaker & identity nudges.",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = "Always hidden from regular lists, widgets, and pickers. Double-tap the \"Activities\" tab (or summary banner) to open via Biometric / PIN.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else if (state.goalType != ActivityGoalType.NONE) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !isMinutes,
                onClick = {
                    val nextType = when {
                        isDaily -> ActivityGoalType.TIMES_PER_DAY
                        isMonthly -> ActivityGoalType.TIMES_PER_MONTH
                        else -> ActivityGoalType.TIMES_PER_WEEK
                    }
                    onUpdate { it.copy(goalType = nextType) }
                },
                label = { Text("Times / Custom") }
            )
            FilterChip(
                selected = isMinutes,
                onClick = {
                    val nextType = when {
                        isDaily -> ActivityGoalType.MINUTES_PER_DAY
                        isMonthly -> ActivityGoalType.MINUTES_PER_MONTH
                        else -> ActivityGoalType.MINUTES_PER_WEEK
                    }
                    onUpdate { it.copy(goalType = nextType) }
                },
                label = { Text("Minutes") }
            )
        }

        val isStepsUnit = !isMinutes && state.nextSteps.trim().equals("steps", ignoreCase = true)
        val isMlUnit = !isMinutes && state.nextSteps.trim().equals("ml", ignoreCase = true)
        val step = when {
            isMinutes -> 15
            isStepsUnit -> 500
            isMlUnit -> 250
            else -> 1
        }
        val unitLabel = when (state.goalType) {
            ActivityGoalType.MINUTES_PER_DAY -> "Min/day"
            ActivityGoalType.TIMES_PER_DAY -> if (state.nextSteps.isNotBlank()) "${state.nextSteps.trim()}/day" else "Times/day"
            ActivityGoalType.MINUTES_PER_MONTH -> "Min/month"
            ActivityGoalType.TIMES_PER_MONTH -> if (state.nextSteps.isNotBlank()) "${state.nextSteps.trim()}/month" else "Times/month"
            ActivityGoalType.MINUTES_PER_WEEK -> "Min/wk"
            else -> if (state.nextSteps.isNotBlank()) "${state.nextSteps.trim()}/wk" else "Times/wk"
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onUpdate { it.copy(goalValue = (it.goalValue - step).coerceAtLeast(1)) } }
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease")
            }
            OutlinedTextField(
                value = state.goalValue.toString(),
                onValueChange = { raw ->
                    val num = raw.filter { it.isDigit() }.take(6).toIntOrNull() ?: 1
                    onUpdate { it.copy(goalValue = num.coerceIn(1, 999_999)) }
                },
                label = { Text(unitLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { onUpdate { it.copy(goalValue = (it.goalValue + step).coerceAtMost(999_999)) } }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase")
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val presets = when {
                isMinutes -> listOf(15 to "15m", 30 to "30m", 45 to "45m", 60 to "1h", 90 to "90m", 120 to "2h", 300 to "5h")
                isStepsUnit -> listOf(2000 to "2,000", 5000 to "5,000", 8000 to "8,000", 10000 to "10,000", 12000 to "12,000")
                isMlUnit -> listOf(500 to "500ml", 1000 to "1L", 2000 to "2L", 3000 to "3L")
                else -> listOf(1 to "1x", 3 to "3x", 5 to "5x", 10 to "10x", 25 to "25x", 50 to "50x")
            }
            presets.forEach { (presetVal, lbl) ->
                FilterChip(
                    selected = state.goalValue == presetVal,
                    onClick = { onUpdate { it.copy(goalValue = presetVal) } },
                    label = { Text(lbl) }
                )
            }
        }

        if (!isMinutes) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("times", "steps", "pages", "chapters", "reps", "topics", "km", "ml", "litres").forEach { u ->
                    val isSelected = if (u == "times") state.nextSteps.isBlank() else state.nextSteps.equals(u, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onUpdate { cur ->
                                val nextUnit = if (u == "times") "" else u
                                val nextGoal = when {
                                    u == "steps" && cur.goalValue < 100 -> 10000
                                    u == "ml" && cur.goalValue < 100 -> 2000
                                    else -> cur.goalValue
                                }
                                cur.copy(nextSteps = nextUnit, goalValue = nextGoal)
                            }
                        },
                        label = { Text(u) }
                    )
                }
            }
            OutlinedTextField(
                value = state.nextSteps,
                onValueChange = { valStr -> onUpdate { it.copy(nextSteps = valStr) } },
                label = { Text("Custom unit (optional)") },
                placeholder = { Text("e.g., steps, pages, chapters, km, reps") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    BlockSpecificAppsPicker(
        installedApps = installedApps,
        selectedApps = state.selectedBlockedApps,
        onToggleApp = { pkg ->
            val next = if (pkg in state.selectedBlockedApps) state.selectedBlockedApps - pkg else state.selectedBlockedApps + pkg
            onUpdate { it.copy(selectedBlockedApps = next) }
        },
        appCategories = appCategories
    )

    ReminderPickerRow(
        reminderMinuteOfDay = state.reminderMinuteOfDay,
        autoStartTimerOnReminder = state.autoStartTimerOnReminder,
        soundMode = state.reminderSoundMode,
        soundUri = state.reminderSoundUri,
        applySoundToAll = state.applySoundToAll,
        is24HourDevice = is24HourDevice,
        onPick = { showReminderPicker = true },
        onClear = { onUpdate { it.copy(reminderMinuteOfDay = null, autoStartTimerOnReminder = false) } },
        onToggleAutoStart = { enabled -> onUpdate { it.copy(autoStartTimerOnReminder = enabled) } },
        onSoundModeChanged = { m -> onUpdate { it.copy(reminderSoundMode = m) } },
        onSoundUriChanged = { u -> onUpdate { it.copy(reminderSoundMode = "CUSTOM", reminderSoundUri = u) } },
        onApplyToAllChanged = { all -> onUpdate { it.copy(applySoundToAll = all) } },
        notificationOnly = state.reminderNotificationOnly,
        onToggleNotificationOnly = { notifOnly -> onUpdate { it.copy(reminderNotificationOnly = notifOnly) } }
    )

    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text("Schedule as Time Block", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Switch(
            checked = state.scheduleAsTimeBlock,
            onCheckedChange = { on -> onUpdate { it.copy(scheduleAsTimeBlock = on) } }
        )
    }
    if (state.scheduleAsTimeBlock) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (isoDay in 1..7) {
                val sel = isoDay in state.selectedDays
                FilterChip(
                    selected = sel,
                    onClick = {
                        val next = if (sel) state.selectedDays - isoDay else state.selectedDays + isoDay
                        onUpdate { it.copy(selectedDays = next) }
                    },
                    label = { Text(CalendarViewModel.isoDayShortName(isoDay).take(1)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        InlineTimeRangeRow(
            startMin = state.blockStartMinute,
            endMin = state.blockEndMinute,
            is24HourDevice = is24HourDevice,
            onStartChanged = { m -> onUpdate { it.copy(blockStartMinute = m) } },
            onEndChanged = { m -> onUpdate { it.copy(blockEndMinute = m) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EventCreationForm(
    state: BlockEditorState,
    customCategories: List<CustomBlockCategoryEntity>,
    activities: List<ActivityEntity>,
    allTasks: List<com.focusforge.app.data.local.entity.TaskEntity> = emptyList(),
    installedApps: List<Pair<String, String>>,
    appCategories: Map<String, com.focusforge.app.data.model.AppCategoryTag> = emptyMap(),
    is24HourDevice: Boolean,
    onUpdate: ((BlockEditorState) -> BlockEditorState) -> Unit,
    onToggleDay: (Int) -> Unit,
    onOpenCustomCategoryDialog: (CustomBlockCategoryEntity?) -> Unit,
    onDelete: () -> Unit
) {
    var pageIndex by remember { mutableIntStateOf(0) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showReminderPicker by remember { mutableStateOf(false) }
    var showCompletionReminderPicker by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }

    if (showStartPicker) {
        TimePickerDialog(
            title = "Start Time",
            initialMinuteOfDay = state.startMinuteOfDay,
            onConfirm = { mins ->
                showStartPicker = false
                onUpdate { it.copy(startMinuteOfDay = mins) }
            },
            onDismiss = { showStartPicker = false }
        )
    }
    if (showEndPicker) {
        TimePickerDialog(
            title = "End Time (can wrap past midnight)",
            initialMinuteOfDay = state.endMinuteOfDay,
            onConfirm = { mins ->
                showEndPicker = false
                onUpdate { it.copy(endMinuteOfDay = mins) }
            },
            onDismiss = { showEndPicker = false }
        )
    }
    if (showReminderPicker) {
        TimePickerDialog(
            title = "Full-Screen Reminder Time",
            initialMinuteOfDay = state.reminderMinuteOfDay ?: state.startMinuteOfDay,
            onConfirm = { mins ->
                showReminderPicker = false
                onUpdate { it.copy(reminderMinuteOfDay = mins) }
            },
            onDismiss = { showReminderPicker = false }
        )
    }
    if (showCompletionReminderPicker) {
        TimePickerDialog(
            title = if (state.blockType == BlockType.SLEEP) "Wake-Up Alarm Time" else "Completion Reminder Time",
            initialMinuteOfDay = state.completionReminderMinuteOfDay ?: state.endMinuteOfDay,
            onConfirm = { mins ->
                showCompletionReminderPicker = false
                onUpdate { it.copy(completionReminderMinuteOfDay = mins) }
            },
            onDismiss = { showCompletionReminderPicker = false }
        )
    }

    state.errorMessage?.let { err -> ErrorBanner(err) }

    // Visual Time-Block Summary Cue
    val previewColor = state.blockType.colorToken
    val customCatSelected = state.customCategoryId?.let { id -> customCategories.firstOrNull { it.id == id } }
    val previewIconEntry = com.focusforge.app.ui.components.PremiumIconCatalog.resolveIcon(
        storedKeyOrEmoji = customCatSelected?.emoji ?: state.blockType.iconKey,
        fallbackLabel = customCatSelected?.name ?: state.name,
        fallbackType = state.blockType
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = previewColor.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, previewColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            com.focusforge.app.ui.components.PremiumIconBadge(
                entry = previewIconEntry,
                tintOverride = if (customCatSelected != null) previewIconEntry.tint else previewColor,
                size = 34.dp,
                iconSize = 18.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.name.ifBlank { state.blockType.displayName },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                val schedTxt = if (state.trackingMode == BlockTrackingMode.WINDOW) {
                    "${CalendarViewModel.formatMinutes(state.startMinuteOfDay, is24HourDevice)} – ${CalendarViewModel.formatMinutes(state.endMinuteOfDay, is24HourDevice)}"
                } else {
                    "${CalendarViewModel.formatMinutes(state.startMinuteOfDay, is24HourDevice)} • ${state.trackingMode.label}"
                }
                Text(
                    text = "$schedTxt • ${state.blockType.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // Pagination indicator: Step 1 (Basics & Category) | Step 2 (Time, Intervals & Policy)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = pageIndex == 0,
            onClick = { pageIndex = 0 },
            label = { Text("1. Basics & Category") },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = pageIndex == 1,
            onClick = { pageIndex = 1 },
            label = { Text("2. Time & Policy") },
            modifier = Modifier.weight(1f)
        )
    }

    if (pageIndex == 0) {
        OutlinedTextField(
            value = state.name,
            onValueChange = { valStr -> onUpdate { it.copy(name = valStr) } },
            label = { Text("Title") },
            placeholder = { Text("e.g., Deep Study, Sleep, Gym") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = state.location,
            onValueChange = { valStr -> onUpdate { it.copy(location = valStr) } },
            label = { Text("Place (Optional)") },
            placeholder = { Text("e.g., Study desk, Library") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        FocusTypeSelector(
            selected = state.focusType,
            onSelect = { ft -> onUpdate { it.copy(focusType = ft) } }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            TextButton(onClick = { onOpenCustomCategoryDialog(null) }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Custom Category")
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BlockType.entries.forEach { type ->
                val selected = state.customCategoryId == null && state.blockType == type
                Surface(
                    onClick = { onUpdate { it.copy(blockType = type, customCategoryId = null) } },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) type.colorToken.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) type.colorToken else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = type.iconVector(),
                            contentDescription = type.displayName,
                            tint = type.colorToken,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = type.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) type.colorToken else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            customCategories.forEach { cat ->
                val selected = state.customCategoryId == cat.id
                val catIcon = com.focusforge.app.ui.components.PremiumIconCatalog.resolveIcon(
                    storedKeyOrEmoji = cat.emoji,
                    fallbackLabel = cat.name
                )
                Surface(
                    modifier = Modifier.combinedClickable(
                        onClick = { onUpdate { it.copy(customCategoryId = cat.id) } },
                        onLongClick = { onOpenCustomCategoryDialog(cat) }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) catIcon.tint.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) catIcon.tint else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = catIcon.vector,
                            contentDescription = cat.name,
                            tint = catIcon.tint,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Combined Tasks & Activities directly on Page 1 of Time Block
        OutlinedTextField(
            value = state.taskDraft,
            onValueChange = { valStr -> onUpdate { it.copy(taskDraft = valStr) } },
            label = { Text("Tasks inside this Time Block") },
            placeholder = { Text("e.g., Read 3 pages (tap + to add)") },
            trailingIcon = {
                if (state.taskDraft.isNotBlank()) {
                    IconButton(
                        onClick = {
                            val trimmed = state.taskDraft.trim()
                            if (trimmed.isNotEmpty()) {
                                onUpdate { it.copy(tasks = it.tasks + trimmed, taskDraft = "") }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add task to block")
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (state.tasks.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.tasks.forEachIndexed { idx, t ->
                    FilterChip(
                        selected = true,
                        onClick = {
                            onUpdate { it.copy(tasks = it.tasks.filterIndexed { i, _ -> i != idx }) }
                        },
                        label = { Text("$t ✕", maxLines = 1) }
                    )
                }
            }
        }
        val existingOpenTasks = allTasks.filter {
            it.status != com.focusforge.app.data.local.entity.TaskStatus.DONE.name &&
                it.title.isNotBlank() &&
                it.title !in state.tasks
        }.take(8)
        if (existingOpenTasks.isNotEmpty()) {
            Text(
                text = "Tap an existing task to add to this block:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                existingOpenTasks.forEach { task ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            onUpdate { it.copy(tasks = it.tasks + task.title) }
                        },
                        label = { Text("+ ${task.title}", maxLines = 1) }
                    )
                }
            }
        }
        if (activities.isNotEmpty()) {
            Text("Activities inside this Time Block", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                activities.forEach { act ->
                    val isLinked = act.id in state.selectedActivityIds || state.activityId == act.id
                    FilterChip(
                        selected = isLinked,
                        onClick = {
                            val next = if (isLinked) state.selectedActivityIds - act.id else state.selectedActivityIds + act.id
                            onUpdate { it.copy(selectedActivityIds = next, activityId = next.firstOrNull()) }
                        },
                        label = { Text(act.name) }
                    )
                }
            }
        }
        if (customCategories.isNotEmpty()) {
            Text(
                text = "Tip: Long-press any custom category card to edit or delete it.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = { pageIndex = 1 },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Next: Time & Policy →")
        }
    } else {
        var showBlockDatePicker by remember { mutableStateOf(false) }
        if (showBlockDatePicker) {
            val dpState = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { showBlockDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        showBlockDatePicker = false
                        dpState.selectedDateMillis?.let { millis ->
                            val dateKey = ActivityProgressCalculator.dateKey(millis)
                            val c = Calendar.getInstance().apply { timeInMillis = millis }
                            val iso = OccurrenceEngine.calendarDayToIso(c.get(Calendar.DAY_OF_WEEK))
                            onUpdate { it.copy(specificDate = dateKey, selectedDays = setOf(iso)) }
                        }
                    }) { Text("Set Date") }
                },
                dismissButton = {
                    TextButton(onClick = { showBlockDatePicker = false }) { Text("Cancel") }
                }
            ) { DatePicker(state = dpState) }
        }
        Text("Repeat (or pick a specific date)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.selectedDays.isEmpty() && state.specificDate == null,
                onClick = { onUpdate { it.copy(selectedDays = emptySet(), specificDate = null) } },
                label = { Text("Today only") }
            )
            FilterChip(
                selected = state.specificDate != null,
                onClick = { showBlockDatePicker = true },
                leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text(state.specificDate ?: "Pick date") }
            )
            FilterChip(
                selected = state.specificDate == null && state.selectedDays == setOf(1, 2, 3, 4, 5, 6, 7),
                onClick = { onUpdate { it.copy(selectedDays = setOf(1, 2, 3, 4, 5, 6, 7), specificDate = null) } },
                label = { Text("Every day") }
            )
            FilterChip(
                selected = state.selectedDays == setOf(1, 2, 3, 4, 5),
                onClick = { onUpdate { it.copy(selectedDays = setOf(1, 2, 3, 4, 5)) } },
                label = { Text("Weekdays") }
            )
            FilterChip(
                selected = state.selectedDays == setOf(6, 7),
                onClick = { onUpdate { it.copy(selectedDays = setOf(6, 7)) } },
                label = { Text("Weekends") }
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (isoDay in 1..7) {
                val selected = isoDay in state.selectedDays
                FilterChip(
                    selected = selected,
                    onClick = { onToggleDay(isoDay) },
                    label = {
                        Text(
                            text = CalendarViewModel.isoDayShortName(isoDay).take(1),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Text("Tracking Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                BlockTrackingMode.WINDOW to "Start & End Window",
                BlockTrackingMode.START_ONLY to "1-Tap Start Time",
                BlockTrackingMode.DONE_ONLY to "1-Tap Done Log"
            ).forEach { (mode, label) ->
                FilterChip(
                    selected = state.trackingMode == mode,
                    onClick = {
                        onUpdate {
                            it.copy(
                                trackingMode = mode,
                                endMinuteOfDay = if (mode == BlockTrackingMode.WINDOW) it.endMinuteOfDay else (it.startMinuteOfDay + 15) % 1440
                            )
                        }
                    },
                    label = { Text(label) }
                )
            }
        }

        if (state.trackingMode == BlockTrackingMode.WINDOW) {
            val isOvernight = state.endMinuteOfDay < state.startMinuteOfDay
            Text(
                text = if (isOvernight) "Time Window (Overnight into next day)" else "Time Window",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = { showStartPicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Start", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = CalendarViewModel.formatMinutes(state.startMinuteOfDay, is24HourDevice),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Surface(
                    onClick = { showEndPicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("End", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = CalendarViewModel.formatMinutes(state.endMinuteOfDay, is24HourDevice),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30 to "30m", 60 to "1h", 120 to "2h", 480 to "8h").forEach { (mins, label) ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val nextEnd = (state.startMinuteOfDay + mins) % 1440
                            onUpdate { it.copy(endMinuteOfDay = nextEnd) }
                        },
                        label = { Text("+$label") }
                    )
                }
            }
            CompletionAlarmConfigCard(
                isSleep = state.blockType == BlockType.SLEEP,
                endMinuteOfDay = state.endMinuteOfDay,
                completionMinuteOfDay = state.completionReminderMinuteOfDay,
                soundMode = state.completionReminderSoundMode,
                soundUri = state.completionReminderSoundUri,
                notificationOnly = state.completionReminderNotificationOnly,
                customMessage = state.completionReminderMessage,
                is24HourDevice = is24HourDevice,
                onPickTime = { showCompletionReminderPicker = true },
                onQuickSetMinute = { min -> onUpdate { it.copy(completionReminderMinuteOfDay = min) } },
                onSoundModeChanged = { m -> onUpdate { it.copy(completionReminderSoundMode = m) } },
                onSoundUriChanged = { u -> onUpdate { it.copy(completionReminderSoundMode = "CUSTOM", completionReminderSoundUri = u) } },
                onNotificationOnlyChanged = { notifOnly -> onUpdate { it.copy(completionReminderNotificationOnly = notifOnly) } },
                onMessageChanged = { msg -> onUpdate { it.copy(completionReminderMessage = msg) } }
            )
        } else {
            val anchorTitle = if (state.trackingMode == BlockTrackingMode.START_ONLY) "Anchor Start Time" else "Target Check-in Time"
            val helperCaption = if (state.trackingMode == BlockTrackingMode.START_ONLY) {
                "One tap logs the exact time you started today."
            } else {
                "One tap records completion time for today — no Done / Partial / Skipped prompts."
            }
            Text(anchorTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Surface(
                onClick = { showStartPicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(anchorTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = CalendarViewModel.formatMinutes(state.startMinuteOfDay, is24HourDevice),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Text(
                text = helperCaption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilterChip(
                selected = state.allowPartialAndSkip,
                onClick = { onUpdate { it.copy(allowPartialAndSkip = !it.allowPartialAndSkip) } },
                label = { Text("Allow Partial check-in on this 1-tap block (Skip always shown)") }
            )
        }

        // Optional Focus / Break Timer Intervals
        Text("Focus & Break Intervals (Optional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.focusIntervalMin == null,
                onClick = { onUpdate { it.copy(focusIntervalMin = null, breakIntervalMin = null) } },
                label = { Text("Single timer") }
            )
            FilterChip(
                selected = state.focusIntervalMin == 25 && state.breakIntervalMin == 5,
                onClick = { onUpdate { it.copy(focusIntervalMin = 25, breakIntervalMin = 5) } },
                label = { Text("25m / 5m") }
            )
            FilterChip(
                selected = state.focusIntervalMin == 50 && state.breakIntervalMin == 10,
                onClick = { onUpdate { it.copy(focusIntervalMin = 50, breakIntervalMin = 10) } },
                label = { Text("50m / 10m") }
            )
            FilterChip(
                selected = state.focusIntervalMin == 15 && state.breakIntervalMin == 2,
                onClick = { onUpdate { it.copy(focusIntervalMin = 15, breakIntervalMin = 2) } },
                label = { Text("15m / 2m") }
            )
            val isCustomPomodoro = state.focusIntervalMin != null &&
                !((state.focusIntervalMin == 25 && state.breakIntervalMin == 5) ||
                    (state.focusIntervalMin == 50 && state.breakIntervalMin == 10) ||
                    (state.focusIntervalMin == 15 && state.breakIntervalMin == 2))
            FilterChip(
                selected = isCustomPomodoro,
                onClick = {
                    onUpdate {
                        it.copy(
                            focusIntervalMin = it.focusIntervalMin ?: 30,
                            breakIntervalMin = it.breakIntervalMin ?: 5
                        )
                    }
                },
                label = { Text("Custom") }
            )
        }

        if (state.focusIntervalMin != null) {
            val ctx = LocalContext.current
            val pomoPrefs = remember(ctx) {
                ctx.getSharedPreferences("focusforge_pomodoro_prefs", android.content.Context.MODE_PRIVATE)
            }
            var frequentBreakPopup by remember {
                mutableStateOf(pomoPrefs.getBoolean("frequent_break_popup", true))
            }
            var completionStyle by remember {
                mutableStateOf(pomoPrefs.getString("completion_style", "FULL_SCREEN") ?: "FULL_SCREEN")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.focusIntervalMin?.toString() ?: "",
                    onValueChange = { raw ->
                        val v = raw.filter { it.isDigit() }.take(3).toIntOrNull()?.coerceIn(1, 240)
                        onUpdate { it.copy(focusIntervalMin = v) }
                    },
                    label = { Text("Focus (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.breakIntervalMin?.toString() ?: "",
                    onValueChange = { raw ->
                        val v = raw.filter { it.isDigit() }.take(3).toIntOrNull()?.coerceIn(1, 120)
                        onUpdate { it.copy(breakIntervalMin = v) }
                    },
                    label = { Text("Break (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Frequent full-screen break reminders", style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = frequentBreakPopup,
                    onCheckedChange = { checked ->
                        frequentBreakPopup = checked
                        pomoPrefs.edit().putBoolean("frequent_break_popup", checked).apply()
                    }
                )
            }
            Text("Completion alert style", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "FULL_SCREEN" to "Full-screen window",
                    "NOTIFICATION_ONLY" to "Notification only",
                    "FINAL_ONLY" to "Full-screen at final completion"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = completionStyle == key,
                        onClick = {
                            completionStyle = key
                            pomoPrefs.edit().putString("completion_style", key).apply()
                        },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (state.blockType == BlockType.DEEP_WORK) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tip: During Deep Work, focus on tasks without multitasking. You can still allow overlap below if needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Allow overlapping time blocks", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Switch(checked = state.allowOverlap, onCheckedChange = { allow -> onUpdate { it.copy(allowOverlap = allow) } })
        }

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showMore = !showMore },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("More (activities, blocked apps, reminder)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Icon(if (showMore) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                }
                AnimatedVisibility(visible = showMore) {
                    Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (activities.isNotEmpty()) {
                            Text("Counts toward activities (multi-select)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                activities.forEach { act ->
                                    val sel = act.id in state.selectedActivityIds
                                    FilterChip(
                                        selected = sel,
                                        onClick = {
                                            val next = if (sel) state.selectedActivityIds - act.id else state.selectedActivityIds + act.id
                                            onUpdate { it.copy(selectedActivityIds = next) }
                                        },
                                        label = { Text(act.name) }
                                    )
                                }
                            }
                        }

                        BlockSpecificAppsPicker(
                            installedApps = installedApps,
                            appCategories = appCategories,
                            selectedApps = state.selectedBlockedApps,
                            onToggleApp = { pkg ->
                                val next = if (pkg in state.selectedBlockedApps) state.selectedBlockedApps - pkg else state.selectedBlockedApps + pkg
                                onUpdate { it.copy(selectedBlockedApps = next) }
                            }
                        )

                        ReminderPickerRow(
                            reminderMinuteOfDay = state.reminderMinuteOfDay,
                            autoStartTimerOnReminder = state.autoStartTimerOnReminder,
                            soundMode = state.reminderSoundMode,
                            soundUri = state.reminderSoundUri,
                            applySoundToAll = state.applySoundToAll,
                            is24HourDevice = is24HourDevice,
                            onPick = { showReminderPicker = true },
                            onClear = { onUpdate { it.copy(reminderMinuteOfDay = null, autoStartTimerOnReminder = false) } },
                            onToggleAutoStart = { enabled -> onUpdate { it.copy(autoStartTimerOnReminder = enabled) } },
                            onSoundModeChanged = { m -> onUpdate { it.copy(reminderSoundMode = m) } },
                            onSoundUriChanged = { u -> onUpdate { it.copy(reminderSoundMode = "CUSTOM", reminderSoundUri = u) } },
                            onApplyToAllChanged = { all -> onUpdate { it.copy(applySoundToAll = all) } },
                            notificationOnly = state.reminderNotificationOnly,
                            onToggleNotificationOnly = { notifOnly -> onUpdate { it.copy(reminderNotificationOnly = notifOnly) } }
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showAdvanced = !showAdvanced },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val effShield = state.overrideShieldProfile ?: state.blockType.defaultShieldProfile
                    val effDns = state.overrideDnsDistraction ?: state.blockType.defaultDnsDistraction
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Advanced Policy", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Shield ${effShield.name} • DNS VPN ${if (effDns) "ON" else "OFF"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                }
                AnimatedVisibility(visible = showAdvanced) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val isDnsVpnRunning by com.focusforge.app.enforcement.DnsVpnService.isVpnRunning.collectAsState()
                    val emeraldAccent = com.focusforge.app.ui.theme.Emerald500
                    Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.overrideShieldProfile == null,
                                onClick = { onUpdate { it.copy(overrideShieldProfile = null) } },
                                label = { Text("Default (${state.blockType.defaultShieldProfile.name})") }
                            )
                            BlockingProfile.entries.forEach { profile ->
                                FilterChip(
                                    selected = state.overrideShieldProfile == profile,
                                    onClick = { onUpdate { it.copy(overrideShieldProfile = profile) } },
                                    label = { Text(profile.name) }
                                )
                            }
                        }
                        BooleanOverrideRow(
                            label = "DNS Filter (Local VPN)",
                            defaultValue = state.blockType.defaultDnsDistraction,
                            currentOverride = state.overrideDnsDistraction,
                            onSelect = { v -> onUpdate { it.copy(overrideDnsDistraction = v) } }
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = emeraldAccent.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isDnsVpnRunning) "Local DNS VPN: Active" else "Local DNS VPN: Off",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDnsVpnRunning) emeraldAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (!isDnsVpnRunning) {
                                        TextButton(
                                            onClick = {
                                                val prep = android.net.VpnService.prepare(context)
                                                if (prep == null) {
                                                    com.focusforge.app.enforcement.DnsVpnService.start(context)
                                                } else {
                                                    runCatching { context.startActivity(prep) }
                                                }
                                            },
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("Turn ON VPN", fontWeight = FontWeight.Bold, color = emeraldAccent)
                                        }
                                    }
                                }
                                Text(
                                    text = "Blocks distraction apps (${state.selectedBlockedApps.size} selected) & distracting/adult sites. Need an app or site during focus? Add it to your Allowlist in Shield → Web & Adult Shield → Custom Block & Allowlist.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        BooleanOverrideRow(
                            label = "Auto-Start Timer",
                            defaultValue = state.blockType.defaultTimerAutoSuggest,
                            currentOverride = state.overrideTimerAutoSuggest,
                            onSelect = { v -> onUpdate { it.copy(overrideTimerAutoSuggest = v) } }
                        )
                        BooleanOverrideRow(
                            label = "Silence Notifications (DND)",
                            defaultValue = state.blockType.defaultDndEnabled,
                            currentOverride = state.overrideDndEnabled,
                            onSelect = { v -> onUpdate { it.copy(overrideDndEnabled = v) } }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Keep policy active even if skipped",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Off by default: skipping this block turns off its app block and shield rules.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.enforcePolicyWhenSkipped,
                                onCheckedChange = { enabled -> onUpdate { it.copy(enforcePolicyWhenSkipped = enabled) } }
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(onClick = { pageIndex = 0 }, modifier = Modifier.fillMaxWidth()) {
            Text("← Back to Basics")
        }

        if (state.editingBlockId != 0L) {
            var showDeleteConfirm by remember { mutableStateOf(false) }
            if (showDeleteConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text("Delete Time Block '${state.name}'?") },
                    text = {
                        Text("Deleting removes this block from your schedule. Past completed sessions and streak days remain safe.")
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showDeleteConfirm = false
                                onDelete()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Delete Block")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Event")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusTypeSelector(
    selected: BlockType,
    onSelect: (BlockType) -> Unit
) {
    val focusChoices = remember {
        listOf(BlockType.DEEP_WORK, BlockType.SHALLOW_WORK, BlockType.BREAK, BlockType.SHORT_BREAK)
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Focus Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            focusChoices.forEach { ft ->
                FilterChip(
                    selected = selected == ft,
                    onClick = { onSelect(ft) },
                    leadingIcon = {
                        Icon(
                            imageVector = ft.iconVector(),
                            contentDescription = null,
                            tint = ft.colorToken,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(ft.displayName) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockSpecificAppsPicker(
    installedApps: List<Pair<String, String>>,
    selectedApps: Set<String>,
    onToggleApp: (String) -> Unit,
    appCategories: Map<String, com.focusforge.app.data.model.AppCategoryTag> = emptyMap()
) {
    if (installedApps.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    var selectedCatFilter by remember { mutableStateOf<com.focusforge.app.data.model.AppCategoryTag?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (selectedApps.isEmpty()) "Block specific apps (optional)" else "Blocked apps (${selectedApps.size})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedCatFilter == null,
                        onClick = { selectedCatFilter = null },
                        label = { Text("All (${installedApps.size})") }
                    )
                    com.focusforge.app.data.model.AppCategoryTag.entries.forEach { tag ->
                        val count = installedApps.count { (pkg, _) -> appCategories[pkg] == tag }
                        if (count > 0) {
                            FilterChip(
                                selected = selectedCatFilter == tag,
                                onClick = { selectedCatFilter = if (selectedCatFilter == tag) null else tag },
                                label = { Text("${tag.badgeText} ($count)") }
                            )
                        }
                    }
                }
                val visibleApps = if (selectedCatFilter == null) {
                    installedApps
                } else {
                    installedApps.filter { (pkg, _) -> appCategories[pkg] == selectedCatFilter }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    visibleApps.forEach { (pkg, label) ->
                        val sel = pkg in selectedApps
                        FilterChip(
                            selected = sel,
                            onClick = { onToggleApp(pkg) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineTimeRangeRow(
    startMin: Int,
    endMin: Int,
    is24HourDevice: Boolean,
    onStartChanged: (Int) -> Unit,
    onEndChanged: (Int) -> Unit
) {
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }
    if (pickStart) {
        TimePickerDialog("Block Start", startMin, { pickStart = false; onStartChanged(it) }, { pickStart = false })
    }
    if (pickEnd) {
        TimePickerDialog("Block End", endMin, { pickEnd = false; onEndChanged(it) }, { pickEnd = false })
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { pickStart = true }, modifier = Modifier.weight(1f)) {
            Text("Start: ${CalendarViewModel.formatMinutes(startMin, is24HourDevice)}")
        }
        OutlinedButton(onClick = { pickEnd = true }, modifier = Modifier.weight(1f)) {
            Text("End: ${CalendarViewModel.formatMinutes(endMin, is24HourDevice)}")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderPickerRow(
    reminderMinuteOfDay: Int?,
    autoStartTimerOnReminder: Boolean,
    soundMode: String,
    soundUri: String?,
    applySoundToAll: Boolean,
    is24HourDevice: Boolean,
    onPick: () -> Unit,
    onClear: () -> Unit,
    onToggleAutoStart: (Boolean) -> Unit,
    onSoundModeChanged: (String) -> Unit,
    onSoundUriChanged: (String?) -> Unit,
    onApplyToAllChanged: (Boolean) -> Unit,
    notificationOnly: Boolean = false,
    onToggleNotificationOnly: (Boolean) -> Unit = {}
) {
    val ringtonePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            onSoundUriChanged(pickedUri?.toString())
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onPick() }) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (reminderMinuteOfDay != null) {
                        "Full-screen reminder at ${CalendarViewModel.formatMinutes(reminderMinuteOfDay, is24HourDevice)}"
                    } else {
                        "Set full-screen reminder"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            if (reminderMinuteOfDay != null) {
                TextButton(onClick = onClear) { Text("Clear") }
            } else {
                TextButton(onClick = onPick) { Text("Pick time") }
            }
        }
        if (reminderMinuteOfDay != null) {
            Text("Reminder Delivery", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !notificationOnly,
                    onClick = { onToggleNotificationOnly(false) },
                    label = { Text("Full-Screen") }
                )
                FilterChip(
                    selected = notificationOnly,
                    onClick = { onToggleNotificationOnly(true) },
                    label = { Text("Notification Only") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Strict mode (auto-start focus activity)", style = MaterialTheme.typography.bodySmall)
                Switch(checked = autoStartTimerOnReminder, onCheckedChange = onToggleAutoStart)
            }

            val remCtx = LocalContext.current
            if (!notificationOnly) {
                val access = remember(remCtx, notificationOnly) {
                    com.focusforge.app.scheduling.ReminderScheduler.checkAccess(remCtx)
                }
                if (!access.canDrawOverlays || !access.canUseFullScreenIntent || !access.notificationsEnabled) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Full-Screen & Speaker Pop-Up Permissions Needed",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Enable Display Over Other Apps so reminders pop up over videos/calls & lock screen.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (!access.canDrawOverlays) {
                                    OutlinedButton(
                                        onClick = { com.focusforge.app.scheduling.ReminderScheduler.openOverlayPermissionSettings(remCtx) }
                                    ) {
                                        Text("Allow Over Apps", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (!access.canUseFullScreenIntent) {
                                    OutlinedButton(
                                        onClick = { com.focusforge.app.scheduling.ReminderScheduler.openFullScreenIntentSettings(remCtx) }
                                    ) {
                                        Text("Allow Lock-Screen Full-Screen", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { com.focusforge.app.scheduling.ReminderScheduler.triggerTestAlarmNow(remCtx, isCompletion = false) }
                                ) {
                                    Text("Test 3s Pop-Up", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
            var customMsgTemplate by remember {
                mutableStateOf(com.focusforge.app.util.ReminderMessageFormatter.getCustomReminderOverride(remCtx))
            }
            val previewName = com.focusforge.app.util.ReminderMessageFormatter.getSavedUserName(remCtx).ifBlank { "Friend" }
            val previewStreak = com.focusforge.app.util.ReminderMessageFormatter.getSavedStreakDays(remCtx)
            val smartPreview = com.focusforge.app.util.ReminderMessageFormatter.format(
                template = customMsgTemplate.ifBlank { com.focusforge.app.util.ReminderMessageFormatter.DEFAULT_REMINDER_TEMPLATE },
                userName = previewName,
                taskOrBlock = "this block",
                activity = "this block",
                streakDays = previewStreak
            )
            OutlinedTextField(
                value = customMsgTemplate,
                onValueChange = { v ->
                    customMsgTemplate = v
                    com.focusforge.app.util.ReminderMessageFormatter.setReminderTemplate(remCtx, v)
                },
                label = { Text("Custom Reminder Message (Optional)") },
                placeholder = { Text("Leave blank for personalized default") },
                supportingText = { Text("Preview: $smartPreview") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "+ Name" to "@name",
                    "+ Streak" to "@streak-day streak",
                    "+ Block" to "@task",
                    "+ Skip Nudge" to "Don't skip @task — protect your @streak-day streak!"
                ).forEach { (chipLabel, token) ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val next = if (customMsgTemplate.isBlank()) token else "$customMsgTemplate $token"
                            customMsgTemplate = next
                            com.focusforge.app.util.ReminderMessageFormatter.setReminderTemplate(remCtx, next)
                        },
                        label = { Text(chipLabel) }
                    )
                }
                if (customMsgTemplate.isNotBlank()) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            customMsgTemplate = ""
                            com.focusforge.app.util.ReminderMessageFormatter.setReminderTemplate(remCtx, "")
                        },
                        label = { Text("Reset Default") }
                    )
                }
            }

            val pm = remCtx.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
            val isIgnoringBattery = pm?.isIgnoringBatteryOptimizations(remCtx.packageName) ?: true
            if (!isIgnoringBattery) {
                OutlinedButton(
                    onClick = {
                        try {
                            val battIntent = Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = android.net.Uri.parse("package:${remCtx.packageName}")
                            }
                            remCtx.startActivity(battIntent)
                        } catch (_: Exception) {}
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Allow Background Battery for Reliable Reminders")
                }
            }

            Text("Reminder Alert Style", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = soundMode == "DEFAULT",
                    onClick = { onSoundModeChanged("DEFAULT") },
                    label = { Text("Default Sound") }
                )
                FilterChip(
                    selected = soundMode == "CUSTOM",
                    onClick = {
                        val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose Reminder Sound")
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        }
                        ringtonePicker.launch(pickerIntent)
                    },
                    label = { Text(if (!soundUri.isNullOrBlank()) "Custom Sound ✓" else "Upload Sound") }
                )
                FilterChip(
                    selected = soundMode == "VIBRATION",
                    onClick = { onSoundModeChanged("VIBRATION") },
                    label = { Text("Vibration Only") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().clickable { onApplyToAllChanged(!applySoundToAll) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = applySoundToAll, onCheckedChange = onApplyToAllChanged)
                Text("Use this sound for all reminders & completions", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun BooleanOverrideRow(
    label: String,
    defaultValue: Boolean,
    currentOverride: Boolean?,
    onSelect: (Boolean?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = currentOverride == null,
                onClick = { onSelect(null) },
                label = { Text("Default (${if (defaultValue) "ON" else "OFF"})") }
            )
            FilterChip(selected = currentOverride == true, onClick = { onSelect(true) }, label = { Text("ON") })
            FilterChip(selected = currentOverride == false, onClick = { onSelect(false) }, label = { Text("OFF") })
        }
    }
}

@Composable
private fun CreateOrEditCustomCategoryDialog(
    editing: CustomBlockCategoryEntity?,
    onConfirm: (Long, String, String, BlockingProfile, Boolean, Boolean, Boolean) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var iconKey by remember(editing) {
        mutableStateOf(
            com.focusforge.app.ui.components.PremiumIconCatalog.resolveIcon(
                editing?.emoji,
                editing?.name.orEmpty()
            ).key
        )
    }
    var showIconPicker by remember { mutableStateOf(false) }
    val selectedIcon = com.focusforge.app.ui.components.PremiumIconCatalog.resolveIcon(iconKey, name)
    var profile by remember(editing) {
        mutableStateOf(
            editing?.defaultShieldProfile?.let { raw -> BlockingProfile.entries.firstOrNull { it.name == raw } }
                ?: BlockingProfile.RELAXED
        )
    }
    var dnsDistraction by remember(editing) { mutableStateOf(editing?.defaultDnsDistraction ?: false) }
    var timerAuto by remember(editing) { mutableStateOf(editing?.defaultTimerAutoSuggest ?: true) }
    var dnd by remember(editing) { mutableStateOf(editing?.defaultDndEnabled ?: false) }

    if (showIconPicker) {
        com.focusforge.app.ui.components.PremiumIconPickerDialog(
            initialIconKey = iconKey,
            onSelect = { entry ->
                iconKey = entry.key
                showIconPicker = false
            },
            onDismiss = { showIconPicker = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "New Custom Category" else "Edit Custom Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { showIconPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        color = selectedIcon.tint.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, selectedIcon.tint.copy(alpha = 0.45f)),
                        modifier = Modifier.size(54.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = selectedIcon.vector,
                                contentDescription = "Choose category icon",
                                tint = selectedIcon.tint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Category Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                TextButton(
                    onClick = { showIconPicker = true },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text("Change Icon (${selectedIcon.label})")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BlockingProfile.entries.forEach { p ->
                        FilterChip(selected = profile == p, onClick = { profile = p }, label = { Text(p.name) })
                    }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("DNS Distraction", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = dnsDistraction, onCheckedChange = { dnsDistraction = it })
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Auto-Start Timer", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = timerAuto, onCheckedChange = { timerAuto = it })
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Silence Notifications", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = dnd, onCheckedChange = { dnd = it })
                }
                if (editing != null) {
                    TextButton(
                        onClick = { onDelete(editing.id) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete Category")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        editing?.id ?: 0L,
                        name,
                        com.focusforge.app.ui.components.PremiumIconCatalog.toStoredKey(iconKey),
                        profile,
                        dnsDistraction,
                        timerAuto,
                        dnd
                    )
                },
                enabled = name.isNotBlank()
            ) {
                Text(if (editing == null) "Create" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CompletionAlarmConfigCard(
    isSleep: Boolean,
    endMinuteOfDay: Int,
    completionMinuteOfDay: Int?,
    soundMode: String,
    soundUri: String?,
    notificationOnly: Boolean,
    customMessage: String,
    is24HourDevice: Boolean,
    onPickTime: () -> Unit,
    onQuickSetMinute: (Int?) -> Unit,
    onSoundModeChanged: (String) -> Unit,
    onSoundUriChanged: (String?) -> Unit,
    onNotificationOnlyChanged: (Boolean) -> Unit,
    onMessageChanged: (String) -> Unit
) {
    val ctx = LocalContext.current
    val ringtonePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            onSoundUriChanged(pickedUri?.toString())
        }
    }
    val heading = if (isSleep) "Wake-Up Alarm (Sleep End Reminder)" else "Completion Reminder (End Alert)"
    val accent = if (isSleep) com.focusforge.app.ui.theme.Indigo500 else com.focusforge.app.ui.theme.Emerald500

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.08f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Icon(Icons.Default.Alarm, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Column {
                        Text(heading, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (completionMinuteOfDay != null) {
                                "Set for ${CalendarViewModel.formatMinutes(completionMinuteOfDay, is24HourDevice)}"
                            } else {
                                if (isSleep) "Off — tap below to set wake-up alarm at end" else "Off — optional alert when block ends"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = completionMinuteOfDay != null,
                    onCheckedChange = { on -> onQuickSetMinute(if (on) endMinuteOfDay else null) }
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = completionMinuteOfDay == endMinuteOfDay,
                    onClick = { onQuickSetMinute(endMinuteOfDay) },
                    label = { Text("At End (${CalendarViewModel.formatMinutes(endMinuteOfDay, is24HourDevice)})") }
                )
                val minus5 = (endMinuteOfDay - 5 + 1440) % 1440
                val minus10 = (endMinuteOfDay - 10 + 1440) % 1440
                FilterChip(
                    selected = completionMinuteOfDay == minus5,
                    onClick = { onQuickSetMinute(minus5) },
                    label = { Text("5m before") }
                )
                FilterChip(
                    selected = completionMinuteOfDay == minus10,
                    onClick = { onQuickSetMinute(minus10) },
                    label = { Text("10m before") }
                )
                FilterChip(
                    selected = completionMinuteOfDay != null &&
                        completionMinuteOfDay != endMinuteOfDay &&
                        completionMinuteOfDay != minus5 &&
                        completionMinuteOfDay != minus10,
                    onClick = onPickTime,
                    label = { Text("Custom Time") }
                )
            }

            if (completionMinuteOfDay != null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !notificationOnly,
                        onClick = { onNotificationOnlyChanged(false) },
                        label = { Text("Full-Screen Alarm") }
                    )
                    FilterChip(
                        selected = notificationOnly,
                        onClick = { onNotificationOnlyChanged(true) },
                        label = { Text("Notification Only") }
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = soundMode == "DEFAULT",
                        onClick = { onSoundModeChanged("DEFAULT") },
                        label = { Text("Default Alarm Sound") }
                    )
                    FilterChip(
                        selected = soundMode == "CUSTOM",
                        onClick = {
                            val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose Wake-Up / Completion Sound")
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                            }
                            ringtonePicker.launch(pickerIntent)
                        },
                        label = { Text(if (!soundUri.isNullOrBlank()) "Custom Sound ✓" else "Upload Sound") }
                    )
                    FilterChip(
                        selected = soundMode == "VIBRATION",
                        onClick = { onSoundModeChanged("VIBRATION") },
                        label = { Text("Vibration Only") }
                    )
                }
                OutlinedTextField(
                    value = customMessage,
                    onValueChange = onMessageChanged,
                    label = { Text(if (isSleep) "Custom Wake-Up Message" else "Custom Completion Message") },
                    placeholder = {
                        Text(if (isSleep) "Good morning! Drink water & win the day." else "Great work! Log your outcome.")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!notificationOnly) {
                    val access = remember(ctx) { com.focusforge.app.scheduling.ReminderScheduler.checkAccess(ctx) }
                    if (!access.canDrawOverlays || !access.canUseFullScreenIntent) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!access.canDrawOverlays) {
                                OutlinedButton(onClick = { com.focusforge.app.scheduling.ReminderScheduler.openOverlayPermissionSettings(ctx) }) {
                                    Text("Allow Over Apps", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (!access.canUseFullScreenIntent) {
                                OutlinedButton(onClick = { com.focusforge.app.scheduling.ReminderScheduler.openFullScreenIntentSettings(ctx) }) {
                                    Text("Allow Lock-Screen Full-Screen", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimePickerDialog(
    title: String,
    initialMinuteOfDay: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    var useKeyboardInput by remember { mutableStateOf(false) }
    var pickerHour by remember(initialMinuteOfDay) { mutableIntStateOf((initialMinuteOfDay / 60).coerceIn(0, 23)) }
    var pickerMinute by remember(initialMinuteOfDay) { mutableIntStateOf((initialMinuteOfDay % 60).coerceIn(0, 59)) }

    androidx.compose.runtime.key(pickerHour, pickerMinute) {
        val state = rememberTimePickerState(
            initialHour = pickerHour,
            initialMinute = pickerMinute,
            is24Hour = is24Hour
        )
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        pickerHour = state.hour
                        pickerMinute = state.minute
                        useKeyboardInput = !useKeyboardInput
                    }) {
                        Icon(
                            imageVector = if (useKeyboardInput) Icons.Default.Schedule else Icons.Default.Keyboard,
                            contentDescription = if (useKeyboardInput) "Switch to clock dial" else "Type exact time"
                        )
                    }
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (useKeyboardInput) {
                        TimeInput(state = state)
                    } else {
                        TimePicker(state = state)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                val cal = Calendar.getInstance()
                                pickerHour = cal.get(Calendar.HOUR_OF_DAY)
                                pickerMinute = cal.get(Calendar.MINUTE)
                            },
                            label = { Text("Now") }
                        )
                        listOf(-15 to "-15m", -5 to "-5m", 15 to "+15m").forEach { (delta, lbl) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val total = (state.hour * 60 + state.minute + delta + 1440) % 1440
                                    pickerHour = total / 60
                                    pickerMinute = total % 60
                                },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        )
    }
}
