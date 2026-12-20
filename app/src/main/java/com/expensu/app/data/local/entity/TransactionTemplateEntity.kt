package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Reusable one-tap transaction template (Paisa-inspired).
 */
@Entity(
    tableName = "transaction_templates",
    indices = [Index("profileId")]
)
data class TransactionTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String = "expense",
    val amount: Double,
    val category: String = "General",
    val subCategory: String = "",
    val paymentMethod: String = "UPI",
    val accountId: Long? = null,
    val toAccountId: Long? = null,
    val note: String = "",
    val place: String = "",
    val tagsCsv: String = "",
    val profileId: Long = 1L
)
