package com.focusforge.app.scheduling

import com.focusforge.app.data.local.entity.ActivityEntity
import com.focusforge.app.data.local.entity.ActivityGoalHistoryEntity
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.data.local.entity.ActivityLogEntity
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.BlockRunEntity
import com.focusforge.app.data.local.entity.BlockTrackingMode
import com.focusforge.app.data.local.entity.TimeBlockEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class Phase45SchedulingTest {

    private val engine = OccurrenceEngine()
    private val utc = TimeZone.getTimeZone("UTC")

    private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(utc).apply {
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `overnight sleep block is active before and after midnight and splits segments`() {
        val sleep = TimeBlockEntity(
            id = 1L,
            name = "Sleep",
            blockType = BlockType.SLEEP.name,
            daysOfWeek = "1", // Monday 22:30 -> Tuesday 06:30
            startMinuteOfDay = 22 * 60 + 30,
            endMinuteOfDay = 6 * 60 + 30
        )
        assertTrue(sleep.isOvernight)
        assertEquals(480, sleep.durationMinutes)

        // Monday 2026-11-30 23:15 -> active
        assertNotNull(engine.activeBlockNow(listOf(sleep), utcMillis(2026, 11, 30, 23, 15), utc))
        // Tuesday 2026-12-01 05:00 -> active (overnight spillover)
        assertNotNull(engine.activeBlockNow(listOf(sleep), utcMillis(2026, 12, 1, 5, 0), utc))
        // Tuesday 2026-12-01 06:30 -> ended
        assertNull(engine.activeBlockNow(listOf(sleep), utcMillis(2026, 12, 1, 6, 30), utc))

        // Tuesday 05:00 -> next transition is Tuesday 06:30
        assertEquals(
            utcMillis(2026, 12, 1, 6, 30),
            engine.nextTransition(listOf(sleep), utcMillis(2026, 12, 1, 5, 0), utc)
        )

        // Visual segments on Monday and Tuesday
        val monSegs = engine.segmentsForDay(listOf(sleep), 1)
        assertEquals(1, monSegs.size)
        assertEquals(22 * 60 + 30, monSegs[0].startMinute)
        assertEquals(1440, monSegs[0].endMinute)

        val tueSegs = engine.segmentsForDay(listOf(sleep), 2)
        assertEquals(1, tueSegs.size)
        assertEquals(0, tueSegs[0].startMinute)
        assertEquals(6 * 60 + 30, tueSegs[0].endMinute)
        assertTrue(tueSegs[0].isOvernightContinuation)
    }

    @Test
    fun `overnight overlap detects conflict on next morning`() {
        val sleep = TimeBlockEntity(
            id = 1L,
            name = "Sleep",
            blockType = BlockType.SLEEP.name,
            daysOfWeek = "1",
            startMinuteOfDay = 22 * 60 + 30,
            endMinuteOfDay = 6 * 60 + 30
        )
        val earlyTue = TimeBlockEntity(
            id = 2L,
            name = "Early Run",
            blockType = BlockType.BREAK.name,
            daysOfWeek = "2",
            startMinuteOfDay = 6 * 60,
            endMinuteOfDay = 7 * 60
        )
        val afterSleepTue = earlyTue.copy(id = 3L, startMinuteOfDay = 6 * 60 + 30, endMinuteOfDay = 7 * 60 + 30)

        assertTrue(engine.hasOverlap(earlyTue, listOf(sleep)))
        assertFalse(engine.hasOverlap(afterSleepTue, listOf(sleep)))
    }

    @Test
    fun `attendance preselection requires at least half of block duration`() {
        assertEquals(BlockAttendance.ATTENDED, ActivityProgressCalculator.recommendedAttendance(30, 60))
        assertEquals(BlockAttendance.ATTENDED, ActivityProgressCalculator.recommendedAttendance(45, 60))
        assertEquals(BlockAttendance.UNANSWERED, ActivityProgressCalculator.recommendedAttendance(29, 60))
    }

    @Test
    fun `sleep minutes calculation handles overnight wrap`() {
        // 22:45 -> 06:15 = 7h 30m = 450m
        assertEquals(450, ActivityProgressCalculator.computeSleepMinutes(22 * 60 + 45, 6 * 60 + 15))
        // 01:00 -> 08:30 = 7h 30m = 450m
        assertEquals(450, ActivityProgressCalculator.computeSleepMinutes(60, 8 * 60 + 30))
    }

    @Test
    fun `weekly activity progress and next goal card respect week bounds and dismissal`() {
        val activity = ActivityEntity(
            id = 5L,
            name = "Reading",
            goalType = ActivityGoalType.TIMES_PER_WEEK.name,
            goalValue = 3
        )
        // Wednesday 2026-12-02 -> week is 2026-11-30 (Mon) .. 2026-12-06 (Sun)
        val (weekStart, weekEnd) = ActivityProgressCalculator.weekBounds(utcMillis(2026, 12, 2, 12, 0), utc)
        assertEquals("2026-11-30", weekStart)
        assertEquals("2026-12-06", weekEnd)

        val logs = listOf(
            ActivityLogEntity(id = 1L, activityId = 5L, date = "2026-11-29"), // previous week - excluded
            ActivityLogEntity(id = 2L, activityId = 5L, date = "2026-11-30"),
            ActivityLogEntity(id = 3L, activityId = 5L, date = "2026-12-01"),
            ActivityLogEntity(id = 4L, activityId = 5L, date = "2026-12-02")
        )

        val progress = ActivityProgressCalculator.computeWeeklyProgress(activity, logs, weekStart, weekEnd)
        assertEquals(3, progress)
        assertTrue(ActivityProgressCalculator.isNextGoalDue(activity, progress, null))

        // Dismissal remembered for that week
        val dismissed = ActivityGoalHistoryEntity(
            activityId = 5L,
            weekStart = weekStart,
            goalValue = 3,
            dismissedAt = 123456L
        )
        assertFalse(ActivityProgressCalculator.isNextGoalDue(activity, progress, dismissed))
    }

    @Test
    fun `streakCalculator returns zero when no blocks completed and counts consecutive days`() {
        val now = utcMillis(2026, 12, 3, 14, 0) // 2026-12-03
        val emptyStreak = StreakCalculator.calculate(emptyList(), now, utc)
        assertEquals(0, emptyStreak.currentStreakDays)
        assertEquals(0, emptyStreak.longestStreakDays)

        val unansweredOnly = listOf(
            BlockRunEntity(id = 1L, blockId = 1L, date = "2026-12-03", startedAt = now, attendance = "UNANSWERED")
        )
        assertEquals(0, StreakCalculator.calculate(unansweredOnly, now, utc).currentStreakDays)

        val consecutiveRuns = listOf(
            BlockRunEntity(id = 2L, blockId = 1L, date = "2026-12-01", startedAt = now, attendance = "ATTENDED"),
            BlockRunEntity(id = 3L, blockId = 1L, date = "2026-12-02", startedAt = now, attendance = "PARTLY"),
            BlockRunEntity(id = 4L, blockId = 1L, date = "2026-12-03", startedAt = now, attendance = "ATTENDED")
        )
        val summary = StreakCalculator.calculate(consecutiveRuns, now, utc)
        assertEquals(3, summary.currentStreakDays)
        assertEquals(3, summary.longestStreakDays)
        assertEquals(3, summary.totalCompletedBlocks)

        // Broken streak: missed 2026-12-02
        val brokenRuns = listOf(
            BlockRunEntity(id = 5L, blockId = 1L, date = "2026-11-29", startedAt = now, attendance = "ATTENDED"),
            BlockRunEntity(id = 6L, blockId = 1L, date = "2026-11-30", startedAt = now, attendance = "ATTENDED"),
            BlockRunEntity(id = 7L, blockId = 1L, date = "2026-12-03", startedAt = now, attendance = "ATTENDED")
        )
        val brokenSummary = StreakCalculator.calculate(brokenRuns, now, utc)
        assertEquals(1, brokenSummary.currentStreakDays)
        assertEquals(2, brokenSummary.longestStreakDays)
    }

    @Test
    fun `temporary specificDate block resolves only on its matching date`() {
        val tempBlock = TimeBlockEntity(
            id = 99L,
            name = "Today Sprint",
            blockType = BlockType.SHORT_BREAK.name,
            daysOfWeek = "",
            specificDate = "2026-12-03",
            startMinuteOfDay = 10 * 60,
            endMinuteOfDay = 10 * 60 + 15,
            isEnabled = true
        )
        val onDate = engine.activeBlockNow(listOf(tempBlock), utcMillis(2026, 12, 3, 10, 5), utc)
        assertNotNull(onDate)
        assertEquals("Today Sprint", onDate?.name)
        assertEquals(BlockType.SHORT_BREAK.name, onDate?.blockType)

        val offDate = engine.activeBlockNow(listOf(tempBlock), utcMillis(2026, 12, 4, 10, 5), utc)
        assertNull(offDate)
    }

    @Test
    fun `edited recurring block with preserved createdAt stays visible on earlier dates in month`() {
        val editedBlock = TimeBlockEntity(
            id = 201L,
            name = "Evening Study (Edited)",
            blockType = BlockType.DEEP_WORK.name,
            daysOfWeek = "1,2,3,4,5,6,7",
            specificDate = null,
            startMinuteOfDay = 19 * 60,
            endMinuteOfDay = 21 * 60,
            isEnabled = true,
            createdAt = utcMillis(2026, 12, 1, 9, 0)
        )
        val earlierInMonth = engine.blocksForDay(listOf(editedBlock), isoDayOfWeek = 3, targetDateKey = "2026-12-02")
        assertEquals(1, earlierInMonth.size)
        assertEquals("Evening Study (Edited)", earlierInMonth.first().name)
    }

    @Test
    fun `findOverlap ignores non-window one-tap blocks`() {
        val oneTapBlock = TimeBlockEntity(
            id = 301L,
            name = "Done Check",
            blockType = BlockType.SHALLOW_WORK.name,
            trackingMode = BlockTrackingMode.DONE_ONLY.name,
            daysOfWeek = "1,2,3,4,5",
            startMinuteOfDay = 10 * 60,
            endMinuteOfDay = 10 * 60 + 15,
            isEnabled = true
        )
        val windowBlock = TimeBlockEntity(
            id = 302L,
            name = "Deep Coding",
            blockType = BlockType.DEEP_WORK.name,
            trackingMode = BlockTrackingMode.WINDOW.name,
            daysOfWeek = "1,2,3,4,5",
            startMinuteOfDay = 9 * 60,
            endMinuteOfDay = 11 * 60,
            isEnabled = true
        )
        val overlap = engine.findOverlap(
            candidate = oneTapBlock,
            existing = listOf(windowBlock)
        )
        assertNull(overlap)
    }

    @Test
    fun `five-year calendar day count returns exact 1825, 1826 or 1827 days across leap years`() {
        assertEquals(365, com.focusforge.app.ui.calendar.daysInCalendarYear(2026))
        assertEquals(366, com.focusforge.app.ui.calendar.daysInCalendarYear(2024))
        assertEquals(366, com.focusforge.app.ui.calendar.daysInCalendarYear(2028))
        assertEquals(1826, com.focusforge.app.ui.calendar.totalDaysInFiveYears(2026))
        assertEquals(1827, com.focusforge.app.ui.calendar.totalDaysInFiveYears(2024))
        assertEquals(1825, com.focusforge.app.ui.calendar.totalDaysInFiveYears(2097))
    }

    @Test
    fun `shield block duration formats exact hours and minutes and merges intervals`() {
        val merged = com.focusforge.app.data.repository.ShieldBlockDurationTracker.mergeAndPrune(
            listOf(
                com.focusforge.app.data.repository.ShieldBlockDurationTracker.EpochRange(0L, 60L * 60_000L),
                com.focusforge.app.data.repository.ShieldBlockDurationTracker.EpochRange(30L * 60_000L, 95L * 60_000L)
            ),
            minKeepEnd = 0L
        )
        val totalMs = merged.sumOf { it.end - it.start }
        assertEquals("1h 35m", com.focusforge.app.data.repository.ShieldBlockDurationTracker.formatHoursMinutes(totalMs))
    }
}
