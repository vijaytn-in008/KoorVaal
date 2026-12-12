package com.focusforge.app.ui.calendar

import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusforge.app.ReminderPopupActivity
import com.focusforge.app.data.local.dao.ActivityDao
import com.focusforge.app.data.local.dao.BlockRunDao
import com.focusforge.app.data.local.dao.CustomBlockCategoryDao
import com.focusforge.app.data.local.dao.TaskDao
import com.focusforge.app.scheduling.StreakCalculator
import com.focusforge.app.scheduling.StreakSummary
import kotlinx.coroutines.Dispatchers
import com.focusforge.app.data.local.entity.ActivityEntity
import com.focusforge.app.data.local.entity.ActivityGoalHistoryEntity
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.data.local.entity.ActivityLogEntity
import com.focusforge.app.data.local.entity.ActivityLogSource
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.BlockRunEntity
import com.focusforge.app.data.local.entity.CustomBlockCategoryEntity
import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TaskStatus
import com.focusforge.app.data.local.entity.TaskUpdateEntity
import com.focusforge.app.data.local.entity.TimeBlockEntity
import com.focusforge.app.data.model.BlockingProfile
import com.focusforge.app.data.model.SessionType
import com.focusforge.app.data.repository.PolicyStore
import com.focusforge.app.data.repository.TimeBlockRepository
import com.focusforge.app.enforcement.PendingWeakeningChange
import com.focusforge.app.enforcement.RuleChangeGate
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.scheduling.BlockType
import com.focusforge.app.scheduling.DayBlockSegment
import com.focusforge.app.scheduling.DayTimelineAggregator
import com.focusforge.app.scheduling.OccurrenceEngine
import com.focusforge.app.scheduling.PendingAttendancePrompt
import com.focusforge.app.scheduling.PendingSleepPrompt
import com.focusforge.app.scheduling.PolicyBridge
import com.focusforge.app.scheduling.ReminderScheduler
import com.focusforge.app.scheduling.ResolvedBlock
import com.focusforge.app.service.TimerService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

enum class ScheduleSection(val label: String) {
    CALENDAR("Time Blocks"),
    TASKS("Tasks"),
    ACTIVITIES("Activities")
}

enum class CreateItemKind(val label: String) {
    TASK("Task"),
    EVENT("Time Block"),
    ACTIVITY("Activity")
}

enum class CalendarViewMode {
    TIMELINE,
    WEEKLY,
    DAY_DETAIL,
    MONTHLY,
    YEARLY
}

data class ActivityProgressItem(
    val activity: ActivityEntity,
    val weeklyProgress: Int,
    val todayProgress: Int = 0,
    val weekStart: String,
    val showNextGoalCard: Boolean,
    val yesterdayProgress: Int? = null,
    val yesterdayGoalMet: Boolean? = null,
    val yesterdayResistedCount: Int = 0,
    val yesterdayCleanCount: Int = 0,
    val resistedCount: Int = 0,
    val cleanDayCount: Int = 0,
    val totalSlips: Int = 0,
    val totalResisted: Int = 0,
    val totalCleanDays: Int = 0
)

data class TaskDraftState(
    val editingTaskId: Long = 0L,
    val objective: String = "",
    val extraObjectives: List<String> = emptyList(),
    val dueDate: String? = null,
    val scheduledBlockId: Long? = null,
    val activityId: Long? = null,
    val selectedActivityIds: Set<Long> = emptySet(),
    val selectedBlockedApps: Set<String> = emptySet(),
    val focusType: BlockType = BlockType.DEEP_WORK,
    val nextSteps: String = "",
    val location: String = "",
    val priority: com.focusforge.app.data.local.entity.TaskPriority = com.focusforge.app.data.local.entity.TaskPriority.PLAN,
    val groupName: String = "",
    val recurringDays: Set<Int> = emptySet(),
    val isSomeday: Boolean = false,
    val labels: List<String> = emptyList(),
    val labelDraft: String = "",
    val originalStatus: String = TaskStatus.OPEN.name,
    val originalCreatedAt: Long = 0L,
    val originalDoneAt: Long? = null,
    val originalCheckInCount: Int = 0,
    val originalLastLoggedAt: Long? = null,
    val originalUuid: String = "",
    val reminderMinuteOfDay: Int? = null,
    val autoStartTimerOnReminder: Boolean = false,
    val reminderNotificationOnly: Boolean = false,
    val reminderSoundMode: String = "DEFAULT",
    val reminderSoundUri: String? = null,
    val applySoundToAll: Boolean = false,
    val scheduleAsTimeBlock: Boolean = false,
    val blockStartMinute: Int = 9 * 60,
    val blockEndMinute: Int = 10 * 60,
    val editingDraftId: String? = null,
    val errorMessage: String? = null
)

data class ActivityDraftState(
    val editingActivityId: Long = 0L,
    val name: String = "",
    val extraNames: List<String> = emptyList(),
    val goalType: ActivityGoalType = ActivityGoalType.TIMES_PER_WEEK,
    val goalValue: Int = 3,
    val focusType: BlockType = BlockType.DEEP_WORK,
    val iconKey: String = "",
    val selectedBlockedApps: Set<String> = emptySet(),
    val nextSteps: String = "",
    val location: String = "",
    val reminderMinuteOfDay: Int? = null,
    val autoStartTimerOnReminder: Boolean = false,
    val reminderNotificationOnly: Boolean = false,
    val reminderSoundMode: String = "DEFAULT",
    val reminderSoundUri: String? = null,
    val applySoundToAll: Boolean = false,
    val scheduleAsTimeBlock: Boolean = false,
    val selectedDays: Set<Int> = setOf(1, 2, 3, 4, 5),
    val blockStartMinute: Int = 18 * 60,
    val blockEndMinute: Int = 19 * 60,
    val editingDraftId: String? = null,
    val errorMessage: String? = null
)

data class BlockEditorState(
    val editingBlockId: Long = 0L,
    val name: String = "",
    val purpose: String = "",
    val tasks: List<String> = emptyList(),
    val taskDraft: String = "",
    val blockType: BlockType = BlockType.DEEP_WORK,
    val focusType: BlockType = BlockType.DEEP_WORK,
    val customCategoryId: Long? = null,
    val selectedDays: Set<Int> = setOf(1, 2, 3, 4, 5),
    val specificDate: String? = null,
    val startMinuteOfDay: Int = 9 * 60,
    val endMinuteOfDay: Int = 11 * 60,
    val allowOverlap: Boolean = false,
    val trackingMode: com.focusforge.app.data.local.entity.BlockTrackingMode = com.focusforge.app.data.local.entity.BlockTrackingMode.WINDOW,
    val enforcePolicyWhenSkipped: Boolean = false,
    val allowPartialAndSkip: Boolean = false,
    val editingDraftId: String? = null,
    val originalCreatedAt: Long = 0L,
    val originalUuid: String = "",
    val activityId: Long? = null,
    val selectedActivityIds: Set<Long> = emptySet(),
    val selectedBlockedApps: Set<String> = emptySet(),
    val focusIntervalMin: Int? = null,
    val breakIntervalMin: Int? = null,
    val reminderMinuteOfDay: Int? = null,
    val autoStartTimerOnReminder: Boolean = false,
    val reminderNotificationOnly: Boolean = false,
    val reminderSoundMode: String = "DEFAULT",
    val reminderSoundUri: String? = null,
    val applySoundToAll: Boolean = false,
    val completionReminderMinuteOfDay: Int? = null,
    val completionReminderSoundMode: String = "DEFAULT",
    val completionReminderSoundUri: String? = null,
    val completionReminderNotificationOnly: Boolean = false,
    val completionReminderMessage: String = "",
    val location: String = "",
    val overrideShieldProfile: BlockingProfile? = null,
    val overrideDnsDistraction: Boolean? = null,
    val overrideDnsAdultExtended: Boolean? = null,
    val overrideTimerAutoSuggest: Boolean? = null,
    val overrideDndEnabled: Boolean? = null,
    val isEnabled: Boolean = true,
    val errorMessage: String? = null
)

