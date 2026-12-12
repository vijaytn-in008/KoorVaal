package com.focusforge.app.scheduling

import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TaskPriority
import com.focusforge.app.data.local.entity.TaskStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskFilterEngineTest {

    private val todayKey = "2026-12-12"
    private val todayIso = 6 // Saturday

    @Test
    fun todayShowsIncompleteOtherDayDeadlinesAndTodayTasksButExcludesCompletedOtherDayAndCompletedInbox() {
        val futureOpen = TaskEntity(id = 1, title = "Future deadline open", dueDate = "2026-12-15", status = TaskStatus.OPEN.name)
        val futureDone = TaskEntity(id = 2, title = "Future deadline done", dueDate = "2026-12-15", status = TaskStatus.DONE.name, doneAt = 1_700_000_000_000L)
        val todayOpen = TaskEntity(id = 3, title = "Due today open", dueDate = todayKey, status = TaskStatus.OPEN.name)
        val todayDone = TaskEntity(id = 4, title = "Due today done", dueDate = todayKey, status = TaskStatus.DONE.name, doneAt = 1_700_000_000_000L)
        val overdueOpen = TaskEntity(id = 5, title = "Overdue open", dueDate = "2026-12-10", status = TaskStatus.OPEN.name)
        val overdueDone = TaskEntity(id = 8, title = "Overdue done", dueDate = "2026-12-10", status = TaskStatus.DONE.name, doneAt = 1_700_000_000_000L)
        val inboxOpen = TaskEntity(id = 6, title = "Open inbox", dueDate = null, groupName = "", status = TaskStatus.OPEN.name)
        val inboxDone = TaskEntity(id = 7, title = "Completed inbox", dueDate = null, groupName = "", status = TaskStatus.DONE.name, doneAt = 1_700_000_000_000L)

        assertTrue(TaskFilterEngine.isTodayScheduledOrRecurring(futureOpen, todayKey, todayIso))
        assertFalse(TaskFilterEngine.isTodayScheduledOrRecurring(futureDone, todayKey, todayIso))
        assertTrue(TaskFilterEngine.isTodayScheduledOrRecurring(todayOpen, todayKey, todayIso))
        assertTrue(TaskFilterEngine.isTodayScheduledOrRecurring(todayDone, todayKey, todayIso))
        assertTrue(TaskFilterEngine.isTodayScheduledOrRecurring(overdueOpen, todayKey, todayIso))
        assertFalse(TaskFilterEngine.isTodayScheduledOrRecurring(overdueDone, todayKey, todayIso))

        assertTrue(TaskFilterEngine.isTodayOpenInbox(inboxOpen))
        assertFalse(TaskFilterEngine.isTodayOpenInbox(inboxDone))
    }

    @Test
    fun groupScopingIsolatesSelectedGroupInAllCompletedAndToday() {
        val workDueToday = TaskEntity(id = 10, title = "Work report", dueDate = todayKey, groupName = "Work")
        val workCompleted = TaskEntity(id = 11, title = "Work done", dueDate = "2026-12-10", groupName = "Work", status = TaskStatus.DONE.name)
        val inboxOpen = TaskEntity(id = 12, title = "Quick note", dueDate = null, groupName = "")
        val studyTask = TaskEntity(id = 13, title = "Study math", dueDate = todayKey, groupName = "Study")

        assertTrue(TaskFilterEngine.matchesGroupFilter(workDueToday, "Work"))
        assertTrue(TaskFilterEngine.matchesGroupFilter(workCompleted, "Work"))
        assertFalse(TaskFilterEngine.matchesGroupFilter(inboxOpen, "Work"))
        assertFalse(TaskFilterEngine.matchesGroupFilter(studyTask, "Work"))

        assertTrue(TaskFilterEngine.matchesGroupFilter(inboxOpen, "Inbox"))
        assertFalse(TaskFilterEngine.matchesGroupFilter(workDueToday, "Inbox"))
    }

    @Test
    fun completedFilterIncludesDatedAndInboxCompletedTasks() {
        val doneInbox = TaskEntity(id = 20, title = "Done inbox", dueDate = null, groupName = "", status = TaskStatus.DONE.name)
        val doneWork = TaskEntity(id = 21, title = "Done work", dueDate = todayKey, groupName = "Work", status = TaskStatus.DONE.name)
        val openWork = TaskEntity(id = 22, title = "Open work", dueDate = todayKey, groupName = "Work", status = TaskStatus.OPEN.name)

        assertTrue(TaskFilterEngine.isCompletedTask(doneInbox, todayKey))
        assertTrue(TaskFilterEngine.isCompletedTask(doneWork, todayKey))
        assertFalse(TaskFilterEngine.isCompletedTask(openWork, todayKey))
    }

    @Test
    fun eisenhowerPriorityLabelsUseQuadrantsWithoutGroupNumbers() {
        assertTrue(TaskPriority.DO_NOW.numberedLabel.startsWith("Q1"))
        assertTrue(TaskPriority.PLAN.numberedLabel.startsWith("Q2"))
        assertTrue(TaskPriority.QUICK.numberedLabel.startsWith("Q3"))
        assertTrue(TaskPriority.LATER.numberedLabel.startsWith("Q4"))
    }
}
