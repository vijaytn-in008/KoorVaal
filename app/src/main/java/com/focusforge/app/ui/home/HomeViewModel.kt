package com.focusforge.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusforge.app.data.local.dao.ActivityDao
import com.focusforge.app.data.local.dao.BlockRunDao
import com.focusforge.app.data.local.dao.TaskDao
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.data.local.entity.ActivityLogSource
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.TaskStatus
import com.focusforge.app.data.model.BlockingProfile
import com.focusforge.app.data.model.Session
import com.focusforge.app.data.model.SessionType
import com.focusforge.app.data.repository.BlockedAppRepository
import com.focusforge.app.data.repository.PolicyStore
import com.focusforge.app.data.repository.ScreenTimeRepository
import com.focusforge.app.data.repository.SessionRepository
import com.focusforge.app.data.repository.ShieldBlockDurationTracker
import com.focusforge.app.data.repository.UserPreferencesRepository
import com.focusforge.app.enforcement.DnsVpnService
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.scheduling.BlockType
import com.focusforge.app.scheduling.OccurrenceEngine
import com.focusforge.app.scheduling.PolicyBridge
import com.focusforge.app.scheduling.ResolvedBlock
import com.focusforge.app.scheduling.SkippedBlockStorage
import com.focusforge.app.scheduling.StreakCalculator
import com.focusforge.app.scheduling.StreakSummary
import com.focusforge.app.service.AppBlockerService
import com.focusforge.app.util.PdfReportExporter
import com.focusforge.app.util.PdfReportOptions
import com.focusforge.app.util.PdfReportPayload
import com.focusforge.app.util.PdfReportPeriod
import com.focusforge.app.util.TimeUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class DailyFocusStat(
    val dayIndexFromOldest: Int,
    val shortLabel: String,
    val dateLabel: String,
    val deepMinutes: Int,
    val shallowMinutes: Int,
    val sessionCount: Int
) {
    val totalMinutes: Int get() = deepMinutes + shallowMinutes
}

data class FrequentAppSuggestion(
    val packageName: String,
    val appName: String,
    val minutesToday: Int
)

data class QuickTapActivityStat(
    val id: Long,
    val name: String,
    val goalType: String,
    val goalValue: Int?,
    val todayCountOrMinutes: Int
)

data class BadActivityShareItem(
    val id: Long,
    val name: String,
    val slipsToday: Int,
    val resistedToday: Int,
    val cleanDaysToday: Int = 0,
    val totalSlips: Int,
    val totalResisted: Int,
    val totalCleanDays: Int = 0
)

