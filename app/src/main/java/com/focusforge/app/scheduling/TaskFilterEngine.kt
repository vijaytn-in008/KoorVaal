package com.focusforge.app.scheduling

import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TaskPriority
import com.focusforge.app.data.local.entity.TaskStatus

/**
 * Pure Kotlin filtering & sorting rules for Tasks across Today, Completed, All, and Group views.
 */
object TaskFilterEngine {

    fun isInboxBucket(task: TaskEntity): Boolean {
        val g = task.groupName.trim()
        return (g.isEmpty() || g.equals("Inbox", ignoreCase = true)) &&
            !task.isRecurring &&
            !task.isSomeday &&
            task.dueDate == null
    }

    fun matchesGroupFilter(task: TaskEntity, selectedGroupFilter: String?): Boolean {
        val filter = selectedGroupFilter?.trim()
        if (filter.isNullOrEmpty()) return true
        val taskGroup = task.groupName.trim()
        if (filter.equals("Inbox", ignoreCase = true)) {
            return taskGroup.isEmpty() || taskGroup.equals("Inbox", ignoreCase = true)
        }
        return taskGroup.equals(filter, ignoreCase = true)
    }

    fun matchesSearchQuery(task: TaskEntity, query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return task.title.lowercase().contains(q) ||
            task.groupName.lowercase().contains(q) ||
            task.labelsCsv.lowercase().contains(q) ||
            task.location.lowercase().contains(q) ||
            task.nextSteps.lowercase().contains(q)
    }

    /**
     * Today's Scheduled & Recurring tasks:
     * - Tasks due/scheduled TODAY (shown whether open or completed today)
     * - Incomplete (`status != DONE`) non-someday tasks with a deadline on another day
     *   (overdue past deadlines OR upcoming deadlines over other days)
     * - Recurring tasks active on `todayIso`
     * - Excludes completed tasks whose due/scheduled date belongs to another day,
     *   and excludes Inbox (`dueDate == null && scheduledDate == null`), which renders in its own section.
     */
    fun isTodayScheduledOrRecurring(
        task: TaskEntity,
        todayKey: String,
        todayIso: Int
    ): Boolean {
        if (task.deleted || task.isSomeday) return false
        val isDone = task.status == TaskStatus.DONE.name
        val isDueOrSchedToday = task.dueDate == todayKey || task.scheduledDate == todayKey
        val hasOpenDeadlineOtherDay = !isDone && !task.isRecurring && (task.dueDate != null || task.scheduledDate != null)
        val isRecurringToday = task.isRecurring && todayIso in task.parsedRecurringDays()
        return isDueOrSchedToday || hasOpenDeadlineOtherDay || isRecurringToday
    }

    /**
     * Today's Inbox tasks:
     * - Only shown in Today while incomplete (`status != DONE`).
     * - Once completed, moves cleanly to Completed & All.
     */
    fun isTodayOpenInbox(task: TaskEntity): Boolean {
        if (task.deleted || task.isRecurring || task.isSomeday) return false
        if (task.status == TaskStatus.DONE.name) return false
        return task.dueDate == null && task.scheduledDate == null &&
            (task.groupName.isBlank() || task.groupName.trim().equals("Inbox", ignoreCase = true))
    }

    /**
     * Undated open tasks inside a named group (shown when that specific group is filtered in Today).
     */
    fun isTodayGroupOpenBacklog(task: TaskEntity, selectedGroupFilter: String?): Boolean {
        val filter = selectedGroupFilter?.trim() ?: return false
        if (filter.equals("Inbox", ignoreCase = true)) return false
        if (task.deleted || task.isRecurring || task.isSomeday) return false
        if (task.status == TaskStatus.DONE.name) return false
        return task.dueDate == null && task.scheduledDate == null && matchesGroupFilter(task, filter)
    }

    fun isCompletedTask(task: TaskEntity, todayKey: String): Boolean {
        if (task.deleted) return false
        if (task.isRecurring) {
            return ActivityProgressCalculator.isTaskDoneOnDate(task, todayKey)
        }
        return task.status == TaskStatus.DONE.name
    }

    fun sortForList(
        tasks: List<TaskEntity>,
        todayKey: String,
        manualOrderIndex: Map<Long, Int> = emptyMap(),
        groupRankMap: Map<String, Int> = emptyMap()
    ): List<TaskEntity> {
        return tasks.sortedWith(
            compareBy<TaskEntity> { isCompletedTask(it, todayKey) }
                .thenBy { manualOrderIndex[it.id] ?: Int.MAX_VALUE }
                .thenBy { groupRankMap[it.groupName.trim().lowercase()] ?: Int.MAX_VALUE }
                .thenBy { TaskPriority.fromStringOrDefault(it.priority).sortOrder }
                .thenByDescending { it.createdAt }
        )
    }
}
