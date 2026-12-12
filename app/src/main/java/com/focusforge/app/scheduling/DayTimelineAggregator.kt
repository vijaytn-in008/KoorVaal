package com.focusforge.app.scheduling

import androidx.compose.runtime.Immutable
import com.focusforge.app.data.local.entity.ActivityEntity
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.data.local.entity.ActivityLogEntity
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.BlockRunEntity
import com.focusforge.app.data.local.entity.BlockTrackingMode
import com.focusforge.app.data.local.entity.CustomBlockCategoryEntity
import com.focusforge.app.data.local.entity.SessionEntity
import com.focusforge.app.data.local.entity.SleepLogEntity
import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TaskPriority
import com.focusforge.app.data.local.entity.TaskStatus
import com.focusforge.app.data.local.entity.TimeBlockEntity
import com.focusforge.app.data.repository.DailyNoteEntry
import java.util.Calendar
import java.util.TimeZone

enum class TimelineFilter(val label: String) {
    ALL("All"),
    BLOCKS("Blocks"),
    TASKS("Tasks"),
    ACTIVITIES("Activities"),
    NOTES("Notes")
}

@Immutable
data class DaySummaryHeader(
    val dateKey: String = "",
    val focusMinutes: Int = 0,
    val plannedBlockMinutes: Int = 0,
    val tasksDone: Int = 0,
    val tasksTotal: Int = 0,
    val activityGoalsMet: Int = 0,
    val activityGoalsTotal: Int = 0,
    val streakDays: Int = 0,
    val isToday: Boolean = true,
    val isReadOnlyPastDay: Boolean = false,
    val isWholeDaySkipped: Boolean = false
)

@Immutable
data class AnytimeTaskItem(
    val task: TaskEntity,
    val isOverdue: Boolean,
    val isInbox: Boolean,
    val isDone: Boolean = false
)

@Immutable
data class AnytimeActivityChip(
    val activity: ActivityEntity,
    val progress: Int,
    val todayProgress: Int = 0,
    val goalValue: Int?,
    val isMinutes: Boolean,
    val isGoalMet: Boolean,
    val periodLabel: String
)

@Immutable
data class WeekRibbonDay(
    val dateKey: String,
    val isoDay: Int,
    val dayLetter: String,
    val dayOfMonth: Int,
    val isToday: Boolean,
    val isSelected: Boolean,
    val hasBlocks: Boolean,
    val hasFocus: Boolean
)

@Immutable
sealed interface DayTimelineItem {
    val id: String
    val sortMinuteOfDay: Int
    val contentType: String

    @Immutable
    data class SleepBand(
        override val id: String,
        override val sortMinuteOfDay: Int,
        val endMinuteOfDay: Int,
        val title: String,
        val sleepMinutes: Int,
        val qualityRating: Int?,
        val qualityNote: String,
        val isPlannedOnly: Boolean,
        val sourceBlock: TimeBlockEntity? = null
    ) : DayTimelineItem {
        override val contentType: String = "SleepBand"
    }

    @Immutable
    data class NowMarker(
        override val sortMinuteOfDay: Int,
        val formattedTime: String
    ) : DayTimelineItem {
        override val id: String = "now_marker"
        override val contentType: String = "NowMarker"
    }

    @Immutable
    data class TimeBlockItem(
        override val id: String,
        override val sortMinuteOfDay: Int,
        val segment: DayBlockSegment,
        val blockType: BlockType,
        val categoryName: String,
        val categoryEmoji: String,
        val isNow: Boolean,
        val isNext: Boolean,
        val isSkipped: Boolean,
        val skipReason: String?,
        val attendance: BlockAttendance?,
        val isExplicitlyStarted: Boolean,
        val attachedTasks: List<TaskEntity>,
        val linkedActivities: List<ActivityEntity>,
        val run: BlockRunEntity?,
        val trackingMode: BlockTrackingMode = BlockTrackingMode.WINDOW
    ) : DayTimelineItem {
        override val contentType: String = "TimeBlockItem"
    }

