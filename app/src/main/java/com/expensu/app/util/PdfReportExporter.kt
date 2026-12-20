package com.expensu.app.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.expensu.app.data.local.entity.TransactionEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PdfReportData(
    val title: String,
    val periodLabel: String,
    val currencyCode: String,
    val totalIncome: Double,
    val totalExpense: Double,
    val netWorth: NetWorthSnapshot?,
    val categoryTotals: List<Pair<String, Double>>,
    val transactions: List<TransactionEntity>
)

/**
 * Generates an offline multi-section PDF financial report using Android's built-in PdfDocument.
 */
object PdfReportExporter {

    private val dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)

    fun writePdf(context: Context, uri: Uri, data: PdfReportData): Boolean {
        val doc = PdfDocument()
        try {
            val pageWidth = 595 // A4 at 72 dpi
            val pageHeight = 842
            val margin = 40f

            val titlePaint = Paint().apply {
                color = Color.parseColor("#191D17")
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val headingPaint = Paint().apply {
                color = Color.parseColor("#2B6232")
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#222222")
                textSize = 10.5f
                isAntiAlias = true
            }
            val mutedPaint = Paint().apply {
                color = Color.parseColor("#666666")
                textSize = 9.5f
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#DDDDDD")
                strokeWidth = 1f
            }

            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas = page.canvas
            var y = margin + 16f

            fun newPageIfNeeded(neededHeight: Float) {
                if (y + neededHeight > pageHeight - margin) {
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = margin + 16f
                }
            }

            // Header
            canvas.drawText(data.title, margin, y, titlePaint)
            y += 18f
            val generatedOn = Instant.ofEpochMilli(System.currentTimeMillis())
                .atZone(ZoneId.systemDefault()).format(dateFmt)
            canvas.drawText("${data.periodLabel}  ·  Generated $generatedOn (100% offline)", margin, y, mutedPaint)
            y += 14f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 22f

            // Cashflow summary
            canvas.drawText("Cashflow Summary", margin, y, headingPaint)
            y += 18f
            val net = data.totalIncome - data.totalExpense
            canvas.drawText("Total Income: ${CurrencyFormatter.format(data.totalIncome, data.currencyCode)}", margin, y, bodyPaint)
            canvas.drawText("Total Expense: ${CurrencyFormatter.format(data.totalExpense, data.currencyCode)}", margin + 185f, y, bodyPaint)
            canvas.drawText("Net: ${CurrencyFormatter.format(net, data.currencyCode)}", margin + 380f, y, bodyPaint)
            y += 24f

            // Net Worth snapshot (if available)
            data.netWorth?.let { nw ->
                canvas.drawText("Net Worth Snapshot", margin, y, headingPaint)
                y += 18f
                canvas.drawText("Net Worth: ${CurrencyFormatter.format(nw.netWorth, data.currencyCode)}", margin, y, bodyPaint)
                canvas.drawText("Assets: ${CurrencyFormatter.format(nw.totalAssets, data.currencyCode)}", margin + 185f, y, bodyPaint)
                canvas.drawText("Liabilities: ${CurrencyFormatter.format(nw.totalLiabilities, data.currencyCode)}", margin + 380f, y, bodyPaint)
                y += 24f
            }

            // Category breakdown
            if (data.categoryTotals.isNotEmpty()) {
                canvas.drawText("Spending by Category", margin, y, headingPaint)
                y += 18f
                val totalExp = data.totalExpense.coerceAtLeast(1.0)
                data.categoryTotals.take(12).forEach { (cat, amt) ->
                    newPageIfNeeded(16f)
                    val pct = (amt / totalExp) * 100.0
                    canvas.drawText(cat, margin, y, bodyPaint)
                    canvas.drawText(
                        "${CurrencyFormatter.format(amt, data.currencyCode)} (${String.format(Locale.US, "%.1f%%", pct)})",
                        margin + 240f,
                        y,
                        bodyPaint
                    )
                    y += 15f
                }
                y += 12f
            }

            // Transactions table
            newPageIfNeeded(40f)
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f
            canvas.drawText("Transactions (${data.transactions.size})", margin, y, headingPaint)
            y += 18f
            canvas.drawText("Date", margin, y, mutedPaint)
            canvas.drawText("Category / Note", margin + 80f, y, mutedPaint)
            canvas.drawText("Mode", margin + 340f, y, mutedPaint)
            canvas.drawText("Amount", margin + 430f, y, mutedPaint)
            y += 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f

            val zone = ZoneId.systemDefault()
            data.transactions.take(150).forEach { tx ->
                newPageIfNeeded(16f)
                val d = Instant.ofEpochMilli(tx.date).atZone(zone).format(dateFmt)
                val desc = buildString {
                    append(tx.category)
                    if (tx.subCategory.isNotBlank()) append(" / ").append(tx.subCategory)
                    if (tx.note.isNotBlank()) append(" — ").append(tx.note)
                }.take(42)
                val sign = when (tx.type) {
                    "income" -> "+"
                    "transfer" -> "⇄ "
                    else -> "-"
                }
                canvas.drawText(d, margin, y, bodyPaint)
                canvas.drawText(desc, margin + 80f, y, bodyPaint)
                canvas.drawText(tx.paymentMethod.take(12), margin + 340f, y, mutedPaint)
                canvas.drawText("$sign${CurrencyFormatter.format(tx.amount, data.currencyCode)}", margin + 430f, y, bodyPaint)
                y += 15f
            }

            doc.finishPage(page)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
            } ?: return false
            return true
        } finally {
            doc.close()
        }
    }
}
