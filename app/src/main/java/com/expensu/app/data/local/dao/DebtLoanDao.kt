package com.expensu.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.expensu.app.data.local.entity.DebtLoanEntity
import com.expensu.app.data.local.entity.DebtPaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtLoanDao {
    @Query("SELECT * FROM debt_loans ORDER BY isClosed ASC, startDate DESC")
    fun observeAllLoans(): Flow<List<DebtLoanEntity>>

    @Query("SELECT * FROM debt_loans ORDER BY startDate DESC")
    suspend fun getAllLoansOnce(): List<DebtLoanEntity>

    @Query("SELECT * FROM debt_loans WHERE id = :id")
    suspend fun getLoanById(id: Long): DebtLoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoan(loan: DebtLoanEntity): Long

    @Query("DELETE FROM debt_loans WHERE id = :id")
    suspend fun deleteLoanById(id: Long)

    @Query("DELETE FROM debt_loans")
    suspend fun deleteAllLoans()

    @Query("SELECT * FROM debt_payments WHERE debtLoanId = :loanId ORDER BY date DESC")
    fun observePaymentsForLoan(loanId: Long): Flow<List<DebtPaymentEntity>>

    @Query("SELECT * FROM debt_payments ORDER BY date DESC")
    fun observeAllPayments(): Flow<List<DebtPaymentEntity>>

    @Query("SELECT * FROM debt_payments ORDER BY date DESC")
    suspend fun getAllPaymentsOnce(): List<DebtPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(payment: DebtPaymentEntity): Long

    @Query("DELETE FROM debt_payments WHERE id = :id")
    suspend fun deletePaymentById(id: Long)

    @Query("DELETE FROM debt_payments")
    suspend fun deleteAllPayments()
}
