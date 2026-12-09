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
    MONTHLY("Monthly Accountability Report"),
    YEARLY("Yearly Accountability Report")
}

data class PdfReportOptions(
    val period: PdfReportPeriod = PdfReportPeriod.MONTHLY,
    val includeTimeBlocks: Boolean = true,
    val includeTasks: Boolean = true,
    val includeActivities: Boolean = true,
    val includeBadActivities: Boolean = false,
    val includeScreenTime: Boolean = true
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
    val taskLines: List<String>,
    val activityLines: List<String>,
    val badActivityLines: List<String>,
    val screenTimeLines: List<String>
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

            if (options.includeTimeBlocks) {
                drawSection(
                    "Time Blocks (${payload.timeBlockLines.size})",
                    payload.timeBlockLines,
                    "No logged time blocks in this period."
                )
            }
            if (options.includeTasks) {
                drawSection(
                    "Tasks (${payload.taskLines.size})",
                    payload.taskLines,
                    "No tasks logged in this period."
                )
            }
            if (options.includeActivities) {
                drawSection(
                    "Activities (${payload.activityLines.size})",
                    payload.activityLines,
                    "No activities logged in this period."
                )
            }
            if (options.includeBadActivities) {
                drawSection(
                    "Private Habits Accountability (${payload.badActivityLines.size})",
                    payload.badActivityLines,
                    "No private habit logs in this period."
                )
            }
            if (options.includeScreenTime) {
                drawSection(
                    "Screen Time & Blocked Apps",
                    payload.screenTimeLines,
                    "No screen time records captured."
                )
            }

            canvas.drawText(
                "KoorVaal Accountability Report • Page $pageNumber",
                MARGIN_X,
                PAGE_HEIGHT - 20f,
                mutedPaint
            )
            doc.finishPage(page)

            val outDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val prefix = if (options.period == PdfReportPeriod.MONTHLY) "monthly" else "yearly"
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
