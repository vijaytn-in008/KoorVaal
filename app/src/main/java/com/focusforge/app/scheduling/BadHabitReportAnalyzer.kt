package com.focusforge.app.scheduling

import com.focusforge.app.data.local.entity.ActivityLogEntity
import com.focusforge.app.data.local.entity.ActivityLogSource
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Pure Kotlin weekday & pattern analyzer for Weekly/Monthly/Yearly accountability reports.
 */
object BadHabitReportAnalyzer {

    private val shortWeekdays = mapOf(
        1 to "Mon",
        2 to "Tue",
        3 to "Wed",
        4 to "Thu",
        5 to "Fri",
        6 to "Sat",
        7 to "Sun"
    )

    fun isoWeekdayLabel(isoDay: Int): String = shortWeekdays[isoDay] ?: "Day"

    /**
     * Finds the ISO weekdays (`1..7`, Mon..Sun) on which a bad habit regularly occurs
     * (slips/urges). Uses days with >= 2 slip occurrences if any exist; otherwise includes
     * all observed slip weekdays (plus resisted days only if no slips occurred).
     */
    fun regularOccurrenceIsoDays(
        logs: List<ActivityLogEntity>,
        activityId: Long
    ): Set<Int> {
        val actLogs = logs.filter { !it.deleted && it.activityId == activityId }
        val slipLogs = actLogs.filter {
            it.source != ActivityLogSource.CLEAN_DAY.name && it.source != ActivityLogSource.RESISTED.name
        }
        val targetLogs = slipLogs.ifEmpty {
            actLogs.filter { it.source == ActivityLogSource.RESISTED.name }
        }
        if (targetLogs.isEmpty()) return emptySet()

        val countsByIso = mutableMapOf<Int, Int>()
        targetLogs.forEach { log ->
            val iso = DayTimelineAggregator.isoDayFromDateKey(log.date)
            countsByIso[iso] = (countsByIso[iso] ?: 0) + 1
        }
        val repeatedDays = countsByIso.filterValues { it >= 2 }.keys
        return if (repeatedDays.isNotEmpty()) repeatedDays.toSortedSet() else countsByIso.keys.toSortedSet()
    }

    fun formatWeekdays(isoDays: Set<Int>): String {
        if (isoDays.isEmpty()) return "No regular pattern yet"
        return isoDays.sorted().joinToString(", ") { isoWeekdayLabel(it) }
    }

    fun matchesSelectedWeekdays(
        habitIsoDays: Set<Int>,
        selectedWeekdays: Set<Int>
    ): Boolean {
        if (selectedWeekdays.isEmpty()) return true
        return habitIsoDays.any { it in selectedWeekdays }
    }

    /**
     * Builds exact inclusive `yyyy-MM-dd` bounds `(startKey, endKey, label)` for Weekly reports (last 7 days).
     */
    fun weeklyBounds(nowMillis: Long): Triple<String, String, String> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val prettyFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val endCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val startCal = (endCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -6) }
        val startKey = dateFmt.format(startCal.time)
        val endKey = dateFmt.format(endCal.time)
        val label = "${prettyFmt.format(startCal.time)} – ${prettyFmt.format(endCal.time)}, ${endCal.get(Calendar.YEAR)}"
        return Triple(startKey, endKey, label)
    }
}
