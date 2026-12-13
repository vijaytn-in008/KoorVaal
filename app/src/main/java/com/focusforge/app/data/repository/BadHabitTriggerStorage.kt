package com.focusforge.app.data.repository

import android.content.Context
import com.focusforge.app.scheduling.OccurrenceEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class BadHabitTriggerPlan(
    val craving: String = "",
    val cueTrigger: String = "",
    val conditions: Set<String> = emptySet(),
    val customCondition: String = "",
    val mentalStates: Set<String> = emptySet(),
    val customMentalState: String = "",
    val checkedSteps: Set<String> = emptySet(),
    val ifThenReplacement: String = ""
) {
    fun summaryText(): String {
        val parts = buildList {
            if (craving.isNotBlank()) add("Craving: $craving")
            if (cueTrigger.isNotBlank()) add("Cue: $cueTrigger")
            val allConds = (conditions + listOf(customCondition).filter { it.isNotBlank() }).distinct()
            if (allConds.isNotEmpty()) add("Conditions: ${allConds.joinToString(", ")}")
            val allStates = (mentalStates + listOf(customMentalState).filter { it.isNotBlank() }).distinct()
            if (allStates.isNotEmpty()) add("Mental: ${allStates.joinToString(", ")}")
        }
        return parts.joinToString(" • ")
    }
}

data class TriggerLogSnapshot(
    val timestamp: Long,
    val isoWeekday: Int,
    val outcome: String, // "Resisted" or "Slip"
    val craving: String = "",
    val cue: String = "",
    val conditions: List<String> = emptyList(),
    val mentalStates: List<String> = emptyList()
)

/**
 * Structured Craving, Cue, Condition, and Mental-State tracker for bad activities.
 * Persists both per-habit trigger profiles and timestamped urge snapshots so Weekly/Monthly
 * reports and future Phase 5 AI pattern analysis can pinpoint why urges occur.
 */
object BadHabitTriggerStorage {
    private const val PREFS_NAME = "koorvaal_bad_habit_triggers"
    private const val LEGACY_PREFS_NAME = "koorvaal_bad_habit_invisible"

    val cravingPresets = listOf(
        "Stress Relief",
        "Boredom Escape",
        "Dopamine / Novelty",
        "Comfort / Numbness",
        "Distraction from Task",
        "Fatigue Break"
    )

    val cuePresets = listOf(
        "Late Night",
        "In Bed",
        "Idle Phone Pickup",
        "After Work / Study",
        "Notifications",
        "Social Feed"
    )

    val conditionPresets = listOf(
        "Alone",
        "Bedroom / Bed",
        "Late Night",
        "With Phone in Hand",
        "After Hard Task",
        "Skipping Meals / Hungry",
        "Unstructured Time",
        "Just Woke Up"
    )

    val mentalStatePresets = listOf(
        "Stressed",
        "Bored",
        "Lonely",
        "Tired / Exhausted",
        "Anxious",
        "Overwhelmed",
        "Frustrated",
        "Restless"
    )

    val frictionSteps: List<Pair<String, String>> = listOf(
        "remove_cue" to "Move trigger device or cue out of immediate reach",
        "mute_alerts" to "Mute trigger notifications & turn on Grayscale / Focus Shield",
        "change_space" to "Leave alone room / move into open or active space",
        "replace_action" to "Switch immediately to a healthy 2-minute replacement"
    )

    fun load(context: Context, activityId: Long): BadHabitTriggerPlan {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("plan_$activityId", null)
        if (raw != null) {
            return parsePlanJson(raw)
        }
        // Migrate cleanly from legacy Invisible prefs if present
        val legacyRaw = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            .getString("plan_$activityId", null) ?: return BadHabitTriggerPlan()
        return parsePlanJson(legacyRaw)
    }

    private fun parsePlanJson(raw: String): BadHabitTriggerPlan {
        return try {
            val obj = JSONObject(raw)
            fun jsonSet(key: String): Set<String> {
                val arr = obj.optJSONArray(key) ?: return emptySet()
                return (0 until arr.length())
                    .mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
                    .toSet()
            }
            BadHabitTriggerPlan(
                craving = obj.optString("craving", ""),
                cueTrigger = obj.optString("cue", ""),
                conditions = jsonSet("conditions"),
                customCondition = obj.optString("customCondition", ""),
                mentalStates = jsonSet("mentalStates"),
                customMentalState = obj.optString("customMentalState", ""),
                checkedSteps = jsonSet("steps"),
                ifThenReplacement = obj.optString("ifThen", "")
            )
        } catch (_: Exception) {
            BadHabitTriggerPlan()
        }
    }

    fun save(context: Context, activityId: Long, plan: BadHabitTriggerPlan) {
        val obj = JSONObject().apply {
            put("craving", plan.craving.trim())
            put("cue", plan.cueTrigger.trim())
            put("conditions", JSONArray().apply { plan.conditions.forEach { put(it) } })
            put("customCondition", plan.customCondition.trim())
            put("mentalStates", JSONArray().apply { plan.mentalStates.forEach { put(it) } })
            put("customMentalState", plan.customMentalState.trim())
            put("steps", JSONArray().apply { plan.checkedSteps.forEach { put(it) } })
            put("ifThen", plan.ifThenReplacement.trim())
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("plan_$activityId", obj.toString())
            .apply()
    }

    fun recordOccurrence(
        context: Context,
        activityId: Long,
        outcome: String,
        plan: BadHabitTriggerPlan = load(context, activityId),
        timestamp: Long = System.currentTimeMillis()
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existingArr = try {
            JSONArray(prefs.getString("events_$activityId", "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val iso = OccurrenceEngine.calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
        val entry = JSONObject().apply {
            put("ts", timestamp)
            put("iso", iso)
            put("outcome", outcome)
            put("craving", plan.craving.trim())
            put("cue", plan.cueTrigger.trim())
            put("conditions", JSONArray().apply {
                (plan.conditions + listOf(plan.customCondition).filter { it.isNotBlank() }).forEach { put(it) }
            })
            put("mentalStates", JSONArray().apply {
                (plan.mentalStates + listOf(plan.customMentalState).filter { it.isNotBlank() }).forEach { put(it) }
            })
        }
        existingArr.put(entry)
        // Keep most recent 200 entries per habit
        val trimmed = if (existingArr.length() > 200) {
            JSONArray().apply {
                for (i in (existingArr.length() - 200) until existingArr.length()) {
                    put(existingArr.get(i))
                }
            }
        } else {
            existingArr
        }
        prefs.edit().putString("events_$activityId", trimmed.toString()).apply()
    }

    fun loadOccurrences(context: Context, activityId: Long): List<TriggerLogSnapshot> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("events_$activityId", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val conds = (0 until (o.optJSONArray("conditions")?.length() ?: 0)).mapNotNull {
                    o.optJSONArray("conditions")?.optString(it)?.takeIf { s -> s.isNotBlank() }
                }
                val states = (0 until (o.optJSONArray("mentalStates")?.length() ?: 0)).mapNotNull {
                    o.optJSONArray("mentalStates")?.optString(it)?.takeIf { s -> s.isNotBlank() }
                }
                TriggerLogSnapshot(
                    timestamp = o.optLong("ts", 0L),
                    isoWeekday = o.optInt("iso", 1),
                    outcome = o.optString("outcome", "Slip"),
                    craving = o.optString("craving", ""),
                    cue = o.optString("cue", ""),
                    conditions = conds,
                    mentalStates = states
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
