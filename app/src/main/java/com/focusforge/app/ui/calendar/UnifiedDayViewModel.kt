package com.focusforge.app.ui.calendar

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusforge.app.data.local.dao.ActivityDao
import com.focusforge.app.data.local.dao.BlockRunDao
import com.focusforge.app.data.local.dao.CustomBlockCategoryDao
import com.focusforge.app.data.local.dao.SessionDao
import com.focusforge.app.data.local.dao.TaskDao
import com.focusforge.app.data.local.entity.ActivityEntity
import com.focusforge.app.data.local.entity.ActivityLogEntity
import com.focusforge.app.data.local.entity.ActivityLogSource
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.BlockRunEntity
import com.focusforge.app.data.local.entity.CustomBlockCategoryEntity
import com.focusforge.app.data.local.entity.SessionEntity
import com.focusforge.app.data.local.entity.SleepLogEntity
import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TaskStatus
import com.focusforge.app.data.local.entity.TaskUpdateEntity
import com.focusforge.app.data.local.entity.TimeBlockEntity
import com.focusforge.app.data.model.SessionType
import com.focusforge.app.data.repository.DailyNotesStorage
import com.focusforge.app.data.repository.TimeBlockRepository
import com.focusforge.app.service.TimerService
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.scheduling.BlockType
import com.focusforge.app.scheduling.DayTimelineAggregator
import com.focusforge.app.scheduling.DayTimelineSnapshot
import com.focusforge.app.scheduling.OccurrenceEngine
import com.focusforge.app.scheduling.PolicyBridge
import com.focusforge.app.scheduling.SkippedBlockStorage
import com.focusforge.app.scheduling.StreakCalculator
import com.focusforge.app.scheduling.TimelineFilter
import com.focusforge.app.scheduling.WeekRibbonDay
import com.focusforge.app.widget.KoorVaalWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class UnifiedDayUiState(
    val selectedDateKey: String = "",
    val todayDateKey: String = "",
    val weekRibbon: List<WeekRibbonDay> = emptyList(),
    val activeFilter: TimelineFilter = TimelineFilter.ALL,
    val is24HourDevice: Boolean = false,
    val snapshot: DayTimelineSnapshot = DayTimelineSnapshot()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class UnifiedDayViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timeBlockRepository: TimeBlockRepository,
    private val customBlockCategoryDao: CustomBlockCategoryDao,
    private val blockRunDao: BlockRunDao,
    private val sessionDao: SessionDao,
    private val taskDao: TaskDao,
    private val activityDao: ActivityDao,
    private val occurrenceEngine: OccurrenceEngine,
    private val policyBridge: PolicyBridge
) : ViewModel() {

    private val initialTodayKey = ActivityProgressCalculator.dateKey(System.currentTimeMillis())
    private val _selectedDateKey = MutableStateFlow(initialTodayKey)
    private val _weekAnchorDateKey = MutableStateFlow(initialTodayKey)
    private val _activeFilter = MutableStateFlow(TimelineFilter.ALL)
    private val _nowTickMillis = MutableStateFlow(System.currentTimeMillis())
    private val _localRefreshTrigger = MutableStateFlow(0)

    private val dayDataFlow: Flow<DayScopedSources> = _selectedDateKey.flatMapLatest { dateKey ->
        val (dayStart, dayEnd) = DayTimelineAggregator.dayBoundsMillis(dateKey)
        combine(
            blockRunDao.getRunsInDateRange(dateKey, dateKey),
            blockRunDao.getSleepLogsInDateRange(dateKey, dateKey),
            sessionDao.getSessionsForDay(dayStart, dayEnd)
        ) { runs, sleepLogs, sessions ->
            DayScopedSources(dateKey, runs, sleepLogs, sessions)
        }
    }

    private val staticDbFlow: Flow<GlobalDbSources> = combine(
        timeBlockRepository.getAllBlocks(),
        customBlockCategoryDao.getAllCategories(),
        taskDao.getAllTasks(),
        activityDao.getActiveActivities(),
        activityDao.getAllLogs()
    ) { blocks, categories, tasks, activities, logs ->
        GlobalDbSources(blocks, categories, tasks, activities, logs)
    }

    private val streakAndSessionsFlow: Flow<Pair<Int, List<SessionEntity>>> = combine(
        blockRunDao.getAllRuns(),
        timeBlockRepository.getAllBlocks(),
        activityDao.getAllLogs(),
        sessionDao.getAllSessions()
    ) { allRuns, allBlocks, allLogs, allSessions ->
        val deepIds = allBlocks
            .filter { !it.deleted && BlockType.fromStringOrDefault(it.blockType) == BlockType.DEEP_WORK }
            .mapTo(HashSet()) { it.id }
        val logDates = allLogs
            .filter { (it.minutes ?: 0) >= 15 }
            .mapTo(HashSet()) { it.date }
        val streak = StreakCalculator.calculate(
            runs = allRuns,
            deepWorkBlockIds = deepIds,
            activityLogDates = logDates
        ).currentStreakDays
        streak to allSessions
    }

    val uiState: StateFlow<UnifiedDayUiState> = combine(
        dayDataFlow,
        staticDbFlow,
        streakAndSessionsFlow,
        combine(DailyNotesStorage.revision, SkippedBlockStorage.revision) { n, s -> n + s },
        combine(_weekAnchorDateKey, _activeFilter, _nowTickMillis, _localRefreshTrigger) { anchor, filter, nowMs, refresh ->
            UiControls(anchor, filter, nowMs, refresh)
        }
    ) { dayScoped, globalDb, (streakDays, allSessions), _, controls ->
        val nowMillis = controls.nowMillis
        val todayKey = ActivityProgressCalculator.dateKey(nowMillis)
        val dateKey = dayScoped.dateKey
        val is24Hour = DateFormat.is24HourFormat(context)

        val isoDay = DayTimelineAggregator.isoDayFromDateKey(dateKey)
        val blocksOnDate = occurrenceEngine.blocksForDay(globalDb.blocks, isoDay, dateKey)
        val skipReasons = buildMap {
            blocksOnDate.forEach { b ->
                if (SkippedBlockStorage.isSkippedOnDate(context, b.id, dateKey)) {
                    put(b.id, SkippedBlockStorage.getSkipReason(context, b.id, dateKey) ?: "Skipped")
                }
            }
        }
        val startedIds = buildSet {
            blocksOnDate.forEach { b ->
                if (SkippedBlockStorage.isBlockStartedOnDate(context, b.id, dateKey)) {
                    add(b.id)
                }
            }
        }
        val wholeDaySkipped = SkippedBlockStorage.isDaySkipped(context, dateKey)
        val notesOnDate = DailyNotesStorage.loadAll(context).filter { it.dateKey == dateKey }

        val snapshot = DayTimelineAggregator.build(
            selectedDateKey = dateKey,
            todayDateKey = todayKey,
            nowMillis = nowMillis,
            allBlocks = globalDb.blocks,
            customCategories = globalDb.categories,
            runsOnDate = dayScoped.runs,
            sleepLogsOnDate = dayScoped.sleepLogs,
            sessionsOnDate = dayScoped.sessions,
            allTasks = globalDb.tasks,
            activeActivities = globalDb.activities,
            allActivityLogs = globalDb.activityLogs,
            notesOnDate = notesOnDate,
            skipReasonsByBlockId = skipReasons,
            startedBlockIdsOnDate = startedIds,
            isWholeDaySkipped = wholeDaySkipped,
            streakDays = streakDays,
            activeFilter = controls.filter,
            is24Hour = is24Hour,
            occurrenceEngine = occurrenceEngine
        )

        val ribbon = DayTimelineAggregator.buildWeekRibbon(
            anchorDateKey = controls.anchorDateKey,
            selectedDateKey = dateKey,
            todayDateKey = todayKey,
            allBlocks = globalDb.blocks,
            allSessions = allSessions,
            occurrenceEngine = occurrenceEngine
        )

        UnifiedDayUiState(
            selectedDateKey = dateKey,
            todayDateKey = todayKey,
            weekRibbon = ribbon,
            activeFilter = controls.filter,
            is24HourDevice = is24Hour,
            snapshot = snapshot
        )
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UnifiedDayUiState(
                selectedDateKey = initialTodayKey,
                todayDateKey = initialTodayKey,
                is24HourDevice = DateFormat.is24HourFormat(context)
            )
        )

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
        _weekAnchorDateKey.value = dateKey
        _nowTickMillis.value = System.currentTimeMillis()
    }

    fun jumpToToday() {
        val today = ActivityProgressCalculator.dateKey(System.currentTimeMillis())
        _selectedDateKey.value = today
        _weekAnchorDateKey.value = today
        _nowTickMillis.value = System.currentTimeMillis()
    }

    fun shiftWeek(weeksDelta: Int) {
        val shiftedAnchor = DayTimelineAggregator.shiftDateKey(_weekAnchorDateKey.value, weeksDelta * 7)
        _weekAnchorDateKey.value = shiftedAnchor
        _selectedDateKey.value = DayTimelineAggregator.shiftDateKey(_selectedDateKey.value, weeksDelta * 7)
    }

    fun selectFilter(filter: TimelineFilter) {
        _activeFilter.value = filter
    }

    fun tickNow() {
        _nowTickMillis.value = System.currentTimeMillis()
    }

    fun refreshLocalSnapshots() {
        _nowTickMillis.value = System.currentTimeMillis()
        _localRefreshTrigger.value += 1
    }

    fun addInlineNote(rawText: String, tag: String? = null) {
        val clean = rawText.trim()
        if (clean.isEmpty()) return
        val targetDate = _selectedDateKey.value
        DailyNotesStorage.addNote(
            context = context,
            text = clean,
            dateKey = targetDate,
            topic = tag?.trim().orEmpty()
        )
        _localRefreshTrigger.value += 1
    }

    fun deleteNote(noteId: String) {
        DailyNotesStorage.deleteNote(context = context, noteId = noteId)
        _localRefreshTrigger.value += 1
    }

    fun skipBlockWithReason(blockId: Long, reason: String) {
        val clean = reason.trim()
        if (clean.length < 5) return
        val dateKey = _selectedDateKey.value
        SkippedBlockStorage.setSkipWithReason(context, blockId, dateKey, clean)
        viewModelScope.launch {
            policyBridge.clearRunLogsForSkippedBlock(blockId, dateKey)
        }
        _localRefreshTrigger.value += 1
    }

    fun restoreSkippedBlock(blockId: Long) {
        val dateKey = _selectedDateKey.value
        SkippedBlockStorage.clearSkipForDate(context, blockId, dateKey)
        _localRefreshTrigger.value += 1
    }

    fun setBlockStatusForToday(block: TimeBlockEntity, attendance: BlockAttendance) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            policyBridge.setBlockAttendanceForDate(block, dateKey, attendance)
            _localRefreshTrigger.value += 1
        }
    }

    fun logOneTapStart(block: TimeBlockEntity, minuteOfDayOverride: Int? = null) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            val actualMs = minuteOfDayOverride?.let { dateKeyAndMinuteToEpoch(dateKey, it) }
                ?: System.currentTimeMillis()
            policyBridge.logOneTapStart(block, dateKey, actualMs)
            _localRefreshTrigger.value += 1
        }
    }

    fun logOneTapDone(block: TimeBlockEntity, minuteOfDayOverride: Int? = null) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            val actualMs = minuteOfDayOverride?.let { dateKeyAndMinuteToEpoch(dateKey, it) }
                ?: System.currentTimeMillis()
            policyBridge.logOneTapDone(block, dateKey, actualMs)
            _localRefreshTrigger.value += 1
        }
    }

    fun logBlockFinishedAt(block: TimeBlockEntity, minuteOfDayOverride: Int? = null) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            val finishedMs = minuteOfDayOverride?.let { dateKeyAndMinuteToEpoch(dateKey, it) }
                ?: System.currentTimeMillis()
            policyBridge.logBlockFinishedAt(block, dateKey, finishedMs)
            _localRefreshTrigger.value += 1
        }
    }

    private fun dateKeyAndMinuteToEpoch(dateKey: String, minuteOfDay: Int): Long {
        val parts = dateKey.split("-")
        val cal = java.util.Calendar.getInstance()
        if (parts.size == 3) {
            cal.set(java.util.Calendar.YEAR, parts[0].toIntOrNull() ?: cal.get(java.util.Calendar.YEAR))
            cal.set(java.util.Calendar.MONTH, (parts[1].toIntOrNull() ?: 1) - 1)
            cal.set(java.util.Calendar.DAY_OF_MONTH, parts[2].toIntOrNull() ?: cal.get(java.util.Calendar.DAY_OF_MONTH))
        }
        val clamped = minuteOfDay.coerceIn(0, 1439)
        cal.set(java.util.Calendar.HOUR_OF_DAY, clamped / 60)
        cal.set(java.util.Calendar.MINUTE, clamped % 60)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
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
            KoorVaalWidgetUpdater.refreshAll(context)
            _localRefreshTrigger.value += 1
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

    fun undoLastActivityLogToday(activity: ActivityEntity) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            val todayLogs = activityDao.getLogsForActivityOnDate(activity.id, dateKey)
                .filter { it.source != ActivityLogSource.RESISTED.name }
            val latest = todayLogs.firstOrNull()
            if (latest != null) {
                activityDao.softDeleteLog(latest.id)
                KoorVaalWidgetUpdater.refreshAll(context)
            }
        }
    }

    fun setTodayActivityTotal(activity: ActivityEntity, targetTotal: Int) {
        val dateKey = _selectedDateKey.value
        val isMinutes = activity.goalType.startsWith("MINUTES_")
        val clamped = if (isMinutes) targetTotal.coerceIn(0, 10080) else targetTotal.coerceIn(0, 1_000_000)
        viewModelScope.launch {
            val todayLogs = activityDao.getLogsForActivityOnDate(activity.id, dateKey)
                .filter { it.source != ActivityLogSource.RESISTED.name }
            val now = System.currentTimeMillis()
            todayLogs.forEach { activityDao.softDeleteLog(it.id, now) }
            if (clamped > 0) {
                if (isMinutes) {
                    activityDao.insertLog(
                        ActivityLogEntity(
                            activityId = activity.id,
                            date = dateKey,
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
                            date = dateKey,
                            minutes = null,
                            count = clamped,
                            source = ActivityLogSource.QUICK_TAP.name,
                            createdAt = now
                        )
                    )
                }
            }
            KoorVaalWidgetUpdater.refreshAll(context)
        }
    }

    fun rescheduleTaskToTomorrow(task: TaskEntity) {
        val todayOrBase = task.dueDate ?: _selectedDateKey.value
        val tomorrow = DayTimelineAggregator.shiftDateKey(todayOrBase, 1)
        viewModelScope.launch {
            taskDao.updateTask(
                task.copy(
                    dueDate = tomorrow,
                    updatedAt = System.currentTimeMillis()
                )
            )
            KoorVaalWidgetUpdater.refreshAll(context)
        }
    }

    private data class DayScopedSources(
        val dateKey: String,
        val runs: List<BlockRunEntity>,
        val sleepLogs: List<SleepLogEntity>,
        val sessions: List<SessionEntity>
    )

    private data class GlobalDbSources(
        val blocks: List<TimeBlockEntity>,
        val categories: List<CustomBlockCategoryEntity>,
        val tasks: List<TaskEntity>,
        val activities: List<ActivityEntity>,
        val activityLogs: List<ActivityLogEntity>
    )

    private data class UiControls(
        val anchorDateKey: String,
        val filter: TimelineFilter,
        val nowMillis: Long,
        val refreshTick: Int
    )
}
