package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Bank loans (with interest rate, tenure, EMI) and personal Lend / Borrow records.
 * kind in {"bank_loan", "lent", "borrowed"}
 */
@Entity(
    tableName = "debt_loans",
    indices = [Index("kind"), Index("profileId")]
)
data class DebtLoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val kind: String = "bank_loan",
    val counterparty: String = "",
    val principalAmount: Double,
    val annualInterestRate: Double = 0.0,
    val tenureMonths: Int = 0,
    val emiAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val startDate: Long = System.currentTimeMillis(),
    val dueDay: Int? = null,
    val note: String = "",
    val profileId: Long = 1L,
    val isClosed: Boolean = false
) {
    val remainingAmount: Double
        get() = (principalAmount - paidAmount).coerceAtLeast(0.0)

    companion object {
        const val KIND_BANK_LOAN = "bank_loan"
        const val KIND_LENT = "lent"
        const val KIND_BORROWED = "borrowed"
    }
}

@Entity(
    tableName = "debt_payments",
    foreignKeys = [
        ForeignKey(
            entity = DebtLoanEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtLoanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("debtLoanId"), Index("date")]
)
data class DebtPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtLoanId: Long,
    val amount: Double,
    val date: Long = System.currentTimeMillis(),
    val note: String = ""
)