    @Immutable
    data class SessionItem(
        override val id: String,
        override val sortMinuteOfDay: Int,
        val endMinuteOfDay: Int,
        val session: SessionEntity
    ) : DayTimelineItem {
        override val contentType: String = "SessionItem"
    }

    @Immutable
    data class NoteMarker(
        override val id: String,
        override val sortMinuteOfDay: Int,
        val note: DailyNoteEntry
    ) : DayTimelineItem {
        override val contentType: String = "NoteMarker"
    }
}

@Immutable
data class DayTimelineSnapshot(
    val summary: DaySummaryHeader = DaySummaryHeader(),
    val anytimeTasks: List<AnytimeTaskItem> = emptyList(),
    val anytimeActivities: List<AnytimeActivityChip> = emptyList(),
    val timelineItems: List<DayTimelineItem> = emptyList()
)

/**
 * Pure-Kotlin read-only aggregator combining existing Room entities and local snapshots
 * into the chronological Unified Day Timeline model. Zero writes, zero schema changes.
 */
object DayTimelineAggregator {

    fun build(
        selectedDateKey: String,
        todayDateKey: String,
        nowMillis: Long,
        allBlocks: List<TimeBlockEntity>,
        customCategories: List<CustomBlockCategoryEntity>,
        runsOnDate: List<BlockRunEntity>,
        sleepLogsOnDate: List<SleepLogEntity>,
        sessionsOnDate: List<SessionEntity>,
        allTasks: List<TaskEntity>,
        activeActivities: List<ActivityEntity>,
        allActivityLogs: List<ActivityLogEntity>,
        notesOnDate: List<DailyNoteEntry>,
        skipReasonsByBlockId: Map<Long, String>,
        startedBlockIdsOnDate: Set<Long>,
        isWholeDaySkipped: Boolean,
        streakDays: Int,
        activeFilter: TimelineFilter = TimelineFilter.ALL,
        is24Hour: Boolean = false,
        occurrenceEngine: OccurrenceEngine = OccurrenceEngine(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): DayTimelineSnapshot {
        val isToday = selectedDateKey == todayDateKey
        val isReadOnlyPastDay = selectedDateKey < todayDateKey
        val selectedIso = isoDayFromDateKey(selectedDateKey, timeZone)
        val currentMinute = occurrenceEngine.minuteOfDay(nowMillis, timeZone)

        val customCategoryMap = customCategories.associateBy { it.id }
        val activityMap = activeActivities.filter { !it.deleted && !it.archived }.associateBy { it.id }
        val activeRuns = runsOnDate.filter { !it.deleted }
        val runsByWindowKey = activeRuns
            .filter { it.scheduledStartMinute >= 0 }
            .associateBy { it.blockId to it.scheduledStartMinute }
        val runsByBlockId = activeRuns.associateBy { it.blockId }
        val tasksByBlockId = allTasks
            .filter { !it.deleted && it.scheduledBlockId != null }
            .groupBy { it.scheduledBlockId!! }

        val segments = occurrenceEngine.segmentsForDay(
            blocks = allBlocks,
            isoDayOfWeek = selectedIso,
            targetDateKey = selectedDateKey
        )

        val workSegments = mutableListOf<DayBlockSegment>()
        val sleepSegments = mutableListOf<DayBlockSegment>()
        for (seg in segments) {
            if (BlockType.fromStringOrDefault(seg.block.blockType) == BlockType.SLEEP) {
                sleepSegments.add(seg)
            } else {
                workSegments.add(seg)
            }
        }

        // Determine NEXT upcoming enabled non-skipped window block on Today
        val nextUpcomingKey: Pair<Long, Int>? = if (isToday && !isWholeDaySkipped) {
            workSegments
                .filter { seg ->
                    val mode = BlockTrackingMode.entries.firstOrNull { it.name == seg.block.trackingMode }
                        ?: BlockTrackingMode.WINDOW
                    mode == BlockTrackingMode.WINDOW &&
                        seg.block.isEnabled &&
                        seg.block.id !in skipReasonsByBlockId &&
                        seg.startMinute > currentMinute
                }
                .minByOrNull { it.startMinute }
                ?.let { it.block.id to it.startMinute }
        } else null

        val items = mutableListOf<DayTimelineItem>()

        // 1. Sleep Bands (Blocks + Logged Sleep)
        if (activeFilter == TimelineFilter.ALL || activeFilter == TimelineFilter.BLOCKS) {
            val validSleepLogs = sleepLogsOnDate.filter { !it.deleted && it.date == selectedDateKey }
            validSleepLogs.forEach { log ->
                val asleepMin = occurrenceEngine.minuteOfDay(log.asleepTimeMillis, timeZone)
                val awakeMin = occurrenceEngine.minuteOfDay(log.awakeTimeMillis, timeZone)
                val bandStart = if (asleepMin > awakeMin) 0 else asleepMin
                items.add(
                    DayTimelineItem.SleepBand(
                        id = "sleep_log_${log.id}",
                        sortMinuteOfDay = bandStart,
                        endMinuteOfDay = awakeMin.coerceAtLeast(bandStart + 1),
                        title = "Sleep Log",
                        sleepMinutes = log.sleepMinutes,
                        qualityRating = log.qualityRating,
                        qualityNote = log.qualityNote,
                        isPlannedOnly = false
                    )
                )
            }
            sleepSegments.forEach { seg ->
                if (validSleepLogs.isEmpty() || !seg.isOvernightContinuation) {
                    val dur = (seg.endMinute - seg.startMinute).coerceAtLeast(0)
                    items.add(
                        DayTimelineItem.SleepBand(
                            id = "sleep_block_${seg.block.id}_${seg.startMinute}",
                            sortMinuteOfDay = seg.startMinute,
                            endMinuteOfDay = seg.endMinute,
                            title = seg.block.name.ifBlank { "Sleep Sanctuary" },
                            sleepMinutes = dur,
                            qualityRating = null,
                            qualityNote = seg.block.purpose,
                            isPlannedOnly = true,
                            sourceBlock = seg.block
                        )
                    )
                }
            }
        }

        // 2. Now Marker (Today only)
        if (isToday && (activeFilter == TimelineFilter.ALL || activeFilter == TimelineFilter.BLOCKS)) {
            items.add(
                DayTimelineItem.NowMarker(
                    sortMinuteOfDay = currentMinute,
                    formattedTime = formatMinute(currentMinute, is24Hour)
                )
            )
        }

        // 3. Scheduled Time Blocks
        if (activeFilter == TimelineFilter.ALL || activeFilter == TimelineFilter.BLOCKS) {
            workSegments.forEach { seg ->
                val block = seg.block
                val type = BlockType.fromStringOrDefault(block.blockType)
                val trackingMode = BlockTrackingMode.entries.firstOrNull { it.name == block.trackingMode }
                    ?: BlockTrackingMode.WINDOW
                val customCat = block.customCategoryId?.let { customCategoryMap[it] }
                val skipReason = skipReasonsByBlockId[block.id] ?: if (isWholeDaySkipped) "Whole day skipped" else null
                val isSkipped = skipReason != null
                val run = runsByWindowKey[block.id to seg.startMinute]
                    ?: runsByBlockId[block.id]?.takeIf { it.scheduledStartMinute < 0 || block.startMinuteOfDay == seg.startMinute }
                val attendance = run?.attendance?.let { raw ->
                    BlockAttendance.entries.firstOrNull { it.name == raw }
                }
                val isNow = trackingMode == BlockTrackingMode.WINDOW &&
                    isToday &&
                    !isSkipped &&
                    block.isEnabled &&
                    currentMinute in seg.startMinute until seg.endMinute
                val isNext = trackingMode == BlockTrackingMode.WINDOW &&
                    !isNow &&
                    nextUpcomingKey == (block.id to seg.startMinute)
                val linkedActIds = buildSet {
                    block.activityId?.let { add(it) }
                    block.activityIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }.forEach { add(it) }
                }
                val linkedActivities = linkedActIds.mapNotNull { activityMap[it] }
                val attachedTasks = tasksByBlockId[block.id].orEmpty()

                items.add(
                    DayTimelineItem.TimeBlockItem(
                        id = "block_${block.id}_${seg.startMinute}",
                        sortMinuteOfDay = seg.startMinute,
                        segment = seg,
                        blockType = type,
                        categoryName = customCat?.name ?: type.displayName,
                        categoryEmoji = customCat?.emoji ?: type.emoji,
                        isNow = isNow,
                        isNext = isNext,
                        isSkipped = isSkipped,
                        skipReason = skipReason,
                        attendance = attendance,
                        isExplicitlyStarted = block.id in startedBlockIdsOnDate || run != null,
                        attachedTasks = attachedTasks,
                        linkedActivities = linkedActivities,
                        run = run,
                        trackingMode = trackingMode
                    )
                )
            }
        }

        // 4. Completed Focus Sessions (filled segments)
        if (activeFilter == TimelineFilter.ALL || activeFilter == TimelineFilter.BLOCKS) {
            sessionsOnDate.forEach { sess ->
                val startMin = occurrenceEngine.minuteOfDay(sess.startTime, timeZone)
                val endMin = (startMin + sess.durationMin.coerceAtLeast(1)).coerceAtMost(1440)
                items.add(
                    DayTimelineItem.SessionItem(
                        id = "session_${sess.id}",
                        sortMinuteOfDay = startMin,
                        endMinuteOfDay = endMin,
                        session = sess
                    )
                )
            }
        }

        // 5. Daily Notes at their timestamp
        if (activeFilter == TimelineFilter.ALL || activeFilter == TimelineFilter.NOTES) {
            notesOnDate
                .filter { it.dateKey == selectedDateKey }
                .forEach { note ->
                    val min = occurrenceEngine.minuteOfDay(note.createdAt, timeZone)
                    items.add(
                        DayTimelineItem.NoteMarker(
                            id = "note_${note.id}",
                            sortMinuteOfDay = min,
                            note = note
                        )
                    )
                }
        }

        val sortedItems = items.sortedWith(
            compareBy<DayTimelineItem> { it.sortMinuteOfDay }
                .thenBy { sortPriority(it) }
                .thenBy { it.id }
        )

        // Anytime Lane: Today's Tasks (both Open and Completed on this date, plus recurring tasks matching this day)
        val anytimeTasks = if (activeFilter == TimelineFilter.ALL || activeFilter == TimelineFilter.TASKS) {
            allTasks
                .filter { task ->
                    if (task.deleted || task.scheduledBlockId != null) return@filter false
                    val isDone = ActivityProgressCalculator.isTaskDoneOnDate(task, selectedDateKey, timeZone)
                    val doneOnSelectedDate = task.doneAt?.let {
                        ActivityProgressCalculator.dateKey(it, timeZone) == selectedDateKey
                    } == true
                    val matchesRecurring = task.isRecurring && selectedIso in task.parsedRecurringDays()
                    val belongsToDate = task.dueDate == selectedDateKey ||
                        task.scheduledDate == selectedDateKey ||
                        doneOnSelectedDate ||
                        matchesRecurring
                    if (isDone) {
                        belongsToDate
                    } else if (task.isSomeday) {
                        // Someday tasks only enter Day Timeline if explicitly dated for this day
                        task.dueDate == selectedDateKey || task.scheduledDate == selectedDateKey
                    } else {
                        val activeStatus = task.status == TaskStatus.OPEN.name ||
                            task.status == TaskStatus.IN_PROGRESS.name ||
                            task.status == TaskStatus.BLOCKED.name ||
                            task.isRecurring
                        if (!activeStatus) false
                        else if (matchesRecurring) true
                        else if (isToday) task.dueDate == null || task.dueDate <= selectedDateKey || task.scheduledDate == selectedDateKey
                        else task.dueDate == selectedDateKey || task.scheduledDate == selectedDateKey
                    }
                }
                .map { task ->
                    val isDone = ActivityProgressCalculator.isTaskDoneOnDate(task, selectedDateKey, timeZone)
                    AnytimeTaskItem(
                        task = task,
                        isOverdue = !isDone && !task.isRecurring && task.dueDate != null && task.dueDate < todayDateKey,
                        isInbox = task.dueDate == null && !task.isRecurring && !task.isSomeday,
                        isDone = isDone
                    )
                }
                .sortedWith(
                    compareBy<AnytimeTaskItem> { it.isDone }
                        .thenBy { !it.isOverdue }
                        .thenBy { TaskPriority.fromStringOrDefault(it.task.priority).sortOrder }
                        .thenBy { it.isInbox }
                        .thenByDescending { it.task.createdAt }
                )
        } else {
            emptyList()
        }

        // Anytime Lane: Active non-private Activities
        val selectedDayAnchorMillis = dateKeyToMiddayMillis(selectedDateKey, timeZone)
        val nonPrivateActivities = activeActivities.filter {
            !it.deleted && !it.archived && it.goalType != ActivityGoalType.AVOID_ZERO.name
        }
        val allActivityChips = nonPrivateActivities.map { act ->
            val (pStart, pEnd, periodLabel) = ActivityProgressCalculator.periodBounds(
                goalType = act.goalType,
                nowMillis = selectedDayAnchorMillis,
                timeZone = timeZone
            )
            val prog = ActivityProgressCalculator.computeWeeklyProgress(act, allActivityLogs, pStart, pEnd)
            val todayProg = ActivityProgressCalculator.computeWeeklyProgress(act, allActivityLogs, selectedDateKey, selectedDateKey)
            val goal = act.goalValue
            val isMinutes = act.goalType.startsWith("MINUTES_")
            val met = goal != null && goal > 0 && prog >= goal
            AnytimeActivityChip(
                activity = act,
                progress = prog,
                todayProgress = todayProg,
                goalValue = goal,
                isMinutes = isMinutes,
                isGoalMet = met,
                periodLabel = periodLabel
            )
        }
        val visibleActivities = if (activeFilter == TimelineFilter.ALL || activeFilter == TimelineFilter.ACTIVITIES) {
            allActivityChips
        } else {
            emptyList()
        }

        // Top Summary Counters (always computed over full day data regardless of filter)
        val focusMinutes = sessionsOnDate.sumOf { it.durationMin }
        val plannedMinutes = workSegments
            .filter { seg ->
                val t = BlockType.fromStringOrDefault(seg.block.blockType)
                seg.block.isEnabled &&
                    seg.block.id !in skipReasonsByBlockId &&
                    !isWholeDaySkipped &&
                    t != BlockType.BREAK &&
                    t != BlockType.SHORT_BREAK
            }
            .sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }

