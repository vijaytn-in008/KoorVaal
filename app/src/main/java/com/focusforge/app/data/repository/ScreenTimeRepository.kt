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
    suspend fun getDailySummariesInRange(startDateKey: String, endDateKey: String): List<DayScreenTimeEntry>
    fun getTodayPackageUsageMillis(packageName: String): Long
}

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
                lastSevenDays = emptyList(),
                maxDayEntry = null,
                overallMaxApp = null
            )

        val now = System.currentTimeMillis()
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val entries = mutableListOf<DayScreenTimeEntry>()

        // Build last 7 days ordered oldest -> today (offset 6 down to 0)
        for (daysAgo in 6 downTo 0) {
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

        // Overall max app across the past 7 days (with fallback to 7-day UsageStats aggregate)
        val overallMaxApp = findOverallMaxApp(entries, usageStatsManager, now)

        ScreenTimeOverview(
            todaySummary = todaySummary,
            lastSevenDays = entries,
            maxDayEntry = maxDayEntry,
            overallMaxApp = overallMaxApp
        )
    }

    override suspend fun getDailySummariesInRange(
        startDateKey: String,
        endDateKey: String
    ): List<DayScreenTimeEntry> = withContext(Dispatchers.IO) {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext emptyList()
        val parseFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val now = System.currentTimeMillis()
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val startMs = try { parseFmt.parse(startDateKey)?.time } catch (_: Exception) { null } ?: return@withContext emptyList()
        val rawEndMs = try { parseFmt.parse(endDateKey)?.time } catch (_: Exception) { null } ?: startMs
        val clampedEndMs = min(rawEndMs, todayCal.timeInMillis)
        if (clampedEndMs < startMs) return@withContext emptyList()

        val cursor = Calendar.getInstance().apply {
            timeInMillis = startMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val allDayStarts = mutableListOf<Long>()
        while (cursor.timeInMillis <= clampedEndMs) {
            allDayStarts.add(cursor.timeInMillis)
            cursor.add(Calendar.DAY_OF_YEAR, 1)
        }
        // Cap detailed daily scan at most recent 31 days in range so annual reports remain instant
        val targetStarts = if (allDayStarts.size > 31) allDayStarts.takeLast(31) else allDayStarts
        val todayStartMs = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        targetStarts.map { dayStart ->
            val dayEnd = if (dayStart >= todayStartMs) now else dayStart + 86_400_000L - 1L
            val summary = computeSummaryForWindow(usageStatsManager, dayStart, dayEnd)
            val label = if (dayStart == todayStartMs) "Today" else dayFmt.format(Date(dayStart))
            DayScreenTimeEntry(
                dayLabel = label,
                dateLabel = dateFmt.format(Date(dayStart)),
                dayStartMillis = dayStart,
                summary = summary
            )
        }
    }

    private fun findOverallMaxApp(
        sevenDayEntries: List<DayScreenTimeEntry>,
        usageStatsManager: UsageStatsManager,
        now: Long
    ): AppUsageStat? {
        val sevenDayMax = sevenDayEntries
            .flatMap { it.summary.appUsageList }
            .groupBy { it.packageName }
            .values
            .map { list ->
                val first = list.first()
                first.copy(
                    totalTimeForegroundMillis = list.sumOf { it.totalTimeForegroundMillis },
                    sessionCount = list.sumOf { it.sessionCount }
                )
            }
            .maxByOrNull { it.totalTimeForegroundMillis }
        if (sevenDayMax != null && sevenDayMax.totalTimeForegroundMillis >= 15_000L) {
            return sevenDayMax
        }

        val sevenDaysAgo = now - 7L * 24L * 60L * 60L * 1000L
        val stats = try {
            usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, sevenDaysAgo, now)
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

        val topEntry = aggregated.maxByOrNull { it.value } ?: return null
        if (topEntry.value < 15_000L) return null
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

    /**
     * Queries today's accurate foreground usage millis for [packageName] (from 00:00 today until now).
     * Uses the same event reconstruction logic as [getScreenTimeOverview] so limits match charts.
     */
    override fun getTodayPackageUsageMillis(packageName: String): Long {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return 0L
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayStart = cal.timeInMillis
        val rawEvents = collectRawUsageEvents(usageStatsManager, dayStart, now)
        return ScreenTimeCalculator.computePackageUsageMillis(
            events = rawEvents,
            packageName = packageName,
            windowStart = dayStart,
            windowEnd = now
        )
    }

    private fun collectRawUsageEvents(
        usageStatsManager: UsageStatsManager,
        windowStart: Long,
        windowEnd: Long
    ): List<ScreenTimeCalculator.RawUsageEvent> {
        // Look back 2 hours before windowStart so apps open across midnight & screen state are initialized
        val queryStart = (windowStart - 2L * 3600_000L).coerceAtLeast(0L)
        val events = try {
            usageStatsManager.queryEvents(queryStart, windowEnd)
        } catch (_: Exception) {
            return emptyList()
        }
        val event = UsageEvents.Event()
        val rawList = mutableListOf<ScreenTimeCalculator.RawUsageEvent>()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val mappedType = when (event.eventType) {
                UsageEvents.Event.SCREEN_INTERACTIVE -> ScreenTimeCalculator.RawEventType.SCREEN_INTERACTIVE
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> ScreenTimeCalculator.RawEventType.SCREEN_NON_INTERACTIVE
                UsageEvents.Event.ACTIVITY_RESUMED -> ScreenTimeCalculator.RawEventType.ACTIVITY_RESUMED
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> ScreenTimeCalculator.RawEventType.ACTIVITY_PAUSED_OR_STOPPED
                else -> null
            } ?: continue
            rawList.add(ScreenTimeCalculator.RawUsageEvent(event.timeStamp, pkg, mappedType))
        }
        return rawList
    }

    private suspend fun computeSummaryForWindow(
        usageStatsManager: UsageStatsManager,
        startTime: Long,
        endTime: Long
    ): DailyScreenTimeSummary {
        val rawEvents = collectRawUsageEvents(usageStatsManager, startTime, endTime)
        val computed = ScreenTimeCalculator.computeWindow(
            events = rawEvents,
            windowStart = startTime,
            windowEnd = endTime,
            isExcludedPackage = { isCoreSystemPackage(it) },
            minDisplayMillis = 15_000L,
            sessionCoalesceGapMs = 15_000L
        )

        val pm = context.packageManager
        val is24Hour = DateFormat.is24HourFormat(context)
        val timeFmt = SimpleDateFormat(if (is24Hour) "HH:mm" else "h:mm a", Locale.getDefault())
        val appUsageList = mutableListOf<AppUsageStat>()
        var sumOfAllAppMillis = 0L

        for ((pkgName, stat) in computed.appStatsByPackage) {
            val appInfo = try {
                pm.getApplicationInfo(pkgName, 0)
            } catch (_: Exception) {
                null
            }
            val appForegroundMillis = stat.activeForegroundMillis
            sumOfAllAppMillis += appForegroundMillis

            val appName = if (appInfo != null) pm.getApplicationLabel(appInfo).toString() else pkgName
            val iconDrawable = try {
                appInfo?.loadIcon(pm)
            } catch (_: Exception) {
                null
            }
            val category = resolveAppCategory(pkgName, appInfo)
            val usageWindows = stat.sessionWindows
                .sortedByDescending { it.start }
                .take(12)
                .map { interval ->
                    "${timeFmt.format(Date(interval.start))} – ${timeFmt.format(Date(interval.end))}"
                }

            val peakBucket = ScreenTimeCalculator.peakHourBucket(stat.mergedActiveIntervals, startTime)
            val peakHourLabel = if (peakBucket != null) {
                val h = peakBucket.first
                val slotStart = startTime + h * 3_600_000L
                val slotEnd = slotStart + 3_600_000L
                val hrFmt = SimpleDateFormat(if (is24Hour) "HH:mm" else "h a", Locale.getDefault())
                "${hrFmt.format(Date(slotStart))}–${hrFmt.format(Date(slotEnd))}"
            } else ""

            appUsageList.add(
                AppUsageStat(
                    packageName = pkgName,
                    appName = appName,
                    iconDrawable = iconDrawable,
                    totalTimeForegroundMillis = appForegroundMillis,
                    categoryMedium = category,
                    sessionCount = stat.sessionCount,
                    usageWindows = usageWindows,
                    peakHourWindow = peakHourLabel
                )
            )
        }

        // Fallback to aggregated UsageStats when OEM cleared raw UsageEvents prematurely for older days
        if (appUsageList.isEmpty()) {
            try {
                val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
                stats?.forEach { st ->
                    val pkg = st.packageName ?: return@forEach
                    if (isCoreSystemPackage(pkg)) return@forEach
                    val fg = st.totalTimeInForeground
                    if (fg >= 15_000L) {
                        val appInfo = try { pm.getApplicationInfo(pkg, 0) } catch (_: Exception) { null }
                        val appName = if (appInfo != null) pm.getApplicationLabel(appInfo).toString() else pkg
                        val iconDrawable = try { appInfo?.loadIcon(pm) } catch (_: Exception) { null }
                        sumOfAllAppMillis += fg
                        appUsageList.add(
                            AppUsageStat(
                                packageName = pkg,
                                appName = appName,
                                iconDrawable = iconDrawable,
                                totalTimeForegroundMillis = fg,
                                categoryMedium = resolveAppCategory(pkg, appInfo),
                                sessionCount = 1,
                                usageWindows = emptyList()
                            )
                        )
                    }
                }
            } catch (_: Exception) {}
        }

        val trueDeviceWallClockMillis = if (computed.totalDeviceWallClockMillis > 0L) {
            computed.totalDeviceWallClockMillis
        } else {
            sumOfAllAppMillis
        }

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
