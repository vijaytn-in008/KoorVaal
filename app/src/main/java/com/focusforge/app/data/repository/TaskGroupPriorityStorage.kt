package com.focusforge.app.data.repository

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists explicit user-created numbered priorities (1, 2, 3...) for task groups,
 * manual task order overrides (moving tasks front/back in Today/All/Group),
 * and Bad Habit "Make It Invisible" recovery plans locally.
 *
 * Group numbers are ONLY returned and shown when explicitly created by the user.
 */
object TaskGroupPriorityStorage {
    private const val PREFS_NAME = "koorvaal_task_group_prefs"
    private const val KEY_ORDER_JSON = "group_order_json"
    private const val KEY_NUMBERS_JSON = "group_explicit_numbers_json"
    private const val KEY_TASK_ORDER_JSON = "task_manual_order_json"

    /**
     * Returns ONLY explicitly created group priority numbers (`groupName.lowercase() -> number`).
     * Groups without an assigned number do NOT get an automatic `#1/#2` label.
     */
    fun getExplicitGroupNumbers(context: Context): Map<String, Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_NUMBERS_JSON, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val num = obj.optInt(key, -1)
                if (key.isNotBlank() && num > 0) {
                    result[key.trim().lowercase()] = num
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun getExplicitGroupNumber(context: Context, groupName: String): Int? {
        val clean = groupName.trim().lowercase()
        if (clean.isEmpty()) return null
        return getExplicitGroupNumbers(context)[clean]
    }

    /**
     * Assigns or clears a custom priority number (`1`, `2`, ...) for [groupName].
     * Pass `null` or `<= 0` to clear the label so no number is shown.
     */
    fun setGroupNumber(
        context: Context,
        groupName: String,
        number: Int?,
        availableGroups: List<String> = emptyList()
    ) {
        val clean = groupName.trim()
        if (clean.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = getExplicitGroupNumbers(context).toMutableMap()
        val key = clean.lowercase()
        if (number == null || number <= 0) {
            current.remove(key)
        } else {
            current[key] = number
        }
        saveNumbers(prefs, current)

        // Keep ordered list synchronized when assigning explicit rank
        if (availableGroups.isNotEmpty() && number != null && number > 0) {
            val ordered = getOrderedGroups(context, availableGroups).sortedBy { g ->
                current[g.trim().lowercase()] ?: Int.MAX_VALUE
            }
            saveOrder(context, ordered)
        }
    }

    fun getOrderedGroups(context: Context, availableGroups: List<String>): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val explicitNumbers = getExplicitGroupNumbers(context)
        val saved = try {
            val arr = JSONArray(prefs.getString(KEY_ORDER_JSON, "[]") ?: "[]")
            (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
        } catch (_: Exception) {
            emptyList()
        }
        val cleanAvailable = availableGroups.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val baseOrder = mutableListOf<String>()
        saved.forEach { s ->
            val match = cleanAvailable.firstOrNull { it.equals(s, ignoreCase = true) }
            if (match != null && baseOrder.none { it.equals(match, ignoreCase = true) }) {
                baseOrder.add(match)
            }
        }
        cleanAvailable.sorted().forEach { g ->
            if (baseOrder.none { it.equals(g, ignoreCase = true) }) {
                baseOrder.add(g)
            }
        }
        // Sort explicitly numbered groups first by their user-chosen number, preserving relative order for unnumbered
        val numbered = baseOrder.filter { explicitNumbers.containsKey(it.lowercase()) }
            .sortedBy { explicitNumbers[it.lowercase()] ?: Int.MAX_VALUE }
        val unnumbered = baseOrder.filterNot { explicitNumbers.containsKey(it.lowercase()) }
        return numbered + unnumbered
    }

    /**
     * Moves [groupName] forward (-1) or backward (+1) and assigns sequential 1..N numbers
     * to moved/reordered groups so the priority label clearly reflects the new order.
     */
    fun moveGroup(
        context: Context,
        groupName: String,
        delta: Int,
        availableGroups: List<String>
    ): List<String> {
        val ordered = getOrderedGroups(context, availableGroups).toMutableList()
        val idx = ordered.indexOfFirst { it.equals(groupName.trim(), ignoreCase = true) }
        if (idx < 0 || ordered.size <= 1) return ordered

        val targetIdx = (idx + delta).coerceIn(0, ordered.lastIndex)
        if (targetIdx == idx) return ordered

        val moved = ordered.removeAt(idx)
        ordered.add(targetIdx, moved)
        saveOrder(context, ordered)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nums = linkedMapOf<String, Int>()
        ordered.forEachIndexed { index, grp ->
            nums[grp.lowercase()] = index + 1
        }
        saveNumbers(prefs, nums)
        return ordered
    }

    fun moveGroupForward(context: Context, groupName: String, availableGroups: List<String>): List<String> {
        return moveGroup(context, groupName, -1, availableGroups)
    }

    fun moveGroupBackward(context: Context, groupName: String, availableGroups: List<String>): List<String> {
        return moveGroup(context, groupName, +1, availableGroups)
    }

    fun getTaskOrderIndexMap(context: Context): Map<Long, Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_TASK_ORDER_JSON, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            val map = linkedMapOf<Long, Int>()
            for (i in 0 until arr.length()) {
                val id = arr.optLong(i, -1L)
                if (id > 0L) map[id] = i
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    /**
     * Moves a task [taskId] front (-1) or back (+1) within [visibleOrderedTaskIds] and persists order.
     */
    fun moveTask(
        context: Context,
        taskId: Long,
        delta: Int,
        visibleOrderedTaskIds: List<Long>
    ): Map<Long, Int> {
        val currentIdx = visibleOrderedTaskIds.indexOf(taskId)
        if (currentIdx < 0 || visibleOrderedTaskIds.size <= 1) return getTaskOrderIndexMap(context)
        val targetIdx = (currentIdx + delta).coerceIn(0, visibleOrderedTaskIds.lastIndex)
        if (targetIdx == currentIdx) return getTaskOrderIndexMap(context)

        val reorderedSlice = visibleOrderedTaskIds.toMutableList()
        val item = reorderedSlice.removeAt(currentIdx)
        reorderedSlice.add(targetIdx, item)

        // Merge updated slice back with any tasks from other views
        val existing = getTaskOrderIndexMap(context).entries.sortedBy { it.value }.map { it.key }
        val combined = buildList {
            addAll(reorderedSlice)
            existing.forEach { id -> if (id !in this) add(id) }
        }
        val arr = JSONArray().apply { combined.forEach { put(it) } }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TASK_ORDER_JSON, arr.toString())
            .apply()
        return combined.mapIndexed { idx, id -> id to idx }.toMap()
    }

    private fun saveNumbers(prefs: android.content.SharedPreferences, numbers: Map<String, Int>) {
        val obj = JSONObject()
        numbers.forEach { (k, v) -> if (v > 0) obj.put(k, v) }
        prefs.edit().putString(KEY_NUMBERS_JSON, obj.toString()).apply()
    }

    private fun saveOrder(context: Context, ordered: List<String>) {
        val arr = JSONArray().apply { ordered.forEach { put(it) } }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ORDER_JSON, arr.toString())
            .apply()
    }
}

data class BadHabitInvisiblePlan(
    val checkedSteps: Set<String> = emptySet(),
    val cueTrigger: String = "",
    val ifThenReplacement: String = ""
)

object BadHabitInvisibleStorage {
    private const val PREFS_NAME = "koorvaal_bad_habit_invisible"

