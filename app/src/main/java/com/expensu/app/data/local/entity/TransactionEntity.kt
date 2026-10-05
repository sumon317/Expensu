package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Core transaction. type in {expense, income, transfer}.
 * amount always positive; sign derived from type.
 * date = epoch millis. categoryId nullable (e.g. transfers).
 */
@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val amount: Double,
    val date: Long,
    val categoryId: Long? = null,
    val note: String = "",
    val paymentMethod: String = ""
)
