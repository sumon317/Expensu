package com.expensu.app.util

import com.expensu.app.data.local.entity.CategoryEntity
import com.expensu.app.data.local.entity.TransactionEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Builds CSV text for transactions. Columns:
 * id,type,amount,date(yyyy-MM-dd HH:mm),category,note,paymentMethod
 */
object CsvExporter {

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    fun transactionsToCsv(
        txs: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity> = emptyMap()
    ): String {
        val sb = StringBuilder()
        sb.appendLine("id,type,amount,date,category,note,paymentMethod")
        txs.forEach { tx ->
            val date = dateFmt.format(Date(tx.date))
            val cat = tx.categoryId?.let { categories[it]?.name }.orEmpty()
            sb.appendLine(
                listOf(
                    tx.id.toString(),
                    esc(tx.type),
                    tx.amount.toString(),
                    esc(date),
                    esc(cat),
                    esc(tx.note),
                    esc(tx.paymentMethod)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun esc(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }
}
