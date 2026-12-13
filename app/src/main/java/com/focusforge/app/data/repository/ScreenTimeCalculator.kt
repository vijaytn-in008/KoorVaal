package com.focusforge.app.data.repository

import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin screen-time event reconstruction & session calculator.
 * Separated from Android [android.app.usage.UsageStatsManager] so daily opens,
 * midnight carry-over, screen-off closure, and per-app limits can be unit-tested directly.
 */
object ScreenTimeCalculator {

    enum class RawEventType {
        SCREEN_INTERACTIVE,
        SCREEN_NON_INTERACTIVE,
        ACTIVITY_RESUMED,
        ACTIVITY_PAUSED_OR_STOPPED
    }

    data class RawUsageEvent(
        val timestamp: Long,
        val packageName: String,
        val type: RawEventType
    )

    data class TimeInterval(val start: Long, val end: Long)

    data class ComputedAppUsage(
        val packageName: String,
        val activeForegroundMillis: Long,
        val sessionCount: Int,
        val sessionWindows: List<TimeInterval>,
        val mergedActiveIntervals: List<TimeInterval>
    )

    data class ComputedWindowStats(
        val totalDeviceWallClockMillis: Long,
        val appStatsByPackage: Map<String, ComputedAppUsage>
    )

    /**
     * Reconstructs exact interactive foreground time and distinct app opens within
     * [windowStart]..[windowEnd]. Any events strictly before [windowStart] (from a lookback query)
     * initialize whether the screen was already interactive and which app was already open at 00:00.
     */
    fun computeWindow(
        events: List<RawUsageEvent>,
        windowStart: Long,
        windowEnd: Long,
        isExcludedPackage: (String) -> Boolean,
        minDisplayMillis: Long = 15_000L,
        sessionCoalesceGapMs: Long = 15_000L
    ): ComputedWindowStats {
        if (windowEnd <= windowStart) {
            return ComputedWindowStats(0L, emptyMap())
        }

        val sortedEvents = events.sortedBy { it.timestamp }
        val screenIntervals = mutableListOf<TimeInterval>()
        var screenOn = false
        var lastScreenOnTs = windowStart

        val appIntervalsMap = mutableMapOf<String, MutableList<TimeInterval>>()
        val resumedAtMap = mutableMapOf<String, Long>()
        // Track screen-off boundary timestamps so we don't merge an app session across a lock/unlock
        val screenOffTimestamps = mutableListOf<Long>()

        for (ev in sortedEvents) {
            val ts = ev.timestamp
            if (ts > windowEnd) break

            val clampedTs = ts.coerceAtLeast(windowStart)
            when (ev.type) {
                RawEventType.SCREEN_INTERACTIVE -> {
                    if (!screenOn) {
                        screenOn = true
                        lastScreenOnTs = clampedTs
                    }
                }
                RawEventType.SCREEN_NON_INTERACTIVE -> {
                    if (ts >= windowStart) {
                        screenOffTimestamps.add(clampedTs)
                    }
                    if (screenOn) {
                        if (clampedTs > lastScreenOnTs && ts >= windowStart) {
                            screenIntervals.add(TimeInterval(lastScreenOnTs, clampedTs))
                        }
                        screenOn = false
                    }
                    // Screen turned off -> flush all currently resumed apps at this timestamp
                    if (resumedAtMap.isNotEmpty()) {
                        for ((pkg, startTs) in resumedAtMap.toMap()) {
                            val effectiveStart = max(startTs, windowStart)
                            if (clampedTs > effectiveStart && ts >= windowStart) {
                                appIntervalsMap.getOrPut(pkg) { mutableListOf() }
                                    .add(TimeInterval(effectiveStart, clampedTs))
                            }
                        }
                        resumedAtMap.clear()
                    }
                }
                RawEventType.ACTIVITY_RESUMED -> {
                    // Close any other package that remained open without an explicit pause event
                    val otherPkgs = resumedAtMap.keys.filter { it != ev.packageName }
                    for (other in otherPkgs) {
                        val otherStart = resumedAtMap.remove(other) ?: continue
                        val effectiveStart = max(otherStart, windowStart)
                        if (clampedTs > effectiveStart && ts >= windowStart) {
                            appIntervalsMap.getOrPut(other) { mutableListOf() }
                                .add(TimeInterval(effectiveStart, clampedTs))
                        }
                    }
                    // Keep earlier resume timestamp if same package swaps internal activities seamlessly
                    if (!resumedAtMap.containsKey(ev.packageName)) {
                        resumedAtMap[ev.packageName] = clampedTs
                    }
                }
                RawEventType.ACTIVITY_PAUSED_OR_STOPPED -> {
                    val startTs = resumedAtMap.remove(ev.packageName)
                    if (startTs != null && ts >= windowStart) {
                        val effectiveStart = max(startTs, windowStart)
                        if (clampedTs > effectiveStart) {
                            appIntervalsMap.getOrPut(ev.packageName) { mutableListOf() }
                                .add(TimeInterval(effectiveStart, clampedTs))
                        }
                    }
                }
            }
        }

        // Flush ongoing screen-on & resumed apps at windowEnd
        if (screenOn && windowEnd > lastScreenOnTs) {
            screenIntervals.add(TimeInterval(lastScreenOnTs, windowEnd))
        }
        for ((pkg, startTs) in resumedAtMap) {
            val effectiveStart = max(startTs, windowStart)
            if (windowEnd > effectiveStart) {
                appIntervalsMap.getOrPut(pkg) { mutableListOf() }
                    .add(TimeInterval(effectiveStart, windowEnd))
            }
        }

        val mergedScreenIntervals = mergeIntervals(screenIntervals, maxGapMs = 0L)
        val appStatsByPkg = linkedMapOf<String, ComputedAppUsage>()
        val allActiveAppIntervals = mutableListOf<TimeInterval>()

        for ((pkgName, rawIntervals) in appIntervalsMap) {
            if (isExcludedPackage(pkgName)) continue

            val activeMerged = mergeIntervals(rawIntervals, maxGapMs = 0L)
            val clippedToScreen = if (mergedScreenIntervals.isNotEmpty()) {
                intersectIntervalLists(activeMerged, mergedScreenIntervals)
            } else {
                activeMerged
            }
            val finalActive = mergeIntervals(clippedToScreen, maxGapMs = 0L)
            val activeMillis = finalActive.sumOf { it.end - it.start }
            if (activeMillis < minDisplayMillis) continue

            allActiveAppIntervals.addAll(finalActive)
            val sessions = coalesceSessions(finalActive, screenOffTimestamps, sessionCoalesceGapMs)
            val meaningfulSessions = sessions.filter { (it.end - it.start) >= 2_000L }
            val sessionCount = if (meaningfulSessions.isNotEmpty()) meaningfulSessions.size else 1

            appStatsByPkg[pkgName] = ComputedAppUsage(
                packageName = pkgName,
                activeForegroundMillis = activeMillis,
                sessionCount = sessionCount,
                sessionWindows = meaningfulSessions.ifEmpty { sessions },
                mergedActiveIntervals = finalActive
            )
        }

        val mergedDeviceIntervals = mergeIntervals(allActiveAppIntervals, maxGapMs = 0L)
        val totalDeviceMillis = mergedDeviceIntervals.sumOf { it.end - it.start }

        return ComputedWindowStats(
            totalDeviceWallClockMillis = totalDeviceMillis,
            appStatsByPackage = appStatsByPkg
        )
    }

