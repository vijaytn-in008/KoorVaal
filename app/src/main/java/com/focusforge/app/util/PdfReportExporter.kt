package com.focusforge.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PdfReportPeriod(val title: String) {
    WEEKLY("Weekly Accountability Report"),
    MONTHLY("Monthly Accountability Report"),
    YEARLY("Yearly Accountability Report"),
    CUSTOM("Custom Days Accountability Report")
}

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

data class PdfReportPayload(
    val userName: String,
    val periodLabel: String,
    val focusMinutes: Int,
    val deepMinutes: Int,
    val shallowMinutes: Int,
    val streakCurrent: Int,
    val streakLongest: Int,
    val timeBlockLines: List<String>,
    val notDoneTimeBlockLines: List<String> = emptyList(),
    val taskLines: List<String>,
    val notDoneTaskLines: List<String> = emptyList(),
    val activityLines: List<String>,
    val notDoneActivityLines: List<String> = emptyList(),
    val badActivityLines: List<String>,
    val screenTimeLines: List<String>,
    val dailyScreenTimeLines: List<String> = emptyList()
)

/**
 * Generates multi-page PDF accountability reports (Monthly & Yearly) via Android PdfDocument
 * and shares them through FileProvider so users can send reports to an accountability partner.
 */
object PdfReportExporter {

    private const val PAGE_WIDTH = 595   // A4 portrait points (72 dpi)
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 42f
    private const val MARGIN_TOP = 46f
    private const val MARGIN_BOTTOM = 44f

    fun exportAndShare(
        context: Context,
        options: PdfReportOptions,
        payload: PdfReportPayload
    ): File? {
        return try {
            val doc = PdfDocument()
            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            var y = MARGIN_TOP

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#065F46")
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 10f
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 10.5f
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 9.5f
            }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }

            fun newPageIfNeeded(requiredHeight: Float) {
                if (y + requiredHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    canvas.drawText(
                        "KoorVaal Accountability Report • Page $pageNumber",
                        MARGIN_X,
                        PAGE_HEIGHT - 20f,
                        mutedPaint
                    )
                    doc.finishPage(page)
                    pageNumber += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN_TOP
                }
            }

            fun drawWrappedLine(line: String, paint: Paint = bodyPaint, indent: Float = 0f) {
                val maxWidth = PAGE_WIDTH - (MARGIN_X * 2) - indent
                val words = line.split(" ")
                val current = StringBuilder()
                for (w in words) {
                    val candidate = if (current.isEmpty()) w else "${current} $w"
                    if (paint.measureText(candidate) > maxWidth && current.isNotEmpty()) {
                        newPageIfNeeded(16f)
                        canvas.drawText(current.toString(), MARGIN_X + indent, y, paint)
                        y += 14f
                        current.clear()
                        current.append(w)
                    } else {
                        current.clear()
                        current.append(candidate)
                    }
                }
                if (current.isNotEmpty()) {
                    newPageIfNeeded(16f)
                    canvas.drawText(current.toString(), MARGIN_X + indent, y, paint)
                    y += 14f
                }
            }

            // Cover / Summary Header
            val who = payload.userName.ifBlank { "KoorVaal User" }
            canvas.drawText("$who • ${options.period.title}", MARGIN_X, y, headerPaint)
            y += 18f
            val generatedAt = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date())
            canvas.drawText("Period: ${payload.periodLabel}  •  Generated: $generatedAt", MARGIN_X, y, subHeaderPaint)
            y += 12f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 18f

            // Executive Focus Summary
            canvas.drawText("Focus Overview", MARGIN_X, y, sectionPaint)
            y += 16f
            drawWrappedLine(
                "Total Focus: ${TimeUtils.formatMinutesToDuration(payload.focusMinutes)} " +
                    "(Deep ${TimeUtils.formatMinutesToDuration(payload.deepMinutes)}, " +
                    "Shallow ${TimeUtils.formatMinutesToDuration(payload.shallowMinutes)})",
                indent = 6f
            )
            drawWrappedLine(
                "Streak: ${payload.streakCurrent}d current • ${payload.streakLongest}d best",
                indent = 6f
            )
            y += 8f

            fun drawSection(title: String, lines: List<String>, emptyText: String) {
                newPageIfNeeded(38f)
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
                y += 16f
                canvas.drawText(title, MARGIN_X, y, sectionPaint)
                y += 16f
                if (lines.isEmpty()) {
                    drawWrappedLine(emptyText, mutedPaint, indent = 8f)
                } else {
                    lines.forEach { line -> drawWrappedLine("• $line", bodyPaint, indent = 8f) }
                }
                y += 8f
            }

            // Every report renders Time Blocks, Tasks, Activities (Done + Not Completed) & Daily Screen Time
            drawSection(
                "Time Blocks • Completed & Logged (${payload.timeBlockLines.size})",
                payload.timeBlockLines,
                "No completed time blocks in this period."
            )
            drawSection(
                "Time Blocks • Not Completed / Skipped (${payload.notDoneTimeBlockLines.size})",
                payload.notDoneTimeBlockLines,
                "All scheduled time blocks were completed in this period."
            )
            drawSection(
                "Tasks • Completed (${payload.taskLines.size})",
                payload.taskLines,
                "No completed tasks in this period."
            )
            drawSection(
                "Tasks • Not Completed (${payload.notDoneTaskLines.size})",
                payload.notDoneTaskLines,
                "No incomplete tasks pending."
            )
            drawSection(
                "Activities • Progress & Completed (${payload.activityLines.size})",
                payload.activityLines,
                "No activity progress logged in this period."
            )
            drawSection(
                "Activities • Still Not Completed (${payload.notDoneActivityLines.size})",
                payload.notDoneActivityLines,
                "All activity goals hit."
            )
            if (options.includeBadActivities) {
                drawSection(
                    "Private Habits Accountability (${payload.badActivityLines.size})",
                    payload.badActivityLines,
                    "No private habit logs matching selection in this period."
                )
            }
            drawSection(
                "Most Consumed Apps & Peak Usage Times (${payload.screenTimeLines.size})",
                payload.screenTimeLines,
                "No screen time usage recorded."
            )
            drawSection(
                "Day-by-Day Screen Time & App Usage Times (${payload.dailyScreenTimeLines.size} day(s))",
                payload.dailyScreenTimeLines,
                "No per-day screen time breakdown available for this range."
            )

            canvas.drawText(
                "KoorVaal Accountability Report • Page $pageNumber",
                MARGIN_X,
                PAGE_HEIGHT - 20f,
                mutedPaint
            )
            doc.finishPage(page)

            val outDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val prefix = when (options.period) {
                PdfReportPeriod.WEEKLY -> "weekly"
                PdfReportPeriod.MONTHLY -> "monthly"
                PdfReportPeriod.YEARLY -> "yearly"
                PdfReportPeriod.CUSTOM -> "custom"
            }
            val outFile = File(outDir, "koorvaal_${prefix}_report_${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${options.period.title} (${payload.periodLabel})")
                putExtra(Intent.EXTRA_TEXT, "$who shared a KoorVaal ${options.period.title} for ${payload.periodLabel}.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share PDF Report")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            outFile
        } catch (_: Exception) {
            null
        }
    }
}
