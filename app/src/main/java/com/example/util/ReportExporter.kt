package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.local.AnalysisSessionEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    fun writePdfReport(
        context: Context,
        outputUri: Uri,
        session: AnalysisSessionEntity
    ): Result<Unit> = runCatching {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val navyPaint = Paint().apply {
            color = Color.rgb(11, 37, 69)
            style = Paint.Style.FILL
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(186, 230, 253)
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(11, 37, 69)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 11f
            isAntiAlias = true
        }
        val warnPaint = Paint().apply {
            color = Color.rgb(180, 83, 9)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }

        // Header banner
        canvas.drawRect(0f, 0f, 595f, 92f, navyPaint)
        canvas.drawText("NeoGuard EEG — Research Analysis Report", 36f, 40f, titlePaint)
        canvas.drawText(
            "Lightweight Temporal Convolutional Network (TCN) Single-Channel Monitoring Prototype",
            36f,
            62f,
            subtitlePaint
        )

        var y = 122f
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            .format(Date(session.createdAtMillis))

        canvas.drawText(
            "DISCLAIMER: Academic & research prototype only. Not a clinically approved diagnostic device.",
            36f,
            y,
            warnPaint
        )
        y += 22f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 24f

        canvas.drawText("Session Overview", 36f, y, sectionPaint)
        y += 20f
        val overviewRows = listOf(
            "Session Title: ${session.sessionTitle}",
            "Research Patient ID (Fictional): ${session.patientResearchId}",
            "Analysis Date: $dateStr",
            "EEG Channel: ${session.channelName}",
            "Total Analyzed Duration: ${String.format(Locale.US, "%.1f", session.durationSec)} sec",
            "Model Execution Mode: ${session.modelMode}"
        )
        overviewRows.forEach { line ->
            canvas.drawText(line, 36f, y, bodyPaint)
            y += 18f
        }

        y += 12f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 24f

        canvas.drawText("Detection & False Alarm Summary", 36f, y, sectionPaint)
        y += 20f
        val detectionRows = listOf(
            "Total Sliding Windows Analyzed: ${session.windowsAnalyzed}",
            "Raw Threshold Crossings (Pre-Filter): ${session.rawDetectionsCount}",
            "Post-Processed Confirmed Events: ${session.postProcessedEventsCount}",
            "Peak Smoothed Seizure Probability: ${String.format(Locale.US, "%.1f%%", session.peakSeizureProb * 100f)}",
            "Estimated False Alarm Rate (Simulated): ${String.format(Locale.US, "%.2f / hr", session.falseAlarmRatePerHour)}"
        )
        detectionRows.forEach { line ->
            canvas.drawText(line, 36f, y, bodyPaint)
            y += 18f
        }

        y += 12f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 24f

        canvas.drawText("Labeled Evaluation Metrics", 36f, y, sectionPaint)
        y += 20f
        if (session.hasGroundTruth) {
            val sens = session.sensitivity?.let { String.format(Locale.US, "%.1f%%", it * 100f) } ?: "N/A"
            val spec = session.specificity?.let { String.format(Locale.US, "%.1f%%", it * 100f) } ?: "N/A"
            val f1 = session.f1Score?.let { String.format(Locale.US, "%.3f", it) } ?: "N/A"
            canvas.drawText("Ground-Truth Label Column Present: Yes (Synthetic / Test Labels)", 36f, y, bodyPaint)
            y += 18f
            canvas.drawText("Sensitivity: $sens   |   Specificity: $spec   |   F1-Score: $f1", 36f, y, bodyPaint)
            y += 18f
        } else {
            canvas.drawText(
                "No ground-truth labels provided. Sensitivity, Specificity, Precision, Recall, and F1",
                36f,
                y,
                bodyPaint
            )
            y += 16f
            canvas.drawText(
                "are intentionally omitted because they require labeled test datasets.",
                36f,
                y,
                bodyPaint
            )
            y += 18f
        }

        pdf.finishPage(page)

        context.contentResolver.openOutputStream(outputUri)?.use { stream ->
            pdf.writeTo(stream)
        } ?: error("Unable to open output stream for PDF export.")

        pdf.close()
    }

    fun writeCsvReport(
        context: Context,
        outputUri: Uri,
        session: AnalysisSessionEntity
    ): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(outputUri)?.use { stream ->
            val headerComment = "# NeoGuard EEG Research Export | ID=${session.patientResearchId} | Mode=${session.modelMode}\n"
            stream.write(headerComment.toByteArray(Charsets.UTF_8))
            stream.write(session.summaryCsvText.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open output stream for CSV export.")
    }
}
