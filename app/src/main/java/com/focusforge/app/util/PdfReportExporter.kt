package com.focusforge.app.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PdfReportPeriod(val title: String) {
    WEEKLY("Weekly Report"),
    MONTHLY("Monthly Report"),
    YEARLY("Yearly Report"),
    CUSTOM("Custom Report")
}

enum class PdfExportDestination {
    DOWNLOAD_TO_DEVICE,
    SHARE
}

data class PdfExportResult(
    val success: Boolean,
    val destination: PdfExportDestination,
    val fileName: String,
    val savedLocationLabel: String,
    val contentUri: Uri? = null,
    val errorMessage: String? = null
)

data class PdfReportOptions(
    val period: PdfReportPeriod = PdfReportPeriod.WEEKLY,
    val includeTimeBlocks: Boolean = true,
    val includeTasks: Boolean = true,
    val includeActivities: Boolean = true,
    val includeBadActivities: Boolean = false,
    val includeScreenTime: Boolean = true,
    val customStartDateKey: String? = null,
    val customEndDateKey: String? = null
)

data class PdfDayBreakdown(
    val dateLabel: String,
    val dayVerdict: String,
    val isGoodDay: Boolean,
    val isSkippedDay: Boolean,
    val focusSummary: String,
    val blocksDoneLine: String,
    val blocksSkippedOrMissedLine: String,
    val tasksLine: String,
    val activitiesLine: String,
    val screenTimeLine: String,
    val badHabitsLine: String = ""
)

data class PdfReportPayload(
    val userName: String,
    val periodLabel: String,
    val totalDaysCount: Int = 7,
    val focusMinutes: Int,
    val deepMinutes: Int,
    val shallowMinutes: Int,
    val sessionCount: Int = 0,
    val streakCurrent: Int,
    val streakLongest: Int,
    val blocksDoneCount: Int = 0,
    val blocksPartialCount: Int = 0,
    val blocksSkippedCount: Int = 0,
    val blocksMissedCount: Int = 0,
    val tasksDoneCount: Int = 0,
    val tasksPendingCount: Int = 0,
    val activitiesGoalMetCount: Int = 0,
    val activitiesTotalCount: Int = 0,
    val avgDailyScreenMinutes: Int = 0,
    val topConsumingAppSummary: String = "None recorded",
    val totalBlockedSummary: String = "0m",
    val goodHighlights: List<String> = emptyList(),
    val needsAttentionHighlights: List<String> = emptyList(),
    val skipTypeBreakdownLines: List<String> = emptyList(),
    val dayBreakdowns: List<PdfDayBreakdown> = emptyList(),
    val timeBlockLines: List<String>,
    val notDoneTimeBlockLines: List<String> = emptyList(),
    val taskLines: List<String>,
    val notDoneTaskLines: List<String> = emptyList(),
    val activityLines: List<String>,
    val notDoneActivityLines: List<String> = emptyList(),
    val badActivityLines: List<String>,
    val screenTimeLines: List<String>
)

/**
 * Generates clean, visual multi-page A4 PDF accountability reports with executive scorecards,
 * Good vs Needs Attention insights, exact Skip Type breakdowns, and Day-by-Day cards.
 * Supports direct Download to `Downloads/KoorVaal/` as well as System Share.
 */
object PdfReportExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 34f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)
    private const val MARGIN_TOP = 36f
    private const val MARGIN_BOTTOM = 38f

    fun export(
        context: Context,
        options: PdfReportOptions,
        payload: PdfReportPayload,
        destination: PdfExportDestination
    ): PdfExportResult {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val prefix = when (options.period) {
            PdfReportPeriod.WEEKLY -> "weekly"
            PdfReportPeriod.MONTHLY -> "monthly"
            PdfReportPeriod.YEARLY -> "yearly"
            PdfReportPeriod.CUSTOM -> "custom"
        }
        val fileName = "KoorVaal_${prefix}_report_$stamp.pdf"

        return try {
            val pdfBytes = renderPdfBytes(options, payload)
            when (destination) {
                PdfExportDestination.DOWNLOAD_TO_DEVICE -> saveToDownloads(context, fileName, pdfBytes)
                PdfExportDestination.SHARE -> shareFromCache(context, fileName, options, payload, pdfBytes)
            }
        } catch (e: Exception) {
            PdfExportResult(
                success = false,
                destination = destination,
                fileName = fileName,
                savedLocationLabel = "",
                errorMessage = e.message ?: "Unable to create PDF report"
            )
        }
    }

    private fun saveToDownloads(
        context: Context,
        fileName: String,
        pdfBytes: ByteArray
    ): PdfExportResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/KoorVaal")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create file in Downloads")
            resolver.openOutputStream(uri)?.use { out ->
                out.write(pdfBytes)
                out.flush()
            } ?: error("Failed writing to Downloads")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return PdfExportResult(
                success = true,
                destination = PdfExportDestination.DOWNLOAD_TO_DEVICE,
                fileName = fileName,
                savedLocationLabel = "Downloads/KoorVaal/$fileName",
                contentUri = uri
            )
        } else {
            val downloadsDir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
                "KoorVaal"
            ).apply { mkdirs() }
            val outFile = File(downloadsDir, fileName)
            FileOutputStream(outFile).use { it.write(pdfBytes) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            return PdfExportResult(
                success = true,
                destination = PdfExportDestination.DOWNLOAD_TO_DEVICE,
                fileName = fileName,
                savedLocationLabel = outFile.absolutePath,
                contentUri = uri
            )
        }
    }

    private fun shareFromCache(
        context: Context,
        fileName: String,
        options: PdfReportOptions,
        payload: PdfReportPayload,
        pdfBytes: ByteArray
    ): PdfExportResult {
        val outDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val outFile = File(outDir, fileName)
        FileOutputStream(outFile).use { it.write(pdfBytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val who = payload.userName.ifBlank { "KoorVaal User" }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${options.period.title} (${payload.periodLabel})")
            putExtra(Intent.EXTRA_TEXT, "$who shared a KoorVaal ${options.period.title} for ${payload.periodLabel}.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share PDF Report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        return PdfExportResult(
            success = true,
            destination = PdfExportDestination.SHARE,
            fileName = fileName,
            savedLocationLabel = "Shared $fileName",
            contentUri = uri
        )
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val lines = mutableListOf<String>()
        val paragraphs = text.split("\n")
        for (para in paragraphs) {
            val words = para.split(" ")
            val current = StringBuilder()
            for (w in words) {
                val candidate = if (current.isEmpty()) w else "$current $w"
                if (paint.measureText(candidate) > maxWidth && current.isNotEmpty()) {
                    lines.add(current.toString())
                    current.clear()
                    current.append(w)
                } else {
                    current.clear()
                    current.append(candidate)
                }
            }
            if (current.isNotEmpty()) lines.add(current.toString())
        }
        return lines
    }

    private fun renderPdfBytes(
        options: PdfReportOptions,
        payload: PdfReportPayload
    ): ByteArray {
        val doc = PdfDocument()
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN_TOP

        // Paints
        val bannerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#064E3B") }
        val bannerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bannerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A7F3D0")
            textSize = 9.5f
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cardTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.2f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
        }
        val emeraldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#047857")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rosePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BE123C")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val indigoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3730A3")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boxStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = Color.parseColor("#CBD5E1")
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        fun drawFooter() {
            canvas.drawText(
                "KoorVaal Accountability Report • ${payload.periodLabel} • Page $pageNumber",
                MARGIN_X,
                PAGE_HEIGHT - 16f,
                mutedPaint
            )
        }

        fun newPageIfNeeded(requiredHeight: Float) {
            if (y + requiredHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                drawFooter()
                doc.finishPage(page)
                pageNumber += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN_TOP
            }
        }

        fun drawFilledBox(
            left: Float,
            top: Float,
            right: Float,
            bottom: Float,
            fillColorHex: String,
            strokeColorHex: String,
            radius: Float = 8f
        ) {
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(fillColorHex) }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                color = Color.parseColor(strokeColorHex)
            }
            val rect = RectF(left, top, right, bottom)
            canvas.drawRoundRect(rect, radius, radius, fill)
            canvas.drawRoundRect(rect, radius, radius, stroke)
        }

        // 1. Header Banner
        val who = payload.userName.ifBlank { "KoorVaal User" }
        val generatedAt = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date())
        canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 54f), 10f, 10f, bannerBg)
        canvas.drawText("$who • ${options.period.title}", MARGIN_X + 14f, y + 23f, bannerTitlePaint)
        canvas.drawText(
            "Period: ${payload.periodLabel} (${payload.totalDaysCount} day(s))  •  Generated: $generatedAt",
            MARGIN_X + 14f,
            y + 41f,
            bannerSubPaint
        )
        y += 66f

        // 2. 2x2 Overall Period Scorecard
        val colGap = 10f
        val colWidth = (CONTENT_WIDTH - colGap) / 2f
        val rowHeight = 58f
        val deepPct = if (payload.focusMinutes > 0) (payload.deepMinutes * 100) / payload.focusMinutes else 0
        val totalBlockOpportunities = payload.blocksDoneCount + payload.blocksPartialCount + payload.blocksSkippedCount + payload.blocksMissedCount
        val blockRatePct = if (totalBlockOpportunities > 0) (payload.blocksDoneCount * 100) / totalBlockOpportunities else 0

        // Top Row Cards
        drawFilledBox(MARGIN_X, y, MARGIN_X + colWidth, y + rowHeight, "#F8FAFC", "#CBD5E1")
        canvas.drawText("FOCUS & CONSISTENCY", MARGIN_X + 10f, y + 16f, indigoPaint)
        canvas.drawText(
            "${TimeUtils.formatMinutesToDuration(payload.focusMinutes)} total (${payload.sessionCount} sessions)",
            MARGIN_X + 10f,
            y + 32f,
            cardTitlePaint
        )
        canvas.drawText(
            "Deep: ${TimeUtils.formatMinutesToDuration(payload.deepMinutes)} ($deepPct%) • Streak: ${payload.streakCurrent}d (Best ${payload.streakLongest}d)",
            MARGIN_X + 10f,
            y + 47f,
            mutedPaint
        )

        val rightX = MARGIN_X + colWidth + colGap
        drawFilledBox(rightX, y, rightX + colWidth, y + rowHeight, "#F8FAFC", "#CBD5E1")
        canvas.drawText("TIME BLOCKS & SKIPS", rightX + 10f, y + 16f, emeraldPaint)
        canvas.drawText(
            "${payload.blocksDoneCount} Done • ${payload.blocksPartialCount} Partial ($blockRatePct%)",
            rightX + 10f,
            y + 32f,
            cardTitlePaint
        )
        canvas.drawText(
            "${payload.blocksSkippedCount} Skipped (with reason) • ${payload.blocksMissedCount} Not completed",
            rightX + 10f,
            y + 47f,
            mutedPaint
        )
        y += rowHeight + 8f

        // Bottom Row Cards
        drawFilledBox(MARGIN_X, y, MARGIN_X + colWidth, y + rowHeight, "#F8FAFC", "#CBD5E1")
        canvas.drawText("TASKS & ACTIVITIES", MARGIN_X + 10f, y + 16f, indigoPaint)
        canvas.drawText(
            "Tasks: ${payload.tasksDoneCount} Done, ${payload.tasksPendingCount} Pending",
            MARGIN_X + 10f,
            y + 32f,
            cardTitlePaint
        )
        canvas.drawText(
            "Activities: ${payload.activitiesGoalMetCount}/${payload.activitiesTotalCount} goals completed",
            MARGIN_X + 10f,
            y + 47f,
            mutedPaint
        )

        drawFilledBox(rightX, y, rightX + colWidth, y + rowHeight, "#F8FAFC", "#CBD5E1")
        canvas.drawText("SCREEN TIME & APP SHIELD", rightX + 10f, y + 16f, rosePaint)
        canvas.drawText(
            "Daily Avg: ${TimeUtils.formatMinutesToDuration(payload.avgDailyScreenMinutes)} • Blocked: ${payload.totalBlockedSummary}",
            rightX + 10f,
            y + 32f,
            cardTitlePaint
        )
        val topAppClipped = wrapText("Top: ${payload.topConsumingAppSummary}", mutedPaint, colWidth - 20f).firstOrNull().orEmpty()
        canvas.drawText(topAppClipped, rightX + 10f, y + 47f, mutedPaint)
        y += rowHeight + 14f

        // 3. Good vs Needs Attention Callout Boxes
        fun drawHighlightBox(
            heading: String,
            items: List<String>,
            emptyMsg: String,
            fillHex: String,
            strokeHex: String,
            headingPaint: Paint
        ) {
            val displayItems = items.ifEmpty { listOf(emptyMsg) }
            val wrappedPerItem = displayItems.map { wrapText("• $it", bodyPaint, CONTENT_WIDTH - 24f) }
            val lineCount = wrappedPerItem.sumOf { it.size }
            val boxHeight = 28f + lineCount * 12.5f + 8f
            newPageIfNeeded(boxHeight + 8f)
            drawFilledBox(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + boxHeight, fillHex, strokeHex)
            canvas.drawText(heading, MARGIN_X + 12f, y + 17f, headingPaint)
            var cy = y + 32f
            wrappedPerItem.forEach { lines ->
                lines.forEach { line ->
                    canvas.drawText(line, MARGIN_X + 12f, cy, bodyPaint)
                    cy += 12.5f
                }
            }
            y += boxHeight + 10f
        }

        drawHighlightBox(
            heading = "WHAT WENT WELL (GOOD HIGHLIGHTS)",
            items = payload.goodHighlights,
            emptyMsg = "Keep building momentum — every logged focus session and block counts.",
            fillHex = "#ECFDF5",
            strokeHex = "#6EE7B7",
            headingPaint = emeraldPaint
        )

        drawHighlightBox(
            heading = "NEEDS ATTENTION (MISSED, PENDING & HIGH DISTRACTION)",
            items = payload.needsAttentionHighlights,
            emptyMsg = "No critical misses or high-distraction alerts in this period.",
            fillHex = "#FFF1F2",
            strokeHex = "#FDA4AF",
            headingPaint = rosePaint
        )

        // 4. Skip Types Breakdown Card (Always crystal clear)
        if (payload.skipTypeBreakdownLines.isNotEmpty()) {
            drawHighlightBox(
                heading = "SKIP TYPES & REASONS BREAKDOWN",
                items = payload.skipTypeBreakdownLines,
                emptyMsg = "No blocks skipped during this period.",
                fillHex = "#FFFBEB",
                strokeHex = "#FCD34D",
                headingPaint = labelBoldPaint
            )
        }

        // 5. Day-by-Day Story Cards (Each day readable at a glance, never split across pages)
        if (payload.dayBreakdowns.isNotEmpty()) {
            newPageIfNeeded(32f)
            canvas.drawText("Day-by-Day Breakdown (${payload.dayBreakdowns.size} day(s))", MARGIN_X, y + 12f, sectionTitlePaint)
            y += 22f

            payload.dayBreakdowns.forEach { day ->
                val rows = buildList {
                    add("Focus" to day.focusSummary)
                    if (day.blocksDoneLine.isNotBlank()) add("Blocks Done" to day.blocksDoneLine)
                    if (day.blocksSkippedOrMissedLine.isNotBlank()) add("Skipped / Missed" to day.blocksSkippedOrMissedLine)
                    if (day.tasksLine.isNotBlank()) add("Tasks" to day.tasksLine)
                    if (day.activitiesLine.isNotBlank()) add("Activities" to day.activitiesLine)
                    add("Screen Time" to day.screenTimeLine)
                    if (day.badHabitsLine.isNotBlank()) add("Private Habits" to day.badHabitsLine)
                }
                val wrappedRows = rows.map { (k, v) ->
                    val prefixText = "$k: "
                    val prefixW = labelBoldPaint.measureText(prefixText)
                    val firstLines = wrapText(v, bodyPaint, CONTENT_WIDTH - 24f - prefixW)
                    Triple(prefixText, prefixW, firstLines.ifEmpty { listOf("—") })
                }
                val bodyHeight = wrappedRows.sumOf { it.third.size * 12 } + 10f
                val cardHeight = 26f + bodyHeight + 6f
                newPageIfNeeded(cardHeight + 8f)

                val fillHex = when {
                    day.isSkippedDay -> "#FFFBEB"
                    day.isGoodDay -> "#F8FAFC"
                    else -> "#FFF5F5"
                }
                val borderHex = when {
                    day.isSkippedDay -> "#FCD34D"
                    day.isGoodDay -> "#94A3B8"
                    else -> "#FCA5A5"
                }
                drawFilledBox(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + cardHeight, fillHex, borderHex, radius = 8f)

                // Day card header bar
                canvas.drawText(day.dateLabel, MARGIN_X + 10f, y + 16f, cardTitlePaint)
                val verdictPaint = when {
                    day.isSkippedDay -> labelBoldPaint
                    day.isGoodDay -> emeraldPaint
                    else -> rosePaint
                }
                val verdictWidth = verdictPaint.measureText(day.dayVerdict)
                canvas.drawText(day.dayVerdict, PAGE_WIDTH - MARGIN_X - 10f - verdictWidth, y + 16f, verdictPaint)
                canvas.drawLine(MARGIN_X + 8f, y + 22f, PAGE_WIDTH - MARGIN_X - 8f, y + 22f, dividerPaint)

                var rowY = y + 34f
                wrappedRows.forEach { (kText, kWidth, vLines) ->
                    canvas.drawText(kText, MARGIN_X + 10f, rowY, labelBoldPaint)
                    vLines.forEachIndexed { idx, line ->
                        val drawX = if (idx == 0) MARGIN_X + 10f + kWidth else MARGIN_X + 18f
                        canvas.drawText(line, drawX, rowY, bodyPaint)
                        rowY += 12f
                    }
                }
                y += cardHeight + 8f
            }
        }

        // 6. Full Structured Lists (Overall Time Blocks, Tasks, Activities, Apps & Private Habits)
        fun drawDetailSection(title: String, lines: List<String>, emptyText: String, accentHex: String = "#0F172A") {
            val displayLines = lines.ifEmpty { listOf(emptyText) }
            val firstWrapped = wrapText("• ${displayLines.first()}", bodyPaint, CONTENT_WIDTH - 16f)
            newPageIfNeeded(38f + firstWrapped.size * 13f)
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 15f
            val headingP = Paint(sectionTitlePaint).apply { color = Color.parseColor(accentHex) }
            canvas.drawText(title, MARGIN_X, y, headingP)
            y += 15f
            displayLines.forEach { line ->
                val text = if (lines.isEmpty()) line else "• $line"
                val wrapped = wrapText(text, if (lines.isEmpty()) mutedPaint else bodyPaint, CONTENT_WIDTH - 16f)
                newPageIfNeeded(wrapped.size * 13f + 4f)
                wrapped.forEach { wLine ->
                    canvas.drawText(wLine, MARGIN_X + 8f, y, if (lines.isEmpty()) mutedPaint else bodyPaint)
                    y += 13f
                }
            }
            y += 8f
        }

        drawDetailSection(
            title = "Time Blocks • Completed & Logged (${payload.timeBlockLines.size})",
            lines = payload.timeBlockLines,
            emptyText = "No completed time blocks in this period.",
            accentHex = "#047857"
        )
        drawDetailSection(
            title = "Time Blocks • Skipped & Not Completed (${payload.notDoneTimeBlockLines.size})",
            lines = payload.notDoneTimeBlockLines,
            emptyText = "All scheduled time blocks were completed in this period.",
            accentHex = "#BE123C"
        )
        drawDetailSection(
            title = "Tasks • Completed (${payload.taskLines.size})",
            lines = payload.taskLines,
            emptyText = "No tasks completed in this period.",
            accentHex = "#047857"
        )
        drawDetailSection(
            title = "Tasks • Still Not Completed (${payload.notDoneTaskLines.size})",
            lines = payload.notDoneTaskLines,
            emptyText = "No open tasks pending.",
            accentHex = "#BE123C"
        )
        drawDetailSection(
            title = "Activities • Progress & Completed (${payload.activityLines.size})",
            lines = payload.activityLines,
            emptyText = "No activity progress logged in this period.",
            accentHex = "#047857"
        )
        drawDetailSection(
            title = "Activities • Still Incomplete / 0 Progress (${payload.notDoneActivityLines.size})",
            lines = payload.notDoneActivityLines,
            emptyText = "All active habit goals completed.",
            accentHex = "#BE123C"
        )
        drawDetailSection(
            title = "Apps Consuming Most Time & Peak Usage Hours (${payload.screenTimeLines.size})",
            lines = payload.screenTimeLines,
            emptyText = "No app usage captured in this period.",
            accentHex = "#3730A3"
        )
        if (options.includeBadActivities) {
            drawDetailSection(
                title = "Private Habits Accountability (${payload.badActivityLines.size})",
                lines = payload.badActivityLines,
                emptyText = "No private habit entries matching selection.",
                accentHex = "#9F1239"
            )
        }

        drawFooter()
        doc.finishPage(page)

        val baos = ByteArrayOutputStream()
        doc.writeTo(baos)
        doc.close()
        return baos.toByteArray()
    }
}
