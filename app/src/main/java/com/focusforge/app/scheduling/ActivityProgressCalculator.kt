package com.focusforge.app.scheduling

import com.focusforge.app.data.local.entity.ActivityEntity
import com.focusforge.app.data.local.entity.ActivityGoalHistoryEntity
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.data.local.entity.ActivityLogEntity
import com.focusforge.app.data.local.entity.ActivityLogSource
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TaskStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure-Kotlin calculations for Activity weekly progress, attendance pre-selection,
 * sleep duration, and Next-Goal prompts.
 */
object ActivityProgressCalculator {

    fun dateKey(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = timeZone
        return sdf.format(millis)
    }

    /**
     * Returns ISO week start (Monday) yyyy-MM-dd and week end (Sunday) yyyy-MM-dd.
     */
    fun weekBounds(nowMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Pair<String, String> {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val iso = OccurrenceEngine.calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
        cal.add(Calendar.DAY_OF_YEAR, -(iso - 1))
        val start = dateKey(cal.timeInMillis, timeZone)
        cal.add(Calendar.DAY_OF_YEAR, 6)
        val end = dateKey(cal.timeInMillis, timeZone)
        return start to end
    }

    fun dayBounds(nowMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Pair<String, String> {
        val d = dateKey(nowMillis, timeZone)
        return d to d
    }

    fun monthBounds(nowMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Pair<String, String> {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = dateKey(cal.timeInMillis, timeZone)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val end = dateKey(cal.timeInMillis, timeZone)
        return start to end
    }

    fun periodBounds(
        goalType: String,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Triple<String, String, String> {
        return when (ActivityGoalType.entries.firstOrNull { it.name == goalType } ?: ActivityGoalType.NONE) {
            ActivityGoalType.TIMES_PER_DAY, ActivityGoalType.MINUTES_PER_DAY, ActivityGoalType.AVOID_ZERO -> {
                val (s, e) = dayBounds(nowMillis, timeZone)
                Triple(s, e, "today")
            }
            ActivityGoalType.TIMES_PER_MONTH, ActivityGoalType.MINUTES_PER_MONTH -> {
                val (s, e) = monthBounds(nowMillis, timeZone)
                Triple(s, e, "this month")
            }
            else -> {
                val (s, e) = weekBounds(nowMillis, timeZone)
                Triple(s, e, "this week")
            }
        }
    }

    /**
     * Computes progress strictly from [logs] in `weekStart..weekEnd` (or day/month bounds).
     */
    fun computeWeeklyProgress(
        activity: ActivityEntity,
        logs: List<ActivityLogEntity>,
        weekStart: String,
        weekEnd: String
    ): Int {
        val matching = logs.filter {
            !it.deleted &&
                it.activityId == activity.id &&
                it.date >= weekStart &&
                it.date <= weekEnd
        }
        return when (ActivityGoalType.entries.firstOrNull { it.name == activity.goalType } ?: ActivityGoalType.NONE) {
            ActivityGoalType.MINUTES_PER_DAY,
            ActivityGoalType.MINUTES_PER_WEEK,
            ActivityGoalType.MINUTES_PER_MONTH -> matching.sumOf { it.minutes ?: 0 }
            ActivityGoalType.AVOID_ZERO -> matching.count {
                it.source != ActivityLogSource.RESISTED.name &&
                    it.source != ActivityLogSource.CLEAN_DAY.name
            }
            else -> matching.sumOf { maxOf(1, it.count) }
        }
    }

    fun computeResistedCount(
        activity: ActivityEntity,
        logs: List<ActivityLogEntity>,
        weekStart: String,
        weekEnd: String
    ): Int {
        return logs.count {
            !it.deleted &&
                it.activityId == activity.id &&
                it.date >= weekStart &&
                it.date <= weekEnd &&
                it.source == ActivityLogSource.RESISTED.name
        }
    }

    fun computeCleanDayCount(
        activity: ActivityEntity,
        logs: List<ActivityLogEntity>,
        weekStart: String,
        weekEnd: String
    ): Int {
        return logs.count {
            !it.deleted &&
                it.activityId == activity.id &&
                it.date >= weekStart &&
                it.date <= weekEnd &&
                it.source == ActivityLogSource.CLEAN_DAY.name
        }
    }

    fun computeTotalSlips(activity: ActivityEntity, logs: List<ActivityLogEntity>): Int {
        return logs.count {
            !it.deleted &&
                it.activityId == activity.id &&
                it.source != ActivityLogSource.RESISTED.name &&
                it.source != ActivityLogSource.CLEAN_DAY.name
        }
    }

    fun computeTotalResisted(activity: ActivityEntity, logs: List<ActivityLogEntity>): Int {
        return logs.count {
            !it.deleted &&
                it.activityId == activity.id &&
                it.source == ActivityLogSource.RESISTED.name
        }
    }

    fun computeTotalCleanDays(activity: ActivityEntity, logs: List<ActivityLogEntity>): Int {
        return logs.count {
            !it.deleted &&
                it.activityId == activity.id &&
                it.source == ActivityLogSource.CLEAN_DAY.name
        }
    }

    fun isNextGoalDue(
        activity: ActivityEntity,
        weeklyProgress: Int,
        goalHistoryForCurrentWeek: ActivityGoalHistoryEntity?
    ): Boolean {
        val goal = activity.goalValue ?: return false
        if (goal <= 0) return false
        if (activity.goalType == ActivityGoalType.NONE.name ||
            activity.goalType == ActivityGoalType.AVOID_ZERO.name
        ) return false
        if (goalHistoryForCurrentWeek?.dismissedAt != null || goalHistoryForCurrentWeek?.nextGoalValue != null) {
            return false
        }
        return weeklyProgress >= goal
    }

    fun suggestedIncrease(goalType: String, currentGoal: Int): Int {
        val isMin = goalType.startsWith("MINUTES_")
        return when {
            isMin -> currentGoal + 15
            currentGoal >= 1000 -> currentGoal + 1000
            currentGoal >= 100 -> currentGoal + 50
            else -> currentGoal + 1
        }
    }

    fun suggestedLower(goalType: String, currentGoal: Int): Int {
        val isMin = goalType.startsWith("MINUTES_")
        return when {
            isMin -> (currentGoal - 15).coerceAtLeast(15)
            currentGoal >= 2000 -> (currentGoal - 1000).coerceAtLeast(1000)
            currentGoal >= 200 -> (currentGoal - 50).coerceAtLeast(50)
            else -> (currentGoal - 1).coerceAtLeast(1)
        }
    }

    /**
     * Pre-select ATTENDED when a focus session ran for at least half of the block duration.
     */
    fun recommendedAttendance(sessionMinutesDuringBlock: Int, blockDurationMinutes: Int): BlockAttendance {
        if (blockDurationMinutes <= 0) return BlockAttendance.UNANSWERED
        return if (sessionMinutesDuringBlock * 2 >= blockDurationMinutes) {
            BlockAttendance.ATTENDED
        } else {
            BlockAttendance.UNANSWERED
        }
    }

    /**
     * Computes actual sleep duration in minutes from asleep/awake timestamps (or minutes of day).
     */
    fun computeSleepMinutes(asleepMinuteOfDay: Int, awakeMinuteOfDay: Int): Int {
        return if (awakeMinuteOfDay >= asleepMinuteOfDay) {
            awakeMinuteOfDay - asleepMinuteOfDay
        } else {
            (1440 - asleepMinuteOfDay) + awakeMinuteOfDay
        }
    }

    fun isTaskDoneOnDate(
        task: TaskEntity,
        dateKey: String,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        if (task.status != TaskStatus.DONE.name) return false
        if (!task.isRecurring) return true
        return task.doneAt?.let { dateKey(it, timeZone) == dateKey } == true
    }

    fun doesRecurringTaskMatchDate(
        task: TaskEntity,
        dateKey: String,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val days = task.parsedRecurringDays()
        if (days.isEmpty()) return false
        val iso = DayTimelineAggregator.isoDayFromDateKey(dateKey, timeZone)
        return iso in days
    }

    fun daysRemainingInWeek(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Int {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val iso = OccurrenceEngine.calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
        return (8 - iso).coerceIn(1, 7)
    }
}
