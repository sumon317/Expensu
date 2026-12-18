package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Personal ledger transaction.
 * type in {"expense", "income"}. amount is always positive.
 */
@Entity(
    tableName = "transactions",
    indices = [
        Index("date"),
        Index("category"),
        Index("creditCardId"),
        Index("linkedGroupExpenseId"),
        Index("accountId")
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
    val linkedGroupExpenseId: Long? = null
)
