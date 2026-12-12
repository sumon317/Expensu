package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Smart budget period (Daily / Weekly / Biweekly / Monthly / Custom).
 * [startDate, endDate) is half-open in local epoch millis.
 */
@Entity(
    tableName = "budget_periods",
    indices = [Index("isActive"), Index("startDate")]
)
data class BudgetPeriodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val periodType: String,
    val budgetAmount: Double,
    val startDate: Long,
    val endDate: Long,
    val isActive: Boolean = true,
    val rolloverAmount: Double = 0.0
)
