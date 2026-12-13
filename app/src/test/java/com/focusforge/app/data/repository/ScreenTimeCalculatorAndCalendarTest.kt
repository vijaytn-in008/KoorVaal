package com.focusforge.app.data.repository

import com.focusforge.app.data.repository.ScreenTimeCalculator.RawEventType
import com.focusforge.app.data.repository.ScreenTimeCalculator.RawUsageEvent
import com.focusforge.app.ui.calendar.daysInCalendarYear
import com.focusforge.app.ui.calendar.totalDaysInFiveYears
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTimeCalculatorAndCalendarTest {

    @Test
    fun midnightCarryOverAndScreenOffClosePreventsOvercounting() {
        val windowStart = 1_000_000L
        val windowEnd = windowStart + 3_600_000L // 1 hour window

        val events = listOf(
            // Screen turned ON 10m before midnight and YouTube started 5m before midnight
            RawUsageEvent(windowStart - 600_000L, "android", RawEventType.SCREEN_INTERACTIVE),
            RawUsageEvent(windowStart - 300_000L, "com.google.android.youtube", RawEventType.ACTIVITY_RESUMED),
            // User turns screen OFF 10m into the new day without an explicit PAUSED event
            RawUsageEvent(windowStart + 600_000L, "android", RawEventType.SCREEN_NON_INTERACTIVE)
        )

        val stats = ScreenTimeCalculator.computeWindow(
            events = events,
            windowStart = windowStart,
            windowEnd = windowEnd,
            isExcludedPackage = { it == "android" },
            minDisplayMillis = 15_000L
        )

        val yt = stats.appStatsByPackage["com.google.android.youtube"]
        assertTrue(yt != null)
        // Must count only [windowStart .. windowStart + 600_000], NOT 5m before midnight and NOT 50m while screen off
        assertEquals(600_000L, yt!!.activeForegroundMillis)
        assertEquals(600_000L, stats.totalDeviceWallClockMillis)
        assertEquals(1, yt.sessionCount)
    }

    @Test
    fun internalActivitySwitchesCoalesceIntoSingleOpenWhileScreenUnlockSplitsOpens() {
        val t0 = 10_000_000L
        val events = listOf(
            RawUsageEvent(t0, "android", RawEventType.SCREEN_INTERACTIVE),
            // Session 1: 40s, brief 2s transition (internal activity), another 40s
            RawUsageEvent(t0 + 1_000L, "com.instagram.android", RawEventType.ACTIVITY_RESUMED),
            RawUsageEvent(t0 + 41_000L, "com.instagram.android", RawEventType.ACTIVITY_PAUSED_OR_STOPPED),
            RawUsageEvent(t0 + 43_000L, "com.instagram.android", RawEventType.ACTIVITY_RESUMED),
            RawUsageEvent(t0 + 83_000L, "com.instagram.android", RawEventType.ACTIVITY_PAUSED_OR_STOPPED),
            // User locks screen then unlocks later for Session 2 (30s)
            RawUsageEvent(t0 + 85_000L, "android", RawEventType.SCREEN_NON_INTERACTIVE),
            RawUsageEvent(t0 + 90_000L, "android", RawEventType.SCREEN_INTERACTIVE),
            RawUsageEvent(t0 + 91_000L, "com.instagram.android", RawEventType.ACTIVITY_RESUMED),
            RawUsageEvent(t0 + 121_000L, "com.instagram.android", RawEventType.ACTIVITY_PAUSED_OR_STOPPED),
            RawUsageEvent(t0 + 130_000L, "android", RawEventType.SCREEN_NON_INTERACTIVE)
        )

        val stats = ScreenTimeCalculator.computeWindow(
            events = events,
            windowStart = t0,
            windowEnd = t0 + 200_000L,
            isExcludedPackage = { it == "android" },
            minDisplayMillis = 15_000L
        )

        val ig = stats.appStatsByPackage["com.instagram.android"]!!
        // Exact active time: 40s + 40s + 30s = 110s (does NOT include the 2s or 8s gaps!)
        assertEquals(110_000L, ig.activeForegroundMillis)
        // Session count = 2 distinct opens (first visit coalesced, second separated by screen-off!)
        assertEquals(2, ig.sessionCount)
    }

    @Test
    fun computePackageUsageMillisMatchesDailyBudgetEnforcement() {
        val dayStart = 50_000_000L
        val events = listOf(
            RawUsageEvent(dayStart + 1_000L, "android", RawEventType.SCREEN_INTERACTIVE),
            RawUsageEvent(dayStart + 2_000L, "com.reddit.frontpage", RawEventType.ACTIVITY_RESUMED),
            RawUsageEvent(dayStart + 902_000L, "com.reddit.frontpage", RawEventType.ACTIVITY_PAUSED_OR_STOPPED), // 15 min
            RawUsageEvent(dayStart + 1_000_000L, "android", RawEventType.SCREEN_NON_INTERACTIVE)
        )

        val usedMs = ScreenTimeCalculator.computePackageUsageMillis(
            events = events,
            packageName = "com.reddit.frontpage",
            windowStart = dayStart,
            windowEnd = dayStart + 2_000_000L
        )
        assertEquals(15 * 60_000L, usedMs)
    }

    @Test
    fun peakHourBucketIdentifiesHourWithHighestForegroundUsage() {
        val dayStart = 100_000_000L
        val intervals = listOf(
            // 10m in hour 9
            ScreenTimeCalculator.TimeInterval(dayStart + 9 * 3_600_000L, dayStart + 9 * 3_600_000L + 600_000L),
            // 40m in hour 21 (9 PM)
            ScreenTimeCalculator.TimeInterval(dayStart + 21 * 3_600_000L + 300_000L, dayStart + 21 * 3_600_000L + 2_700_000L)
        )
        val peak = ScreenTimeCalculator.peakHourBucket(intervals, dayStart)
        assertEquals(21, peak?.first)
        assertEquals(2_400_000L, peak?.second)
    }

    @Test
    fun fiveYearAndSingleYearCalendarDayCountsHandleLeapYears() {
        assertEquals(365, daysInCalendarYear(2026))
        assertEquals(366, daysInCalendarYear(2028))
        assertEquals(1826, totalDaysInFiveYears(2026)) // 2026..2030 (includes 2028)
        assertEquals(1827, totalDaysInFiveYears(1996)) // 1996..2000 (includes 1996 & 2000)
        assertEquals(1825, totalDaysInFiveYears(2097)) // 2097..2101 (2100 is non-leap)
    }
}
