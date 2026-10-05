package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** frequency in {daily, weekly, monthly, yearly}. Dates = epoch millis. */
@Entity(tableName = "recurrings")
data class RecurringEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val amount: Double,
    val categoryId: Long? = null,
    val note: String = "",
    val paymentMethod: String = "",
    val frequency: String = "monthly",
    val startDate: Long = 0L,
    val endDate: Long? = null,
    val lastRun: Long? = null,
    val isActive: Boolean = true
)
