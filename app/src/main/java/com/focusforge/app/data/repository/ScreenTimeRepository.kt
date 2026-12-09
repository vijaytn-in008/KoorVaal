package com.focusforge.app.data.repository

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.text.format.DateFormat
import com.focusforge.app.data.local.dao.BlockedAppAttemptDao
import com.focusforge.app.data.local.dao.BlockedAppDao
import com.focusforge.app.data.local.dao.TimeBlockDao
import com.focusforge.app.data.model.AppBlockedDurationStat
import com.focusforge.app.data.model.AppCategoryMedium
import com.focusforge.app.data.model.AppUsageStat
import com.focusforge.app.data.model.CategoryUsageStat
import com.focusforge.app.data.model.DailyScreenTimeSummary
import com.focusforge.app.data.model.DayScreenTimeEntry
import com.focusforge.app.data.model.ScreenTimeOverview
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.scheduling.OccurrenceEngine
import com.focusforge.app.scheduling.SkippedBlockStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

interface ScreenTimeRepository {
    suspend fun getTodayScreenTimeSummary(): DailyScreenTimeSummary
    suspend fun getScreenTimeOverview(): ScreenTimeOverview
}

private data class TimeInterval(val start: Long, val end: Long)

@Singleton
class ScreenTimeRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val blockedAppDao: BlockedAppDao,
    private val blockedAppAttemptDao: BlockedAppAttemptDao,
    private val timeBlockDao: TimeBlockDao,
    private val policyStore: PolicyStore,
    private val occurrenceEngine: OccurrenceEngine
) : ScreenTimeRepository {

    override suspend fun getTodayScreenTimeSummary(): DailyScreenTimeSummary = withContext(Dispatchers.IO) {
        val snap = policyStore.policySnapshot.value
        ShieldBlockDurationTracker.recordPolicyState(context, snap.activeProfile, snap.blockedApps)
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext DailyScreenTimeSummary(0L, 0L, emptyList(), emptyList(), null)

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()
        computeSummaryForWindow(usageStatsManager, startTime, endTime)
    }

    override suspend fun getScreenTimeOverview(): ScreenTimeOverview = withContext(Dispatchers.IO) {
        val snap = policyStore.policySnapshot.value
        ShieldBlockDurationTracker.recordPolicyState(context, snap.activeProfile, snap.blockedApps)
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext ScreenTimeOverview(
                todaySummary = DailyScreenTimeSummary(0L, 0L, emptyList(), emptyList(), null),
                lastFiveDays = emptyList(),
                maxDayEntry = null,
                overallMaxApp = null
            )

        val now = System.currentTimeMillis()
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val entries = mutableListOf<DayScreenTimeEntry>()

        // Build last 5 days ordered oldest -> today (offset 4 down to 0)
        for (daysAgo in 4 downTo 0) {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dayStart = cal.timeInMillis
            val dayEnd = if (daysAgo == 0) {
                now
            } else {
                (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis - 1L
            }
            val summary = computeSummaryForWindow(usageStatsManager, dayStart, dayEnd)
            val label = when (daysAgo) {
                0 -> "Today"
                1 -> "Yest"
                else -> dayFmt.format(Date(dayStart))
            }
            entries.add(
                DayScreenTimeEntry(
                    dayLabel = label,
                    dateLabel = dateFmt.format(Date(dayStart)),
                    dayStartMillis = dayStart,
                    summary = summary
                )
            )
        }

        val todaySummary = entries.last().summary
        val maxDayEntry = entries.maxByOrNull { it.summary.totalScreenTimeMillis }

        // Overall max app across the past 30 days (with fallback to 5-day aggregate)
        val overallMaxApp = findOverallMaxApp(usageStatsManager, now, entries)

        ScreenTimeOverview(
            todaySummary = todaySummary,
            lastFiveDays = entries,
            maxDayEntry = maxDayEntry,
            overallMaxApp = overallMaxApp
        )
    }

    private fun findOverallMaxApp(
        usageStatsManager: UsageStatsManager,
        now: Long,
        fiveDayEntries: List<DayScreenTimeEntry>
    ): AppUsageStat? {
        val thirtyDaysAgo = now - 30L * 24L * 60L * 60L * 1000L
        val stats = try {
            usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_MONTHLY, thirtyDaysAgo, now)
        } catch (_: Exception) {
            null
        }
        val pm = context.packageManager
        val aggregated = mutableMapOf<String, Long>()
        stats?.forEach { stat ->
            val pkg = stat.packageName ?: return@forEach
            if (isCoreSystemPackage(pkg)) return@forEach
            val fg = stat.totalTimeInForeground
            if (fg > 0L) {
                aggregated[pkg] = (aggregated[pkg] ?: 0L) + fg
            }
        }

        val topEntry = aggregated.maxByOrNull { it.value }
        if (topEntry != null && topEntry.value >= 30_000L) {
            val appInfo = try {
                pm.getApplicationInfo(topEntry.key, 0)
            } catch (_: Exception) {
                null
            }
            val appName = if (appInfo != null) pm.getApplicationLabel(appInfo).toString() else topEntry.key
            val iconDrawable = try {
                appInfo?.loadIcon(pm)
            } catch (_: Exception) {
                null
            }
            return AppUsageStat(
                packageName = topEntry.key,
                appName = appName,
                iconDrawable = iconDrawable,
                totalTimeForegroundMillis = topEntry.value,
                categoryMedium = resolveAppCategory(topEntry.key, appInfo)
            )
        }

        // Fallback to highest app in the 5-day window
        return fiveDayEntries
            .flatMap { it.summary.appUsageList }
            .groupBy { it.packageName }
            .values
            .map { list ->
                val first = list.first()
                first.copy(totalTimeForegroundMillis = list.sumOf { it.totalTimeForegroundMillis })
            }
            .maxByOrNull { it.totalTimeForegroundMillis }
    }

    private suspend fun computeSummaryForWindow(
        usageStatsManager: UsageStatsManager,
        startTime: Long,
        endTime: Long
    ): DailyScreenTimeSummary {
        // 1. Query raw usage events for the window to accurately reconstruct wall-clock time
        val events = usageStatsManager.queryEvents(startTime, endTime)
        val event = UsageEvents.Event()

        val screenIntervals = mutableListOf<TimeInterval>()
        var screenOn = false
        var lastScreenOnTs = startTime

        val appIntervalsMap = mutableMapOf<String, MutableList<TimeInterval>>()
        val resumedAtMap = mutableMapOf<String, Long>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val ts = event.timeStamp
            val pkg = event.packageName ?: continue

            when (event.eventType) {
                UsageEvents.Event.SCREEN_INTERACTIVE -> {
                    if (!screenOn) {
                        screenOn = true
                        lastScreenOnTs = ts
                    }
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    if (screenOn) {
                        screenIntervals.add(TimeInterval(lastScreenOnTs, ts))
                        screenOn = false
                    }
                }
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    resumedAtMap[pkg] = ts
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val startTs = resumedAtMap.remove(pkg)
                    if (startTs != null && ts > startTs) {
                        appIntervalsMap.getOrPut(pkg) { mutableListOf() }.add(TimeInterval(startTs, ts))
                    }
                }
            }
        }

        // Close ongoing screen interval if currently on
        if (screenOn) {
            screenIntervals.add(TimeInterval(lastScreenOnTs, endTime))
        }

        // Close any currently resumed apps
        for ((pkg, startTs) in resumedAtMap) {
            if (endTime > startTs) {
                appIntervalsMap.getOrPut(pkg) { mutableListOf() }.add(TimeInterval(startTs, endTime))
            }
        }

        val pm = context.packageManager
        val appUsageList = mutableListOf<AppUsageStat>()
        var sumOfAllAppMillis = 0L

        // Collect all non-system app intervals to calculate the union wall-clock time
        val allValidAppIntervals = mutableListOf<TimeInterval>()

        for ((pkgName, rawIntervals) in appIntervalsMap) {
            // Exclude core system packages (include FocusForge's own screen time as requested)
            if (isCoreSystemPackage(pkgName)) continue

            val appInfo = try {
                pm.getApplicationInfo(pkgName, 0)
            } catch (_: Exception) {
                null
            }

            val isSystemApp = (appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0)
            if (isSystemApp && isCoreSystemPackage(pkgName)) continue

            // Merge overlapping intervals for this single app
            val mergedAppIntervals = mergeIntervals(rawIntervals)
            val appForegroundMillis = mergedAppIntervals.sumOf { it.end - it.start }

            // Filter out momentary transitions (< 30 seconds)
            if (appForegroundMillis < 30_000L) continue

            sumOfAllAppMillis += appForegroundMillis
            allValidAppIntervals.addAll(mergedAppIntervals)

            val appName = if (appInfo != null) pm.getApplicationLabel(appInfo).toString() else pkgName
            val iconDrawable = try {
                appInfo?.loadIcon(pm)
            } catch (_: Exception) {
                null
            }
            val category = resolveAppCategory(pkgName, appInfo)
            val is24Hour = DateFormat.is24HourFormat(context)
            val timeFmt = SimpleDateFormat(if (is24Hour) "HH:mm" else "h:mm a", Locale.getDefault())
            val usageWindows = mergedAppIntervals
                .filter { (it.end - it.start) >= 15_000L }
                .sortedByDescending { it.start }
                .take(12)
                .map { interval ->
                    "${timeFmt.format(Date(interval.start))} – ${timeFmt.format(Date(interval.end))}"
                }

            appUsageList.add(
                AppUsageStat(
                    packageName = pkgName,
                    appName = appName,
                    iconDrawable = iconDrawable,
                    totalTimeForegroundMillis = appForegroundMillis,
                    categoryMedium = category,
                    sessionCount = mergedAppIntervals.size,
                    usageWindows = usageWindows
                )
            )
        }

        // 2. Intersect all app intervals with SCREEN_INTERACTIVE intervals
        // Ensures only moments when the screen was active AND an app was in use count
        val interactiveAppIntervals = mutableListOf<TimeInterval>()
        if (screenIntervals.isNotEmpty()) {
            for (appInt in allValidAppIntervals) {
                for (screenInt in screenIntervals) {
                    val overlapStart = max(appInt.start, screenInt.start)
                    val overlapEnd = min(appInt.end, screenInt.end)
                    if (overlapEnd > overlapStart) {
                        interactiveAppIntervals.add(TimeInterval(overlapStart, overlapEnd))
                    }
                }
            }
        } else {
            // Fallback if SCREEN_INTERACTIVE events were not present in the log window
            interactiveAppIntervals.addAll(allValidAppIntervals)
        }

        // 3. Union merge: each moment in time is counted only once!
        val mergedDeviceIntervals = mergeIntervals(interactiveAppIntervals)
        val trueDeviceWallClockMillis = mergedDeviceIntervals.sumOf { it.end - it.start }

        // Sort descending by foreground time
        appUsageList.sortByDescending { it.totalTimeForegroundMillis }

        // Category breakdown calculation based on per-app usage
        val categoryTotals = mutableMapOf<AppCategoryMedium, Long>()
        for (app in appUsageList) {
            categoryTotals[app.categoryMedium] = (categoryTotals[app.categoryMedium] ?: 0L) + app.totalTimeForegroundMillis
        }

        val categoryBreakdown = categoryTotals.map { (cat, millis) ->
            CategoryUsageStat(
                category = cat,
                displayName = formatCategoryName(cat),
                totalMillis = millis,
                percentageOfTotal = if (sumOfAllAppMillis > 0) millis.toFloat() / sumOfAllAppMillis.toFloat() else 0f
            )
        }.sortedByDescending { it.totalMillis }

        val blockedAppDurations = computeBlockedDurationsForWindow(startTime, endTime)
        val totalBlockedMillis = blockedAppDurations.maxOfOrNull { it.blockedMillis } ?: 0L

        return DailyScreenTimeSummary(
            totalScreenTimeMillis = trueDeviceWallClockMillis,
            appSumMillis = sumOfAllAppMillis,
            appUsageList = appUsageList,
            categoryBreakdown = categoryBreakdown,
            topApp = appUsageList.firstOrNull(),
            blockedAppDurations = blockedAppDurations,
            totalBlockedMillis = totalBlockedMillis
        )
    }

    private suspend fun computeBlockedDurationsForWindow(
        windowStart: Long,
        windowEnd: Long
    ): List<AppBlockedDurationStat> {
        val now = System.currentTimeMillis()
        val effectiveEnd = min(windowEnd, now)
        if (effectiveEnd <= windowStart) return emptyList()

        val dateKey = ActivityProgressCalculator.dateKey(windowStart)
        val cal = Calendar.getInstance().apply { timeInMillis = windowStart }
        val isoDay = OccurrenceEngine.calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
        val daySkipped = SkippedBlockStorage.isDaySkipped(context, dateKey)

        val blockedEntities = try {
            blockedAppDao.getActiveBlockedAppsSync()
        } catch (_: Exception) {
            emptyList()
        }
        val activeGlobalPkgs = blockedEntities.filter { it.isBlocked }.associate { it.packageName to it.appName }

        val intervalsByPkg = ShieldBlockDurationTracker.getIntervalsForWindow(context, windowStart, effectiveEnd)
            .toMutableMap()
            .mapValues { it.value.toMutableList() }
            .toMutableMap()

        // Also incorporate scheduled enforcing time-block intervals on this date up to effectiveEnd
        if (!daySkipped) {
            val allBlocks = try {
                timeBlockDao.getEnabledBlocksSync()
            } catch (_: Exception) {
                emptyList()
            }
            val segments = occurrenceEngine.segmentsForDay(allBlocks, isoDay, dateKey)
            for (seg in segments) {
                val blk = seg.block
                val blkSkipped = SkippedBlockStorage.isSkippedOnDate(context, blk.id, dateKey)
                if (blkSkipped && !blk.enforcePolicyWhenSkipped) continue

                val blkSpecificPkgs = blk.blockedAppsCsv.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
                val enforcingPkgs = if (blkSpecificPkgs.isNotEmpty()) {
                    blkSpecificPkgs
                } else if (blk.overrideShieldProfile != null && blk.overrideShieldProfile != "OFF") {
                    activeGlobalPkgs.keys
                } else {
                    emptySet()
                }
                if (enforcingPkgs.isEmpty()) continue

                val segStartMs = windowStart + seg.startMinute * 60_000L
                val segEndMs = min(windowStart + seg.endMinute * 60_000L, effectiveEnd)
                if (segEndMs > segStartMs) {
                    val clippedStart = max(segStartMs, windowStart)
                    if (segEndMs > clippedStart) {
                        for (pkg in enforcingPkgs) {
                            intervalsByPkg.getOrPut(pkg) { mutableListOf() }
                                .add(ShieldBlockDurationTracker.EpochRange(clippedStart, segEndMs))
                        }
                    }
                }
            }
        }

        val allAttempts = try {
            blockedAppAttemptDao.getAllAttempts().first()
                .filter { it.timestamp in windowStart..effectiveEnd }
                .groupBy { it.packageName }
        } catch (_: Exception) {
            emptyMap()
        }

        val pm = context.packageManager
        val allPkgs = (intervalsByPkg.keys + activeGlobalPkgs.keys + allAttempts.keys).distinct()
        return allPkgs.mapNotNull { pkg ->
            val merged = ShieldBlockDurationTracker.mergeAndPrune(intervalsByPkg[pkg].orEmpty(), 0L)
            val totalMs = merged.sumOf { it.end - it.start }
            val attempts = allAttempts[pkg]?.size ?: 0
            if (totalMs < 60_000L && attempts == 0) return@mapNotNull null
            val appName = activeGlobalPkgs[pkg]
                ?: allAttempts[pkg]?.firstOrNull()?.appName
                ?: try {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                } catch (_: Exception) {
                    pkg
                }
            AppBlockedDurationStat(
                packageName = pkg,
                appName = appName,
                blockedMillis = totalMs,
                attemptCount = attempts
            )
        }.sortedByDescending { it.blockedMillis }
    }

    private fun mergeIntervals(intervals: List<TimeInterval>): List<TimeInterval> {
        if (intervals.isEmpty()) return emptyList()
        val sorted = intervals.sortedBy { it.start }
        val merged = mutableListOf<TimeInterval>()
        var current = sorted[0]

        for (i in 1 until sorted.size) {
            val next = sorted[i]
            if (next.start <= current.end) {
                current = TimeInterval(current.start, max(current.end, next.end))
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }

    private fun resolveAppCategory(packageName: String, appInfo: ApplicationInfo?): AppCategoryMedium {
        val lowerPkg = packageName.lowercase()

        // Keyword overrides for popular social / entertainment / productivity apps
        if (lowerPkg.contains("instagram") || lowerPkg.contains("facebook") ||
            lowerPkg.contains("twitter") || lowerPkg.contains("snapchat") ||
            lowerPkg.contains("reddit") || lowerPkg.contains("tiktok") ||
            lowerPkg.contains("threads") || lowerPkg.contains("whatsapp") ||
            lowerPkg.contains("telegram") || lowerPkg.contains("discord")
        ) {
            return AppCategoryMedium.SOCIAL
        }

        if (lowerPkg.contains("youtube") || lowerPkg.contains("netflix") ||
            lowerPkg.contains("spotify") || lowerPkg.contains("primevideo") ||
            lowerPkg.contains("hotstar") || lowerPkg.contains("twitch")
        ) {
            return AppCategoryMedium.MEDIA_ENTERTAINMENT
        }

        if (lowerPkg.contains("docs") || lowerPkg.contains("sheets") ||
            lowerPkg.contains("notion") || lowerPkg.contains("anki") ||
            lowerPkg.contains("evernote") || lowerPkg.contains("classroom") ||
            lowerPkg.contains("canvas") || lowerPkg.contains("focusforge")
        ) {
            return AppCategoryMedium.PRODUCTIVITY_EDUCATION
        }

        // Android native category metadata fallback (API 26+)
        if (appInfo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategoryMedium.SOCIAL
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategoryMedium.MEDIA_ENTERTAINMENT
                ApplicationInfo.CATEGORY_GAME -> return AppCategoryMedium.GAMING
                ApplicationInfo.CATEGORY_NEWS -> return AppCategoryMedium.NEWS
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategoryMedium.PRODUCTIVITY_EDUCATION
            }
        }

        return AppCategoryMedium.OTHER
    }

    private fun formatCategoryName(category: AppCategoryMedium): String {
        return when (category) {
            AppCategoryMedium.SOCIAL -> "Social & Messaging"
            AppCategoryMedium.MEDIA_ENTERTAINMENT -> "Video & Entertainment"
            AppCategoryMedium.PRODUCTIVITY_EDUCATION -> "Productivity & Study"
            AppCategoryMedium.GAMING -> "Gaming"
            AppCategoryMedium.NEWS -> "News & Articles"
            AppCategoryMedium.OTHER -> "Utilities & Other"
        }
    }

    private fun isCoreSystemPackage(pkgName: String): Boolean {
        return pkgName.startsWith("com.android.systemui") ||
                pkgName == "android" ||
                pkgName.contains("launcher") ||
                pkgName.contains("systemui") ||
                pkgName.contains("inputmethod")
    }
}
