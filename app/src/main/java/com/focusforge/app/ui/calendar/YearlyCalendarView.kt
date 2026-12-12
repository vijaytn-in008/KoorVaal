package com.focusforge.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusforge.app.data.local.entity.ActivityLogEntity
import com.focusforge.app.data.local.entity.ActivityLogSource
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.BlockRunEntity
import com.focusforge.app.data.local.entity.SessionEntity
import com.focusforge.app.data.local.entity.TaskEntity
import com.focusforge.app.data.local.entity.TimeBlockEntity
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.scheduling.OccurrenceEngine
import com.focusforge.app.ui.components.ForgeCard
import com.focusforge.app.ui.theme.Amber500
import com.focusforge.app.ui.theme.Emerald500
import com.focusforge.app.ui.theme.Indigo500
import java.text.DateFormatSymbols
import java.util.Calendar

enum class YearlyHorizon(val label: String) {
    ONE_YEAR("365 Days"),
    FIVE_YEARS("5 Years")
}

private enum class OneYearDisplayStyle(val label: String) {
    GRID("Full Year Grid"),
    MONTHS("12 Months")
}

private data class GridDayCell(
    val dateKey: String,
    val dayOfMonth: Int,
    val monthZeroBased: Int,
    val isoDayOfWeek: Int,
    val isToday: Boolean,
    val timerCount: Int,
    val blockDoneCount: Int,
    val taskOrActCount: Int,
    val hasPlannedBlock: Boolean
)

private data class MiniDayCell(
    val dayOfMonth: Int,
    val dateKey: String,
    val isToday: Boolean,
    val dotColor: Color?
)

private data class MonthSummary(
    val year: Int,
    val monthZeroBased: Int,
    val monthTitle: String,
    val leadingEmptyCount: Int,
    val days: List<MiniDayCell>,
    val activeDayCount: Int,
    val focusMinutes: Int
)

