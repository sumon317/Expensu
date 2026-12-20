package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Personal ledger transaction.
 * type in {"expense", "income", "transfer"}. amount is always positive.
 */
@Entity(
    tableName = "transactions",
    indices = [
        Index("date"),
        Index("category"),
        Index("creditCardId"),
        Index("linkedGroupExpenseId"),
        Index("accountId"),
        Index("toAccountId"),
        Index("profileId")
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val amount: Double,
    val date: Long,
    val category: String = "General",
    val note: String = "",
    val place: String = "",
    val paymentMethod: String = "UPI",
    val attachmentUri: String = "",
    val accountId: Long? = null,
    val creditCardId: Long? = null,
    val recurringId: Long? = null,
    val linkedGroupExpenseId: Long? = null,
    // v6: Paisa + Fold offline extensions
    val toAccountId: Long? = null,
    val subCategory: String = "",
    val tagsCsv: String = "",
    val personName: String = "",
    val assetName: String = "",
    val profileId: Long = 1L,
    val isRefundable: Boolean = false,
    val refundedAmount: Double = 0.0,
    val refundOfTransactionId: Long? = null
) {
    fun tagList(): List<String> =
        tagsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}
