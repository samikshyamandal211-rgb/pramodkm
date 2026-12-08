package com.example.domain

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    fun generateResearchPdf(
        context: Context,
        totalSpins: Int,
        uniqueCount: Int,
        flashCells: List<FlashCellSummary>,
        probabilityCells: List<ProbabilityCellSummary>,
        candidateWindows: List<CandidateWindowResult>,
        accuracySummaries: List<AccuracyMethodSummary>,
        verificationSummary: MasterVerificationSummary
    ): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        val titlePaint = Paint().apply {
            color = Color.rgb(10, 22, 40)
            textSize = 18f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = Color.rgb(0, 137, 123)
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10f
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
        }

        // Page 1: Summary + 9 Flash + 9 Probability
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        var canvas = page.canvas
        var y = 44f

        canvas.drawText("RESEARCH FLASH AI v4.1 — Statistical Research Report", 36f, y, titlePaint)
        y += 18f
        canvas.drawText(
            "Generated: ${dateFormat.format(Date())} | Spins: $totalSpins | Unique: $uniqueCount/37",
            36f,
            y,
            mutedPaint
        )
        y += 14f
        canvas.drawText(
            "Notice: Roulette spins are independent random events (1/37 per pocket). Historical metrics do not guarantee future outcomes.",
            36f,
            y,
            mutedPaint
        )
        y += 24f

        canvas.drawText("1. Historical Research Flash Window (9 Cells)", 36f, y, headerPaint)
        y += 16f
        flashCells.forEach { cell ->
            canvas.drawText(
                "${cell.methodIndex}. ${cell.title}: ${cell.primaryMetric} | n=${cell.sampleSize} | Research: ${cell.suggestedNumbers.joinToString(",")}",
                40f,
                y,
                bodyPaint
            )
            y += 15f
        }

        y += 16f
        canvas.drawText("2. Nine-Cell Probability & Simulation Window", 36f, y, headerPaint)
        y += 16f
        probabilityCells.forEach { p ->
            canvas.drawText(
                "${p.title}: Theo=${"%.2f".format(p.theoreticalProbPct)}% | Obs=${"%.2f".format(p.observedFreqPct)}% (n=${p.observedCount}/${p.sampleSize})",
                40f,
                y,
                bodyPaint
            )
            y += 15f
        }

        doc.finishPage(page)

        // Page 2: 12 Candidate Windows + Accuracy + Master DB Verification
        page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create())
        canvas = page.canvas
        y = 44f

        canvas.drawText("3. Twelve Candidate Windows (v4.1 Engine)", 36f, y, headerPaint)
        y += 16f
        candidateWindows.forEach { w ->
            val cands = if (w.candidates.isEmpty()) "Insufficient Evidence" else w.candidates.joinToString(",")
            val hitStr = w.hitRatePct?.let { "${"%.1f".format(it)}%" } ?: "N/E"
            canvas.drawText(
                "W%02d %s | Candidates: [%s] | HitRate: %s (n=%d)".format(w.windowId, w.windowName, cands, hitStr, w.sampleSize),
                40f,
                y,
                bodyPaint
            )
            y += 15f
        }

        y += 16f
        canvas.drawText("4. Walk-Forward Chronological Accuracy Summary", 36f, y, headerPaint)
        y += 16f
        accuracySummaries.take(13).forEach { acc ->
            val pct = acc.accuracyPct?.let { "${"%.1f".format(it)}%" } ?: "Not Evaluated"
            canvas.drawText(
                "${acc.displayName}: $pct (${acc.correctCount}/${acc.totalTests}) | 95% CI [${"%.1f".format(acc.ciLowPct)}%, ${"%.1f".format(acc.ciHighPct)}%]",
                40f,
                y,
                bodyPaint
            )
            y += 15f
        }

        y += 16f
        canvas.drawText("5. Master Database Verification Report", 36f, y, headerPaint)
        y += 16f
        canvas.drawText(
            "Main Records: ${verificationSummary.totalMasterRecords}/37 | Rules: ${verificationSummary.totalCombinedRules} (8 ref) | Windows: ${verificationSummary.totalAnalyticalWindows}/12",
            40f,
            y,
            bodyPaint
        )
        y += 15f
        canvas.drawText(
            "Verified: ${verificationSummary.verifiedRecords} | Pending Visual Verification: ${verificationSummary.pendingVerificationRecords} | Initialized: ${verificationSummary.dbInitialized}",
            40f,
            y,
            bodyPaint
        )

        doc.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "research_flash_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        return file
    }
}
