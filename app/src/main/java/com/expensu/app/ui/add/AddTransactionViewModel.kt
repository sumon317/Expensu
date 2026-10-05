package com.expensu.app.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.CategoryEntity
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.repository.CategoryRepository
import com.expensu.app.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

val PAYMENT_METHODS = listOf("Cash", "UPI", "Card", "Bank")

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val editingId: Long? = savedStateHandle.get<String>("transactionId")
        ?.toLongOrNull()
        ?.takeIf { it > 0 }
        ?: savedStateHandle.get<Long>("transactionId")?.takeIf { it > 0 }
    val isEditing: Boolean = editingId != null

    val type = MutableStateFlow("expense")
    val amountInput = MutableStateFlow("")
    val dateMillis = MutableStateFlow(System.currentTimeMillis())
    val categoryId = MutableStateFlow<Long?>(null)
    val paymentMethod = MutableStateFlow(PAYMENT_METHODS[0])
    val note = MutableStateFlow("")

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    private val _loaded = MutableStateFlow(!isEditing)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    /** Categories filtered by selected type (or all for transfer). */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val visibleCategories: StateFlow<List<CategoryEntity>> = type
        .flatMapLatest { t ->
            if (t == "transfer") categories.observeAll() else categories.observeByType(t)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { categories.ensureSeeded() }
        if (editingId != null) {
            viewModelScope.launch {
                val tx = transactions.getById(editingId)
                if (tx != null) {
                    type.value = tx.type
                    amountInput.value = if (tx.amount % 1.0 == 0.0) {
                        tx.amount.toLong().toString()
                    } else {
                        tx.amount.toString()
                    }
                    dateMillis.value = tx.date
                    categoryId.value = tx.categoryId
                    paymentMethod.value = tx.paymentMethod.ifEmpty { PAYMENT_METHODS[0] }
                    note.value = tx.note
                }
                _loaded.value = true
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun save(onDone: () -> Unit = {}) {
        val amount = amountInput.value.trim().toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            _error.value = "Enter an amount greater than 0"
            return
        }
        if (type.value != "transfer" && categoryId.value == null) {
            _error.value = "Please choose a category"
            return
        }
        viewModelScope.launch {
            try {
                val tx = TransactionEntity(
                    id = editingId ?: 0L,
                    type = type.value,
                    amount = amount,
                    date = dateMillis.value,
                    categoryId = categoryId.value,
                    note = note.value.trim(),
                    paymentMethod = paymentMethod.value
                )
                transactions.upsert(tx)
                _saved.value = true
                onDone()
            } catch (e: Exception) {
                _error.value = "Could not save: ${e.message}"
            }
        }
    }
}
