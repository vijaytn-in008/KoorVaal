package com.focusforge.app.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusforge.app.data.local.dao.ActivityDao
import com.focusforge.app.data.local.dao.TaskDao
import com.focusforge.app.data.local.entity.ActivityEntity
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TaskPriority
import com.focusforge.app.data.local.entity.TimeBlockEntity
import com.focusforge.app.data.repository.DailyNotesStorage
import com.focusforge.app.data.repository.TimeBlockRepository
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.scheduling.BlockType
import com.focusforge.app.scheduling.OccurrenceEngine
import com.focusforge.app.scheduling.PolicyBridge
import com.focusforge.app.widget.KoorVaalWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

enum class QuickAddKind(val label: String) {
    TASK("Task"),
    EVENT("Time Block"),
    ACTIVITY("Activity"),
    NOTE("Note")
}

@HiltViewModel
class QuickAddViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val taskDao: TaskDao,
    private val timeBlockRepository: TimeBlockRepository,
    private val activityDao: ActivityDao,
    private val policyBridge: PolicyBridge,
    private val occurrenceEngine: OccurrenceEngine
) : ViewModel() {

    fun quickSave(
        kind: QuickAddKind,
        rawTitle: String,
        priority: TaskPriority = TaskPriority.PLAN,
        groupName: String = "",
        onDone: () -> Unit
    ) {
        val title = rawTitle.trim()
        if (title.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val todayKey = ActivityProgressCalculator.dateKey(now)
            when (kind) {
                QuickAddKind.TASK -> {
                    taskDao.insertTask(
                        TaskEntity(
                            title = title,
                            dueDate = todayKey,
                            priority = priority.name,
                            groupName = groupName.trim()
                        )
                    )
                }
                QuickAddKind.EVENT -> {
                    val cal = Calendar.getInstance().apply { timeInMillis = now }
                    val startMin = (cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)).coerceIn(0, 1410)
                    val endMin = (startMin + 30).coerceAtMost(1439)
                    val todayIso = occurrenceEngine.isoDayOfWeek(now)
                    timeBlockRepository.saveBlock(
                        TimeBlockEntity(
                            name = title,
                            blockType = BlockType.DEEP_WORK.name,
                            focusType = BlockType.DEEP_WORK.name,
                            daysOfWeek = todayIso.toString(),
                            specificDate = todayKey,
                            startMinuteOfDay = startMin,
                            endMinuteOfDay = endMin
                        )
                    )
                    policyBridge.syncWithCurrentTime()
                }
                QuickAddKind.ACTIVITY -> {
                    activityDao.insertActivity(
                        ActivityEntity(
                            name = title,
                            goalType = ActivityGoalType.TIMES_PER_WEEK.name,
                            goalValue = 3
                        )
                    )
                }
                QuickAddKind.NOTE -> {
                    DailyNotesStorage.addNote(context = context, text = title, dateKey = todayKey)
                }
            }
            KoorVaalWidgetUpdater.refreshAll(context)
            onDone()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddBottomSheet(
    onDismiss: () -> Unit,
    onOpenMoreOptions: (QuickAddKind, String) -> Unit,
    initialKind: QuickAddKind = QuickAddKind.TASK,
    viewModel: QuickAddViewModel = hiltViewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedKind by remember(initialKind) { mutableStateOf(initialKind) }
    var titleDraft by remember { mutableStateOf("") }
    var selectedPriority by remember { mutableStateOf(TaskPriority.PLAN) }
    var groupDraft by remember { mutableStateOf("") }
    var showFullNoteEditor by remember { mutableStateOf(false) }

    if (showFullNoteEditor) {
        NoteReaderEditorDialog(
            initialNote = null,
            initialDraftText = titleDraft,
            onSave = { title, body, topic, tags, pinned, dateKey ->
                DailyNotesStorage.addNote(
                    context = context,
                    text = body,
                    dateKey = dateKey,
                    title = title,
                    topic = topic,
                    tags = tags,
                    isPinned = pinned
                )
                showFullNoteEditor = false
                onDismiss()
            },
            onDismiss = { showFullNoteEditor = false }
        )
        return
    }

    ForgeBottomSheet(
        onDismissRequest = onDismiss,
        title = "Quick Add",
        subtitle = "Save fast, or customize schedule, reminders & focus"
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            QuickAddKind.entries.forEach { kind ->
                val icon = when (kind) {
                    QuickAddKind.TASK -> Icons.Default.CheckCircle
                    QuickAddKind.EVENT -> Icons.Default.CalendarMonth
                    QuickAddKind.ACTIVITY -> Icons.Default.FitnessCenter
                    QuickAddKind.NOTE -> Icons.Default.EditNote
                }
                ForgeChip(
                    label = kind.label,
                    selected = selectedKind == kind,
                    leadingIcon = icon,
                    onClick = { selectedKind = kind }
                )
            }
        }

        ForgeTextField(
            value = titleDraft,
            onValueChange = { titleDraft = it },
            label = when (selectedKind) {
                QuickAddKind.TASK -> "Task Title"
                QuickAddKind.EVENT -> "30m Deep Focus Block Title"
                QuickAddKind.ACTIVITY -> "Activity Name"
                QuickAddKind.NOTE -> "Quick Note or Idea"
            },
            placeholder = when (selectedKind) {
                QuickAddKind.TASK -> "e.g., Finish chapter 4 summary"
                QuickAddKind.EVENT -> "e.g., System Design Study"
                QuickAddKind.ACTIVITY -> "e.g., Reading or Workout"
                QuickAddKind.NOTE -> "e.g., Key insight from today"
            },
            singleLine = selectedKind != QuickAddKind.NOTE,
            minLines = if (selectedKind == QuickAddKind.NOTE) 2 else 1,
            keyboardOptions = KeyboardOptions(
                imeAction = if (selectedKind == QuickAddKind.NOTE) ImeAction.Default else ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (titleDraft.trim().isNotEmpty()) {
                        viewModel.quickSave(selectedKind, titleDraft, selectedPriority, groupDraft) {
                            onDismiss()
                        }
                    }
                }
            )
        )

        if (selectedKind == QuickAddKind.TASK) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TaskPriority.entries.forEach { pri ->
                    ForgeChip(
                        label = pri.numberedLabel,
                        selected = selectedPriority == pri,
                        onClick = { selectedPriority = pri }
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("Work", "Study", "Personal", "Errands").forEach { grp ->
                    ForgeChip(
                        label = grp,
                        selected = groupDraft == grp,
                        onClick = { groupDraft = if (groupDraft == grp) "" else grp }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ForgeButton(
                text = when (selectedKind) {
                    QuickAddKind.TASK -> "Add Details →"
                    QuickAddKind.EVENT -> "Set Time & Rules →"
                    QuickAddKind.ACTIVITY -> "Set Goal & Plan →"
                    QuickAddKind.NOTE -> "Write & Format →"
                },
                style = ForgeButtonStyle.SECONDARY,
                onClick = {
                    if (selectedKind == QuickAddKind.NOTE) {
                        showFullNoteEditor = true
                    } else {
                        val draft = titleDraft.trim()
                        onDismiss()
                        onOpenMoreOptions(selectedKind, draft)
                    }
                },
                modifier = Modifier.weight(0.48f)
            )
            ForgeButton(
                text = "Quick Save",
                style = ForgeButtonStyle.PRIMARY,
                glow = true,
                enabled = titleDraft.trim().isNotEmpty(),
                onClick = {
                    viewModel.quickSave(selectedKind, titleDraft, selectedPriority, groupDraft) {
                        onDismiss()
                    }
                },
                modifier = Modifier.weight(0.52f)
            )
        }
    }
}