data class CalendarUiState(
    val activeSection: ScheduleSection = ScheduleSection.CALENDAR,
    val allBlocks: List<TimeBlockEntity> = emptyList(),
    val customCategories: List<CustomBlockCategoryEntity> = emptyList(),
    val allTasks: List<TaskEntity> = emptyList(),
    val activityItems: List<ActivityProgressItem> = emptyList(),
    val activeBlock: ResolvedBlock? = null,
    val viewMode: CalendarViewMode = CalendarViewMode.TIMELINE,
    val selectedDayIso: Int = 1,
    val todayIso: Int = 1,
    val currentMinuteOfDay: Int = 9 * 60,
    val is24HourDevice: Boolean = false,
    val isEditorOpen: Boolean = false,
    val openedFromQuickAdd: Boolean = false,
    val createKind: CreateItemKind = CreateItemKind.EVENT,
    val editor: BlockEditorState = BlockEditorState(),
    val taskDraft: TaskDraftState = TaskDraftState(),
    val activityDraft: ActivityDraftState = ActivityDraftState(),
    val completingTask: TaskEntity? = null,
    val pendingAttendance: PendingAttendancePrompt? = null,
    val pendingSleep: PendingSleepPrompt? = null,
    val pendingWeakeningChange: PendingWeakeningChange? = null,
    val showCustomCategoryDialog: Boolean = false,
    val editingCustomCategory: CustomBlockCategoryEntity? = null,
    val installedApps: List<Pair<String, String>> = emptyList(),
    val appCategories: Map<String, com.focusforge.app.data.model.AppCategoryTag> = emptyMap(),
    val todayBlockRuns: Map<Long, BlockRunEntity> = emptyMap(),
    val allRuns: List<BlockRunEntity> = emptyList(),
    val allSessions: List<com.focusforge.app.data.local.entity.SessionEntity> = emptyList(),
    val allActivityLogs: List<ActivityLogEntity> = emptyList(),
    val streakSummary: StreakSummary = StreakSummary()
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timeBlockRepository: TimeBlockRepository,
    private val customBlockCategoryDao: CustomBlockCategoryDao,
    private val blockRunDao: BlockRunDao,
    private val sessionDao: com.focusforge.app.data.local.dao.SessionDao,
    private val taskDao: TaskDao,
    private val activityDao: ActivityDao,
    private val occurrenceEngine: OccurrenceEngine,
    private val policyBridge: PolicyBridge,
    private val policyStore: PolicyStore,
    private val ruleChangeGate: RuleChangeGate,
    private val reminderScheduler: ReminderScheduler,
    private val appCategoryResolver: com.focusforge.app.enforcement.AppCategoryResolver
) : ViewModel() {

    private val prefs = context.getSharedPreferences("focusforge_schedule_prefs", Context.MODE_PRIVATE)

    private val initialKind = run {
        val raw = prefs.getString("last_create_kind", CreateItemKind.EVENT.name)
        CreateItemKind.entries.firstOrNull { it.name == raw } ?: CreateItemKind.EVENT
    }

    private val _uiState = MutableStateFlow(
        CalendarUiState(
            selectedDayIso = occurrenceEngine.isoDayOfWeek(System.currentTimeMillis()),
            todayIso = occurrenceEngine.isoDayOfWeek(System.currentTimeMillis()),
            currentMinuteOfDay = occurrenceEngine.minuteOfDay(System.currentTimeMillis()),
            is24HourDevice = DateFormat.is24HourFormat(context),
            createKind = initialKind
        )
    )
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                timeBlockRepository.getAllBlocks(),
                customBlockCategoryDao.getAllCategories(),
                taskDao.getAllTasks(),
                policyBridge.activeBlock
            ) { blocks, categories, tasks, active ->
                ScheduleDataBundle(blocks, categories, tasks, active)
            }.collect { data ->
                val now = System.currentTimeMillis()
                _uiState.value = _uiState.value.copy(
                    allBlocks = data.blocks,
                    customCategories = data.categories,
                    allTasks = data.tasks,
                    activeBlock = data.active,
                    todayIso = occurrenceEngine.isoDayOfWeek(now),
                    currentMinuteOfDay = occurrenceEngine.minuteOfDay(now),
                    is24HourDevice = DateFormat.is24HourFormat(context)
                )
            }
        }

        viewModelScope.launch {
            val (weekStart, weekEnd) = ActivityProgressCalculator.weekBounds(System.currentTimeMillis())
            combine(
                activityDao.getActiveActivities(),
                activityDao.getAllLogs(),
                activityDao.getGoalHistoryForWeek(weekStart)
            ) { activities, logs, histories ->
                val now = System.currentTimeMillis()
                val todayCal = Calendar.getInstance().apply {
                    timeInMillis = now
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val todayStartMillis = todayCal.timeInMillis
                val yesterdayMillis = now - 24L * 60L * 60L * 1000L
                val (yStart, yEnd) = ActivityProgressCalculator.dayBounds(yesterdayMillis)
                activities.map { activity ->
                    val (pStart, pEnd, _) = ActivityProgressCalculator.periodBounds(activity.goalType)
                    val progress = ActivityProgressCalculator.computeWeeklyProgress(activity, logs, pStart, pEnd)
                    val hist = histories.firstOrNull { it.activityId == activity.id }
                    val isDaily = activity.goalType == ActivityGoalType.TIMES_PER_DAY.name ||
                        activity.goalType == ActivityGoalType.MINUTES_PER_DAY.name
                    val isBadHabit = activity.goalType == ActivityGoalType.AVOID_ZERO.name
                    val existedYesterday = activity.createdAt < todayStartMillis
                    val yResisted = if (isBadHabit) ActivityProgressCalculator.computeResistedCount(activity, logs, yStart, yEnd) else 0
                    val yClean = if (isBadHabit) ActivityProgressCalculator.computeCleanDayCount(activity, logs, yStart, yEnd) else 0
                    val yProg = if ((isDaily || isBadHabit) && (existedYesterday || yResisted > 0 || yClean > 0)) {
                        ActivityProgressCalculator.computeWeeklyProgress(activity, logs, yStart, yEnd)
                    } else if (isBadHabit) {
                        val slipsY = ActivityProgressCalculator.computeWeeklyProgress(activity, logs, yStart, yEnd)
                        if (slipsY > 0) slipsY else null
                    } else null
                    val yMet = when {
                        isBadHabit && yProg != null -> yProg == 0
                        isDaily && existedYesterday && yProg != null -> {
                            val g = activity.goalValue ?: 0
                            g > 0 && yProg >= g
                        }
                        else -> null
                    }
                    val todayKey = ActivityProgressCalculator.dateKey(now)
                    val todayProg = ActivityProgressCalculator.computeWeeklyProgress(activity, logs, todayKey, todayKey)
                    ActivityProgressItem(
                        activity = activity,
                        weeklyProgress = progress,
                        todayProgress = todayProg,
                        weekStart = weekStart,
                        showNextGoalCard = ActivityProgressCalculator.isNextGoalDue(activity, progress, hist),
                        yesterdayProgress = yProg,
                        yesterdayGoalMet = yMet,
                        yesterdayResistedCount = yResisted,
                        yesterdayCleanCount = yClean,
                        resistedCount = if (isBadHabit) {
                            ActivityProgressCalculator.computeResistedCount(activity, logs, pStart, pEnd)
                        } else 0,
                        cleanDayCount = if (isBadHabit) {
                            ActivityProgressCalculator.computeCleanDayCount(activity, logs, pStart, pEnd)
                        } else 0,
                        totalSlips = if (isBadHabit) {
                            ActivityProgressCalculator.computeTotalSlips(activity, logs)
                        } else 0,
                        totalResisted = if (isBadHabit) {
                            ActivityProgressCalculator.computeTotalResisted(activity, logs)
                        } else 0,
                        totalCleanDays = if (isBadHabit) {
                            ActivityProgressCalculator.computeTotalCleanDays(activity, logs)
                        } else 0
                    )
                } to logs
            }.collect { (items, logs) ->
                _uiState.value = _uiState.value.copy(activityItems = items, allActivityLogs = logs)
            }
        }

        viewModelScope.launch {
            policyBridge.pendingAttendancePrompt.collect { prompt ->
                _uiState.value = _uiState.value.copy(pendingAttendance = prompt)
            }
        }

        viewModelScope.launch {
            policyBridge.pendingSleepPrompt.collect { prompt ->
                _uiState.value = _uiState.value.copy(pendingSleep = prompt)
            }
        }

        viewModelScope.launch {
            ruleChangeGate.pendingWeakeningChange.collect { pending ->
                _uiState.value = _uiState.value.copy(pendingWeakeningChange = pending)
            }
        }

        viewModelScope.launch {
            combine(
                blockRunDao.getAllRuns(),
                activityDao.getAllLogs(),
                sessionDao.getAllSessions()
            ) { runs, logs, sessions -> Triple(runs, logs, sessions) }.collect { (runs, logs, sessions) ->
                val todayKey = ActivityProgressCalculator.dateKey(System.currentTimeMillis())
                val todayMap = runs.filter { !it.deleted && it.date == todayKey }
                    .associateBy { it.blockId }
                val deepWorkIds = _uiState.value.allBlocks
                    .filter { !it.deleted && BlockType.fromStringOrDefault(it.blockType) == BlockType.DEEP_WORK }
                    .map { it.id }
                    .toSet()
                val logDates = logs
                    .filter { (it.minutes ?: 0) >= 15 }
                    .map { it.date }
                    .toSet()
                _uiState.value = _uiState.value.copy(
                    todayBlockRuns = todayMap,
                    allRuns = runs.filter { !it.deleted },
                    allSessions = sessions,
                    streakSummary = StreakCalculator.calculate(
                        runs = runs,
                        sessions = sessions.map { it.toDomain() },
                        deepWorkBlockIds = deepWorkIds,
                        activityLogDates = logDates
                    )
                )
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, 0)
            val seen = HashSet<String>()
            val apps = mutableListOf<Pair<String, String>>()
            val cats = mutableMapOf<String, com.focusforge.app.data.model.AppCategoryTag>()
            for (info in resolved) {
                val pkg = info.activityInfo.packageName
                if (pkg != context.packageName && seen.add(pkg)) {
                    apps.add(pkg to info.loadLabel(pm).toString())
                    cats[pkg] = appCategoryResolver.resolve(pkg, context)
                }
            }
            try {
                for (appInfo in pm.getInstalledApplications(0)) {
                    val pkg = appInfo.packageName
                    if (pkg != context.packageName && seen.add(pkg) && pm.getLaunchIntentForPackage(pkg) != null) {
                        apps.add(pkg to pm.getApplicationLabel(appInfo).toString())
                        cats[pkg] = appCategoryResolver.resolve(pkg, context)
                    }
                }
            } catch (_: Exception) {}
            apps.sortBy { it.second.lowercase() }
            _uiState.value = _uiState.value.copy(installedApps = apps, appCategories = cats)
        }
    }

    fun setSection(section: ScheduleSection) {
        _uiState.value = _uiState.value.copy(activeSection = section)
    }

    fun setViewMode(mode: CalendarViewMode) {
        _uiState.value = _uiState.value.copy(viewMode = mode)
    }

    fun selectDay(isoDay: Int) {
        _uiState.value = _uiState.value.copy(selectedDayIso = isoDay.coerceIn(1, 7))
    }

    fun setCreateKind(kind: CreateItemKind) {
        prefs.edit().putString("last_create_kind", kind.name).apply()
        _uiState.value = _uiState.value.copy(createKind = kind)
    }

    fun openCreateFlow(
        initialKind: CreateItemKind = _uiState.value.createKind,
        initialDayIso: Int = _uiState.value.selectedDayIso,
        initialStartMinute: Int = 9 * 60,
        initialTitle: String = "",
        fromQuickAdd: Boolean = false
    ) {
        val cleanTitle = initialTitle.trim()
        val clampedStart = initialStartMinute.coerceIn(0, 23 * 60 + 59)
        val clampedEnd = (clampedStart + 60) % 1440
        _uiState.value = _uiState.value.copy(
            isEditorOpen = true,
            openedFromQuickAdd = fromQuickAdd,
            createKind = initialKind,
            editor = BlockEditorState(
                name = if (initialKind == CreateItemKind.EVENT) cleanTitle else "",
                selectedDays = setOf(initialDayIso.coerceIn(1, 7)),
                startMinuteOfDay = clampedStart,
                endMinuteOfDay = clampedEnd
            ),
            taskDraft = TaskDraftState(
                objective = if (initialKind == CreateItemKind.TASK) cleanTitle else ""
            ),
            activityDraft = ActivityDraftState(
                name = if (initialKind == CreateItemKind.ACTIVITY) cleanTitle else ""
            )
        )
    }

    fun openEditBlockEditor(block: TimeBlockEntity) {
        val parsedTasks = block.tasks.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val shieldOverride = block.overrideShieldProfile?.let { raw ->
            BlockingProfile.entries.firstOrNull { it.name == raw }
        }
        val selectedActivities = buildSet {
            block.activityId?.let { add(it) }
            block.activityIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }.forEach { add(it) }
        }
        val selectedApps = block.blockedAppsCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        val tracking = com.focusforge.app.data.local.entity.BlockTrackingMode.entries
            .firstOrNull { it.name == block.trackingMode }
            ?: com.focusforge.app.data.local.entity.BlockTrackingMode.WINDOW
        _uiState.value = _uiState.value.copy(
            isEditorOpen = true,
            openedFromQuickAdd = false,
            createKind = CreateItemKind.EVENT,
            editor = BlockEditorState(
                editingBlockId = block.id,
                name = block.name,
                purpose = block.purpose,
                tasks = parsedTasks,
                blockType = BlockType.fromStringOrDefault(block.blockType),
                focusType = BlockType.fromStringOrDefault(block.focusType),
                customCategoryId = block.customCategoryId,
                selectedDays = if (block.specificDate != null) emptySet() else occurrenceEngine.parseDays(block.daysOfWeek),
                specificDate = block.specificDate,
                startMinuteOfDay = block.startMinuteOfDay,
                endMinuteOfDay = block.endMinuteOfDay,
                trackingMode = tracking,
                enforcePolicyWhenSkipped = block.enforcePolicyWhenSkipped,
                allowPartialAndSkip = block.allowPartialAndSkip,
                originalCreatedAt = block.createdAt,
                originalUuid = block.uuid,
                activityId = block.activityId,
                selectedActivityIds = selectedActivities,
                selectedBlockedApps = selectedApps,
                focusIntervalMin = block.focusIntervalMin,
                breakIntervalMin = block.breakIntervalMin,
                reminderMinuteOfDay = block.reminderMinuteOfDay,
                reminderSoundMode = block.reminderSoundMode,
                reminderSoundUri = block.reminderSoundUri,
                completionReminderMinuteOfDay = block.completionReminderMinuteOfDay,
                completionReminderSoundMode = block.completionReminderSoundMode,
                completionReminderSoundUri = block.completionReminderSoundUri,
                completionReminderNotificationOnly = block.completionReminderNotificationOnly,
                completionReminderMessage = block.completionReminderMessage,
                location = block.location,
                overrideShieldProfile = shieldOverride,
                overrideDnsDistraction = block.overrideDnsDistraction,
                overrideDnsAdultExtended = block.overrideDnsAdultExtended,
                overrideTimerAutoSuggest = block.overrideTimerAutoSuggest,
                overrideDndEnabled = block.overrideDndEnabled,
                isEnabled = block.isEnabled
            )
        )
    }

    fun closeEditor() {
        _uiState.value = _uiState.value.copy(isEditorOpen = false, openedFromQuickAdd = false)
    }

    fun updateEditor(transform: (BlockEditorState) -> BlockEditorState) {
        _uiState.value = _uiState.value.copy(
            editor = transform(_uiState.value.editor).copy(errorMessage = null)
        )
    }

    fun updateTaskDraft(transform: (TaskDraftState) -> TaskDraftState) {
        _uiState.value = _uiState.value.copy(
            taskDraft = transform(_uiState.value.taskDraft).copy(errorMessage = null)
        )
    }

    fun updateActivityDraft(transform: (ActivityDraftState) -> ActivityDraftState) {
        _uiState.value = _uiState.value.copy(
            activityDraft = transform(_uiState.value.activityDraft).copy(errorMessage = null)
        )
    }

    fun addTaskChip(rawTask: String) {
        val trimmed = rawTask.trim().trimEnd(',').trim()
        if (trimmed.isEmpty()) return
        updateEditor { state ->
            if (trimmed in state.tasks) state.copy(taskDraft = "")
            else state.copy(tasks = state.tasks + trimmed, taskDraft = "")
        }
    }

    fun removeTaskChip(task: String) {
        updateEditor { state -> state.copy(tasks = state.tasks - task) }
    }

    fun toggleDay(isoDay: Int) {
        updateEditor { state ->
            val next = if (isoDay in state.selectedDays) state.selectedDays - isoDay else state.selectedDays + isoDay
            state.copy(selectedDays = next, specificDate = null)
        }
    }

    // --- Save Event (with overnight support, point-in-time modes & STRICT gate on weakening) ---
    fun saveEditorBlock() {
        val e = _uiState.value.editor
        val cleanName = e.name.trim().ifEmpty {
            val catName = e.customCategoryId?.let { id ->
                _uiState.value.customCategories.firstOrNull { it.id == id }?.name
            }
            catName ?: e.blockType.displayName
        }
        val isWindow = e.trackingMode == com.focusforge.app.data.local.entity.BlockTrackingMode.WINDOW
        if (isWindow && e.endMinuteOfDay == e.startMinuteOfDay) {
            _uiState.value = _uiState.value.copy(
                editor = e.copy(errorMessage = "Start and end time cannot be identical.")
            )
            return
        }
        val effectiveEndMinute = if (!isWindow && e.endMinuteOfDay == e.startMinuteOfDay) {
            (e.startMinuteOfDay + 1) % 1440
        } else {
            e.endMinuteOfDay
        }
        val activeResolved = _uiState.value.activeBlock
        val activeRunningBlockId = activeResolved?.block?.id
        val isStrictNow = policyStore.policySnapshot.value.activeProfile == BlockingProfile.STRICT
        if (e.editingBlockId != 0L && e.editingBlockId == activeRunningBlockId && isStrictNow && activeResolved != null) {
            val activeType = activeResolved.blockType
            val isWorkBlock = activeType == BlockType.DEEP_WORK || activeType == BlockType.SHALLOW_WORK
            val weakensStrictBounds = e.startMinuteOfDay != activeResolved.block.startMinuteOfDay ||
                e.endMinuteOfDay != activeResolved.block.endMinuteOfDay ||
                e.overrideShieldProfile?.name != activeResolved.block.overrideShieldProfile ||
                e.blockType != activeType
            if (isWorkBlock && weakensStrictBounds) {
                _uiState.value = _uiState.value.copy(
                    editor = e.copy(
                        errorMessage = "You can't change time, shield, or type of a running Strict work block. You can still update its title, focus type, or tasks."
                    )
                )
                return
            }
        }

        val isTemporary = e.selectedDays.isEmpty() && e.specificDate == null
        val effectiveDays = if (e.selectedDays.isEmpty()) setOf(_uiState.value.todayIso) else e.selectedDays
        val specificDate = e.specificDate ?: if (isTemporary) ActivityProgressCalculator.dateKey(System.currentTimeMillis()) else null

        val finalTasks = if (e.taskDraft.trim().isNotEmpty()) {
            (e.tasks + e.taskDraft.trim()).distinct()
        } else {
            e.tasks
        }
        val actIds = buildSet {
            e.activityId?.let { add(it) }
            addAll(e.selectedActivityIds)
        }

        val candidate = TimeBlockEntity(
            id = e.editingBlockId,
            name = cleanName,
            purpose = e.purpose.trim(),
            tasks = finalTasks.joinToString(", "),
            blockType = e.blockType.name,
            focusType = e.focusType.name,
            customCategoryId = e.customCategoryId,
            daysOfWeek = occurrenceEngine.formatDays(effectiveDays),
            specificDate = specificDate,
            startMinuteOfDay = e.startMinuteOfDay,
            endMinuteOfDay = effectiveEndMinute,
            trackingMode = e.trackingMode.name,
            enforcePolicyWhenSkipped = e.enforcePolicyWhenSkipped,
            allowPartialAndSkip = e.allowPartialAndSkip,
            createdAt = if (e.editingBlockId != 0L && e.originalCreatedAt > 0L) e.originalCreatedAt else System.currentTimeMillis(),
            uuid = if (e.editingBlockId != 0L && e.originalUuid.isNotBlank()) e.originalUuid else java.util.UUID.randomUUID().toString(),
            activityId = actIds.firstOrNull(),
            activityIdsCsv = actIds.joinToString(","),
            blockedAppsCsv = e.selectedBlockedApps.joinToString(","),
            focusIntervalMin = e.focusIntervalMin,
            breakIntervalMin = e.breakIntervalMin,
            reminderMinuteOfDay = e.reminderMinuteOfDay,
            reminderSoundMode = e.reminderSoundMode,
            reminderSoundUri = e.reminderSoundUri,
            completionReminderMinuteOfDay = e.completionReminderMinuteOfDay,
            completionReminderSoundMode = e.completionReminderSoundMode,
            completionReminderSoundUri = e.completionReminderSoundUri,
            completionReminderNotificationOnly = e.completionReminderNotificationOnly,
            completionReminderMessage = e.completionReminderMessage.trim(),
            location = e.location.trim(),
            overrideShieldProfile = e.overrideShieldProfile?.name,
            overrideDnsDistraction = e.overrideDnsDistraction,
            overrideDnsAdultExtended = e.overrideDnsAdultExtended,
            overrideTimerAutoSuggest = e.overrideTimerAutoSuggest,
            overrideDndEnabled = e.overrideDndEnabled,
            isEnabled = e.isEnabled,
            updatedAt = System.currentTimeMillis()
        )

        if (!e.allowOverlap) {
            val conflict = occurrenceEngine.findOverlap(candidate, _uiState.value.allBlocks)
            if (conflict != null) {
                val is24h = _uiState.value.is24HourDevice
                val involvesDeep = e.blockType == BlockType.DEEP_WORK || conflict.blockType == BlockType.DEEP_WORK.name
                val msg = if (involvesDeep) {
                    "Overlaps with \"${conflict.name}\" (${formatMinutes(conflict.startMinuteOfDay, is24h)} – ${formatMinutes(conflict.endMinuteOfDay, is24h)}). During Deep Work, focus on tasks without multitasking, or enable 'Allow overlapping time blocks' below."
                } else {
                    "Overlaps with \"${conflict.name}\" (${formatMinutes(conflict.startMinuteOfDay, is24h)} – ${formatMinutes(conflict.endMinuteOfDay, is24h)}). Enable 'Allow overlap' below to save anyway."
                }
                _uiState.value = _uiState.value.copy(
                    editor = e.copy(errorMessage = msg)
                )
                return
            }
        }

        viewModelScope.launch {
            if (e.applySoundToAll) {
                ReminderPopupActivity.saveGlobalSoundPreference(context, e.reminderSoundMode, e.reminderSoundUri, true)
            }
            val savedId = timeBlockRepository.saveBlock(candidate)
            val startReqCode = 5000 + savedId.toInt()
            val compReqCode = 15000 + savedId.toInt()
            val repeatCsv = if (specificDate == null && e.isEnabled) occurrenceEngine.formatDays(effectiveDays) else ""
            if (e.isEnabled && e.reminderMinuteOfDay != null) {
                val remMin = e.reminderMinuteOfDay
                val sessionType = if (e.blockType == BlockType.SHALLOW_WORK) SessionType.SHALLOW else SessionType.DEEP
                scheduleReminderForMinute(
                    kind = if (e.blockType == BlockType.SLEEP) "Bedtime" else "Event",
                    title = cleanName,
                    subtitle = e.purpose,
                    minuteOfDay = remMin,
                    requestCode = startReqCode,
                    selectedDays = effectiveDays,
                    specificDate = specificDate,
                    autoStartTimer = e.autoStartTimerOnReminder,
                    durationMinutes = e.focusIntervalMin ?: candidate.durationMinutes,
                    sessionType = sessionType,
                    soundMode = e.reminderSoundMode,
                    soundUri = e.reminderSoundUri,
                    notificationOnly = e.reminderNotificationOnly,
                    repeatDaysCsv = repeatCsv
                )
            } else {
                reminderScheduler.cancelReminder(startReqCode)
            }
            if (e.isEnabled && e.completionReminderMinuteOfDay != null) {
                val compMin = e.completionReminderMinuteOfDay
                // If an overnight block (like Sleep) ends after midnight, completion alarm fires on the morning after each selected night.
                val completionDays = if (candidate.isOvernight && compMin < e.startMinuteOfDay) {
                    effectiveDays.map { (it % 7) + 1 }.toSet()
                } else {
                    effectiveDays
                }
                val compSpecificDate = if (specificDate != null && candidate.isOvernight && compMin < e.startMinuteOfDay) {
                    DayTimelineAggregator.shiftDateKey(specificDate, 1)
                } else {
                    specificDate
                }
                val compRepeatCsv = if (compSpecificDate == null) occurrenceEngine.formatDays(completionDays) else ""
                val isSleep = e.blockType == BlockType.SLEEP
                val defaultWakeMsg = if (isSleep) {
                    "Good morning! Time to wake up from $cleanName."
                } else {
                    "Time block \"$cleanName\" completed! Check in & wrap up."
                }
                scheduleReminderForMinute(
                    kind = if (isSleep) "Wake-Up Alarm" else "Block Complete",
                    title = cleanName,
                    subtitle = if (isSleep) "Wake-up reminder" else e.purpose.ifBlank { "Time block ending" },
                    minuteOfDay = compMin,
                    requestCode = compReqCode,
                    selectedDays = completionDays,
                    specificDate = compSpecificDate,
                    autoStartTimer = false,
                    durationMinutes = candidate.durationMinutes,
                    sessionType = if (e.blockType == BlockType.SHALLOW_WORK) SessionType.SHALLOW else SessionType.DEEP,
                    soundMode = e.completionReminderSoundMode,
                    soundUri = e.completionReminderSoundUri,
                    notificationOnly = e.completionReminderNotificationOnly,
                    customMessage = e.completionReminderMessage.trim().ifBlank { defaultWakeMsg },
                    isCompletion = true,
                    repeatDaysCsv = compRepeatCsv
                )
            } else {
                reminderScheduler.cancelReminder(compReqCode)
            }
            e.editingDraftId?.let { com.focusforge.app.data.repository.ItemDraftStorage.deleteDraft(context, it) }
            policyBridge.syncWithCurrentTime()
            _uiState.value = _uiState.value.copy(isEditorOpen = false)
        }
    }

    fun deleteEditingBlock() {
        val id = _uiState.value.editor.editingBlockId
        if (id == 0L) {
            closeEditor()
            return
        }
        val activeResolved = _uiState.value.activeBlock
        val activeProfile = policyStore.policySnapshot.value.activeProfile
        val isRunningWorkBlock = activeResolved != null &&
            id == activeResolved.block.id &&
            activeProfile == BlockingProfile.STRICT &&
            (activeResolved.blockType == BlockType.DEEP_WORK || activeResolved.blockType == BlockType.SHALLOW_WORK)
        if (isRunningWorkBlock) {
            _uiState.value = _uiState.value.copy(
                editor = _uiState.value.editor.copy(
                    errorMessage = "You can't delete the currently running Strict work block. Other blocks can be deleted freely."
                )
            )
            return
        }
        viewModelScope.launch {
            reminderScheduler.cancelReminder(5000 + id.toInt())
            reminderScheduler.cancelReminder(15000 + id.toInt())
            timeBlockRepository.deleteBlock(id)
            policyBridge.syncWithCurrentTime()
            _uiState.value = _uiState.value.copy(isEditorOpen = false)
        }
    }

    fun toggleBlockEnabled(block: TimeBlockEntity) {
        val nextEnabled = !block.isEnabled
        viewModelScope.launch {
            if (!nextEnabled) {
                val activeProfile = policyStore.policySnapshot.value.activeProfile
                ruleChangeGate.requestWeakeningWithGate(activeProfile, "Disable ${block.name}") {
                    timeBlockRepository.saveBlock(block.copy(isEnabled = false, updatedAt = System.currentTimeMillis()))
                    policyBridge.syncWithCurrentTime()
                }
            } else {
                val updated = block.copy(isEnabled = true, updatedAt = System.currentTimeMillis())
                if (occurrenceEngine.findOverlap(updated, _uiState.value.allBlocks) != null) return@launch
                timeBlockRepository.saveBlock(updated)
                policyBridge.syncWithCurrentTime()
            }
        }
    }

    // --- Custom Categories ---
    fun setShowCustomCategoryDialog(show: Boolean, editing: CustomBlockCategoryEntity? = null) {
        _uiState.value = _uiState.value.copy(
            showCustomCategoryDialog = show,
            editingCustomCategory = if (show) editing else null
        )
    }

    fun saveCustomCategory(
        editingId: Long = 0L,
        name: String,
        emoji: String,
        shieldProfile: BlockingProfile,
        dnsDistraction: Boolean,
        timerAutoSuggest: Boolean,
        dndEnabled: Boolean
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val entity = CustomBlockCategoryEntity(
                id = editingId,
                name = trimmed,
                emoji = emoji.ifBlank { com.focusforge.app.ui.components.PremiumIconCatalog.toStoredKey("goals") },
                defaultShieldProfile = shieldProfile.name,
                defaultDnsDistraction = dnsDistraction,
                defaultTimerAutoSuggest = timerAutoSuggest,
                defaultDndEnabled = dndEnabled,
                updatedAt = System.currentTimeMillis()
            )
            val id = if (editingId == 0L) {
                customBlockCategoryDao.insert(entity)
            } else {
                customBlockCategoryDao.update(entity)
                editingId
            }
            _uiState.value = _uiState.value.copy(
                showCustomCategoryDialog = false,
                editingCustomCategory = null,
                editor = _uiState.value.editor.copy(customCategoryId = id)
            )
        }
    }

    fun deleteCustomCategory(id: Long) {
        viewModelScope.launch {
            customBlockCategoryDao.softDelete(id)
            _uiState.value = _uiState.value.copy(
                showCustomCategoryDialog = false,
                editingCustomCategory = null,
                editor = _uiState.value.editor.copy(
                    customCategoryId = if (_uiState.value.editor.customCategoryId == id) null else _uiState.value.editor.customCategoryId
                )
            )
        }
    }

    // --- Zero-Friction Task Creation & Completion (NEUTRAL: no gate) ---
    fun saveTaskFromFlow() {
        val t = _uiState.value.taskDraft
        val allObjectives = buildList {
            t.extraObjectives.map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
            t.objective.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
        }.distinct()

        if (allObjectives.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                taskDraft = t.copy(errorMessage = "Enter what you want to get done.")
            )
            return
        }
        viewModelScope.launch {
            if (t.applySoundToAll) {
                ReminderPopupActivity.saveGlobalSoundPreference(context, t.reminderSoundMode, t.reminderSoundUri, true)
            }
            var blockId = t.scheduledBlockId
            var blockDuration = 25
            val actIds = buildSet {
                t.activityId?.let { add(it) }
                addAll(t.selectedActivityIds)
            }
            if (t.scheduleAsTimeBlock && t.blockStartMinute != t.blockEndMinute) {
                val todayIso = _uiState.value.todayIso
                val newBlock = TimeBlockEntity(
                    name = allObjectives.first(),
                    blockType = t.focusType.name,
                    focusType = t.focusType.name,
                    daysOfWeek = todayIso.toString(),
                    specificDate = ActivityProgressCalculator.dateKey(System.currentTimeMillis()),
                    startMinuteOfDay = t.blockStartMinute,
                    endMinuteOfDay = t.blockEndMinute,
                    activityId = actIds.firstOrNull(),
                    activityIdsCsv = actIds.joinToString(","),
                    blockedAppsCsv = t.selectedBlockedApps.joinToString(","),
                    reminderMinuteOfDay = t.reminderMinuteOfDay,
                    reminderSoundMode = t.reminderSoundMode,
                    reminderSoundUri = t.reminderSoundUri
                )
                blockId = timeBlockRepository.saveBlock(newBlock)
                blockDuration = newBlock.durationMinutes
                policyBridge.syncWithCurrentTime()
            }

            val reminderMillis = t.reminderMinuteOfDay?.let { min ->
                computeNextMillisForDateAndMinute(t.dueDate, min)
            }
            allObjectives.forEachIndexed { idx, objTitle ->
                val taskId = taskDao.insertTask(
                    TaskEntity(
                        id = if (idx == 0) t.editingTaskId else 0L,
                        title = objTitle,
                        dueDate = t.dueDate ?: if (t.scheduleAsTimeBlock) ActivityProgressCalculator.dateKey(System.currentTimeMillis()) else null,
                        scheduledBlockId = blockId,
                        scheduledDate = if (blockId != null) ActivityProgressCalculator.dateKey(System.currentTimeMillis()) else null,
                        activityId = actIds.firstOrNull(),
                        activityIdsCsv = actIds.joinToString(","),
                        blockedAppsCsv = t.selectedBlockedApps.joinToString(","),
                        focusType = t.focusType.name,
                        nextSteps = t.nextSteps.trim(),
                        location = t.location.trim(),
                        priority = t.priority.name,
                        groupName = t.groupName.trim(),
                        recurringDaysCsv = occurrenceEngine.formatDays(t.recurringDays),
                        isSomeday = t.isSomeday,
                        labelsCsv = (t.labels + t.labelDraft.split(",").map { it.trim() })
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinct()
                            .joinToString(","),
                        status = if (idx == 0 && t.editingTaskId != 0L) t.originalStatus else TaskStatus.OPEN.name,
                        doneAt = if (idx == 0 && t.editingTaskId != 0L) t.originalDoneAt else null,
                        checkInCount = if (idx == 0 && t.editingTaskId != 0L) t.originalCheckInCount else 0,
                        lastLoggedAt = if (idx == 0 && t.editingTaskId != 0L) t.originalLastLoggedAt else null,
                        createdAt = if (idx == 0 && t.editingTaskId != 0L && t.originalCreatedAt > 0L) t.originalCreatedAt else System.currentTimeMillis(),
                        uuid = if (idx == 0 && t.editingTaskId != 0L && t.originalUuid.isNotBlank()) t.originalUuid else java.util.UUID.randomUUID().toString(),
                        reminderAtMillis = if (idx == 0) reminderMillis else null
                    )
                )
                if (idx == 0 && reminderMillis != null) {
                    reminderScheduler.scheduleReminder(
                        requestCode = 6000 + taskId.toInt(),
                        triggerAtMillis = reminderMillis,
                        kind = "Task",
                        title = objTitle,
                        subtitle = t.nextSteps.ifBlank { "Scheduled task reminder" },
                        autoStartTimer = t.autoStartTimerOnReminder,
                        durationMinutes = blockDuration,
                        sessionType = if (t.focusType == BlockType.SHALLOW_WORK) SessionType.SHALLOW else SessionType.DEEP,
                        soundMode = t.reminderSoundMode,
                        soundUri = t.reminderSoundUri,
                        notificationOnly = t.reminderNotificationOnly
                    )
                }
            }
            t.editingDraftId?.let { com.focusforge.app.data.repository.ItemDraftStorage.deleteDraft(context, it) }
            _uiState.value = _uiState.value.copy(isEditorOpen = false)
        }
    }

    fun onTickTask(task: TaskEntity) {
        val todayKey = ActivityProgressCalculator.dateKey(System.currentTimeMillis())
        val isDoneNow = ActivityProgressCalculator.isTaskDoneOnDate(task, todayKey)
        if (isDoneNow) {
            // Re-open task neutrally
            viewModelScope.launch {
                taskDao.updateTask(
                    task.copy(
                        status = TaskStatus.OPEN.name,
                        doneAt = null,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        } else {
            // Mark done immediately so ticking is never blocked, and open lightweight completion sheet
            viewModelScope.launch {
                val now = System.currentTimeMillis()
                taskDao.updateTask(
                    task.copy(
                        status = TaskStatus.DONE.name,
                        doneAt = now,
                        updatedAt = now
                    )
                )
                _uiState.value = _uiState.value.copy(completingTask = task)
            }
        }
    }

    fun advanceTaskPriority(task: TaskEntity) {
        val next = com.focusforge.app.data.local.entity.TaskPriority.fromStringOrDefault(task.priority).nextPriority()
        viewModelScope.launch {
            taskDao.updateTask(
                task.copy(
                    priority = next.name,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    /**
     * Zero-friction instant Inbox capture (< 1s) directly from the Tasks page.
     */
    fun quickAddInboxTask(
        rawTitle: String,
        groupName: String = "",
        priority: com.focusforge.app.data.local.entity.TaskPriority = com.focusforge.app.data.local.entity.TaskPriority.PLAN
    ) {
        val cleanTitle = rawTitle.trim()
        if (cleanTitle.isEmpty()) return
        val cleanGroup = groupName.trim().let { if (it.equals("Inbox", ignoreCase = true)) "" else it }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            taskDao.insertTask(
                TaskEntity(
                    title = cleanTitle,
                    dueDate = null,
                    groupName = cleanGroup,
                    priority = priority.name,
                    status = TaskStatus.OPEN.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    fun renameTaskGroup(oldGroupName: String, newGroupName: String) {
        val cleanOld = oldGroupName.trim()
        val cleanNew = newGroupName.trim()
        if (cleanOld.isEmpty() || cleanNew.isEmpty() || cleanOld.equals(cleanNew, ignoreCase = true)) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            _uiState.value.allTasks
                .filter { !it.deleted && it.groupName.trim().equals(cleanOld, ignoreCase = true) }
                .forEach { t ->
                    taskDao.updateTask(t.copy(groupName = cleanNew, updatedAt = now))
                }
        }
    }

    fun submitTaskCompletion(
        task: TaskEntity,
        progressNote: String?,
        status: TaskStatus,
        nextAction: String?,
        addFollowUpToInbox: Boolean
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            taskDao.updateTask(
                task.copy(
                    status = status.name,
                    doneAt = if (status == TaskStatus.DONE) now else null,
                    updatedAt = now
                )
            )
            taskDao.insertTaskUpdate(
                TaskUpdateEntity(
                    taskId = task.id,
                    progressNote = progressNote?.trim()?.takeIf { it.isNotEmpty() },
                    status = status.name,
                    nextAction = nextAction?.trim()?.takeIf { it.isNotEmpty() },
                    createdAt = now
                )
            )
            val cleanNext = nextAction?.trim().orEmpty()
            if (addFollowUpToInbox && cleanNext.isNotEmpty()) {
                taskDao.insertTask(
                    TaskEntity(
                        title = cleanNext,
                        dueDate = null,
                        activityId = task.activityId,
                        status = TaskStatus.OPEN.name
                    )
                )
            }
            _uiState.value = _uiState.value.copy(completingTask = null)
        }
    }

    fun skipTaskCompletion() {
        _uiState.value = _uiState.value.copy(completingTask = null)
    }

    // --- Zero-Friction Activity Creation, Logging & Next Goal (NEUTRAL: no gate) ---
    fun saveActivityFromFlow() {
        val a = _uiState.value.activityDraft
        val allNames = buildList {
            a.extraNames.map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
            a.name.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
        }.distinct()
        if (allNames.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                activityDraft = a.copy(errorMessage = "Enter an activity name.")
            )
            return
        }
        viewModelScope.launch {
            if (a.applySoundToAll) {
                ReminderPopupActivity.saveGlobalSoundPreference(context, a.reminderSoundMode, a.reminderSoundUri, true)
            }
            var firstActId = 0L
            var firstDurationMin = 30
            allNames.forEachIndexed { idx, actName ->
                val actId = activityDao.insertActivity(
                    ActivityEntity(
                        id = if (idx == 0) a.editingActivityId else 0L,
                        name = actName,
                        goalType = a.goalType.name,
                        goalValue = when (a.goalType) {
                            ActivityGoalType.NONE -> null
                            ActivityGoalType.AVOID_ZERO -> if (a.goalValue == -1) -1 else 0
                            else -> a.goalValue.coerceAtLeast(1)
                        },
                        focusType = a.focusType.name,
                        blockedAppsCsv = a.selectedBlockedApps.joinToString(","),
                        nextSteps = a.nextSteps.trim(),
                        location = a.location.trim()
                    )
                )
                if (idx == 0) {
                    firstActId = actId
                    if (a.iconKey.isNotBlank()) {
                        com.focusforge.app.ui.components.ItemIconStorage.setActivityIconKey(context, actId, a.iconKey)
                    }
                }
                if (idx == 0 && a.scheduleAsTimeBlock && a.blockStartMinute != a.blockEndMinute && a.selectedDays.isNotEmpty()) {
                    val actBlock = TimeBlockEntity(
                        name = actName,
                        blockType = a.focusType.name,
                        focusType = a.focusType.name,
                        daysOfWeek = occurrenceEngine.formatDays(a.selectedDays),
                        startMinuteOfDay = a.blockStartMinute,
                        endMinuteOfDay = a.blockEndMinute,
                        activityId = actId,
                        activityIdsCsv = actId.toString(),
                        blockedAppsCsv = a.selectedBlockedApps.joinToString(","),
                        reminderMinuteOfDay = a.reminderMinuteOfDay,
                        reminderSoundMode = a.reminderSoundMode,
                        reminderSoundUri = a.reminderSoundUri
                    )
                    timeBlockRepository.saveBlock(actBlock)
                    firstDurationMin = actBlock.durationMinutes
                    policyBridge.syncWithCurrentTime()
                }
            }
            a.reminderMinuteOfDay?.let { remMin ->
                scheduleReminderForMinute(
                    kind = "Activity",
                    title = allNames.first(),
                    subtitle = a.nextSteps.ifBlank { "Time for your activity" },
                    minuteOfDay = remMin,
                    requestCode = 7000 + firstActId.toInt(),
                    selectedDays = if (a.scheduleAsTimeBlock) a.selectedDays else emptySet(),
                    autoStartTimer = a.autoStartTimerOnReminder,
                    durationMinutes = firstDurationMin,
                    sessionType = if (a.focusType == BlockType.SHALLOW_WORK) SessionType.SHALLOW else SessionType.DEEP,
                    soundMode = a.reminderSoundMode,
                    soundUri = a.reminderSoundUri,
                    notificationOnly = a.reminderNotificationOnly
                )
            }
            a.editingDraftId?.let { com.focusforge.app.data.repository.ItemDraftStorage.deleteDraft(context, it) }
            _uiState.value = _uiState.value.copy(isEditorOpen = false)
            if (a.goalType == ActivityGoalType.AVOID_ZERO) {
                android.widget.Toast.makeText(
                    context,
                    "Saved privately. Double-tap the Activities tab or banner to open Private Vault.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun logActivityQuick(activity: ActivityEntity, optionalMinutes: Int? = null, optionalCount: Int = 1) {
        val isMinutes = activity.goalType.startsWith("MINUTES_")
        val resolvedMinutes = optionalMinutes ?: if (isMinutes) 15 else null
        val resolvedCount = if (isMinutes) 1 else optionalCount.coerceIn(1, 1_000_000)
        viewModelScope.launch {
            activityDao.insertLog(
                ActivityLogEntity(
                    activityId = activity.id,
                    date = ActivityProgressCalculator.dateKey(System.currentTimeMillis()),
                    minutes = resolvedMinutes,
                    count = resolvedCount,
                    source = ActivityLogSource.QUICK_TAP.name
                )
            )
            com.focusforge.app.widget.KoorVaalWidgetUpdater.refreshAll(context)
        }
    }

    fun undoLastActivityLogToday(
        activity: ActivityEntity,
        isResisted: Boolean = false,
        exactSource: ActivityLogSource? = null
    ) {
        val todayKey = ActivityProgressCalculator.dateKey(System.currentTimeMillis())
        viewModelScope.launch {
            val todayLogs = activityDao.getLogsForActivityOnDate(activity.id, todayKey).filter { log ->
                when {
                    exactSource != null -> log.source == exactSource.name
                    isResisted -> log.source == ActivityLogSource.RESISTED.name
                    else -> log.source != ActivityLogSource.RESISTED.name &&
                        log.source != ActivityLogSource.CLEAN_DAY.name
                }
            }
            val latest = todayLogs.firstOrNull()
            if (latest != null) {
                activityDao.softDeleteLog(latest.id)
                com.focusforge.app.widget.KoorVaalWidgetUpdater.refreshAll(context)
            }
        }
    }

    fun setTodayActivityTotal(activity: ActivityEntity, targetTotal: Int) {
        val todayKey = ActivityProgressCalculator.dateKey(System.currentTimeMillis())
        val isMinutes = activity.goalType.startsWith("MINUTES_")
        val clamped = if (isMinutes) targetTotal.coerceIn(0, 10080) else targetTotal.coerceIn(0, 1_000_000)
        viewModelScope.launch {
            val todayLogs = activityDao.getLogsForActivityOnDate(activity.id, todayKey)
                .filter { it.source != ActivityLogSource.RESISTED.name }
            val now = System.currentTimeMillis()
            todayLogs.forEach { activityDao.softDeleteLog(it.id, now) }
            if (clamped > 0) {
                if (isMinutes) {
                    activityDao.insertLog(
                        ActivityLogEntity(
                            activityId = activity.id,
                            date = todayKey,
                            minutes = clamped,
                            count = 1,
                            source = ActivityLogSource.QUICK_TAP.name,
                            createdAt = now
                        )
                    )
                } else {
                    activityDao.insertLog(
                        ActivityLogEntity(
                            activityId = activity.id,
                            date = todayKey,
                            minutes = null,
                            count = clamped,
                            source = ActivityLogSource.QUICK_TAP.name,
                            createdAt = now
                        )
                    )
                }
            }
            com.focusforge.app.widget.KoorVaalWidgetUpdater.refreshAll(context)
        }
    }

    fun setBlockStatusForToday(block: TimeBlockEntity, attendance: BlockAttendance) {
        val todayKey = ActivityProgressCalculator.dateKey(System.currentTimeMillis())
        viewModelScope.launch {
            policyBridge.setBlockAttendanceForDate(block, todayKey, attendance)
        }
    }

    fun setBlockStatusForDate(block: TimeBlockEntity, dateKey: String, attendance: BlockAttendance) {
        viewModelScope.launch {
            policyBridge.setBlockAttendanceForDate(block, dateKey, attendance)
        }
    }

    fun logOneTapStart(
        block: TimeBlockEntity,
        dateKey: String = ActivityProgressCalculator.dateKey(System.currentTimeMillis()),
        minuteOfDayOverride: Int? = null
    ) {
        viewModelScope.launch {
            val actualMs = minuteOfDayOverride?.let { dateKeyAndMinuteToEpoch(dateKey, it) }
                ?: System.currentTimeMillis()
            policyBridge.logOneTapStart(block, dateKey, actualMs)
        }
    }

    fun logOneTapDone(
        block: TimeBlockEntity,
        dateKey: String = ActivityProgressCalculator.dateKey(System.currentTimeMillis()),
        minuteOfDayOverride: Int? = null
    ) {
        viewModelScope.launch {
            val actualMs = minuteOfDayOverride?.let { dateKeyAndMinuteToEpoch(dateKey, it) }
                ?: System.currentTimeMillis()
            policyBridge.logOneTapDone(block, dateKey, actualMs)
        }
    }

    fun logBlockFinishedAt(
        block: TimeBlockEntity,
        dateKey: String = ActivityProgressCalculator.dateKey(System.currentTimeMillis()),
        minuteOfDayOverride: Int? = null
    ) {
        viewModelScope.launch {
            val finishedMs = minuteOfDayOverride?.let { dateKeyAndMinuteToEpoch(dateKey, it) }
                ?: System.currentTimeMillis()
            policyBridge.logBlockFinishedAt(block, dateKey, finishedMs)
        }
    }

    private fun dateKeyAndMinuteToEpoch(dateKey: String, minuteOfDay: Int): Long {
        val parts = dateKey.split("-")
        val cal = Calendar.getInstance()
        if (parts.size == 3) {
            cal.set(Calendar.YEAR, parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR))
            cal.set(Calendar.MONTH, (parts[1].toIntOrNull() ?: 1) - 1)
            cal.set(Calendar.DAY_OF_MONTH, parts[2].toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH))
        }
        cal.set(Calendar.HOUR_OF_DAY, (minuteOfDay.coerceIn(0, 1439)) / 60)
        cal.set(Calendar.MINUTE, (minuteOfDay.coerceIn(0, 1439)) % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun logTaskStep(task: TaskEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val nextStatus = if (task.status == TaskStatus.OPEN.name) TaskStatus.IN_PROGRESS.name else task.status
            taskDao.updateTask(
                task.copy(
                    status = nextStatus,
                    checkInCount = task.checkInCount + 1,
                    lastLoggedAt = now,
                    updatedAt = now
                )
            )
            taskDao.insertTaskUpdate(
                TaskUpdateEntity(
                    taskId = task.id,
                    progressNote = "1-tap progress step",
                    status = nextStatus,
                    createdAt = now
                )
            )
            com.focusforge.app.widget.KoorVaalWidgetUpdater.refreshAll(context)
        }
    }

    fun startTimerForTask(task: TaskEntity) {
        val ft = BlockType.fromStringOrDefault(task.focusType)
        val sessionType = if (ft == BlockType.SHALLOW_WORK) SessionType.SHALLOW else SessionType.DEEP
        TimerService.startTimer(
            context = context,
            subject = task.title,
            topic = task.nextSteps.ifBlank { task.groupName },
            durationSeconds = 25 * 60,
            sessionType = sessionType
        )
    }

    fun logActivityResisted(activity: ActivityEntity) {
        viewModelScope.launch {
            activityDao.insertLog(
                ActivityLogEntity(
                    activityId = activity.id,
                    date = ActivityProgressCalculator.dateKey(System.currentTimeMillis()),
                    minutes = null,
                    source = ActivityLogSource.RESISTED.name
                )
            )
        }
    }

    fun logActivityCleanDay(activity: ActivityEntity) {
        viewModelScope.launch {
            activityDao.insertLog(
                ActivityLogEntity(
                    activityId = activity.id,
                    date = ActivityProgressCalculator.dateKey(System.currentTimeMillis()),
                    minutes = null,
                    source = ActivityLogSource.CLEAN_DAY.name
                )
            )
            com.focusforge.app.widget.KoorVaalWidgetUpdater.refreshAll(context)
        }
    }

    fun saveCurrentAsDraft() {
        val state = _uiState.value
        val draft = when (state.createKind) {
            CreateItemKind.TASK -> {
                val t = state.taskDraft
                val payload = org.json.JSONObject().apply {
                    put("objective", t.objective)
                    put("dueDate", t.dueDate ?: "")
                    put("priority", t.priority.name)
                    put("groupName", t.groupName)
                    put("nextSteps", t.nextSteps)
                    put("location", t.location)
                    put("focusType", t.focusType.name)
                }
                com.focusforge.app.data.repository.ItemDraftStorage.saveDraft(
                    context = context,
                    kind = CreateItemKind.TASK.name,
                    title = t.objective.trim().ifBlank { "Task Draft" },
                    subtitle = listOfNotNull(
                        t.priority.shortLabel,
                        t.groupName.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    payload = payload,
                    existingDraftId = t.editingDraftId
                )
            }
            CreateItemKind.EVENT -> {
                val e = state.editor
                val payload = org.json.JSONObject().apply {
                    put("name", e.name)
                    put("purpose", e.purpose)
                    put("location", e.location)
                    put("blockType", e.blockType.name)
                    put("trackingMode", e.trackingMode.name)
                    put("startMinute", e.startMinuteOfDay)
                    put("endMinute", e.endMinuteOfDay)
                    put("days", e.selectedDays.joinToString(","))
                    put("enforcePolicyWhenSkipped", e.enforcePolicyWhenSkipped)
                    put("allowPartialAndSkip", e.allowPartialAndSkip)
                }
                com.focusforge.app.data.repository.ItemDraftStorage.saveDraft(
                    context = context,
                    kind = CreateItemKind.EVENT.name,
                    title = e.name.trim().ifBlank { "Time Block Draft" },
                    subtitle = "${formatMinutes(e.startMinuteOfDay, state.is24HourDevice)} • ${e.trackingMode.label}",
                    payload = payload,
                    existingDraftId = e.editingDraftId
                )
            }
            CreateItemKind.ACTIVITY -> {
                val a = state.activityDraft
                val payload = org.json.JSONObject().apply {
                    put("name", a.name)
                    put("goalType", a.goalType.name)
                    put("goalValue", a.goalValue)
                    put("location", a.location)
                    put("nextSteps", a.nextSteps)
                    put("focusType", a.focusType.name)
                }
                com.focusforge.app.data.repository.ItemDraftStorage.saveDraft(
                    context = context,
                    kind = CreateItemKind.ACTIVITY.name,
                    title = a.name.trim().ifBlank { "Activity Draft" },
                    subtitle = "${a.goalType.name} (${a.goalValue})",
                    payload = payload,
                    existingDraftId = a.editingDraftId
                )
            }
        }
        android.widget.Toast.makeText(context, "Saved draft: ${draft.title}", android.widget.Toast.LENGTH_SHORT).show()
        closeEditor()
    }

    fun resumeDraft(draft: com.focusforge.app.data.repository.SavedItemDraft) {
        val obj = try {
            org.json.JSONObject(draft.payloadJson)
        } catch (_: Exception) {
            org.json.JSONObject()
        }
        when (draft.kind) {
            CreateItemKind.TASK.name -> {
                val pri = com.focusforge.app.data.local.entity.TaskPriority.fromStringOrDefault(obj.optString("priority"))
                val ft = BlockType.fromStringOrDefault(obj.optString("focusType", BlockType.DEEP_WORK.name))
                _uiState.value = _uiState.value.copy(
                    createKind = CreateItemKind.TASK,
                    taskDraft = TaskDraftState(
                        objective = obj.optString("objective", ""),
                        dueDate = obj.optString("dueDate", "").takeIf { it.isNotBlank() },
                        priority = pri,
                        groupName = obj.optString("groupName", ""),
                        nextSteps = obj.optString("nextSteps", ""),
                        location = obj.optString("location", ""),
                        focusType = ft,
                        editingDraftId = draft.id
                    )
                )
            }
            CreateItemKind.EVENT.name -> {
                val bt = BlockType.fromStringOrDefault(obj.optString("blockType", BlockType.DEEP_WORK.name))
                val tm = com.focusforge.app.data.local.entity.BlockTrackingMode.entries
                    .firstOrNull { it.name == obj.optString("trackingMode") }
                    ?: com.focusforge.app.data.local.entity.BlockTrackingMode.WINDOW
                val parsedDays = obj.optString("days", "1,2,3,4,5").split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .toSet()
                _uiState.value = _uiState.value.copy(
                    createKind = CreateItemKind.EVENT,
                    editor = BlockEditorState(
                        name = obj.optString("name", ""),
                        purpose = obj.optString("purpose", ""),
                        location = obj.optString("location", ""),
                        blockType = bt,
                        focusType = bt,
                        trackingMode = tm,
                        startMinuteOfDay = obj.optInt("startMinute", 9 * 60),
                        endMinuteOfDay = obj.optInt("endMinute", 11 * 60),
                        selectedDays = parsedDays,
                        enforcePolicyWhenSkipped = obj.optBoolean("enforcePolicyWhenSkipped", false),
                        allowPartialAndSkip = obj.optBoolean("allowPartialAndSkip", false),
                        editingDraftId = draft.id
                    )
                )
            }
            CreateItemKind.ACTIVITY.name -> {
                val gt = ActivityGoalType.entries.firstOrNull { it.name == obj.optString("goalType") }
                    ?: ActivityGoalType.TIMES_PER_WEEK
                val ft = BlockType.fromStringOrDefault(obj.optString("focusType", BlockType.DEEP_WORK.name))
                _uiState.value = _uiState.value.copy(
                    createKind = CreateItemKind.ACTIVITY,
                    activityDraft = ActivityDraftState(
                        name = obj.optString("name", ""),
                        goalType = gt,
                        goalValue = obj.optInt("goalValue", 3),
                        location = obj.optString("location", ""),
                        nextSteps = obj.optString("nextSteps", ""),
                        focusType = ft,
                        editingDraftId = draft.id
                    )
                )
            }
        }
    }

    fun deleteDraft(draftId: String) {
        com.focusforge.app.data.repository.ItemDraftStorage.deleteDraft(context, draftId)
    }

    fun chooseNextGoal(activity: ActivityEntity, weekStart: String, nextGoal: Int) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val safeGoal = nextGoal.coerceAtLeast(1)
            activityDao.updateActivity(activity.copy(goalValue = safeGoal, updatedAt = now))
            val existing = activityDao.getGoalHistory(activity.id, weekStart)
            activityDao.upsertGoalHistory(
                (existing ?: ActivityGoalHistoryEntity(
                    activityId = activity.id,
                    weekStart = weekStart,
                    goalValue = activity.goalValue ?: safeGoal
                )).copy(nextGoalValue = safeGoal, dismissedAt = now, updatedAt = now)
            )
        }
    }

    fun dismissNextGoal(activity: ActivityEntity, weekStart: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = activityDao.getGoalHistory(activity.id, weekStart)
            activityDao.upsertGoalHistory(
                (existing ?: ActivityGoalHistoryEntity(
                    activityId = activity.id,
                    weekStart = weekStart,
                    goalValue = activity.goalValue ?: 1
                )).copy(dismissedAt = now, updatedAt = now)
            )
        }
    }

    // --- Event Attendance & Sleep Completion ---
    fun submitAttendance(prompt: PendingAttendancePrompt, attendance: BlockAttendance, workNote: String = "") {
        viewModelScope.launch {
            policyBridge.submitAttendance(prompt.runId, prompt.block, attendance, workNote)
        }
    }

    fun dismissAttendance() {
        policyBridge.dismissAttendancePrompt()
    }

    fun submitSleepLog(
        prompt: PendingSleepPrompt,
        completedAsScheduled: Boolean,
        asleepMinuteOfDay: Int,
        awakeMinuteOfDay: Int,
        qualityRating: Int = 4,
        qualityNote: String = ""
    ) {
        viewModelScope.launch {
            policyBridge.submitSleepLog(
                prompt.runId,
                completedAsScheduled,
                asleepMinuteOfDay,
                awakeMinuteOfDay,
                qualityRating,
                qualityNote
            )
        }
    }

    fun dismissSleepPrompt() {
        policyBridge.dismissSleepPrompt()
    }

    fun startTimerForBlock(block: TimeBlockEntity) {
        val type = BlockType.fromStringOrDefault(block.blockType)
        val sessionType = if (type == BlockType.SHALLOW_WORK) SessionType.SHALLOW else SessionType.DEEP
        val remainingSec = remainingSecondsForBlockNow(block)
        val pomoFocusMin = block.focusIntervalMin
        val pomoBreakMin = block.breakIntervalMin ?: 0
        val targetSeconds = if (pomoFocusMin != null && pomoFocusMin > 0) {
            (pomoFocusMin * 60).coerceAtMost(remainingSec)
        } else {
            remainingSec
        }
        val cycles = if (pomoFocusMin != null && pomoFocusMin > 0 && pomoBreakMin > 0) {
            ((remainingSec + pomoBreakMin * 60) / ((pomoFocusMin + pomoBreakMin) * 60)).coerceIn(1, 12)
        } else 1
        TimerService.startTimer(
            context = context,
            subject = block.name,
            topic = block.purpose,
            durationSeconds = targetSeconds,
            sessionType = sessionType,
            pomodoroBreakSeconds = pomoBreakMin * 60,
            pomodoroFocusSessions = cycles,
            pomodoroBreaksCount = (cycles - 1).coerceAtLeast(0)
        )
    }

    private fun remainingSecondsForBlockNow(block: TimeBlockEntity): Int {
        val cal = Calendar.getInstance()
        val nowSecOfDay = cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 +
            cal.get(Calendar.SECOND)
        val startSec = block.startMinuteOfDay * 60
        val endSec = block.endMinuteOfDay * 60
        val remaining = if (endSec > startSec) {
            if (nowSecOfDay in startSec until endSec) endSec - nowSecOfDay else block.durationMinutes * 60
        } else {
            // Overnight block
            if (nowSecOfDay >= startSec) {
                (86400 - nowSecOfDay) + endSec
            } else if (nowSecOfDay < endSec) {
                endSec - nowSecOfDay
            } else {
                block.durationMinutes * 60
            }
        }
        return remaining.coerceIn(60, block.durationMinutes * 60)
    }

    fun confirmPendingWeakening() = ruleChangeGate.confirmPendingWeakening()
    fun cancelPendingWeakening() = ruleChangeGate.cancelPendingWeakening()

    fun openEditTaskEditor(task: TaskEntity) {
        val ft = BlockType.fromStringOrDefault(task.focusType)
        val prio = com.focusforge.app.data.local.entity.TaskPriority.fromStringOrDefault(task.priority)
        val actIds = task.activityIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()
        val appPkgs = task.blockedAppsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        _uiState.value = _uiState.value.copy(
            isEditorOpen = true,
            openedFromQuickAdd = false,
            createKind = CreateItemKind.TASK,
            taskDraft = TaskDraftState(
                editingTaskId = task.id,
                objective = task.title,
                dueDate = task.dueDate,
                scheduledBlockId = task.scheduledBlockId,
                activityId = task.activityId,
                selectedActivityIds = actIds,
                selectedBlockedApps = appPkgs,
                focusType = ft,
                nextSteps = task.nextSteps,
                location = task.location,
                priority = prio,
                groupName = task.groupName,
                recurringDays = task.parsedRecurringDays(),
                isSomeday = task.isSomeday,
                labels = task.parsedLabels(),
                originalStatus = task.status,
                originalCreatedAt = task.createdAt,
                originalDoneAt = task.doneAt,
                originalCheckInCount = task.checkInCount,
                originalLastLoggedAt = task.lastLoggedAt,
                originalUuid = task.uuid
            )
        )
    }

    fun deleteTask(task: TaskEntity, keepStatus: Boolean = true) {
        viewModelScope.launch {
            if (!keepStatus) {
                taskDao.updateTask(
                    task.copy(
                        status = TaskStatus.OPEN.name,
                        deleted = true,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else {
                taskDao.softDeleteTask(task.id)
            }
        }
    }

    fun openEditActivityEditor(activity: ActivityEntity) {
        val ft = BlockType.fromStringOrDefault(activity.focusType)
        val gt = ActivityGoalType.entries.firstOrNull { it.name == activity.goalType } ?: ActivityGoalType.TIMES_PER_WEEK
        val appPkgs = activity.blockedAppsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        _uiState.value = _uiState.value.copy(
            isEditorOpen = true,
            openedFromQuickAdd = false,
            createKind = CreateItemKind.ACTIVITY,
            activityDraft = ActivityDraftState(
                editingActivityId = activity.id,
                name = activity.name,
                goalType = gt,
                goalValue = activity.goalValue ?: 3,
                focusType = ft,
                iconKey = com.focusforge.app.ui.components.ItemIconStorage.getActivityIconKey(context, activity.id).orEmpty(),
                selectedBlockedApps = appPkgs,
                nextSteps = activity.nextSteps,
                location = activity.location
            )
        )
    }

    fun deleteActivity(activity: ActivityEntity, keepStatus: Boolean = true) {
        viewModelScope.launch {
            activityDao.updateActivity(
                activity.copy(
                    archived = true,
                    deleted = !keepStatus,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun blocksForDay(isoDay: Int, targetDateKey: String? = null): List<TimeBlockEntity> {
        return occurrenceEngine.blocksForDay(_uiState.value.allBlocks, isoDay, targetDateKey)
    }

    fun segmentsForDay(isoDay: Int, targetDateKey: String? = null): List<DayBlockSegment> {
        return occurrenceEngine.segmentsForDay(_uiState.value.allBlocks, isoDay, targetDateKey)
    }

    private fun computeNextMillisForDateAndMinute(dateKey: String?, minuteOfDay: Int): Long {
        if (dateKey.isNullOrBlank()) return computeNextMillisForMinute(minuteOfDay)
        val parts = dateKey.split("-")
        if (parts.size != 3) return computeNextMillisForMinute(minuteOfDay)
        val cal = Calendar.getInstance().apply {
            set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt(), minuteOfDay / 60, minuteOfDay % 60, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun tasksForBlock(blockId: Long): List<TaskEntity> {
        return _uiState.value.allTasks.filter { it.scheduledBlockId == blockId && !it.deleted }
    }

    private fun scheduleReminderForMinute(
        kind: String,
        title: String,
        subtitle: String,
        minuteOfDay: Int,
        requestCode: Int,
        selectedDays: Set<Int> = emptySet(),
        specificDate: String? = null,
        autoStartTimer: Boolean = false,
        durationMinutes: Int = 25,
        sessionType: SessionType = SessionType.DEEP,
        soundMode: String = "DEFAULT",
        soundUri: String? = null,
        notificationOnly: Boolean = false,
        customMessage: String = "",
        isCompletion: Boolean = false,
        repeatDaysCsv: String = ""
    ) {
        val triggerAt = if (!specificDate.isNullOrBlank()) {
            computeNextMillisForDateAndMinute(specificDate, minuteOfDay)
        } else {
            computeNextMillisForDaysAndMinute(selectedDays, minuteOfDay)
        }
        reminderScheduler.scheduleReminder(
            requestCode = requestCode,
            triggerAtMillis = triggerAt,
            kind = kind,
            title = title,
            subtitle = subtitle,
            autoStartTimer = autoStartTimer,
            durationMinutes = durationMinutes,
            sessionType = sessionType,
            soundMode = soundMode,
            soundUri = soundUri,
            notificationOnly = notificationOnly,
            customMessage = customMessage,
            isCompletion = isCompletion,
            repeatDaysCsv = repeatDaysCsv,
            minuteOfDay = minuteOfDay
        )
    }

    private fun computeNextMillisForMinute(minuteOfDay: Int): Long {
        return computeNextMillisForDaysAndMinute(emptySet(), minuteOfDay)
    }

    private fun computeNextMillisForDaysAndMinute(selectedDays: Set<Int>, minuteOfDay: Int): Long {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
            set(Calendar.MINUTE, minuteOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (selectedDays.isEmpty()) {
            if (cal.timeInMillis <= now) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return cal.timeInMillis
        }
        for (offset in 0..7) {
            val checkCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val iso = OccurrenceEngine.calendarDayToIso(checkCal.get(Calendar.DAY_OF_WEEK))
            if (iso in selectedDays && checkCal.timeInMillis > now) {
                return checkCal.timeInMillis
            }
        }
        return cal.timeInMillis + 24 * 60 * 60_000L
    }

    private data class ScheduleDataBundle(
        val blocks: List<TimeBlockEntity>,
        val categories: List<CustomBlockCategoryEntity>,
        val tasks: List<TaskEntity>,
        val active: ResolvedBlock?
    )

    companion object {
        fun formatMinutes(minuteOfDay: Int, is24Hour: Boolean = false): String {
            val clamped = minuteOfDay.coerceIn(0, 1439)
            val h24 = clamped / 60
            val m = clamped % 60
            if (is24Hour) {
                return "%02d:%02d".format(h24, m)
            }
            val amPm = if (h24 < 12) "AM" else "PM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            return "%d:%02d %s".format(h12, m, amPm)
        }

        fun isoDayShortName(isoDay: Int): String = when (isoDay) {
            1 -> "Mon"
            2 -> "Tue"
            3 -> "Wed"
            4 -> "Thu"
            5 -> "Fri"
            6 -> "Sat"
            7 -> "Sun"
            else -> ""
        }
    }
}
