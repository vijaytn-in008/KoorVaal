package com.focusforge.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class TaskStatus {
    OPEN,
    DONE,
    IN_PROGRESS,
    BLOCKED,
    DROPPED
}

enum class TaskPriority(
    val shortLabel: String,
    val meaning: String,
    val sortOrder: Int
) {
    DO_NOW("Do First", "Urgent & Important", 0),
    PLAN("Schedule", "Important • Not Urgent", 1),
    QUICK("Delegate", "Urgent • Less Important", 2),
    LATER("Later", "Not Urgent • Low Impact", 3);

    val matrixQuad: String
        get() = "Q${sortOrder + 1}"

    val numberedLabel: String
        get() = "$matrixQuad • $shortLabel"

    fun nextPriority(): TaskPriority = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromStringOrDefault(raw: String?): TaskPriority {
            return entries.firstOrNull { it.name == raw } ?: PLAN
        }
    }
}

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val dueDate: String? = null,          // yyyy-MM-dd or null (Inbox)
    val scheduledBlockId: Long? = null,
    val scheduledDate: String? = null,    // yyyy-MM-dd
    val activityId: Long? = null,
    val status: String = TaskStatus.OPEN.name,
    val reminderAtMillis: Long? = null,
    val doneAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val uuid: String = UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deviceId: String = "",
    val deleted: Boolean = false,
    val focusType: String = "DEEP_WORK",
    val activityIdsCsv: String = "",
    val blockedAppsCsv: String = "",
    val nextSteps: String = "",
    val location: String = "",
    val priority: String = TaskPriority.PLAN.name,
    val groupName: String = "",
    val checkInCount: Int = 0,
    val lastLoggedAt: Long? = null,
    val recurringDaysCsv: String = "",
    val isSomeday: Boolean = false,
    val labelsCsv: String = ""
) {
    val isRecurring: Boolean
        get() = recurringDaysCsv.isNotBlank()

    fun parsedRecurringDays(): Set<Int> =
        recurringDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()

    fun parsedLabels(): List<String> =
        labelsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}

@Entity(tableName = "task_updates")
data class TaskUpdateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val taskId: Long,
    val progressNote: String? = null,
    val status: String,
    val nextAction: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val uuid: String = UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deviceId: String = "",
    val deleted: Boolean = false
)
