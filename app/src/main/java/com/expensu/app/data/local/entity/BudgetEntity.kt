package com.expensu.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** scope in {overall, category}. month format YYYY-MM. */
@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scope: String,
    val categoryId: Long? = null,
    val month: String,
    @ColumnInfo(name = "limit_amount") val limit: Double,
    val alertAt: Double = 0.8
)
