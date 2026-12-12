package com.focusforge.app.data.repository

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists numbered task group priorities (#1, #2, #3...) and
 * Bad Habit "Make It Invisible" recovery actions/replacement plans locally.
 */
object TaskGroupPriorityStorage {
    private const val PREFS_NAME = "koorvaal_task_group_prefs"
    private const val KEY_ORDER_JSON = "group_order_json"

    fun getOrderedGroups(context: Context, availableGroups: List<String>): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = try {
            val arr = JSONArray(prefs.getString(KEY_ORDER_JSON, "[]") ?: "[]")
            (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
        } catch (_: Exception) {
            emptyList()
        }
        val cleanAvailable = availableGroups.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val result = mutableListOf<String>()
        saved.forEach { s ->
            val match = cleanAvailable.firstOrNull { it.equals(s, ignoreCase = true) }
            if (match != null && result.none { it.equals(match, ignoreCase = true) }) {
                result.add(match)
            }
        }
        cleanAvailable.sorted().forEach { g ->
            if (result.none { it.equals(g, ignoreCase = true) }) {
                result.add(g)
            }
        }
        return result
    }

    fun getGroupPriorityNumber(context: Context, groupName: String, availableGroups: List<String>): Int? {
        val clean = groupName.trim()
        if (clean.isEmpty()) return null
        val ordered = getOrderedGroups(context, availableGroups)
        val idx = ordered.indexOfFirst { it.equals(clean, ignoreCase = true) }
        return if (idx >= 0) idx + 1 else null
    }

    /**
     * Click-to-advance group priority: moves [groupName] forward by 1 rank (#N -> #N-1),
     * or wraps from #1 to end if already first and user moves it or swaps cleanly.
     */
    fun moveGroupForward(context: Context, groupName: String, availableGroups: List<String>): List<String> {
        val ordered = getOrderedGroups(context, availableGroups).toMutableList()
        val idx = ordered.indexOfFirst { it.equals(groupName.trim(), ignoreCase = true) }
        if (idx > 0) {
            val item = ordered.removeAt(idx)
            ordered.add(idx - 1, item)
        } else if (idx == 0 && ordered.size > 1) {
            // Clicking #1 rotates forward or keeps #1 at top? Swapping last/moving cycle makes clicking responsive
            val item = ordered.removeAt(0)
            ordered.add(item)
        }
        saveOrder(context, ordered)
        return ordered
    }

    fun setGroupRank(context: Context, groupName: String, targetRank: Int, availableGroups: List<String>): List<String> {
        val ordered = getOrderedGroups(context, availableGroups).toMutableList()
        val idx = ordered.indexOfFirst { it.equals(groupName.trim(), ignoreCase = true) }
        if (idx >= 0) {
            val item = ordered.removeAt(idx)
            val clampedIdx = (targetRank - 1).coerceIn(0, ordered.size)
            ordered.add(clampedIdx, item)
            saveOrder(context, ordered)
        }
        return ordered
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