    val defaultSteps: List<Pair<String, String>> = listOf(
        "remove_sight" to "Remove physical cues from sight (out of arm's reach / another room)",
        "logout_hide" to "Log out, remove shortcuts, or move distracting apps off home screen",
        "mute_notifications" to "Mute trigger notifications & enable Grayscale / Focus Shield",
        "replace_cue" to "Place a healthy replacement within immediate reach"
    )

    fun load(context: Context, activityId: Long): BadHabitInvisiblePlan {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("plan_$activityId", null) ?: return BadHabitInvisiblePlan()
        return try {
            val obj = JSONObject(raw)
            val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
            val steps = (0 until stepsArr.length()).mapNotNull { stepsArr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
            BadHabitInvisiblePlan(
                checkedSteps = steps,
                cueTrigger = obj.optString("cue", ""),
                ifThenReplacement = obj.optString("ifThen", "")
            )
        } catch (_: Exception) {
            BadHabitInvisiblePlan()
        }
    }

    fun save(context: Context, activityId: Long, plan: BadHabitInvisiblePlan) {
        val obj = JSONObject().apply {
            put("steps", JSONArray().apply { plan.checkedSteps.forEach { put(it) } })
            put("cue", plan.cueTrigger.trim())
            put("ifThen", plan.ifThenReplacement.trim())
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("plan_$activityId", obj.toString())
            .apply()
    }
}
