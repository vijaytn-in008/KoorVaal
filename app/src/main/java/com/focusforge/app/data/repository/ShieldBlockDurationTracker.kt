package com.focusforge.app.data.repository

import android.content.Context
import com.focusforge.app.data.model.BlockingProfile
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Tracks actual wall-clock intervals [startMs, endMs] during which each non-private app
 * was actively blocked by a running shield or time-block enforcement policy.
 */
object ShieldBlockDurationTracker {
    private const val PREFS_NAME = "koorvaal_shield_block_duration"
    private const val KEY_INTERVALS_BY_PKG = "intervals_by_pkg_v1"
    private const val KEY_ACTIVE_START_MS = "active_start_ms"
    private const val KEY_ACTIVE_PACKAGES = "active_packages"
    private const val MAX_AGE_MS = 14L * 24L * 60L * 60L * 1000L

    data class EpochRange(val start: Long, val end: Long)

    @Synchronized
    fun recordPolicyState(
        context: Context,
        activeProfile: BlockingProfile,
        blockedPackages: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevStart = prefs.getLong(KEY_ACTIVE_START_MS, 0L)
        val prevPkgs = prefs.getStringSet(KEY_ACTIVE_PACKAGES, emptySet()).orEmpty()

        // Flush any ongoing interval up to nowMillis
        if (prevStart > 0L && nowMillis > prevStart && prevPkgs.isNotEmpty()) {
            val map = loadIntervalsMutable(context)
            val pruneCutoff = nowMillis - MAX_AGE_MS
            for (pkg in prevPkgs) {
                val list = map.getOrPut(pkg) { mutableListOf() }
                list.add(EpochRange(prevStart, nowMillis))
                map[pkg] = mergeAndPrune(list, pruneCutoff)
            }
            saveIntervals(context, map)
        }

        val isEnforcingNow = activeProfile != BlockingProfile.OFF && blockedPackages.isNotEmpty()
        prefs.edit().apply {
            if (isEnforcingNow) {
                putLong(KEY_ACTIVE_START_MS, nowMillis)
                putStringSet(KEY_ACTIVE_PACKAGES, blockedPackages)
            } else {
                remove(KEY_ACTIVE_START_MS)
                remove(KEY_ACTIVE_PACKAGES)
            }
        }.apply()
    }

    @Synchronized
    fun getIntervalsForWindow(
        context: Context,
        windowStart: Long,
        windowEnd: Long
    ): Map<String, List<EpochRange>> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val map = loadIntervalsMutable(context)
        val prevStart = prefs.getLong(KEY_ACTIVE_START_MS, 0L)
        val prevPkgs = prefs.getStringSet(KEY_ACTIVE_PACKAGES, emptySet()).orEmpty()
        val now = System.currentTimeMillis()
        if (prevStart > 0L && now > prevStart && prevPkgs.isNotEmpty()) {
            for (pkg in prevPkgs) {
                map.getOrPut(pkg) { mutableListOf() }.add(EpochRange(prevStart, now))
            }
        }

        val result = mutableMapOf<String, List<EpochRange>>()
        for ((pkg, ranges) in map) {
            val clipped = ranges.mapNotNull { r ->
                val s = max(r.start, windowStart)
                val e = min(r.end, windowEnd)
                if (e > s) EpochRange(s, e) else null
            }
            if (clipped.isNotEmpty()) {
                result[pkg] = mergeAndPrune(clipped, 0L)
            }
        }
        return result
    }

    fun formatHoursMinutes(millis: Long): String {
        val totalMinutes = (millis / 60_000L).toInt().coerceAtLeast(0)
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return String.format(Locale.getDefault(), "%dh %02dm", hours, mins)
    }

    fun mergeAndPrune(ranges: List<EpochRange>, minKeepEnd: Long): MutableList<EpochRange> {
        val valid = ranges.filter { it.end > it.start && it.end >= minKeepEnd }.sortedBy { it.start }
        if (valid.isEmpty()) return mutableListOf()
        val out = mutableListOf<EpochRange>()
        var cur = valid[0]
        for (i in 1 until valid.size) {
            val nxt = valid[i]
            if (nxt.start <= cur.end) {
                cur = EpochRange(cur.start, max(cur.end, nxt.end))
            } else {
                out.add(cur)
                cur = nxt
            }
        }
        out.add(cur)
        return out
    }

    private fun loadIntervalsMutable(context: Context): MutableMap<String, MutableList<EpochRange>> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_INTERVALS_BY_PKG, null) ?: return mutableMapOf()
        val out = mutableMapOf<String, MutableList<EpochRange>>()
        return try {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                val arr = root.optJSONArray(pkg) ?: continue
                val list = mutableListOf<EpochRange>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val s = o.optLong("s")
                    val e = o.optLong("e")
                    if (e > s) list.add(EpochRange(s, e))
                }
                if (list.isNotEmpty()) out[pkg] = list
            }
            out
        } catch (_: Exception) {
            mutableMapOf()
        }
    }

    private fun saveIntervals(context: Context, map: Map<String, List<EpochRange>>) {
        val root = JSONObject()
        map.forEach { (pkg, ranges) ->
            val arr = JSONArray()
            ranges.forEach { r ->
                arr.put(JSONObject().apply {
                    put("s", r.start)
                    put("e", r.end)
                })
            }
            root.put(pkg, arr)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_INTERVALS_BY_PKG, root.toString())
            .apply()
    }
}