    /**
     * Finds the hour-of-day (0..23) in which [intervals] accumulated the most foreground millis.
     */
    fun peakHourBucket(intervals: List<TimeInterval>, dayStartMillis: Long): Pair<Int, Long>? {
        if (intervals.isEmpty()) return null
        val hourTotals = LongArray(24)
        for (iv in intervals) {
            for (h in 0 until 24) {
                val hStart = dayStartMillis + h * 3_600_000L
                val hEnd = hStart + 3_600_000L
                val overlapStart = max(iv.start, hStart)
                val overlapEnd = min(iv.end, hEnd)
                if (overlapEnd > overlapStart) {
                    hourTotals[h] += (overlapEnd - overlapStart)
                }
            }
        }
        var bestHour = -1
        var bestMs = 0L
        for (h in 0 until 24) {
            if (hourTotals[h] > bestMs) {
                bestMs = hourTotals[h]
                bestHour = h
            }
        }
        return if (bestHour >= 0 && bestMs > 0L) bestHour to bestMs else null
    }

    /**
     * Fast single-package today foreground calculation used for enforcing per-app daily limits.
     */
    fun computePackageUsageMillis(
        events: List<RawUsageEvent>,
        packageName: String,
        windowStart: Long,
        windowEnd: Long
    ): Long {
        val result = computeWindow(
            events = events,
            windowStart = windowStart,
            windowEnd = windowEnd,
            isExcludedPackage = { it != packageName },
            minDisplayMillis = 0L,
            sessionCoalesceGapMs = 15_000L
        )
        return result.appStatsByPackage[packageName]?.activeForegroundMillis ?: 0L
    }

    fun coalesceSessions(
        mergedActive: List<TimeInterval>,
        screenOffTimestamps: List<Long>,
        maxGapMs: Long
    ): List<TimeInterval> {
        if (mergedActive.isEmpty()) return emptyList()
        val sorted = mergedActive.sortedBy { it.start }
        val result = mutableListOf<TimeInterval>()
        var current = sorted.first()
        for (i in 1 until sorted.size) {
            val next = sorted[i]
            val gap = next.start - current.end
            val lockedInBetween = screenOffTimestamps.any { it in current.end..next.start }
            if (gap <= maxGapMs && !lockedInBetween) {
                current = TimeInterval(current.start, max(current.end, next.end))
            } else {
                result.add(current)
                current = next
            }
        }
        result.add(current)
        return result
    }

    fun intersectIntervalLists(
        first: List<TimeInterval>,
        second: List<TimeInterval>
    ): List<TimeInterval> {
        if (first.isEmpty() || second.isEmpty()) return emptyList()
        val overlaps = mutableListOf<TimeInterval>()
        for (a in first) {
            for (b in second) {
                val overlapStart = max(a.start, b.start)
                val overlapEnd = min(a.end, b.end)
                if (overlapEnd > overlapStart) {
                    overlaps.add(TimeInterval(overlapStart, overlapEnd))
                }
            }
        }
        return overlaps
    }

    fun mergeIntervals(intervals: List<TimeInterval>, maxGapMs: Long = 0L): List<TimeInterval> {
        if (intervals.isEmpty()) return emptyList()
        val sorted = intervals.sortedBy { it.start }
        val merged = mutableListOf<TimeInterval>()
        var current = sorted.first()
        for (i in 1 until sorted.size) {
            val next = sorted[i]
            if (next.start <= current.end + maxGapMs) {
                current = TimeInterval(current.start, max(current.end, next.end))
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }
}
