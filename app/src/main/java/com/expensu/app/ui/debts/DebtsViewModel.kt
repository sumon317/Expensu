package com.expensu.app.ui.debts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.DebtEntity
import com.expensu.app.data.local.entity.DebtPaymentEntity
import com.expensu.app.data.repository.DebtRepository
import com.expensu.app.data.repository.DebtWithPayments
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Which ledger tab is shown. */
enum class DebtFilter { ALL, LENT, BORROWED, SETTLED }

/** UI model for the add/edit debt dialog. */
data class DebtFormState(
    val id: Long = 0L,
    val personName: String = "",
    val type: String = "lent", // "lent" | "borrowed"
    val principal: String = "",
    val hasInterest: Boolean = false,
    val ratePercent: String = "",
    val rateMode: String = "one-time", // "one-time" | "per-month-simple"
    val dueDateText: String = "", // yyyy-MM-dd, optional
    val note: String = ""
)

@HiltViewModel
class DebtsViewModel @Inject constructor(
    private val repo: DebtRepository
) : ViewModel() {

    val debts: StateFlow<List<DebtWithPayments>> =
        repo.observeAllWithPayments()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _filter = MutableStateFlow(DebtFilter.ALL)
    val filter: StateFlow<DebtFilter> = _filter.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun setFilter(f: DebtFilter) { _filter.value = f }

    fun clearError() { _error.value = null }

    fun filtered(list: List<DebtWithPayments>, f: DebtFilter): List<DebtWithPayments> =
        when (f) {
            DebtFilter.ALL -> list.filter { !it.debt.isSettled }
            DebtFilter.LENT -> list.filter { it.debt.type == "lent" && !it.debt.isSettled }
            DebtFilter.BORROWED -> list.filter { it.debt.type == "borrowed" && !it.debt.isSettled }
            DebtFilter.SETTLED -> list.filter { it.isSettled() }
        }

    fun saveDebt(form: DebtFormState, onDone: () -> Unit) {
        val principal = form.principal.toDoubleOrNull()
        if (form.personName.isBlank()) {
            _error.value = "Person name is required"
            return
        }
        if (principal == null || principal <= 0) {
            _error.value = "Principal must be a positive number"
            return
        }
        val rate = form.ratePercent.toDoubleOrNull() ?: 0.0
        if (form.hasInterest && rate <= 0) {
            _error.value = "Interest rate must be positive when interest is enabled"
            return
        }
        viewModelScope.launch {
            try {
                val due = parseDate(form.dueDateText)
                val existing = if (form.id == 0L) null else repo.getById(form.id)
                val entity = DebtEntity(
                    id = form.id,
                    name = form.personName.trim(),
                    type = form.type,
                    principal = principal,
                    interestRate = if (form.hasInterest) rate else null,
                    interestType = if (form.hasInterest) form.rateMode else null,
                    startDate = existing?.startDate ?: System.currentTimeMillis(),
                    dueDate = due,
                    note = form.note.trim(),
                    isSettled = existing?.isSettled ?: false
                )
                if (form.id == 0L) repo.insert(entity) else repo.update(entity)
                onDone()
            } catch (e: Exception) {
                _error.value = e.message ?: "Could not save debt"
            }
        }
    }

    fun addPayment(debtId: Long, amountText: String, note: String, onDone: () -> Unit) {
        val amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            _error.value = "Payment amount must be positive"
            return
        }
        viewModelScope.launch {
            try {
                repo.addPayment(debtId, amount, System.currentTimeMillis(), note.trim())
                onDone()
            } catch (e: Exception) {
                _error.value = e.message ?: "Could not add payment"
            }
        }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch {
            try { repo.delete(debt) } catch (e: Exception) { _error.value = e.message }
        }
    }

    fun deletePayment(payment: DebtPaymentEntity) {
        viewModelScope.launch {
            try { repo.deletePayment(payment) } catch (e: Exception) { _error.value = e.message }
        }
    }

    fun setSettled(debtId: Long, settled: Boolean) {
        viewModelScope.launch {
            try { repo.setSettled(debtId, settled) } catch (e: Exception) { _error.value = e.message }
        }
    }

    companion object {
        /** Parses "yyyy-MM-dd" to epoch millis, null when blank. Throws on invalid input. */
        fun parseDate(text: String): Long? {
            val t = text.trim()
            if (t.isEmpty()) return null
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
                isLenient = false
            }
            return fmt.parse(t)?.time
                ?: throw IllegalArgumentException("Due date must be yyyy-MM-dd")
        }

        fun formatDate(millis: Long?): String {
            if (millis == null || millis <= 0L) return "—"
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            return fmt.format(java.util.Date(millis))
        }
    }
}
