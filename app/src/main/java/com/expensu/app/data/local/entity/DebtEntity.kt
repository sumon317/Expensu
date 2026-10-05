package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** type in {lent, borrowed} (receivable vs payable). interestRate = annual %. */
@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val principal: Double,
    val interestRate: Double? = null,
    val interestType: String? = null,
    val startDate: Long = 0L,
    val dueDate: Long? = null,
    val note: String = "",
    val isSettled: Boolean = false
)