/**
 * Interactive 365/366-Day full-year contribution grid and exact 5-Year (1825/1826/1827 days) overview.
 * Tracks days where Timer sessions started, Time-blocks were logged, and Tasks/Activities were logged.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YearlyCalendarView(
    allBlocks: List<TimeBlockEntity>,
    allRuns: List<BlockRunEntity>,
    allSessions: List<SessionEntity>,
    allTasks: List<TaskEntity> = emptyList(),
    allActivityLogs: List<ActivityLogEntity> = emptyList(),
    onOpenDateInTimeline: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayCal = remember { Calendar.getInstance() }
    val currentYear = todayCal.get(Calendar.YEAR)
    val todayDateKey = remember { ActivityProgressCalculator.dateKey(todayCal.timeInMillis) }

    var horizon by remember { mutableStateOf(YearlyHorizon.ONE_YEAR) }
    var yearDisplayStyle by remember { mutableStateOf(OneYearDisplayStyle.GRID) }
    var focusedYear by remember { mutableIntStateOf(currentYear) }
    var selectedDateKey by remember { mutableStateOf(todayDateKey) }

    val occurrenceEngine = remember { OccurrenceEngine() }
    val monthNames = remember { DateFormatSymbols().months }
    val shortMonthNames = remember { DateFormatSymbols().shortMonths }

    val runsByDate = remember(allRuns) {
        allRuns.filter { !it.deleted }.groupBy { it.date }
    }
    val sessionsByDate = remember(allSessions) {
        allSessions.groupBy { ActivityProgressCalculator.dateKey(it.startTime) }
    }
    val tasksCountByDate = remember(allTasks) {
        val map = mutableMapOf<String, Int>()
        allTasks.filter { !it.deleted }.forEach { t ->
            t.doneAt?.let { ms ->
                val dk = ActivityProgressCalculator.dateKey(ms)
                map[dk] = (map[dk] ?: 0) + 1
            }
            t.lastLoggedAt?.let { ms ->
                val dk = ActivityProgressCalculator.dateKey(ms)
                map[dk] = (map[dk] ?: 0) + 1
            }
        }
        map
    }
    val actLogsByDate = remember(allActivityLogs) {
        allActivityLogs
            .filter { !it.deleted && it.source != ActivityLogSource.RESISTED.name }
            .groupBy { it.date }
    }

    val selectedDaySummary = remember(
        selectedDateKey,
        allBlocks,
        runsByDate,
        sessionsByDate,
        tasksCountByDate,
        actLogsByDate
    ) {
        val runs = runsByDate[selectedDateKey].orEmpty()
        val doneOrStartedBlocks = runs.count {
            it.attendance == BlockAttendance.ATTENDED.name ||
                it.attendance == BlockAttendance.PARTLY.name ||
                it.endedAt != null ||
                it.startedAt > 0L
        }
        val daySessions = sessionsByDate[selectedDateKey].orEmpty()
        val focusMin = daySessions.sumOf { it.durationMin }
        val otherCount = (tasksCountByDate[selectedDateKey] ?: 0) + actLogsByDate[selectedDateKey].orEmpty().size
        listOf(daySessions.size, focusMin, doneOrStartedBlocks, otherCount)
    }

    val yearTotalDays = remember(focusedYear) { daysInCalendarYear(focusedYear) }
    val fiveYearTotalDays = remember(focusedYear) {
        (focusedYear..(focusedYear + 4)).sumOf { daysInCalendarYear(it) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Horizon Switcher + Year Pager
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                YearlyHorizon.entries.forEach { option ->
                    val label = if (option == YearlyHorizon.ONE_YEAR) {
                        "$yearTotalDays Days"
                    } else {
                        "5Y • $fiveYearTotalDays d"
                    }
                    FilterChip(
                        selected = horizon == option,
                        onClick = { horizon = option },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (focusedYear != currentYear || selectedDateKey != todayDateKey) {
                    TextButton(
                        onClick = {
                            focusedYear = currentYear
                            selectedDateKey = todayDateKey
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Today", style = MaterialTheme.typography.labelSmall)
                    }
                }
                IconButton(
                    onClick = { focusedYear -= if (horizon == YearlyHorizon.ONE_YEAR) 1 else 5 },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
                }
                Text(
                    text = if (horizon == YearlyHorizon.ONE_YEAR) {
                        "$focusedYear"
                    } else {
                        "$focusedYear–${focusedYear + 4}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { focusedYear += if (horizon == YearlyHorizon.ONE_YEAR) 1 else 5 },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
                }
            }
        }

        // Top Selected Day + Status Strip
        ForgeCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            borderColor = Emerald500.copy(alpha = 0.28f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedDateKey == todayDateKey) "Today • $selectedDateKey" else "Day • $selectedDateKey",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${selectedDaySummary[0]} timer (${selectedDaySummary[1]}m) • ${selectedDaySummary[2]} block(s) • ${selectedDaySummary[3]} task/act",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { onOpenDateInTimeline(selectedDateKey) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("Open Day", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (horizon == YearlyHorizon.ONE_YEAR) {
            val yearCells = remember(
                focusedYear,
                allBlocks,
                runsByDate,
                sessionsByDate,
                tasksCountByDate,
                actLogsByDate,
                todayDateKey
            ) {
                buildYearDayCells(
                    year = focusedYear,
                    totalDays = yearTotalDays,
                    todayDateKey = todayDateKey,
                    allBlocks = allBlocks,
                    runsByDate = runsByDate,
                    sessionsByDate = sessionsByDate,
                    tasksCountByDate = tasksCountByDate,
                    actLogsByDate = actLogsByDate,
                    occurrenceEngine = occurrenceEngine
                )
            }

            val timerActiveDays = remember(yearCells) { yearCells.count { it.timerCount > 0 } }
            val blockActiveDays = remember(yearCells) { yearCells.count { it.blockDoneCount > 0 } }
            val otherActiveDays = remember(yearCells) { yearCells.count { it.taskOrActCount > 0 } }
            val activeTotalDays = remember(yearCells) {
                yearCells.count { it.timerCount > 0 || it.blockDoneCount > 0 || it.taskOrActCount > 0 }
            }
            val totalFocusMinYear = remember(focusedYear, sessionsByDate) {
                val prefix = "%04d-".format(focusedYear)
                sessionsByDate.entries.sumOf { (k, v) ->
                    if (k.startsWith(prefix)) v.sumOf { it.durationMin } else 0
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OneYearDisplayStyle.entries.forEach { st ->
                        FilterChip(
                            selected = yearDisplayStyle == st,
                            onClick = { yearDisplayStyle = st },
                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text(
                    text = "${activeTotalDays}d active • ${com.focusforge.app.util.TimeUtils.formatMinutesToDuration(totalFocusMinYear)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (yearDisplayStyle == OneYearDisplayStyle.GRID) {
                // Big, uncluttered full-year contribution grid card with smooth horizontal day/week scrolling
                ForgeCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    borderColor = Emerald500.copy(alpha = 0.35f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$focusedYear • $yearTotalDays Days",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${timerActiveDays}d timer • ${blockActiveDays}d blocks • ${otherActiveDays}d logs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FullYearContributionGrid(
                            cells = yearCells,
                            shortMonthNames = shortMonthNames,
                            selectedDateKey = selectedDateKey,
                            onSelectDate = { selectedDateKey = it },
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LegendDot(color = Emerald500, label = "Timer + Blocks")
                            LegendDot(color = Indigo500, label = "Timer / Block")
                            LegendDot(color = Amber500, label = "Tasks / Activities")
                            LegendDot(color = MaterialTheme.colorScheme.surfaceVariant, label = "Open day")
                        }
                    }
                }
            } else {
                val months = remember(focusedYear, allBlocks, runsByDate, sessionsByDate, todayDateKey) {
                    (0..11).map { monthZero ->
                        buildMonthSummary(
                            year = focusedYear,
                            monthZeroBased = monthZero,
                            monthTitle = monthNames.getOrNull(monthZero).orEmpty().ifBlank { "Month ${monthZero + 1}" },
                            todayDateKey = todayDateKey,
                            allBlocks = allBlocks,
                            runsByDate = runsByDate,
                            sessionsByDate = sessionsByDate,
                            occurrenceEngine = occurrenceEngine
                        )
                    }
                }
                val monthRows = remember(months) { months.chunked(2) }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(monthRows) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { month ->
                                MiniMonthCard(
                                    summary = month,
                                    selectedDateKey = selectedDateKey,
                                    onDayClick = { dateKey -> selectedDateKey = dateKey },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            // 5-Year Horizon View: Unified top-to-bottom scrollable grid (1825/1826/1827 days) with top day status
            val yearRange = remember(focusedYear) { (focusedYear..(focusedYear + 4)).toList() }
            val fiveYearData = remember(
                yearRange,
                allBlocks,
                runsByDate,
                sessionsByDate,
                tasksCountByDate,
                actLogsByDate,
                todayDateKey
            ) {
                yearRange.map { yr ->
                    yr to buildYearDayCells(
                        year = yr,
                        totalDays = daysInCalendarYear(yr),
                        todayDateKey = todayDateKey,
                        allBlocks = allBlocks,
                        runsByDate = runsByDate,
                        sessionsByDate = sessionsByDate,
                        tasksCountByDate = tasksCountByDate,
                        actLogsByDate = actLogsByDate,
                        occurrenceEngine = occurrenceEngine
                    )
                }
            }
            val fiveYearStats = remember(fiveYearData, sessionsByDate, yearRange) {
                var activeDays = 0
                var timerDays = 0
                var blockDays = 0
                var otherDays = 0
                fiveYearData.forEach { (_, cells) ->
                    cells.forEach { c ->
                        if (c.timerCount > 0) timerDays++
                        if (c.blockDoneCount > 0) blockDays++
                        if (c.taskOrActCount > 0) otherDays++
                        if (c.timerCount > 0 || c.blockDoneCount > 0 || c.taskOrActCount > 0) activeDays++
                    }
                }
                val prefixes = yearRange.map { "%04d-".format(it) }
                val totalFocusMin = sessionsByDate.entries.sumOf { (k, v) ->
                    if (prefixes.any { k.startsWith(it) }) v.sumOf { it.durationMin } else 0
                }
                listOf(activeDays, timerDays, blockDays, otherDays, totalFocusMin)
            }

            // Status of 5-year days pinned right at the top
            ForgeCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${fiveYearStats[0]} / $fiveYearTotalDays active days",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Focus ${com.focusforge.app.util.TimeUtils.formatMinutesToDuration(fiveYearStats[4])}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Emerald500
                        )
                    }
                    Text(
                        text = "${fiveYearStats[1]}d timer • ${fiveYearStats[2]}d blocks • ${fiveYearStats[3]}d tasks & activities",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LegendDot(color = Emerald500, label = "Timer + Blocks")
                        LegendDot(color = Indigo500, label = "Timer / Block")
                        LegendDot(color = Amber500, label = "Task / Act")
                        LegendDot(color = MaterialTheme.colorScheme.surfaceVariant, label = "Open")
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                fiveYearData.forEach { (yr, cells) ->
                    val yrActive = cells.count { it.timerCount > 0 || it.blockDoneCount > 0 || it.taskOrActCount > 0 }
                    val prefix = "%04d-".format(yr)
                    val yrFocusMin = sessionsByDate.entries.sumOf { (k, v) ->
                        if (k.startsWith(prefix)) v.sumOf { it.durationMin } else 0
                    }
                    item(key = "hdr_$yr") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable {
                                    focusedYear = yr
                                    horizon = YearlyHorizon.ONE_YEAR
                                }
                            ) {
                                Text(
                                    text = "$yr (${cells.size}d)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (yr == currentYear) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (yr == currentYear) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "Now",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${yrActive}d active • ${com.focusforge.app.util.TimeUtils.formatMinutesToDuration(yrFocusMin)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val rows = cells.chunked(24)
                    itemsIndexed(rows, key = { idx, _ -> "yr_${yr}_row_$idx" }) { _, rowCells ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            rowCells.forEach { cell ->
                                val isSelected = cell.dateKey == selectedDateKey
                                val hasTimerAndBlock = cell.timerCount > 0 && cell.blockDoneCount > 0
                                val hasTimerOrBlock = cell.timerCount > 0 || cell.blockDoneCount > 0
                                val hasOther = cell.taskOrActCount > 0
                                val bgColor = when {
                                    hasTimerAndBlock -> Emerald500
                                    hasTimerOrBlock -> Indigo500
                                    hasOther -> Amber500
                                    cell.hasPlannedBlock -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                                val borderColor = when {
                                    isSelected -> MaterialTheme.colorScheme.onSurface
                                    cell.isToday -> MaterialTheme.colorScheme.primary
                                    else -> Color.Transparent
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(bgColor)
                                        .then(
                                            if (borderColor != Color.Transparent) {
                                                Modifier.border(1.5.dp, borderColor, RoundedCornerShape(3.dp))
                                            } else Modifier
                                        )
                                        .clickable { selectedDateKey = cell.dateKey }
                                )
                            }
                            val missing = 24 - rowCells.size
                            if (missing > 0) {
                                repeat(missing) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullYearContributionGrid(
    cells: List<GridDayCell>,
    shortMonthNames: Array<String>,
    selectedDateKey: String,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (cells.isEmpty()) return
    val leadingBlanks = (cells.first().isoDayOfWeek - 1).coerceIn(0, 6)
    val paddedCells: List<GridDayCell?> = List(leadingBlanks) { null } + cells
    val weeks = remember(paddedCells) { paddedCells.chunked(7) }
    val monthStartWeekIndex = remember(weeks) {
        val map = mutableMapOf<Int, Int>()
        weeks.forEachIndexed { wIdx, weekCol ->
            val firstDay = weekCol.firstOrNull { it != null }
            if (firstDay != null && !map.containsKey(firstDay.monthZeroBased)) {
                map[firstDay.monthZeroBased] = wIdx
            }
        }
        map
    }
    val weekHeaders = remember(weeks, shortMonthNames) {
        var lastMonth = -1
        weeks.map { weekCol ->
            val firstRealDay = weekCol.firstOrNull { it != null }
            if (firstRealDay != null && firstRealDay.monthZeroBased != lastMonth) {
                lastMonth = firstRealDay.monthZeroBased
                shortMonthNames.getOrNull(firstRealDay.monthZeroBased).orEmpty().take(3)
            } else {
                ""
            }
        }
    }
    val initialWeekIdx = remember(weeks, selectedDateKey) {
        weeks.indexOfFirst { col -> col.any { it?.dateKey == selectedDateKey } }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialWeekIdx)
    val scope = rememberCoroutineScope()

    LaunchedEffect(weeks.size, selectedDateKey) {
        val target = weeks.indexOfFirst { col -> col.any { it?.dateKey == selectedDateKey } }
        if (target >= 0) {
            listState.animateScrollToItem((target - 2).coerceAtLeast(0))
        }
    }

    val cellSize = 26.dp
    val cellGap = 5.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Month Quick-Jump Chips for smooth day/month scrolling
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(12) { monthIdx ->
                val targetWeek = monthStartWeekIndex[monthIdx]
                Surface(
                    onClick = {
                        if (targetWeek != null) {
                            scope.launch { listState.animateScrollToItem(targetWeek) }
                            cells.firstOrNull { it.monthZeroBased == monthIdx }?.let { onSelectDate(it.dateKey) }
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = shortMonthNames.getOrNull(monthIdx).orEmpty().take(3),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            // Sticky Mon..Sun Day Axis Labels
            Column(
                modifier = Modifier.padding(top = 20.dp, end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(cellGap)
            ) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                    Box(modifier = Modifier.height(cellSize), contentAlignment = Alignment.CenterStart) {
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            LazyRow(
                state = listState,
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(cellGap)
            ) {
                itemsIndexed(weeks) { weekIdx, weekCol ->
                    val monthHeader = weekHeaders.getOrElse(weekIdx) { "" }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(cellGap),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.height(16.dp), contentAlignment = Alignment.CenterStart) {
                            if (monthHeader.isNotEmpty()) {
                                Text(
                                    text = monthHeader,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        for (dayIdx in 0..6) {
                            val cell = weekCol.getOrNull(dayIdx)
                            if (cell == null) {
                                Spacer(modifier = Modifier.size(cellSize))
                            } else {
                                val isSelected = cell.dateKey == selectedDateKey
                                val hasTimerAndBlock = cell.timerCount > 0 && cell.blockDoneCount > 0
                                val hasTimerOrBlock = cell.timerCount > 0 || cell.blockDoneCount > 0
                                val hasOther = cell.taskOrActCount > 0
                                val bgColor = when {
                                    hasTimerAndBlock -> Emerald500
                                    hasTimerOrBlock -> Indigo500
                                    hasOther -> Amber500
                                    cell.hasPlannedBlock -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                                val borderColor = when {
                                    isSelected -> MaterialTheme.colorScheme.onSurface
                                    cell.isToday -> MaterialTheme.colorScheme.primary
                                    else -> Color.Transparent
                                }
                                val textColor = if (hasTimerAndBlock || hasTimerOrBlock || hasOther) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Box(
                                    modifier = Modifier
                                        .size(cellSize)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(bgColor)
                                        .then(
                                            if (borderColor != Color.Transparent) {
                                                Modifier.border(2.dp, borderColor, RoundedCornerShape(6.dp))
                                            } else Modifier
                                        )
                                        .clickable { onSelectDate(cell.dateKey) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${cell.dayOfMonth}",
                                        fontSize = 9.sp,
                                        fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = textColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMonthCard(
    summary: MonthSummary,
    selectedDateKey: String,
    onDayClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    ForgeCard(
        modifier = modifier,
        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summary.monthTitle.take(3).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (summary.focusMinutes > 0 || summary.activeDayCount > 0) {
                    Text(
                        text = if (summary.focusMinutes > 0) "${summary.focusMinutes}m" else "${summary.activeDayCount}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald500,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                    Text(
                        text = d,
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val totalSlots = summary.leadingEmptyCount + summary.days.size
            val rowCount = (totalSlots + 6) / 7
            for (r in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (c in 0..6) {
                        val idx = r * 7 + c - summary.leadingEmptyCount
                        if (idx !in summary.days.indices) {
                            Spacer(modifier = Modifier.weight(1f).height(18.dp))
                        } else {
                            val cell = summary.days[idx]
                            val isSelected = cell.dateKey == selectedDateKey
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                                            cell.dotColor != null -> cell.dotColor.copy(alpha = 0.24f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { onDayClick(cell.dateKey) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cell.dayOfMonth.toString(),
                                    fontSize = 9.sp,
                                    fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        cell.isToday -> MaterialTheme.colorScheme.primary
                                        cell.dotColor != null -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

fun daysInCalendarYear(year: Int): Int {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, Calendar.DECEMBER)
        set(Calendar.DAY_OF_MONTH, 31)
    }
    return cal.get(Calendar.DAY_OF_YEAR)
}

fun totalDaysInFiveYears(startYear: Int): Int {
    return (startYear..(startYear + 4)).sumOf { daysInCalendarYear(it) }
}

private fun buildYearDayCells(
    year: Int,
    totalDays: Int,
    todayDateKey: String,
    allBlocks: List<TimeBlockEntity>,
    runsByDate: Map<String, List<BlockRunEntity>>,
    sessionsByDate: Map<String, List<SessionEntity>>,
    tasksCountByDate: Map<String, Int>,
    actLogsByDate: Map<String, List<ActivityLogEntity>>,
    occurrenceEngine: OccurrenceEngine
): List<GridDayCell> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.DAY_OF_YEAR, 1)
    }
    return (1..totalDays).map { dayOfYear ->
        cal.set(Calendar.DAY_OF_YEAR, dayOfYear)
        val dateKey = ActivityProgressCalculator.dateKey(cal.timeInMillis)
        val iso = OccurrenceEngine.calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
        val runs = runsByDate[dateKey].orEmpty()
        val blockDoneCount = runs.count {
            it.attendance == BlockAttendance.ATTENDED.name ||
                it.attendance == BlockAttendance.PARTLY.name ||
                it.endedAt != null ||
                it.startedAt > 0L
        }
        val timerCount = sessionsByDate[dateKey]?.size ?: 0
        val otherCount = (tasksCountByDate[dateKey] ?: 0) + actLogsByDate[dateKey].orEmpty().size
        val hasPlanned = occurrenceEngine.blocksForDay(allBlocks, iso, dateKey).any { it.isEnabled }
        GridDayCell(
            dateKey = dateKey,
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
            monthZeroBased = cal.get(Calendar.MONTH),
            isoDayOfWeek = iso,
            isToday = dateKey == todayDateKey,
            timerCount = timerCount,
            blockDoneCount = blockDoneCount,
            taskOrActCount = otherCount,
            hasPlannedBlock = hasPlanned
        )
    }
}

private fun buildMonthSummary(
    year: Int,
    monthZeroBased: Int,
    monthTitle: String,
    todayDateKey: String,
    allBlocks: List<TimeBlockEntity>,
    runsByDate: Map<String, List<BlockRunEntity>>,
    sessionsByDate: Map<String, List<SessionEntity>>,
    occurrenceEngine: OccurrenceEngine
): MonthSummary {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstIso = OccurrenceEngine.calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    var activeDays = 0
    var totalFocus = 0
    val cells = (1..daysInMonth).map { day ->
        cal.set(Calendar.DAY_OF_MONTH, day)
        val iso = OccurrenceEngine.calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
        val dateKey = ActivityProgressCalculator.dateKey(cal.timeInMillis)
        val runs = runsByDate[dateKey].orEmpty()
        val sessions = sessionsByDate[dateKey].orEmpty()
        val focusMin = sessions.sumOf { it.durationMin }
        totalFocus += focusMin
        val hasDone = focusMin > 0 || runs.any {
            it.attendance == BlockAttendance.ATTENDED.name || it.endedAt != null
        }
        val hasPartial = runs.any {
            it.attendance == BlockAttendance.PARTLY.name || it.startedAt > 0L
        }
        val hasPlanned = occurrenceEngine.blocksForDay(allBlocks, iso, dateKey).any { it.isEnabled }
        if (hasDone || hasPartial) activeDays += 1
        val color = when {
            hasDone -> Emerald500
            hasPartial -> Amber500
            hasPlanned -> Indigo500
            else -> null
        }
        MiniDayCell(
            dayOfMonth = day,
            dateKey = dateKey,
            isToday = dateKey == todayDateKey,
            dotColor = color
        )
    }
    return MonthSummary(
        year = year,
        monthZeroBased = monthZeroBased,
        monthTitle = monthTitle,
        leadingEmptyCount = firstIso - 1,
        days = cells,
        activeDayCount = activeDays,
        focusMinutes = totalFocus
    )
}