        val relevantTasks = allTasks.filter { task ->
            if (task.deleted) return@filter false
            val doneOnSelectedDate = task.doneAt?.let {
                ActivityProgressCalculator.dateKey(it, timeZone) == selectedDateKey
            } == true
            val dueOnSelectedDate = task.dueDate == selectedDateKey
            val matchesRecurring = task.isRecurring && selectedIso in task.parsedRecurringDays()
            val attachedToTodayBlock = task.scheduledBlockId != null && workSegments.any { it.block.id == task.scheduledBlockId }
            val openInboxOnToday = isToday && !task.isSomeday && task.dueDate == null &&
                (task.status == TaskStatus.OPEN.name || task.status == TaskStatus.IN_PROGRESS.name)
            doneOnSelectedDate || dueOnSelectedDate || matchesRecurring || attachedToTodayBlock || openInboxOnToday
        }
        val tasksDone = relevantTasks.count { ActivityProgressCalculator.isTaskDoneOnDate(it, selectedDateKey, timeZone) }
        val goalActivities = allActivityChips.filter { (it.goalValue ?: 0) > 0 }

        return DayTimelineSnapshot(
            summary = DaySummaryHeader(
                dateKey = selectedDateKey,
                focusMinutes = focusMinutes,
                plannedBlockMinutes = plannedMinutes,
                tasksDone = tasksDone,
                tasksTotal = relevantTasks.size,
                activityGoalsMet = goalActivities.count { it.isGoalMet },
                activityGoalsTotal = goalActivities.size,
                streakDays = streakDays,
                isToday = isToday,
                isReadOnlyPastDay = isReadOnlyPastDay,
                isWholeDaySkipped = isWholeDaySkipped
            ),
            anytimeTasks = anytimeTasks,
            anytimeActivities = visibleActivities,
            timelineItems = sortedItems
        )
    }

    private fun sortPriority(item: DayTimelineItem): Int = when (item) {
        is DayTimelineItem.SleepBand -> 0
        is DayTimelineItem.NowMarker -> 1
        is DayTimelineItem.TimeBlockItem -> 2
        is DayTimelineItem.SessionItem -> 3
        is DayTimelineItem.NoteMarker -> 4
    }

    fun isoDayFromDateKey(dateKey: String, timeZone: TimeZone = TimeZone.getDefault()): Int {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = dateKeyToMiddayMillis(dateKey, timeZone)
        }
        return OccurrenceEngine.calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun dateKeyToMiddayMillis(dateKey: String, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val parts = dateKey.split("-")
        if (parts.size != 3) return System.currentTimeMillis()
        val cal = Calendar.getInstance(timeZone).apply {
            set(
                parts[0].toIntOrNull() ?: 2026,
                ((parts[1].toIntOrNull() ?: 1) - 1).coerceIn(0, 11),
                (parts[2].toIntOrNull() ?: 1).coerceIn(1, 31),
                12, 0, 0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun dayBoundsMillis(dateKey: String, timeZone: TimeZone = TimeZone.getDefault()): Pair<Long, Long> {
        val parts = dateKey.split("-")
        val cal = Calendar.getInstance(timeZone).apply {
            if (parts.size == 3) {
                set(
                    parts[0].toIntOrNull() ?: 2026,
                    ((parts[1].toIntOrNull() ?: 1) - 1).coerceIn(0, 11),
                    (parts[2].toIntOrNull() ?: 1).coerceIn(1, 31),
                    0, 0, 0
                )
            } else {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        return start to cal.timeInMillis
    }

    fun shiftDateKey(dateKey: String, daysDelta: Int, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = dateKeyToMiddayMillis(dateKey, timeZone)
            add(Calendar.DAY_OF_YEAR, daysDelta)
        }
        return ActivityProgressCalculator.dateKey(cal.timeInMillis, timeZone)
    }

    fun buildWeekRibbon(
        anchorDateKey: String,
        selectedDateKey: String,
        todayDateKey: String,
        allBlocks: List<TimeBlockEntity>,
        allSessions: List<SessionEntity>,
        occurrenceEngine: OccurrenceEngine = OccurrenceEngine(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<WeekRibbonDay> {
        val anchorMillis = dateKeyToMiddayMillis(anchorDateKey, timeZone)
        val (weekStart, _) = ActivityProgressCalculator.weekBounds(anchorMillis, timeZone)
        val sessionDateKeys = allSessions.mapTo(HashSet()) { ActivityProgressCalculator.dateKey(it.startTime, timeZone) }
        val letters = listOf("M", "T", "W", "T", "F", "S", "S")
        return (0..6).map { offset ->
            val key = shiftDateKey(weekStart, offset, timeZone)
            val iso = offset + 1
            val cal = Calendar.getInstance(timeZone).apply {
                timeInMillis = dateKeyToMiddayMillis(key, timeZone)
            }
            val blocksOnDay = occurrenceEngine.blocksForDay(allBlocks, iso, key).any { it.isEnabled }
            WeekRibbonDay(
                dateKey = key,
                isoDay = iso,
                dayLetter = letters[offset],
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                isToday = key == todayDateKey,
                isSelected = key == selectedDateKey,
                hasBlocks = blocksOnDay,
                hasFocus = key in sessionDateKeys
            )
        }
    }

    fun formatMinute(minuteOfDay: Int, is24Hour: Boolean = false): String {
        val clamped = minuteOfDay.coerceIn(0, 1439)
        val h24 = clamped / 60
        val m = clamped % 60
        if (is24Hour) return "%02d:%02d".format(h24, m)
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "%d:%02d %s".format(h12, m, amPm)
    }
}
