package com.expensu.app.ui.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.RecurringBillEntity
import com.expensu.app.data.repository.RecurringRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.util.BudgetPeriodCalc
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreditCardItem(
    val bill: RecurringBillEntity,
    val cycleSpent: Double,
    val nextDueMillis: Long
)

data class RecurringUiState(
    val currencyCode: String = "INR",
    val cards: List<CreditCardItem> = emptyList(),
    val bills: List<Pair<RecurringBillEntity, Long>> = emptyList()
)

@HiltViewModel
class RecurringViewModel @Inject constructor(
    private val recurringRepo: RecurringRepository,
    transactionRepo: TransactionRepository,
    settingsRepo: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<RecurringUiState> = combine(
        recurringRepo.observeAll(),
        transactionRepo.observeAll(),
        settingsRepo.settingsFlow
    ) { allBills, txs, settings ->
        val now = System.currentTimeMillis()
        val cards = allBills.filter { it.kind == "credit_card" }.map { card ->
            val spent = txs.filter { it.creditCardId == card.id && it.date >= (card.lastRunDate ?: 0L) }
                .sumOf { it.amount }
            val nextDue = BudgetPeriodCalc.nextCreditCardDueMillis(card.dueDay ?: 15, now)
            CreditCardItem(card, spent.takeIf { it > 0.0 } ?: card.amount, nextDue)
        }
        val bills = allBills.filter { it.kind != "credit_card" }.map { b ->
            val nextDue = BudgetPeriodCalc.nextDueFrom(b.anchorDate, b.lastRunDate, b.frequency)
            b to nextDue
        }
        RecurringUiState(
            currencyCode = settings.currencyCode,
            cards = cards,
            bills = bills
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecurringUiState())

    fun saveBill(
        title: String,
        kind: String,
        amount: Double,
        category: String,
        frequency: String,
        autoPost: Boolean,
        creditLimit: Double?,
        dueDay: Int?,
        installmentMonths: Int? = null,
        editingId: Long? = null
    ) {
        viewModelScope.launch {
            val anchor = if (kind == "credit_card" && dueDay != null) {
                BudgetPeriodCalc.nextCreditCardDueMillis(dueDay)
            } else {
                System.currentTimeMillis()
            }
            recurringRepo.upsert(
                RecurringBillEntity(
                    id = editingId ?: 0L,
                    title = title.trim(),
                    kind = kind,
                    amount = amount,
                    category = category,
                    frequency = frequency,
                    anchorDate = anchor,
                    autoPost = autoPost,
                    creditLimit = creditLimit,
                    dueDay = dueDay,
                    installmentMonths = installmentMonths
                )
            )
        }
    }

    fun payNow(bill: RecurringBillEntity, overrideAmount: Double? = null) {
        viewModelScope.launch {
            recurringRepo.recordBillPayment(bill, overrideAmount)
            // Advance installment plans and close them when fully paid.
            val months = bill.installmentMonths
            if (months != null) {
                val paid = (bill.installmentPaid + 1).coerceAtMost(months)
                recurringRepo.upsert(
                    bill.copy(
                        installmentPaid = paid,
                        isActive = paid < months
                    )
                )
            }
        }
    }

    fun deleteBill(id: Long) {
        viewModelScope.launch {
            recurringRepo.deleteById(id)
        }
    }
}
