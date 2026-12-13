package com.focusforge.app.scheduling

import com.focusforge.app.data.local.entity.ActivityLogEntity
import com.focusforge.app.data.local.entity.ActivityLogSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class BadHabitReportAnalyzerTest {

    @Test
    fun detectsRegularSlipWeekdaysAndFiltersCorrectly() {
        val logs = listOf(
            // Habit 1 slips repeatedly on Saturdays & Sundays (2026-12-05 Sat, 12-06 Sun, 12-12 Sat, 12-13 Sun)
            ActivityLogEntity(activityId = 10L, date = "2026-12-05", source = ActivityLogSource.QUICK_TAP.name),
            ActivityLogEntity(activityId = 10L, date = "2026-12-06", source = ActivityLogSource.QUICK_TAP.name),
            ActivityLogEntity(activityId = 10L, date = "2026-12-12", source = ActivityLogSource.QUICK_TAP.name),
            ActivityLogEntity(activityId = 10L, date = "2026-12-13", source = ActivityLogSource.QUICK_TAP.name),
            // One isolated Monday resisted log shouldn't count as regular slip day
            ActivityLogEntity(activityId = 10L, date = "2026-12-07", source = ActivityLogSource.RESISTED.name),
            // One-off Wednesday slip shouldn't override repeated weekend days
            ActivityLogEntity(activityId = 10L, date = "2026-12-09", source = ActivityLogSource.QUICK_TAP.name)
        )

        val isoDays = BadHabitReportAnalyzer.regularOccurrenceIsoDays(logs, 10L)
        assertEquals(setOf(6, 7), isoDays)
        assertEquals("Sat, Sun", BadHabitReportAnalyzer.formatWeekdays(isoDays))

        assertTrue(BadHabitReportAnalyzer.matchesSelectedWeekdays(isoDays, emptySet()))
        assertTrue(BadHabitReportAnalyzer.matchesSelectedWeekdays(isoDays, setOf(6)))
        assertFalse(BadHabitReportAnalyzer.matchesSelectedWeekdays(isoDays, setOf(1, 2)))
    }

    @Test
    fun weeklyBoundsSpansSevenInclusiveDays() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 13, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val (startKey, endKey, label) = BadHabitReportAnalyzer.weeklyBounds(cal.timeInMillis)
        assertEquals("2026-12-07", startKey)
        assertEquals("2026-12-13", endKey)
        assertTrue(label.contains("2026"))
    }
}
