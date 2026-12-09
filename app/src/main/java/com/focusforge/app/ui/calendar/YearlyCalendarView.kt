package com.focusforge.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusforge.app.data.local.entity.BlockAttendance
import com.focusforge.app.data.local.entity.BlockRunEntity
import com.focusforge.app.data.local.entity.SessionEntity
import com.focusforge.app.data.local.entity.TimeBlockEntity
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.scheduling.OccurrenceEngine
import com.focusforge.app.ui.components.ForgeCard
import com.focusforge.app.ui.theme.Emerald500
import java.text.DateFormatSymbols
import java.util.Calendar

enum class YearlyHorizon(val label: String) {
    ONE_YEAR("365 Days"),
    FIVE_YEARS("5 Years")
}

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
 * Interactive 365-Day (1 Year) and 5-Year calendar overview.
 * Users can inspect completion intensity across months/years and jump straight to any day on Today.
 */
@Composable
fun YearlyCalendarView(
    allBlocks: List<TimeBlockEntity>,
    allRuns: List<BlockRunEntity>,
    allSessions: List<SessionEntity>,
    onOpenDateInTimeline: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayCal = remember { Calendar.getInstance() }
    val currentYear = todayCal.get(Calendar.YEAR)
    val todayDateKey = remember { ActivityProgressCalculator.dateKey(todayCal.timeInMillis) }

    var horizon by remember { mutableStateOf(YearlyHorizon.ONE_YEAR) }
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

    val selectedDaySummary = remember(selectedDateKey, allBlocks, runsByDate, sessionsByDate) {
        val parts = selectedDateKey.split("-")
        val iso = if (parts.size == 3) {
            val c = Calendar.getInstance().apply {
                set(Calendar.YEAR, parts[0].toIntOrNull() ?: currentYear)
                set(Calendar.MONTH, (parts[1].toIntOrNull() ?: 1) - 1)
                set(Calendar.DAY_OF_MONTH, parts[2].toIntOrNull() ?: 1)
            }
            OccurrenceEngine.calendarDayToIso(c.get(Calendar.DAY_OF_WEEK))
        } else 1
        val blocks = occurrenceEngine.blocksForDay(allBlocks, iso, selectedDateKey).filter { it.isEnabled }
        val runs = runsByDate[selectedDateKey].orEmpty()
        val doneCount = runs.count {
            it.attendance == BlockAttendance.ATTENDED.name || it.endedAt != null
        }
        val focusMin = sessionsByDate[selectedDateKey].orEmpty().sumOf { it.durationMin }
        Triple(blocks.size, doneCount, focusMin)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Mode & Year Navigation Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                YearlyHorizon.entries.forEach { option ->
                    FilterChip(
                        selected = horizon == option,
                        onClick = { horizon = option },
                        label = { Text(option.label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
            if (focusedYear != currentYear) {
                TextButton(onClick = {
                    focusedYear = currentYear
                    selectedDateKey = todayDateKey
                }) {
                    Text("This Year", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Year / 5-Year Pager
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = {
                focusedYear -= if (horizon == YearlyHorizon.ONE_YEAR) 1 else 5
            }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
            }
            Text(
                text = if (horizon == YearlyHorizon.ONE_YEAR) {
                    "$focusedYear • 365-Day Overview"
                } else {
                    "$focusedYear – ${focusedYear + 4} • 5-Year Horizon"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = {
                focusedYear += if (horizon == YearlyHorizon.ONE_YEAR) 1 else 5
            }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
            }
        }

        if (horizon == YearlyHorizon.ONE_YEAR) {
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

            // Legend row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = Emerald500, label = "Done / Focus")
                LegendDot(color = Color(0xFFF59E0B), label = "Partial / Started")
                LegendDot(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), label = "Planned")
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
        } else {
            // 5-Year Horizon View: 5 year cards each with 12-month bar & counts
            val yearRange = (focusedYear..(focusedYear + 4)).toList()
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(yearRange, key = { it }) { yr ->
                    val monthStats = remember(yr, runsByDate, sessionsByDate) {
                        (0..11).map { m ->
                            val prefix = "%04d-%02d-".format(yr, m + 1)
                            val runCount = runsByDate.entries.sumOf { (k, v) -> if (k.startsWith(prefix)) v.size else 0 }
                            val focusMin = sessionsByDate.entries.sumOf { (k, v) ->
                                if (k.startsWith(prefix)) v.sumOf { it.durationMin } else 0
                            }
                            Triple(shortMonthNames.getOrNull(m).orEmpty().take(3), runCount, focusMin)
                        }
                    }
                    val totalFocusMin = monthStats.sumOf { it.third }
                    val totalRuns = monthStats.sumOf { it.second }
                    val isCurrent = yr == currentYear

                    ForgeCard(
                        onClick = {
                            focusedYear = yr
                            horizon = YearlyHorizon.ONE_YEAR
                        },
                        borderColor = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = yr.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isCurrent) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "Current",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${totalFocusMin}m focus • $totalRuns check-ins  ›",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                monthStats.forEachIndexed { idx, (label, runs, focus) ->
                                    val hasActivity = runs > 0 || focus > 0
                                    val cellColor = when {
                                        focus >= 120 -> Emerald500
                                        hasActivity -> Emerald500.copy(alpha = 0.45f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                focusedYear = yr
                                                horizon = YearlyHorizon.ONE_YEAR
                                                selectedDateKey = "%04d-%02d-01".format(yr, idx + 1)
                                            }
                                            .background(cellColor)
                                            .padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip,
                                            color = if (hasActivity) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Selected Date Action Bar
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Selected: $selectedDateKey",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${selectedDaySummary.first} block(s) • ${selectedDaySummary.second} completed • ${selectedDaySummary.third}m focus",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.Button(
                onClick = { onOpenDateInTimeline(selectedDateKey) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("Open Day")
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
            hasPartial -> Color(0xFFF59E0B)
            hasPlanned -> Color(0xFF6366F1)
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
