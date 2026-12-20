package com.expensu.app.ui.loans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.DebtLoanEntity
import com.expensu.app.data.local.entity.DebtPaymentEntity
import com.expensu.app.data.repository.DebtLoanRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.util.LoanEmiCalc
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoansUiState(
    val currencyCode: String = "INR",
    val loans: List<DebtLoanEntity> = emptyList(),
    val paymentsByLoan: Map<Long, List<DebtPaymentEntity>> = emptyMap(),
    val totalYouOwe: Double = 0.0,
    val totalOwedToYou: Double = 0.0
)

@HiltViewModel
class LoansViewModel @Inject constructor(
    private val repo: DebtLoanRepository,
    settingsRepo: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<LoansUiState> = combine(
        repo.observeAllLoans(),
        repo.observeAllPayments(),
        settingsRepo.settingsFlow
    ) { loans, payments, settings ->
        val open = loans.filter { !it.isClosed }
        val youOwe = open
            .filter { it.kind == DebtLoanEntity.KIND_BANK_LOAN || it.kind == DebtLoanEntity.KIND_BORROWED }
            .sumOf { it.remainingAmount }
        val owedToYou = open
            .filter { it.kind == DebtLoanEntity.KIND_LENT }
            .sumOf { it.remainingAmount }
        LoansUiState(
            currencyCode = settings.currencyCode,
            loans = loans,
            paymentsByLoan = payments.groupBy { it.debtLoanId },
            totalYouOwe = youOwe,
            totalOwedToYou = owedToYou
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoansUiState())

    fun saveLoan(loan: DebtLoanEntity) {
        viewModelScope.launch {
            val computedEmi = if (loan.kind == DebtLoanEntity.KIND_BANK_LOAN && loan.tenureMonths > 0 && loan.emiAmount <= 0.0) {
                LoanEmiCalc.calculate(loan.principalAmount, loan.annualInterestRate, loan.tenureMonths).monthlyEmi
            } else {
                loan.emiAmount
            }
            repo.upsertLoan(loan.copy(emiAmount = computedEmi))
        }
    }

    fun deleteLoan(id: Long) {
        viewModelScope.launch { repo.deleteLoan(id) }
    }

    fun recordPayment(loanId: Long, amount: Double, note: String) {
        viewModelScope.launch { repo.recordPayment(loanId, amount, note) }
    }
}