data class HomeUiState(
    val userName: String = "",
    val userRole: String = "Student",
    val userGoal: String = "",
    val currentWorking: String = "",
    val isOnboardingCompleted: Boolean = true,
    val showBotGuide: Boolean = false,
    val showUpdateGuide: Boolean = false,
    val topFrequentApps: List<FrequentAppSuggestion> = emptyList(),
    val todayDeepMinutes: Int = 0,
    val todayTotalMinutes: Int = 0,
    val todaySessions: List<Session> = emptyList(),
    val past7DaysTotalMinutes: Int = 0,
    val past7DaysDeepMinutes: Int = 0,
    val past7DaysSessionCount: Int = 0,
    val past30DaysTotalMinutes: Int = 0,
    val past30DaysDeepMinutes: Int = 0,
    val past30DaysSessions: List<Session> = emptyList(),
    val dailyFocusHistory: List<DailyFocusStat> = emptyList(),
    val todayScreenTimeMinutes: Int = 0,
    val topScreenTimeAppName: String? = null,
    val isBlockerActive: Boolean = false,
    val activeProfile: BlockingProfile = BlockingProfile.OFF,
    val isDnsRunning: Boolean = false,
    val todayBlockedSitesCount: Int = 0,
    val blockedAppCount: Int = 0,
    val activeBlock: ResolvedBlock? = null,
    val nextBlock: ResolvedBlock? = null,
    val nextBlockStartMillis: Long? = null,
    val streakSummary: StreakSummary = StreakSummary(),
    val completedBlocksToday: Int = 0,
    val completedBlocks7d: Int = 0,
    val completedBlocks30d: Int = 0,
    val completedBlockLabelsToday: List<String> = emptyList(),
    val completedBlockLabels7d: List<String> = emptyList(),
    val completedTaskTitles: List<String> = emptyList(),
    val completedTaskTitles7d: List<String> = emptyList(),
    val activeActivityNames: List<String> = emptyList(),
    val activeActivityNames7d: List<String> = emptyList(),
    val notDoneBlockLabelsToday: List<String> = emptyList(),
    val notDoneTaskTitles: List<String> = emptyList(),
    val notDoneActivityLabels: List<String> = emptyList(),
    val badActivityShareItems: List<BadActivityShareItem> = emptyList(),
    val hasUsedOverMonths: Boolean = false,
    val usageSpanDays: Int = 0,
    val quickTapActivities: List<QuickTapActivityStat> = emptyList(),
    val weekCompletedIsoDays: Set<Int> = emptySet(),
    val totalFocusHours: Double = 0.0,
    val isLoading: Boolean = false
) {
    val shallowMinutes: Int
        get() = (todayTotalMinutes - todayDeepMinutes).coerceAtLeast(0)

    val deepWorkRatio: Float
        get() = if (todayTotalMinutes > 0) todayDeepMinutes.toFloat() / todayTotalMinutes.toFloat() else 0f

    val greetingName: String
        get() = userName.ifBlank { "Scholar" }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
    private val sessionRepository: SessionRepository,
    private val blockedAppRepository: BlockedAppRepository,
    private val screenTimeRepository: ScreenTimeRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val policyStore: PolicyStore,
    policyBridge: PolicyBridge,
    private val blockRunDao: BlockRunDao,
    private val taskDao: TaskDao,
    private val activityDao: ActivityDao,
    private val timeBlockDao: com.focusforge.app.data.local.dao.TimeBlockDao,
    private val backupRestoreManager: com.focusforge.app.data.repository.BackupRestoreManager
) : ViewModel() {

    private val _manualShowBotGuide = MutableStateFlow<Boolean?>(null)
    private val _dismissedUpdateGuide = MutableStateFlow(false)
    private val _screenTimeState = MutableStateFlow<Pair<Int, String?>>(0 to null)
    private val _frequentAppsState = MutableStateFlow<List<FrequentAppSuggestion>>(emptyList())

    private val sevenDaysAgoMillis: Long
        get() = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -6)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private val thirtyDaysAgoMillis: Long
        get() = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -29)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    init {
        refreshScreenTime()
        viewModelScope.launch {
            backupRestoreManager.runDailyAutoBackupIfDue()
        }
    }

    fun refreshScreenTime() {
        viewModelScope.launch {
            try {
                val summary = screenTimeRepository.getTodayScreenTimeSummary()
                _screenTimeState.value = summary.totalScreenTimeMinutes to summary.topApp?.appName
                val topApps = summary.appUsageList
                    .filter { it.packageName != appContext.packageName && it.totalMinutes > 0 }
                    .take(5)
                    .map {
                        FrequentAppSuggestion(
                            packageName = it.packageName,
                            appName = it.appName,
                            minutesToday = it.totalMinutes
                        )
                    }
                if (topApps.isNotEmpty()) {
                    _frequentAppsState.value = topApps
                }
            } catch (_: Exception) {
                // Keep existing state if UsageStats not granted
            }
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            sessionRepository.getTodayDeepMinutes(),
            sessionRepository.getTodayTotalMinutes(),
            sessionRepository.getTodaySessions(),
            sessionRepository.getSessionsSince(0L)
        ) { deep, total, sessions, allSessions ->
            SessionBundle(deep, total, sessions, allSessions)
        },
        combine(
            userPreferencesRepository.getUserName(),
            userPreferencesRepository.getUserRole(),
            userPreferencesRepository.isOnboardingCompleted(),
            AppBlockerService.isServiceRunning,
            blockedAppRepository.getActiveBlockedApps()
        ) { name, role, onboard, running, blockedList ->
            Triple(name to role, onboard, running to blockedList.size)
        },
        combine(
            policyStore.policySnapshot,
            DnsVpnService.isVpnRunning,
            policyStore.todayBlockedCount,
            _screenTimeState
        ) { snapshot, vpnRunning, blockedSites, screenTime ->
            ProtectionBundle(snapshot.activeProfile, vpnRunning, blockedSites, screenTime.first, screenTime.second)
        },
        combine(
            _manualShowBotGuide,
            policyBridge.activeBlock,
            policyBridge.nextBlock,
            policyBridge.nextBlockStartMillis,
            com.focusforge.app.scheduling.SkippedBlockStorage.revision
        ) { isManual, activeBlock, nextBlock, nextStart, _ ->
            ScheduleBundle(isManual, activeBlock, nextBlock, nextStart)
        },
        combine(
            blockRunDao.getAllRuns(),
            taskDao.getAllTasks(),
            activityDao.getActiveActivities(),
            timeBlockDao.getAllBlocks(),
            activityDao.getAllLogs()
        ) { runs, tasks, activities, allBlocks, activityLogs ->
            Triple(runs, tasks, Triple(activities, allBlocks, activityLogs))
        }
    ) { sess, (nameRole, onboardingCompleted, blockerPair), prot, sched, (runs, tasks, actBlockTriple) ->
        val (userName, userRole) = nameRole
        val (isBlockerRunning, blockedCount) = blockerPair
        val (activities, allBlocks, activityLogs) = actBlockTriple
        val deepWorkBlockIds = allBlocks
            .filter { !it.deleted && com.focusforge.app.scheduling.BlockType.fromStringOrDefault(it.blockType) == com.focusforge.app.scheduling.BlockType.DEEP_WORK }
            .map { it.id }
            .toSet()
        val activityLogDates = activityLogs
            .filter { (it.minutes ?: 0) >= 15 }
            .map { it.date }
            .toSet()
        val showGuide = sched.isManual ?: (!onboardingCompleted)
        val totalFocusHours = sess.weekSessions.sumOf { it.durationMin } / 60.0
        val monthCutoffMillis = thirtyDaysAgoMillis
        val monthSessions = sess.weekSessions.filter { it.startTime >= monthCutoffMillis }
        val sevenDaysCutoff = sevenDaysAgoMillis
        val weekSessions = monthSessions.filter { it.startTime >= sevenDaysCutoff }
        val weekTotal = weekSessions.sumOf { it.durationMin }
        val weekDeep = weekSessions.filter { it.type == SessionType.DEEP }.sumOf { it.durationMin }
        val monthTotal = monthSessions.sumOf { it.durationMin }
        val monthDeep = monthSessions.filter { it.type == SessionType.DEEP }.sumOf { it.durationMin }
        val dailyHistory = build7DayStats(weekSessions)

        val streak = StreakCalculator.calculate(
            runs = runs,
            sessions = sess.weekSessions,
            deepWorkBlockIds = deepWorkBlockIds,
            activityLogDates = activityLogDates
        )
        com.focusforge.app.util.ReminderMessageFormatter.cacheStreakDays(appContext, streak.currentStreakDays)
        val widgetBlockLabel = sched.activeBlock?.let { "Active: ${it.block.name}" }
            ?: sched.nextBlock?.let { "Next: ${it.block.name}" }
            ?: "Tap to plan or start Deep Work"
        val activeTasks = tasks.filter { !it.deleted }
        val totalActiveTasks = activeTasks.size
        val doneTasksCount = activeTasks.count { it.status == TaskStatus.DONE.name }
        val topOpenTask = activeTasks.firstOrNull { it.status != TaskStatus.DONE.name }
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = dateFmt.format(Date())
        val topActiveActivity = activities.firstOrNull {
            !it.deleted && !it.archived && it.goalType != com.focusforge.app.data.local.entity.ActivityGoalType.AVOID_ZERO.name
        }
        val topActTodayCount = if (topActiveActivity != null) {
            val todayLogs = activityLogs.filter { !it.deleted && it.activityId == topActiveActivity.id && it.date == todayStr }
            if (topActiveActivity.goalType.startsWith("MINUTES_")) {
                todayLogs.sumOf { it.minutes ?: 0 }
            } else {
                todayLogs.size
            }
        } else 0
        com.focusforge.app.widget.KoorVaalWidgetUpdater.cacheAndRefresh(
            context = appContext,
            todayDeepMinutes = sess.deep,
            activeOrNextLabel = widgetBlockLabel,
            tasksSummary = "$doneTasksCount/$totalActiveTasks tasks",
            topTaskId = topOpenTask?.id ?: -1L,
            topTaskTitle = topOpenTask?.title ?: "",
            topActivityId = topActiveActivity?.id ?: -1L,
            topActivityName = topActiveActivity?.name ?: "",
            topActivityGoalType = topActiveActivity?.goalType ?: "NONE",
            topActivityTodayCount = topActTodayCount,
            topActivityGoalValue = topActiveActivity?.goalValue ?: 0
        )
        val quickTapList = activities.filter {
            !it.deleted && !it.archived &&
                it.goalType != com.focusforge.app.data.local.entity.ActivityGoalType.AVOID_ZERO.name
        }.map { act ->
            val todayLogs = activityLogs.filter { !it.deleted && it.activityId == act.id && it.date == todayStr }
            val value = if (act.goalType.startsWith("MINUTES_")) todayLogs.sumOf { it.minutes ?: 0 } else todayLogs.size
            QuickTapActivityStat(
                id = act.id,
                name = act.name,
                goalType = act.goalType,
                goalValue = act.goalValue,
                todayCountOrMinutes = value
            )
        }
        val weekCutoffStr = dateFmt.format(Date(sevenDaysCutoff))
        val monthCutoffStr = dateFmt.format(Date(thirtyDaysAgoMillis))
        val blockById = allBlocks.associateBy { it.id }
        val loggedRuns = runs.filter {
            !it.deleted && (
                it.attendance == BlockAttendance.ATTENDED.name ||
                    it.attendance == BlockAttendance.PARTLY.name ||
                    it.endedAt != null ||
                    it.startedAt > 0L
                )
        }
        val runsToday = loggedRuns.filter { it.date == todayStr }
        val runs7d = loggedRuns.filter { it.date >= weekCutoffStr }
        val blocksToday = runsToday.size
        val blocks7d = runs7d.size
        val blocks30d = loggedRuns.count { it.date >= monthCutoffStr }
        val completedBlockLabelsToday = runsToday.mapNotNull { r -> blockById[r.blockId]?.name }.distinct()
        val completedBlockLabels7d = runs7d.mapNotNull { r -> blockById[r.blockId]?.name }.distinct()

        // Strictly ONLY tasks completed or step-logged ON todayStr (or in 7d window for weekly)
        val doneTasksToday = tasks.filter { task ->
            if (task.deleted) return@filter false
            val doneToday = task.status == TaskStatus.DONE.name &&
                task.doneAt != null &&
                ActivityProgressCalculator.dateKey(task.doneAt) == todayStr
            val steppedToday = task.lastLoggedAt != null &&
                ActivityProgressCalculator.dateKey(task.lastLoggedAt) == todayStr
            doneToday || steppedToday
        }.map { task ->
            if (task.status == TaskStatus.DONE.name) task.title else "${task.title} (+${task.checkInCount} step)"
        }
        val doneTasks7d = tasks.filter { task ->
            if (task.deleted) return@filter false
            val doneInWeek = task.status == TaskStatus.DONE.name &&
                task.doneAt != null &&
                task.doneAt >= sevenDaysCutoff
            val steppedInWeek = task.lastLoggedAt != null && task.lastLoggedAt >= sevenDaysCutoff
            doneInWeek || steppedInWeek
        }.map { it.title }

        // Only open tasks explicitly due TODAY (not old backlog/inbox clutter)
        val openTasksToday = tasks.filter {
            !it.deleted && it.status != TaskStatus.DONE.name && it.dueDate == todayStr
        }.map { it.title }

        // Strictly ONLY non-private activities logged ON todayStr (or in 7d for weekly)
        val todayLoggedActIds = activityLogs
            .filter { !it.deleted && it.date == todayStr && it.source != ActivityLogSource.RESISTED.name }
            .map { it.activityId }
            .toSet()
        val weekLoggedActIds = activityLogs
            .filter { !it.deleted && it.date >= weekCutoffStr && it.source != ActivityLogSource.RESISTED.name }
            .map { it.activityId }
            .toSet()
        val activityNamesToday = activities
            .filter { !it.deleted && !it.archived && it.goalType != ActivityGoalType.AVOID_ZERO.name && it.id in todayLoggedActIds }
            .map { it.name }
        val activityNames7d = activities
            .filter { !it.deleted && !it.archived && it.goalType != ActivityGoalType.AVOID_ZERO.name && it.id in weekLoggedActIds }
            .map { it.name }

        val nowMs = System.currentTimeMillis()
        val todayIso = OccurrenceEngine.calendarDayToIso(
            Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.DAY_OF_WEEK)
        )
        val todayBlocks = OccurrenceEngine().blocksForDay(allBlocks, todayIso, todayStr)
            .filter {
                val t = BlockType.fromStringOrDefault(it.blockType)
                it.isEnabled && t != BlockType.BREAK &&
                    t != BlockType.SHORT_BREAK &&
                    t != BlockType.SLEEP
            }
        val todayRunByBlockId = runs.filter { !it.deleted && it.date == todayStr }.associateBy { it.blockId }
        val notDoneBlocks = todayBlocks.mapNotNull { blk ->
            val skipped = SkippedBlockStorage.isSkippedOnDate(appContext, blk.id, todayStr)
            val run = todayRunByBlockId[blk.id]
            when {
                skipped -> "${blk.name} (Skipped)"
                run?.attendance == BlockAttendance.ATTENDED.name || run?.endedAt != null -> null
                run?.attendance == BlockAttendance.PARTLY.name -> "${blk.name} (Partial)"
                run?.attendance == BlockAttendance.NOT_ATTENDED.name -> "${blk.name} (Not Done)"
                else -> "${blk.name} (Pending)"
            }
        }

        val notDoneActivities = activities.filter {
            !it.deleted && !it.archived && it.goalType != ActivityGoalType.AVOID_ZERO.name &&
                (it.goalType.endsWith("_DAY") || it.id in todayLoggedActIds)
        }.mapNotNull { act ->
            val (pStart, pEnd, periodLbl) = ActivityProgressCalculator.periodBounds(act.goalType, nowMs)
            val prog = ActivityProgressCalculator.computeWeeklyProgress(act, activityLogs, pStart, pEnd)
            val goal = act.goalValue ?: 0
            val isMin = act.goalType.startsWith("MINUTES_")
            val unitSuffix = if (isMin) "m" else ""
            when {
                goal > 0 && prog < goal -> "${act.name} ($prog/$goal$unitSuffix $periodLbl)"
                goal <= 0 && prog == 0 -> "${act.name} (0 $periodLbl)"
                else -> null
            }
        }

        val badShareItems = activities.filter {
            !it.deleted && !it.archived && it.goalType == ActivityGoalType.AVOID_ZERO.name
        }.map { act ->
            val (pStart, pEnd, _) = ActivityProgressCalculator.periodBounds(act.goalType, nowMs)
            BadActivityShareItem(
                id = act.id,
                name = act.name,
                slipsToday = ActivityProgressCalculator.computeWeeklyProgress(act, activityLogs, pStart, pEnd),
                resistedToday = ActivityProgressCalculator.computeResistedCount(act, activityLogs, pStart, pEnd),
                cleanDaysToday = ActivityProgressCalculator.computeCleanDayCount(act, activityLogs, pStart, pEnd),
                totalSlips = ActivityProgressCalculator.computeTotalSlips(act, activityLogs),
                totalResisted = ActivityProgressCalculator.computeTotalResisted(act, activityLogs),
                totalCleanDays = ActivityProgressCalculator.computeTotalCleanDays(act, activityLogs)
            )
        }

        // Compute usage history span across months to unlock Monthly PDF Accountability report
        val allDates = buildSet {
            runs.filter { !it.deleted }.forEach { add(it.date) }
            activityLogs.filter { !it.deleted }.forEach { add(it.date) }
            monthSessions.forEach { add(dateFmt.format(Date(it.startTime))) }
        }
        val distinctMonths = allDates.mapNotNull { if (it.length >= 7) it.substring(0, 7) else null }.toSet()
        val earliestDateStr = allDates.minOrNull()
        val spanDays = if (earliestDateStr != null) {
            try {
                val parsed = dateFmt.parse(earliestDateStr)?.time ?: nowMs
                ((nowMs - parsed) / (24L * 60L * 60L * 1000L)).toInt().coerceAtLeast(0) + 1
            } catch (_: Exception) {
                allDates.size
            }
        } else 0
        val hasUsedOverMonths = distinctMonths.size >= 2 || spanDays >= 28

        val (curWeekStart, curWeekEnd) = com.focusforge.app.scheduling.ActivityProgressCalculator.weekBounds(System.currentTimeMillis())
        val weekIsoDays = buildSet<Int> {
            val attendedRuns = loggedRuns
            attendedRuns.filter { it.blockId in deepWorkBlockIds && it.date in curWeekStart..curWeekEnd }.forEach { run ->
                val parts = run.date.split("-")
                if (parts.size == 3) {
                    val c = Calendar.getInstance().apply {
                        set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
                    }
                    add(com.focusforge.app.scheduling.OccurrenceEngine.calendarDayToIso(c.get(Calendar.DAY_OF_WEEK)))
                }
            }
            activityLogDates.filter { it in curWeekStart..curWeekEnd }.forEach { d ->
                val parts = d.split("-")
                if (parts.size == 3) {
                    val c = Calendar.getInstance().apply {
                        set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
                    }
                    add(com.focusforge.app.scheduling.OccurrenceEngine.calendarDayToIso(c.get(Calendar.DAY_OF_WEEK)))
                }
            }
        }

        val showUpdate = onboardingCompleted &&
            !_dismissedUpdateGuide.value &&
            userPreferencesRepository.getLastSeenGuideVersion() < CURRENT_GUIDE_VERSION

        HomeUiState(
            userName = userName,
            userRole = userRole.ifBlank { "Student" },
            isOnboardingCompleted = onboardingCompleted,
            showBotGuide = showGuide,
            showUpdateGuide = showUpdate,
            topFrequentApps = _frequentAppsState.value,
            todayDeepMinutes = sess.deep,
            todayTotalMinutes = sess.total,
            todaySessions = sess.sessions,
            past7DaysTotalMinutes = weekTotal,
            past7DaysDeepMinutes = weekDeep,
            past7DaysSessionCount = weekSessions.size,
            past30DaysTotalMinutes = monthTotal,
            past30DaysDeepMinutes = monthDeep,
            past30DaysSessions = monthSessions,
            dailyFocusHistory = dailyHistory,
            todayScreenTimeMinutes = prot.screenTimeMin,
            topScreenTimeAppName = prot.topAppName,
            isBlockerActive = isBlockerRunning,
            activeProfile = prot.profile,
            isDnsRunning = prot.vpnRunning,
            todayBlockedSitesCount = prot.blockedSites,
            blockedAppCount = blockedCount,
            activeBlock = sched.activeBlock,
            nextBlock = sched.nextBlock,
            nextBlockStartMillis = sched.nextStartMillis,
            streakSummary = streak,
            completedBlocksToday = blocksToday,
            completedBlocks7d = blocks7d,
            completedBlocks30d = blocks30d,
            completedBlockLabelsToday = completedBlockLabelsToday,
            completedBlockLabels7d = completedBlockLabels7d,
            completedTaskTitles = doneTasksToday,
            completedTaskTitles7d = doneTasks7d,
            activeActivityNames = activityNamesToday,
            activeActivityNames7d = activityNames7d,
            notDoneBlockLabelsToday = notDoneBlocks,
            notDoneTaskTitles = openTasksToday,
            notDoneActivityLabels = notDoneActivities,
            badActivityShareItems = badShareItems,
            hasUsedOverMonths = hasUsedOverMonths,
            usageSpanDays = spanDays,
            quickTapActivities = quickTapList,
            weekCompletedIsoDays = weekIsoDays,
            totalFocusHours = totalFocusHours,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true)
    )

    fun saveUserName(name: String) {
        viewModelScope.launch {
            userPreferencesRepository.setUserName(name)
        }
    }

    fun saveUserRole(role: String) {
        viewModelScope.launch {
            userPreferencesRepository.setUserRole(role)
        }
    }

    fun saveUserGoal(goal: String) {
        viewModelScope.launch {
            userPreferencesRepository.setUserGoal(goal)
        }
    }

    fun saveCurrentWorking(working: String) {
        viewModelScope.launch {
            userPreferencesRepository.setCurrentWorking(working)
        }
    }

    fun dismissUpdateGuide() {
        _dismissedUpdateGuide.value = true
        userPreferencesRepository.setLastSeenGuideVersion(CURRENT_GUIDE_VERSION)
    }

    fun startOnboardingTwoMinuteQuest(
        selectedApps: List<FrequentAppSuggestion>,
        subject: String
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            selectedApps.forEach { app ->
                blockedAppRepository.setAppBlocked(
                    packageName = app.packageName,
                    appName = app.appName,
                    isBlocked = true
                )
            }
            if (selectedApps.isNotEmpty()) {
                policyStore.setActiveProfile(com.focusforge.app.data.model.BlockingProfile.RELAXED)
                AppBlockerService.start(appContext)
            }
            val cal = Calendar.getInstance()
            val startMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val endMin = (startMin + 2).coerceAtMost(24 * 60 - 1)
            val todayKey = com.focusforge.app.scheduling.ActivityProgressCalculator.dateKey(now)
            val isoDay = com.focusforge.app.scheduling.OccurrenceEngine.calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
            timeBlockDao.insertBlock(
                com.focusforge.app.data.local.entity.TimeBlockEntity(
                    name = subject.ifBlank { "First 2m Deep Focus" },
                    blockType = com.focusforge.app.scheduling.BlockType.DEEP_WORK.name,
                    daysOfWeek = isoDay.toString(),
                    startMinuteOfDay = startMin,
                    endMinuteOfDay = endMin,
                    specificDate = todayKey,
                    isEnabled = true
                )
            )
            userPreferencesRepository.setLastSeenGuideVersion(CURRENT_GUIDE_VERSION)
            userPreferencesRepository.setOnboardingCompleted(true)
            _manualShowBotGuide.value = false
        }
    }

    fun quickTapActivity(activityId: Long, isMinutes: Boolean) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val today = com.focusforge.app.scheduling.ActivityProgressCalculator.dateKey(now)
            activityDao.insertLog(
                com.focusforge.app.data.local.entity.ActivityLogEntity(
                    activityId = activityId,
                    date = today,
                    minutes = if (isMinutes) 15 else null,
                    source = com.focusforge.app.data.local.entity.ActivityLogSource.QUICK_TAP.name,
                    createdAt = now
                )
            )
        }
    }

    fun exportBackupToDownloads(onComplete: (Result<Pair<String, com.focusforge.app.data.repository.BackupRestoreResult>>) -> Unit) {
        viewModelScope.launch {
            onComplete(backupRestoreManager.exportToPublicDownloads())
        }
    }

    fun exportEncryptedBackupToDownloads(onComplete: (Result<Pair<String, com.focusforge.app.data.repository.BackupRestoreResult>>) -> Unit) {
        viewModelScope.launch {
            onComplete(backupRestoreManager.exportEncryptedToPublicDownloads())
        }
    }

    fun isAutoBackupEnabled(): Boolean = backupRestoreManager.isAutoBackupEnabled()

    fun setAutoBackupEnabled(enabled: Boolean) {
        backupRestoreManager.setAutoBackupEnabled(enabled)
        if (enabled) {
            viewModelScope.launch { backupRestoreManager.runDailyAutoBackupIfDue() }
        }
    }

    fun lastAutoBackupTimeMillis(): Long = backupRestoreManager.lastAutoBackupTimeMillis()

    fun getAutoBackupHour(): Int = backupRestoreManager.getAutoBackupHour()

    fun getAutoBackupMinute(): Int = backupRestoreManager.getAutoBackupMinute()

    fun setAutoBackupTime(hour: Int, minute: Int) {
        backupRestoreManager.setAutoBackupTime(hour, minute)
        viewModelScope.launch { backupRestoreManager.runDailyAutoBackupIfDue() }
    }

    fun exportToKoorVaalJson(
        encrypt: Boolean,
        onComplete: (Result<Pair<String, com.focusforge.app.data.repository.BackupRestoreResult>>) -> Unit
    ) {
        viewModelScope.launch {
            onComplete(backupRestoreManager.exportToKoorVaalJson(encrypt))
        }
    }

    fun refreshKoorVaalJsonStatus(
        onResult: (com.focusforge.app.data.repository.KoorVaalJsonStatus) -> Unit
    ) {
        viewModelScope.launch {
            onResult(backupRestoreManager.getKoorVaalJsonStatus())
        }
    }

    fun importFromKoorVaalJson(
        onComplete: (Result<com.focusforge.app.data.repository.BackupRestoreResult>) -> Unit
    ) {
        viewModelScope.launch {
            onComplete(backupRestoreManager.importFromKoorVaalJson())
        }
    }

    fun deleteKoorVaalJson(onComplete: (Result<Boolean>) -> Unit) {
        viewModelScope.launch {
            onComplete(backupRestoreManager.deleteKoorVaalJson())
        }
    }

    fun exportBackup(uri: android.net.Uri, onComplete: (Result<com.focusforge.app.data.repository.BackupRestoreResult>) -> Unit) {
        viewModelScope.launch {
            onComplete(backupRestoreManager.exportToUri(uri))
        }
    }

    fun importBackup(uri: android.net.Uri, onComplete: (Result<com.focusforge.app.data.repository.BackupRestoreResult>) -> Unit) {
        viewModelScope.launch {
            onComplete(backupRestoreManager.importFromUri(uri))
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            userPreferencesRepository.setOnboardingCompleted(true)
            _manualShowBotGuide.value = false
        }
    }

    fun openBotGuide() {
        _manualShowBotGuide.value = true
    }

    fun dismissBotGuide() {
        _manualShowBotGuide.value = false
        viewModelScope.launch {
            userPreferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun exportAccountabilityPdf(
        options: PdfReportOptions,
        selectedBadIds: Set<Long>
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            val currentYear = cal.get(Calendar.YEAR)
            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

            val (startKey, endKey, periodLabel) = if (options.period == PdfReportPeriod.MONTHLY) {
                val monthCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                val s = dateFmt.format(monthCal.time)
                val label = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(monthCal.time)
                s to dateFmt.format(Date(now)) to label
            } else {
                val s = "$currentYear-01-01"
                val e = "$currentYear-12-31"
                s to e to "$currentYear (Full Year)"
            }.let { Triple(it.first.first, it.first.second, it.second) }

            val allSessions = sessionRepository.getAllSessions().first().filter {
                val dk = dateFmt.format(Date(it.startTime))
                dk in startKey..endKey
            }
            val totalMin = allSessions.sumOf { it.durationMin }
            val deepMin = allSessions.filter { it.type == SessionType.DEEP }.sumOf { it.durationMin }
            val shallowMin = (totalMin - deepMin).coerceAtLeast(0)

            val allBlocks = timeBlockDao.getAllBlocks().first().filter { !it.deleted }.associateBy { it.id }
            val runs = blockRunDao.getRunsInDateRange(startKey, endKey).first().filter { !it.deleted }
            val blockLines = runs.groupBy { it.blockId }.entries.mapNotNull { (blkId, blkRuns) ->
                val blk = allBlocks[blkId] ?: return@mapNotNull null
                val done = blkRuns.count { it.attendance == BlockAttendance.ATTENDED.name || it.endedAt != null }
                val partial = blkRuns.count { it.attendance == BlockAttendance.PARTLY.name }
                "${blk.name}: $done done, $partial partial (${blkRuns.size} logs)"
            }

            val tasks = taskDao.getAllTasks().first().filter { !it.deleted }.filter { t ->
                val doneDk = t.doneAt?.let { dateFmt.format(Date(it)) }
                val logDk = t.lastLoggedAt?.let { dateFmt.format(Date(it)) }
                (doneDk != null && doneDk in startKey..endKey) ||
                    (logDk != null && logDk in startKey..endKey) ||
                    (t.dueDate != null && t.dueDate in startKey..endKey)
            }
            val taskLines = tasks.map { t ->
                val stepTxt = if (t.checkInCount > 0) " • ${t.checkInCount} step(s)" else ""
                "${t.title} (${t.status})$stepTxt"
            }

            val activities = activityDao.getActiveActivities().first().filter { !it.deleted && !it.archived }
            val logs = activityDao.getAllLogs().first().filter { !it.deleted && it.date in startKey..endKey }
            val actLines = activities
                .filter { it.goalType != ActivityGoalType.AVOID_ZERO.name }
                .mapNotNull { act ->
                    val matching = logs.filter { it.activityId == act.id && it.source != ActivityLogSource.RESISTED.name }
                    if (matching.isEmpty()) return@mapNotNull null
                    val totalVal = if (act.goalType.startsWith("MINUTES_")) {
                        "${matching.sumOf { it.minutes ?: 0 }} min"
                    } else {
                        "${matching.size} log(s)"
                    }
                    "${act.name}: $totalVal across ${matching.map { it.date }.distinct().size} day(s)"
                }

            val badLines = if (options.includeBadActivities) {
                activities
                    .filter { it.goalType == ActivityGoalType.AVOID_ZERO.name && (selectedBadIds.isEmpty() || it.id in selectedBadIds) }
                    .map { act ->
                        val matching = logs.filter { it.activityId == act.id }
                        val cleanDays = matching.count { it.source == ActivityLogSource.CLEAN_DAY.name }
                        val resisted = matching.count { it.source == ActivityLogSource.RESISTED.name }
                        val slips = matching.count { it.source != ActivityLogSource.RESISTED.name && it.source != ActivityLogSource.CLEAN_DAY.name }
                        "${act.name}: $cleanDays clean day(s), $resisted resisted, $slips slip(s)"
                    }
            } else emptyList()

            val screenSummary = try {
                screenTimeRepository.getTodayScreenTimeSummary()
            } catch (_: Exception) {
                null
            }
            val screenLines = if (options.includeScreenTime && screenSummary != null) {
                buildList {
                    add("Today's Total Screen Time: ${TimeUtils.formatMinutesToDuration(screenSummary.totalScreenTimeMinutes)}")
                    screenSummary.blockedAppDurations.take(5).forEach { blk ->
                        add("Blocked App — ${blk.appName}: ${ShieldBlockDurationTracker.formatHoursMinutes(blk.blockedMillis)} (${blk.attemptCount} blocked opens)")
                    }
                    screenSummary.appUsageList.take(5).forEach { app ->
                        add("App Used — ${app.appName}: ${TimeUtils.formatMinutesToDuration(app.totalMinutes)} (${app.sessionCount} opens)")
                    }
                }
            } else emptyList()

            val curState = uiState.value
            val payload = PdfReportPayload(
                userName = curState.userName,
                periodLabel = periodLabel,
                focusMinutes = totalMin,
                deepMinutes = deepMin,
                shallowMinutes = shallowMin,
                streakCurrent = curState.streakSummary.currentStreakDays,
                streakLongest = curState.streakSummary.longestStreakDays,
                timeBlockLines = blockLines,
                taskLines = taskLines,
                activityLines = actLines,
                badActivityLines = badLines,
                screenTimeLines = screenLines
            )
            PdfReportExporter.exportAndShare(appContext, options, payload)
        }
    }

    private data class SessionBundle(
        val deep: Int,
        val total: Int,
        val sessions: List<Session>,
        val weekSessions: List<Session>
    )

    private data class ScheduleBundle(
        val isManual: Boolean?,
        val activeBlock: ResolvedBlock?,
        val nextBlock: ResolvedBlock?,
        val nextStartMillis: Long?
    )

    private data class ProtectionBundle(
        val profile: BlockingProfile,
        val vpnRunning: Boolean,
        val blockedSites: Int,
        val screenTimeMin: Int,
        val topAppName: String?
    )

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        const val CURRENT_GUIDE_VERSION = 6

        /**
         * Builds a 7-day breakdown (oldest to Today) from [sessions] without altering any stored data.
         */
        fun build7DayStats(
            sessions: List<Session>,
            nowMillis: Long = System.currentTimeMillis()
        ): List<DailyFocusStat> {
            val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
            val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.DAY_OF_YEAR, -6)

            val stats = mutableListOf<DailyFocusStat>()
            for (i in 0..6) {
                val dayStart = cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, 1)
                val dayEnd = cal.timeInMillis

                val daySessions = sessions.filter { it.startTime in dayStart until dayEnd }
                val deep = daySessions.filter { it.type == SessionType.DEEP }.sumOf { it.durationMin }
                val shallow = daySessions.filter { it.type == SessionType.SHALLOW }.sumOf { it.durationMin }
                val shortLabel = if (i == 6) "Today" else dayFmt.format(Date(dayStart))
                val dateLabel = dateFmt.format(Date(dayStart))

                stats.add(
                    DailyFocusStat(
                        dayIndexFromOldest = i,
                        shortLabel = shortLabel,
                        dateLabel = dateLabel,
                        deepMinutes = deep,
                        shallowMinutes = shallow,
                        sessionCount = daySessions.size
                    )
                )
            }
            return stats
        }
    }
}
