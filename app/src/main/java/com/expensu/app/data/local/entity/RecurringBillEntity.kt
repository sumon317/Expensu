package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Recurring expense, subscription, recurring income, or credit card billing cycle.
 * kind in {"subscription", "bill", "credit_card", "income"}
 * frequency in {"weekly", "biweekly", "monthly", "yearly"}
 */
@Entity(
    tableName = "recurring_bills",
    indices = [Index("kind"), Index("isActive")]
)
data class RecurringBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val kind: String = "subscription",
    val amount: Double,
    val category: String = "Bills",
    val frequency: String = "monthly",
    val anchorDate: Long,
    val lastRunDate: Long? = null,
    val notifyDaysBefore: Int = 2,
    val autoPost: Boolean = false,
    val isActive: Boolean = true,
    val creditLimit: Double? = null,
    val statementDay: Int? = null,
    val dueDay: Int? = null,
    /** For EMI / card installments: total number of monthly parts. */
    val installmentMonths: Int? = null,
    /** How many installment parts have been paid so far. */
    val installmentPaid: Int = 0
) {
    val installmentRemaining: Int?
        get() = installmentMonths?.let { (it - installmentPaid).coerceAtLeast(0) }
}
