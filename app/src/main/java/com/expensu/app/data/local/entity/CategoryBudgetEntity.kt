package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Per-category budget limit with period cadence and optional rollover.
 * periodType in {"daily", "weekly", "monthly", "yearly"}.
 */
@Entity(
    tableName = "category_budgets",
    indices = [Index("category"), Index("profileId")]
)
data class CategoryBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val limitAmount: Double,
    val periodType: String = "monthly",
    val rolloverEnabled: Boolean = true,
    val rolloverCarry: Double = 0.0,
    val alertThresholdPct: Int = 80,
    val profileId: Long = 1L,
    val isActive: Boolean = true
) {
    companion object {
        val PERIOD_TYPES = listOf("daily", "weekly", "monthly", "yearly")
    }
}
