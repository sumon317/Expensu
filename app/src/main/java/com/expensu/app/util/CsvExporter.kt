package com.expensu.app.util

import com.expensu.app.data.local.entity.TransactionEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure RFC 4180 CSV exporter + Splitwise/generic CSV importer with formula-injection protection.
 */
object CsvExporter {

    private const val UTF8_BOM = "\uFEFF"
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    fun transactionsToCsv(
        transactions: List<TransactionEntity>,
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder(UTF8_BOM)
        sb.appendLine("id,type,amount,date,category,note,place,paymentMethod")
        transactions.forEach { tx ->
            val dateStr = Instant.ofEpochMilli(tx.date).atZone(zone).format(dateTimeFormatter)
            val row = listOf(
                tx.id.toString(),
                csvCell(tx.type),
                csvCell(String.format(Locale.US, "%.2f", tx.amount)),
                csvCell(dateStr),
                csvCell(tx.category),
                csvCell(tx.note),
                csvCell(tx.place),
                csvCell(tx.paymentMethod)
            ).joinToString(",")
            sb.appendLine(row)
        }
        return sb.toString()
    }

    data class GroupCsvRow(
        val title: String,
        val amount: Double,
        val currency: String,
        val paidBy: String,
        val category: String,
        val dateStr: String,
        val place: String,
        val note: String
    )

    fun groupExpensesToCsv(rows: List<GroupCsvRow>): String {
        val sb = StringBuilder(UTF8_BOM)
        sb.appendLine("title,amount,currency,paidBy,category,date,place,note")
        rows.forEach { r ->
            sb.appendLine(
                listOf(
                    csvCell(r.title),
                    String.format(Locale.US, "%.2f", r.amount),
                    csvCell(r.currency),
                    csvCell(r.paidBy),
                    csvCell(r.category),
                    csvCell(r.dateStr),
                    csvCell(r.place),
                    csvCell(r.note)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    data class ImportedExpenseRow(
        val title: String,
        val amount: Double,
        val category: String,
        val dateMillis: Long,
        val payerName: String? = null
    )

    /**
     * Parses generic or Splitwise-style CSV text into importable expense rows.
     */
    fun parseCsvImport(csvText: String): List<ImportedExpenseRow> {
        val lines = csvText.removePrefix(UTF8_BOM)
            .replace("\r\n", "\n")
            .split("\n")
            .filter { it.isNotBlank() }
        if (lines.size < 2) return emptyList()

        val header = parseCsvLine(lines.first()).map { it.trim().lowercase(Locale.US) }
        val titleIdx = header.indexOfFirst { it in listOf("description", "title", "note", "name", "item") }.takeIf { it >= 0 } ?: 1
        val amountIdx = header.indexOfFirst { it in listOf("cost", "amount", "value", "total") }.takeIf { it >= 0 } ?: 2
        val categoryIdx = header.indexOfFirst { it in listOf("category", "tag", "type") }
        val payerIdx = header.indexOfFirst { it in listOf("paid by", "paidby", "payer") }

        val out = mutableListOf<ImportedExpenseRow>()
        val now = System.currentTimeMillis()
        lines.drop(1).forEachIndexed { idx, line ->
            val cols = parseCsvLine(line)
            val amountRaw = cols.getOrNull(amountIdx)?.trim().orEmpty()
            val amount = MoneyParser.parse(amountRaw)?.let { kotlin.math.abs(it) } ?: return@forEachIndexed
            if (amount <= 0.0) return@forEachIndexed
            val title = cols.getOrNull(titleIdx)?.trim().orEmpty().ifBlank { "Imported #${idx + 1}" }
            if (title.equals("Total balance", ignoreCase = true)) return@forEachIndexed
            val category = if (categoryIdx >= 0) cols.getOrNull(categoryIdx)?.trim().orEmpty().ifBlank { "General" } else "General"
            val payer = if (payerIdx >= 0) cols.getOrNull(payerIdx)?.trim()?.takeIf { it.isNotBlank() } else null
            out += ImportedExpenseRow(
                title = title,
                amount = amount,
                category = category,
                dateMillis = now - (idx * 60_000L),
                payerName = payer
            )
        }
        return out
    }

    internal fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                inQuotes && ch == '"' -> {
                    if (i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' && !inQuotes -> {
                    result += current.toString()
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result += current.toString()
        return result
    }

    internal fun csvCell(raw: String): String {
        val safe = if (raw.isNotEmpty() && raw[0] in listOf('=', '+', '-', '@', '\t', '\r')) {
            "'$raw"
        } else {
            raw
        }
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }
}
