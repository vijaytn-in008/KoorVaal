package com.focusforge.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.focusforge.app.data.local.entity.BlockTrackingMode
import com.focusforge.app.data.local.entity.CustomBlockCategoryEntity
import com.focusforge.app.data.local.entity.TimeBlockEntity
import com.focusforge.app.scheduling.ActivityProgressCalculator
import com.focusforge.app.scheduling.BlockType
import com.focusforge.app.scheduling.OccurrenceEngine
import com.focusforge.app.scheduling.SkippedBlockStorage
import com.focusforge.app.ui.components.ForgeCard
import com.focusforge.app.ui.theme.Emerald500
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class MonthCell(
    val dayOfMonth: Int,
    val isoDayOfWeek: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyCalendarView(
    is24HourDevice: Boolean,
    activeBlockId: Long?,
    customCategories: Map<Long, CustomBlockCategoryEntity>,
    allBlocks: List<TimeBlockEntity> = emptyList(),
    allRuns: List<BlockRunEntity> = emptyList(),
    blocksForDay: (Int, String?) -> List<TimeBlockEntity>,
    onDaySelected: (Int) -> Unit,
    onBlockClick: (TimeBlockEntity) -> Unit,
    onAddBlockForDay: (Int) -> Unit = {},
    onSetBlockStatusForDate: (TimeBlockEntity, String, BlockAttendance) -> Unit = { _, _, _ -> },
    onLogOneTapStart: (TimeBlockEntity, String, Int?) -> Unit = { _, _, _ -> },
    onLogOneTapDone: (TimeBlockEntity, String, Int?) -> Unit = { _, _, _ -> },
    onStartTimerForBlock: (TimeBlockEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var monthOffset by remember { mutableIntStateOf(0) }
    var actualTimePickerTarget by remember { mutableStateOf<Pair<TimeBlockEntity, Boolean>?>(null) } // Boolean = isDoneMode
    val occurrenceEngine = remember { OccurrenceEngine() }
    val skipRevision by SkippedBlockStorage.revision.collectAsState()
    val runsByBlockDate = remember(allRuns) {
        allRuns.filter { !it.deleted }.groupBy { it.blockId to it.date }
    }
    val todayCal = remember { Calendar.getInstance() }
    val displayedCal = remember(monthOffset) {
        (todayCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val isCurrentMonth = monthOffset == 0
    val currentDayOfMonth = todayCal.get(Calendar.DAY_OF_MONTH)
    val monthTitle = remember(monthOffset) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayedCal.time)
    }

    val (leadingEmptyCount, monthCells) = remember(monthOffset) {
        val firstOfMonth = (displayedCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstIso = OccurrenceEngine.calendarDayToIso(firstOfMonth.get(Calendar.DAY_OF_WEEK))
        val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = (1..daysInMonth).map { day ->
            val c = (firstOfMonth.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, day)
            }
            MonthCell(
                dayOfMonth = day,
                isoDayOfWeek = OccurrenceEngine.calendarDayToIso(c.get(Calendar.DAY_OF_WEEK))
            )
        }
        (firstIso - 1) to cells
    }

    var selectedDayOfMonth by remember(monthOffset) {
        mutableIntStateOf(if (isCurrentMonth) currentDayOfMonth else 1)
    }
    val selectedCell = monthCells.firstOrNull { it.dayOfMonth == selectedDayOfMonth } ?: monthCells.first()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val selectedDateKey = remember(monthOffset, selectedCell.dayOfMonth) {
        val c = (displayedCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, selectedCell.dayOfMonth) }
        ActivityProgressCalculator.dateKey(c.timeInMillis)
    }
    val selectedDayBlocks = remember(allBlocks, blocksForDay, selectedCell, selectedDateKey) {
        if (allBlocks.isNotEmpty()) {
            occurrenceEngine.blocksForDay(allBlocks, selectedCell.isoDayOfWeek, selectedDateKey)
        } else {
            blocksForDay(selectedCell.isoDayOfWeek, selectedDateKey)
        }
    }
    actualTimePickerTarget?.let { (targetBlock, isDoneMode) ->
        TimePickerDialog(
            title = if (isDoneMode) "Log Actual Done Time" else "Log Actual Start Time",
            initialMinuteOfDay = targetBlock.startMinuteOfDay,
            onConfirm = { mins ->
                actualTimePickerTarget = null
                if (isDoneMode) {
                    onLogOneTapDone(targetBlock, selectedDateKey, mins)
                } else {
                    onLogOneTapStart(targetBlock, selectedDateKey, mins)
                }
            },
            onDismiss = { actualTimePickerTarget = null }
        )
    }
    val isSelectedDaySkipped = remember(selectedDateKey, skipRevision) {
        SkippedBlockStorage.isDaySkipped(ctx, selectedDateKey)
    }

    val totalSlots = leadingEmptyCount + monthCells.size
    val rowCount = (totalSlots + 6) / 7

    Column(modifier = modifier.fillMaxSize()) {
        // Month navigation header (supports previous / next month)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { monthOffset -= 1 }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (!isCurrentMonth) {
                    Spacer(modifier = Modifier.width(6.dp))
                    TextButton(onClick = { monthOffset = 0 }) {
                        Text("Today", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            IconButton(onClick = { monthOffset += 1 }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
            }
        }

        // Mon..Sun labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            for (iso in 1..7) {
                Text(
                    text = CalendarViewModel.isoDayShortName(iso),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        // Month grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (row in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0..6) {
                        val slotIndex = row * 7 + col
                        val cellIndex = slotIndex - leadingEmptyCount
                        if (cellIndex !in monthCells.indices) {
                            Spacer(modifier = Modifier.weight(1f).height(42.dp))
                        } else {
                            val cell = monthCells[cellIndex]
                            val isToday = isCurrentMonth && cell.dayOfMonth == currentDayOfMonth
                            val isSelected = cell.dayOfMonth == selectedDayOfMonth
                            val cellDateKey = remember(monthOffset, cell.dayOfMonth) {
                                val c = (displayedCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, cell.dayOfMonth) }
                                ActivityProgressCalculator.dateKey(c.timeInMillis)
                            }
                            val dayBlocks = remember(allBlocks, blocksForDay, cell, cellDateKey) {
                                val raw = if (allBlocks.isNotEmpty()) {
                                    occurrenceEngine.blocksForDay(allBlocks, cell.isoDayOfWeek, cellDateKey)
                                } else {
                                    blocksForDay(cell.isoDayOfWeek, cellDateKey)
                                }
                                raw.filter { it.isEnabled }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedDayOfMonth = cell.dayOfMonth
                                        onDaySelected(cell.isoDayOfWeek)
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                },
                                border = if (isToday) {
                                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                } else null
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isToday) MaterialTheme.colorScheme.primary
                                                else Color.Transparent
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cell.dayOfMonth.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    val isCellDaySkipped = remember(cellDateKey, skipRevision) {
                                        SkippedBlockStorage.isDaySkipped(ctx, cellDateKey)
                                    }
                                    if (isCellDaySkipped) {
                                        Icon(
                                            imageVector = Icons.Outlined.SkipNext,
                                            contentDescription = "Skipped",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    } else if (dayBlocks.isNotEmpty()) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            dayBlocks.take(3).forEach { blk ->
                                                val isBlkSkipped = SkippedBlockStorage.isSkippedOnDate(ctx, blk.id, cellDateKey)
                                                val blkRun = runsByBlockDate[blk.id to cellDateKey]?.firstOrNull()
                                                val dotColor = when {
                                                    isBlkSkipped -> MaterialTheme.colorScheme.error
                                                    blkRun?.attendance == BlockAttendance.ATTENDED.name ||
                                                        blkRun?.endedAt != null -> Emerald500
                                                    blkRun?.attendance == BlockAttendance.PARTLY.name ||
                                                        (blkRun != null && blkRun.startedAt > 0L) -> Color(0xFFF59E0B)
                                                    blkRun?.attendance == BlockAttendance.NOT_ATTENDED.name -> MaterialTheme.colorScheme.error
                                                    else -> BlockType.fromStringOrDefault(blk.blockType).colorToken
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                            }
                                            if (dayBlocks.size > 3) {
                                                Text(
                                                    text = "+",
                                                    fontSize = 9.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

        // Selected day agenda below the month grid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${CalendarViewModel.isoDayShortName(selectedCell.isoDayOfWeek)} ${selectedCell.dayOfMonth} • ${selectedDayBlocks.size} block(s)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.FilterChip(
                    selected = isSelectedDaySkipped,
                    onClick = {
                        SkippedBlockStorage.toggleSkipWholeDay(
                            ctx,
                            selectedDateKey
                        )
                    },
                    label = {
                        Text(if (isSelectedDaySkipped) "Day Skipped ✓" else "Skip Day")
                    }
                )
                androidx.compose.material3.OutlinedButton(
                    onClick = { onAddBlockForDay(selectedCell.isoDayOfWeek) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("+ Add")
                }
            }
        }

        if (selectedDayBlocks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "No time blocks scheduled for ${CalendarViewModel.isoDayShortName(selectedCell.isoDayOfWeek)}. Tap + to add one.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(selectedDayBlocks, key = { it.id }) { block ->
                    val type = BlockType.fromStringOrDefault(block.blockType)
                    val mode = BlockTrackingMode.entries.firstOrNull { it.name == block.trackingMode }
                        ?: BlockTrackingMode.WINDOW
                    val isActive = block.id == activeBlockId
                    val isBlockPrefSkipped = remember(block.id, selectedDateKey, skipRevision) {
                        SkippedBlockStorage.isSkippedOnDate(ctx, block.id, selectedDateKey)
                    }
                    val isBlkSkipped = isSelectedDaySkipped || isBlockPrefSkipped
                    val skipReason = remember(block.id, selectedDateKey, skipRevision) {
                        SkippedBlockStorage.getSkipReason(ctx, block.id, selectedDateKey)
                    }
                    val runsForBlk = runsByBlockDate[block.id to selectedDateKey].orEmpty()
                    val run = runsForBlk.firstOrNull { it.scheduledStartMinute == block.startMinuteOfDay }
                        ?: runsForBlk.firstOrNull()
                    val attendance = run?.attendance?.let { raw ->
                        BlockAttendance.entries.firstOrNull { it.name == raw }
                    }

                    val (statusLabel, statusColor) = when {
                        mode == BlockTrackingMode.START_ONLY -> {
                            val sAt = run?.startedAt ?: 0L
                            if (sAt > 0L) {
                                "Started ${formatEpochTime(sAt, is24HourDevice)} • Changed today" to Color(0xFFF59E0B)
                            } else {
                                "Start Log" to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        }
                        mode == BlockTrackingMode.DONE_ONLY -> {
                            val eAt = run?.endedAt
                            if (eAt != null) {
                                "Done ${formatEpochTime(eAt, is24HourDevice)} • Changed today" to Emerald500
                            } else {
                                "Done Log" to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        }
                        isBlkSkipped || attendance == BlockAttendance.NOT_ATTENDED -> "Skipped" to MaterialTheme.colorScheme.error
                        attendance == BlockAttendance.ATTENDED -> "Done" to Emerald500
                        attendance == BlockAttendance.PARTLY -> "Partially Done" to Color(0xFFF59E0B)
                        else -> "Planned" to MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    ForgeCard(
                        onClick = { onBlockClick(block) },
                        borderColor = if (isActive) type.colorToken else type.colorToken.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val catEntity = block.customCategoryId?.let { customCategories[it] }
                                val blkIcon = com.focusforge.app.ui.components.PremiumIconCatalog.resolveIcon(
                                    storedKeyOrEmoji = catEntity?.emoji ?: type.iconKey,
                                    fallbackLabel = catEntity?.name ?: block.name,
                                    fallbackType = type
                                )
                                com.focusforge.app.ui.components.PremiumIconBadge(
                                    entry = blkIcon,
                                    tintOverride = if (catEntity != null) blkIcon.tint else type.colorToken,
                                    size = 32.dp,
                                    iconSize = 18.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = block.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val scheduleLine = when (mode) {
                                        BlockTrackingMode.START_ONLY ->
                                            "Anchor ${CalendarViewModel.formatMinutes(block.startMinuteOfDay, is24HourDevice)} • Start time tap"
                                        BlockTrackingMode.DONE_ONLY ->
                                            "Target ${CalendarViewModel.formatMinutes(block.startMinuteOfDay, is24HourDevice)} • Done time tap"
                                        BlockTrackingMode.WINDOW ->
                                            "${CalendarViewModel.formatMinutes(block.startMinuteOfDay, is24HourDevice)} – ${CalendarViewModel.formatMinutes(block.endMinuteOfDay, is24HourDevice)}"
                                    }
                                    Text(
                                        text = scheduleLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!skipReason.isNullOrBlank() && isBlkSkipped) {
                                        Text(
                                            text = "Reason: $skipReason",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                if (!block.isEnabled) {
                                    Text(
                                        text = "OFF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                                Surface(
                                    color = statusColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // 1-Tap Action / Status Row directly on the card
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                when (mode) {
                                    BlockTrackingMode.START_ONLY -> {
                                        val started = run != null && run.startedAt > 0L
                                        MonthlyActionPill(
                                            label = if (started) "Started Today • Now" else "Tap Start Now",
                                            selected = started,
                                            accent = Color(0xFFF59E0B),
                                            onClick = { onLogOneTapStart(block, selectedDateKey, null) }
                                        )
                                        MonthlyActionPill(
                                            label = "Pick Actual Time",
                                            selected = false,
                                            accent = MaterialTheme.colorScheme.primary,
                                            onClick = { actualTimePickerTarget = block to false }
                                        )
                                        MonthlyActionPill(
                                            label = "▶ Timer",
                                            selected = isActive,
                                            accent = type.colorToken,
                                            onClick = { onStartTimerForBlock(block) }
                                        )
                                        if (block.allowPartialAndSkip) {
                                            MonthlyActionPill(
                                                label = "Skipped",
                                                selected = isBlkSkipped,
                                                accent = MaterialTheme.colorScheme.error,
                                                onClick = { SkippedBlockStorage.toggleSkipForDate(ctx, block.id, selectedDateKey) }
                                            )
                                        }
                                    }
                                    BlockTrackingMode.DONE_ONLY -> {
                                        MonthlyActionPill(
                                            label = if (run?.endedAt != null) "Done Today • Re-log" else "Tap Done Now",
                                            selected = run?.endedAt != null,
                                            accent = Emerald500,
                                            onClick = { onLogOneTapDone(block, selectedDateKey, null) }
                                        )
                                        MonthlyActionPill(
                                            label = "Pick Actual Time",
                                            selected = false,
                                            accent = MaterialTheme.colorScheme.primary,
                                            onClick = { actualTimePickerTarget = block to true }
                                        )
                                        MonthlyActionPill(
                                            label = "▶ Timer",
                                            selected = isActive,
                                            accent = type.colorToken,
                                            onClick = { onStartTimerForBlock(block) }
                                        )
                                        if (block.allowPartialAndSkip) {
                                            MonthlyActionPill(
                                                label = "Partial",
                                                selected = attendance == BlockAttendance.PARTLY && !isBlkSkipped,
                                                accent = Color(0xFFF59E0B),
                                                onClick = { onSetBlockStatusForDate(block, selectedDateKey, BlockAttendance.PARTLY) }
                                            )
                                            MonthlyActionPill(
                                                label = "Skipped",
                                                selected = isBlkSkipped,
                                                accent = MaterialTheme.colorScheme.error,
                                                onClick = { SkippedBlockStorage.toggleSkipForDate(ctx, block.id, selectedDateKey) }
                                            )
                                        }
                                    }
                                    BlockTrackingMode.WINDOW -> {
                                        MonthlyActionPill(
                                            label = "Done",
                                            selected = attendance == BlockAttendance.ATTENDED && !isBlkSkipped,
                                            accent = Emerald500,
                                            onClick = {
                                                if (isBlockPrefSkipped) {
                                                    SkippedBlockStorage.clearSkipForDate(ctx, block.id, selectedDateKey)
                                                }
                                                onSetBlockStatusForDate(block, selectedDateKey, BlockAttendance.ATTENDED)
                                            }
                                        )
                                        MonthlyActionPill(
                                            label = "Partially Done",
                                            selected = attendance == BlockAttendance.PARTLY && !isBlkSkipped,
                                            accent = Color(0xFFF59E0B),
                                            onClick = {
                                                if (isBlockPrefSkipped) {
                                                    SkippedBlockStorage.clearSkipForDate(ctx, block.id, selectedDateKey)
                                                }
                                                onSetBlockStatusForDate(block, selectedDateKey, BlockAttendance.PARTLY)
                                            }
                                        )
                                        MonthlyActionPill(
                                            label = "Skipped",
                                            selected = isBlkSkipped || attendance == BlockAttendance.NOT_ATTENDED,
                                            accent = MaterialTheme.colorScheme.error,
                                            onClick = {
                                                val nowSkipped = SkippedBlockStorage.toggleSkipForDate(
                                                    ctx,
                                                    block.id,
                                                    selectedDateKey
                                                )
                                                if (nowSkipped) {
                                                    onSetBlockStatusForDate(block, selectedDateKey, BlockAttendance.NOT_ATTENDED)
                                                }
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
    }
}

@Composable
private fun MonthlyActionPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

private fun formatEpochTime(epochMillis: Long, is24Hour: Boolean): String {
    val pattern = if (is24Hour) "HH:mm" else "h:mm a"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochMillis))
}
