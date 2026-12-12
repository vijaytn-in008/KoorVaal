package com.focusforge.app.scheduling

import com.focusforge.app.data.local.entity.ActivityEntity
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.data.local.entity.ActivityLogEntity
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.BlockRunEntity
import com.focusforge.app.data.local.entity.BlockTrackingMode
import com.focusforge.app.data.local.entity.SessionEntity
import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TaskPriority
import com.focusforge.app.data.local.entity.TaskStatus
import com.focusforge.app.data.local.entity.TimeBlockEntity
import com.focusforge.app.data.model.SessionType
import com.focusforge.app.data.repository.DailyNoteEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DayTimelineAggregatorTest {

    private val tz: TimeZone = TimeZone.getTimeZone("UTC")

    private fun epochFor(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(tz).apply {
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `chronological ordering places sleep now blocks sessions and notes in sequence`() {
        val todayKey = "2026-12-06"
        val nowMs = epochFor(2026, 12, 6, 10, 30) // 10:30 UTC (Sunday, ISO 7)
        val createdPast = epochFor(2026, 12, 1, 8, 0)

        val blocks = listOf(
            TimeBlockEntity(
                id = 1,
                name = "Sleep",
                blockType = BlockType.SLEEP.name,
                daysOfWeek = "6,7",
                startMinuteOfDay = 23 * 60,
                endMinuteOfDay = 6 * 60 + 30,
                createdAt = createdPast
            ),
            TimeBlockEntity(
                id = 2,
                name = "Morning Deep Focus",
                blockType = BlockType.DEEP_WORK.name,
                daysOfWeek = "7",
                startMinuteOfDay = 9 * 60,
                endMinuteOfDay = 11 * 60,
                createdAt = createdPast
            ),
            TimeBlockEntity(
                id = 3,
                name = "Afternoon Review",
                blockType = BlockType.SHALLOW_WORK.name,
                daysOfWeek = "7",
                startMinuteOfDay = 14 * 60,
                endMinuteOfDay = 15 * 60,
                createdAt = createdPast
            )
        )
        val sessions = listOf(
            SessionEntity(
                id = 11,
                subject = "Compilers",
                topic = "Lexer",
                startTime = epochFor(2026, 12, 6, 9, 15),
                durationMin = 45,
                focusRating = 5,
                type = SessionType.DEEP
            )
        )
        val notes = listOf(
            DailyNoteEntry(
                id = "n1",
                dateKey = todayKey,
                topic = "Win",
                text = "Finished parser",
                createdAt = epochFor(2026, 12, 6, 11, 5)
            )
        )

        val snap = DayTimelineAggregator.build(
            selectedDateKey = todayKey,
            todayDateKey = todayKey,
            nowMillis = nowMs,
            allBlocks = blocks,
            customCategories = emptyList(),
            runsOnDate = emptyList(),
            sleepLogsOnDate = emptyList(),
            sessionsOnDate = sessions,
            allTasks = emptyList(),
            activeActivities = emptyList(),
            allActivityLogs = emptyList(),
            notesOnDate = notes,
            skipReasonsByBlockId = emptyMap(),
            startedBlockIdsOnDate = setOf(2L),
            isWholeDaySkipped = false,
            streakDays = 4,
            timeZone = tz
        )

        val items = snap.timelineItems
        assertTrue(items[0] is DayTimelineItem.SleepBand)
        assertTrue(items[1] is DayTimelineItem.TimeBlockItem)
        assertTrue((items[1] as DayTimelineItem.TimeBlockItem).isNow)
        assertTrue((items[1] as DayTimelineItem.TimeBlockItem).isExplicitlyStarted)
        assertTrue(items[2] is DayTimelineItem.SessionItem)
        assertTrue(items[3] is DayTimelineItem.NowMarker)
        assertTrue(items[4] is DayTimelineItem.NoteMarker)
        assertTrue(items[5] is DayTimelineItem.TimeBlockItem)
        assertTrue((items[5] as DayTimelineItem.TimeBlockItem).isNext)
        assertEquals(45, snap.summary.focusMinutes)
        assertEquals(4, snap.summary.streakDays)
        assertEquals(180, snap.summary.plannedBlockMinutes)
    }

    @Test
    fun `skipped block excludes planned minutes and past day is read-only without NowMarker`() {
        val todayKey = "2026-12-06"
        val pastKey = "2026-12-05"
        val nowMs = epochFor(2026, 12, 6, 10, 0)
        val createdPast = epochFor(2026, 12, 1, 8, 0)

        val blocks = listOf(
            TimeBlockEntity(
                id = 10,
                name = "Skipped Block",
                blockType = BlockType.DEEP_WORK.name,
                daysOfWeek = "6",
                startMinuteOfDay = 9 * 60,
                endMinuteOfDay = 10 * 60,
                createdAt = createdPast
            ),
            TimeBlockEntity(
                id = 11,
                name = "Active Study",
                blockType = BlockType.DEEP_WORK.name,
                daysOfWeek = "6",
                startMinuteOfDay = 11 * 60,
                endMinuteOfDay = 12 * 60,
                createdAt = createdPast
            )
        )

        val snap = DayTimelineAggregator.build(
            selectedDateKey = pastKey,
            todayDateKey = todayKey,
            nowMillis = nowMs,
            allBlocks = blocks,
            customCategories = emptyList(),
            runsOnDate = emptyList(),
            sleepLogsOnDate = emptyList(),
            sessionsOnDate = emptyList(),
            allTasks = emptyList(),
            activeActivities = emptyList(),
            allActivityLogs = emptyList(),
            notesOnDate = emptyList(),
            skipReasonsByBlockId = mapOf(10L to "Rescheduled to later"),
            startedBlockIdsOnDate = emptySet(),
            isWholeDaySkipped = false,
            streakDays = 2,
            timeZone = tz
        )

        assertTrue(snap.summary.isReadOnlyPastDay)
        assertFalse(snap.summary.isToday)
        assertTrue(snap.timelineItems.none { it is DayTimelineItem.NowMarker })
        assertEquals(60, snap.summary.plannedBlockMinutes)
        val skippedItem = snap.timelineItems.filterIsInstance<DayTimelineItem.TimeBlockItem>().first { it.segment.block.id == 10L }
        assertTrue(skippedItem.isSkipped)
        assertEquals("Rescheduled to later", skippedItem.skipReason)
    }

    @Test
    fun `anytime lane excludes AVOID_ZERO activities and respects filters`() {
        val todayKey = "2026-12-06"
        val nowMs = epochFor(2026, 12, 6, 10, 0)
        val activities = listOf(
            ActivityEntity(id = 1, name = "Reading", goalType = ActivityGoalType.TIMES_PER_WEEK.name, goalValue = 5),
            ActivityEntity(id = 2, name = "Secret Vault Habit", goalType = ActivityGoalType.AVOID_ZERO.name, goalValue = 0)
        )
        val logs = listOf(
            ActivityLogEntity(id = 1, activityId = 1, date = todayKey),
            ActivityLogEntity(id = 2, activityId = 1, date = todayKey)
        )
        val tasks = listOf(
            TaskEntity(id = 100, title = "Unscheduled Inbox", dueDate = null, status = TaskStatus.OPEN.name),
            TaskEntity(id = 101, title = "Scheduled Task", dueDate = todayKey, scheduledBlockId = 5L, status = TaskStatus.OPEN.name)
        )

        val allSnap = DayTimelineAggregator.build(
            selectedDateKey = todayKey,
            todayDateKey = todayKey,
            nowMillis = nowMs,
            allBlocks = emptyList(),
            customCategories = emptyList(),
            runsOnDate = emptyList(),
            sleepLogsOnDate = emptyList(),
            sessionsOnDate = emptyList(),
            allTasks = tasks,
            activeActivities = activities,
            allActivityLogs = logs,
            notesOnDate = emptyList(),
            skipReasonsByBlockId = emptyMap(),
            startedBlockIdsOnDate = emptySet(),
            isWholeDaySkipped = false,
            streakDays = 1,
            activeFilter = TimelineFilter.ALL,
            timeZone = tz
        )

        assertEquals(1, allSnap.anytimeActivities.size)
        assertEquals("Reading", allSnap.anytimeActivities.first().activity.name)
        assertEquals(2, allSnap.anytimeActivities.first().progress)
        assertEquals(1, allSnap.anytimeTasks.size)
        assertEquals("Unscheduled Inbox", allSnap.anytimeTasks.first().task.title)

        val notesOnlySnap = DayTimelineAggregator.build(
            selectedDateKey = todayKey,
            todayDateKey = todayKey,
            nowMillis = nowMs,
            allBlocks = emptyList(),
            customCategories = emptyList(),
            runsOnDate = emptyList(),
            sleepLogsOnDate = emptyList(),
            sessionsOnDate = emptyList(),
            allTasks = tasks,
            activeActivities = activities,
            allActivityLogs = logs,
            notesOnDate = listOf(DailyNoteEntry(id = "n1", dateKey = todayKey, text = "Test", createdAt = nowMs)),
            skipReasonsByBlockId = emptyMap(),
            startedBlockIdsOnDate = emptySet(),
            isWholeDaySkipped = false,
            streakDays = 1,
            activeFilter = TimelineFilter.NOTES,
            timeZone = tz
        )

        assertTrue(notesOnlySnap.anytimeTasks.isEmpty())
        assertTrue(notesOnlySnap.anytimeActivities.isEmpty())
        assertEquals(1, notesOnlySnap.timelineItems.size)
        assertTrue(notesOnlySnap.timelineItems.first() is DayTimelineItem.NoteMarker)
    }

    @Test
    fun `bad activity tracks slips separately from resisted logs`() {
        val today = "2026-12-06"
        val yesterday = "2026-12-05"
        val badHabit = ActivityEntity(
            id = 42L,
            name = "Impulse Scroll",
            goalType = ActivityGoalType.AVOID_ZERO.name,
            goalValue = 0
        )
        val logs = listOf(
            ActivityLogEntity(
                id = 1L,
                activityId = 42L,
                date = today,
                source = com.focusforge.app.data.local.entity.ActivityLogSource.RESISTED.name
            ),
            ActivityLogEntity(
                id = 2L,
                activityId = 42L,
                date = today,
                source = com.focusforge.app.data.local.entity.ActivityLogSource.RESISTED.name
            ),
            ActivityLogEntity(
                id = 3L,
                activityId = 42L,
                date = today,
                source = com.focusforge.app.data.local.entity.ActivityLogSource.QUICK_TAP.name
            ),
            ActivityLogEntity(
                id = 4L,
                activityId = 42L,
                date = yesterday,
                source = com.focusforge.app.data.local.entity.ActivityLogSource.QUICK_TAP.name
            ),
            ActivityLogEntity(
                id = 5L,
                activityId = 42L,
                date = yesterday,
                source = com.focusforge.app.data.local.entity.ActivityLogSource.RESISTED.name
            )
        )

        assertEquals(1, ActivityProgressCalculator.computeWeeklyProgress(badHabit, logs, today, today))
        assertEquals(2, ActivityProgressCalculator.computeResistedCount(badHabit, logs, today, today))
        assertEquals(2, ActivityProgressCalculator.computeTotalSlips(badHabit, logs))
        assertEquals(3, ActivityProgressCalculator.computeTotalResisted(badHabit, logs))
    }

    @Test
    fun `anytime activity chip tracks todayProgress separately from weekly period progress`() {
        val todayKey = "2026-12-06"
        val earlierInWeek = "2026-12-03"
        val nowMs = epochFor(2026, 12, 6, 15, 0)
        val activities = listOf(
            ActivityEntity(id = 7L, name = "Deep Reading", goalType = ActivityGoalType.MINUTES_PER_WEEK.name, goalValue = 120)
        )
        val logs = listOf(
            ActivityLogEntity(id = 1L, activityId = 7L, date = earlierInWeek, minutes = 45),
            ActivityLogEntity(id = 2L, activityId = 7L, date = todayKey, minutes = 30)
        )

        val snap = DayTimelineAggregator.build(
            selectedDateKey = todayKey,
            todayDateKey = todayKey,
            nowMillis = nowMs,
            allBlocks = emptyList(),
            customCategories = emptyList(),
            runsOnDate = emptyList(),
            sleepLogsOnDate = emptyList(),
            sessionsOnDate = emptyList(),
            allTasks = emptyList(),
            activeActivities = activities,
            allActivityLogs = logs,
            notesOnDate = emptyList(),
            skipReasonsByBlockId = emptyMap(),
            startedBlockIdsOnDate = emptySet(),
            isWholeDaySkipped = false,
            streakDays = 1,
            timeZone = tz
        )

        assertEquals(1, snap.anytimeActivities.size)
        val chip = snap.anytimeActivities.first()
        assertEquals(75, chip.progress)
        assertEquals(30, chip.todayProgress)
        assertFalse(chip.isGoalMet)
    }

    @Test
    fun `one-tap tracking blocks suppress isNow and match runs by scheduledStartMinute`() {
        val todayKey = "2026-12-06"
        val nowMs = epochFor(2026, 12, 6, 9, 5) // Sunday (iso 7), 09:05
        val startOnlyBlock = TimeBlockEntity(
            id = 51L,
            name = "Morning Wake Tap",
            blockType = BlockType.DEEP_WORK.name,
            trackingMode = BlockTrackingMode.START_ONLY.name,
            daysOfWeek = "1,2,3,4,5,6,7",
            startMinuteOfDay = 9 * 60,
            endMinuteOfDay = 9 * 60 + 15,
            isEnabled = true,
            createdAt = epochFor(2026, 12, 1, 8, 0)
        )
        val morningRun = BlockRunEntity(
            id = 101L,
            blockId = 51L,
            date = todayKey,
            startedAt = nowMs,
            scheduledStartMinute = 9 * 60,
            attendance = BlockAttendance.PARTLY.name
        )

        val snap = DayTimelineAggregator.build(
            selectedDateKey = todayKey,
            todayDateKey = todayKey,
            nowMillis = nowMs,
            allBlocks = listOf(startOnlyBlock),
            customCategories = emptyList(),
            runsOnDate = listOf(morningRun),
            sleepLogsOnDate = emptyList(),
            sessionsOnDate = emptyList(),
            allTasks = emptyList(),
            activeActivities = emptyList(),
            allActivityLogs = emptyList(),
            notesOnDate = emptyList(),
            skipReasonsByBlockId = emptyMap(),
            startedBlockIdsOnDate = emptySet(),
            isWholeDaySkipped = false,
            streakDays = 0,
            timeZone = tz
        )

        val blockItems = snap.timelineItems.filterIsInstance<DayTimelineItem.TimeBlockItem>()
        assertEquals(1, blockItems.size)
        val item = blockItems.first()
        assertEquals(BlockTrackingMode.START_ONLY, item.trackingMode)
        assertFalse(item.isNow)
        assertFalse(item.isNext)
        assertEquals(morningRun.id, item.run?.id)
    }

    @Test
    fun `anytime tasks sort by TaskPriority order`() {
        val todayKey = "2026-12-06"
        val nowMs = epochFor(2026, 12, 6, 10, 0)
        val tasks = listOf(
            TaskEntity(id = 1L, title = "Low", dueDate = todayKey, priority = TaskPriority.LATER.name, createdAt = 300L),
            TaskEntity(id = 2L, title = "Urgent Now", dueDate = todayKey, priority = TaskPriority.DO_NOW.name, createdAt = 100L),
            TaskEntity(id = 3L, title = "Deep Plan", dueDate = todayKey, priority = TaskPriority.PLAN.name, createdAt = 200L)
        )

        val snap = DayTimelineAggregator.build(
            selectedDateKey = todayKey,
            todayDateKey = todayKey,
            nowMillis = nowMs,
            allBlocks = emptyList(),
            customCategories = emptyList(),
            runsOnDate = emptyList(),
            sleepLogsOnDate = emptyList(),
            sessionsOnDate = emptyList(),
            allTasks = tasks,
            activeActivities = emptyList(),
            allActivityLogs = emptyList(),
            notesOnDate = emptyList(),
            skipReasonsByBlockId = emptyMap(),
            startedBlockIdsOnDate = emptySet(),
            isWholeDaySkipped = false,
            streakDays = 0,
            timeZone = tz
        )

        assertEquals(listOf("Urgent Now", "Deep Plan", "Low"), snap.anytimeTasks.map { it.task.title })
    }

    @Test
    fun `bad activity CLEAN_DAY logs are tracked cleanly and excluded from slips`() {
        val today = "2026-12-09"
        val badHabit = ActivityEntity(
            id = 88L,
            name = "Late Night Snacking",
            goalType = ActivityGoalType.AVOID_ZERO.name,
            goalValue = 0
        )
        val logs = listOf(
            ActivityLogEntity(
                id = 1L,
                activityId = 88L,
                date = today,
                source = com.focusforge.app.data.local.entity.ActivityLogSource.CLEAN_DAY.name
            ),
            ActivityLogEntity(
                id = 2L,
                activityId = 88L,
                date = today,
                source = com.focusforge.app.data.local.entity.ActivityLogSource.RESISTED.name
            ),
            ActivityLogEntity(
                id = 3L,
                activityId = 88L,
                date = "2026-12-08",
                source = com.focusforge.app.data.local.entity.ActivityLogSource.QUICK_TAP.name
            )
        )
        assertEquals(0, ActivityProgressCalculator.computeWeeklyProgress(badHabit, logs, today, today))
        assertEquals(1, ActivityProgressCalculator.computeCleanDayCount(badHabit, logs, today, today))
        assertEquals(1, ActivityProgressCalculator.computeResistedCount(badHabit, logs, today, today))
        assertEquals(1, ActivityProgressCalculator.computeTotalSlips(badHabit, logs))
        assertEquals(1, ActivityProgressCalculator.computeTotalCleanDays(badHabit, logs))
    }

    @Test
    fun `premiumIconCatalog resolves stored icon keys, legacy emojis, and activity keywords`() {
        val gym = com.focusforge.app.ui.components.PremiumIconCatalog.resolveIcon("icon:gym")
        assertEquals("gym", gym.key)

        val legacyFocus = com.focusforge.app.ui.components.PremiumIconCatalog.resolveIcon("🧠")
        assertEquals("deep_focus", legacyFocus.key)

        val keywordRun = com.focusforge.app.ui.components.PremiumIconCatalog.resolveIcon(null, "Morning Run")
        assertEquals("run", keywordRun.key)

        assertTrue(com.focusforge.app.ui.components.PremiumIconCatalog.habitTemplates.any { it.isQuitHabit })
        assertTrue(com.focusforge.app.ui.components.PremiumIconCatalog.habitTemplates.any { !it.isQuitHabit })
    }

    @Test
    fun `activity progress supports custom amounts such as 10000 steps and 90 minutes`() {
        val today = "2026-12-12"
        val stepsAct = ActivityEntity(
            id = 91L,
            name = "Steps",
            goalType = ActivityGoalType.TIMES_PER_DAY.name,
            goalValue = 10000,
            nextSteps = "steps"
        )
        val walkAct = ActivityEntity(
            id = 92L,
            name = "Deep Reading",
            goalType = ActivityGoalType.MINUTES_PER_DAY.name,
            goalValue = 90
        )
        val logs = listOf(
            ActivityLogEntity(id = 10L, activityId = 91L, date = today, minutes = null, count = 4500),
            ActivityLogEntity(id = 11L, activityId = 91L, date = today, minutes = null, count = 5500),
            ActivityLogEntity(id = 12L, activityId = 92L, date = today, minutes = 90, count = 1)
        )
        assertEquals(10000, ActivityProgressCalculator.computeWeeklyProgress(stepsAct, logs, today, today))
        assertEquals(90, ActivityProgressCalculator.computeWeeklyProgress(walkAct, logs, today, today))
    }

    @Test
    fun `day timeline keeps completed today tasks visible alongside open tasks`() {
        val todayKey = "2026-12-12"
        val nowMs = epochFor(2026, 12, 12, 11, 0)
        val tasks = listOf(
            TaskEntity(id = 1L, title = "Completed Today", dueDate = todayKey, status = TaskStatus.DONE.name, doneAt = nowMs),
            TaskEntity(id = 2L, title = "Remaining Today", dueDate = todayKey, status = TaskStatus.OPEN.name),
            TaskEntity(id = 3L, title = "Old Done Inbox", dueDate = null, status = TaskStatus.DONE.name, doneAt = epochFor(2026, 12, 1, 9, 0))
        )
        val snap = DayTimelineAggregator.build(
            selectedDateKey = todayKey,
            todayDateKey = todayKey,
            nowMillis = nowMs,
            allBlocks = emptyList(),
            customCategories = emptyList(),
            runsOnDate = emptyList(),
            sleepLogsOnDate = emptyList(),
            sessionsOnDate = emptyList(),
            allTasks = tasks,
            activeActivities = emptyList(),
            allActivityLogs = emptyList(),
            notesOnDate = emptyList(),
            skipReasonsByBlockId = emptyMap(),
            startedBlockIdsOnDate = emptySet(),
            isWholeDaySkipped = false,
            streakDays = 3,
            timeZone = tz
        )
        assertEquals(2, snap.anytimeTasks.size)
        assertEquals("Remaining Today", snap.anytimeTasks[0].task.title)
        assertFalse(snap.anytimeTasks[0].isDone)
        assertEquals("Completed Today", snap.anytimeTasks[1].task.title)
        assertTrue(snap.anytimeTasks[1].isDone)
    }

    @Test
    fun `recurring tasks match day of week, reset done state on next day, and someday tasks stay out of Today`() {
        val saturdayKey = "2026-12-12" // Saturday -> ISO 6
        val yesterdayMs = epochFor(2026, 12, 11, 18, 0) // Friday -> ISO 5
        val nowMs = epochFor(2026, 12, 12, 10, 0)
        val tasks = listOf(
            TaskEntity(
                id = 10L,
                title = "Stretch Daily",
                recurringDaysCsv = "5,6",
                status = TaskStatus.DONE.name,
                doneAt = yesterdayMs,
                labelsCsv = "Health,Quick Win"
            ),
            TaskEntity(
                id = 11L,
                title = "Learn Rust",
                isSomeday = true,
                status = TaskStatus.OPEN.name
            )
        )
        assertEquals(listOf("Health", "Quick Win"), tasks[0].parsedLabels())
        assertFalse(ActivityProgressCalculator.isTaskDoneOnDate(tasks[0], saturdayKey, tz))
        assertTrue(ActivityProgressCalculator.isTaskDoneOnDate(tasks[0], "2026-12-11", tz))

        val snap = DayTimelineAggregator.build(
            selectedDateKey = saturdayKey,
            todayDateKey = saturdayKey,
            nowMillis = nowMs,
            allBlocks = emptyList(),
            customCategories = emptyList(),
            runsOnDate = emptyList(),
            sleepLogsOnDate = emptyList(),
            sessionsOnDate = emptyList(),
            allTasks = tasks,
            activeActivities = emptyList(),
            allActivityLogs = emptyList(),
            notesOnDate = emptyList(),
            skipReasonsByBlockId = emptyMap(),
            startedBlockIdsOnDate = emptySet(),
            isWholeDaySkipped = false,
            streakDays = 2,
            timeZone = tz
        )
        assertEquals(1, snap.anytimeTasks.size)
        assertEquals("Stretch Daily", snap.anytimeTasks.first().task.title)
        assertFalse(snap.anytimeTasks.first().isDone)
    }
}
