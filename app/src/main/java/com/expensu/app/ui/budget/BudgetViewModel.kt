package com.expensu.app.ui.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.dao.CategoryDao
import com.expensu.app.data.local.entity.BudgetEntity
import com.expensu.app.data.local.entity.CategoryEntity
import com.expensu.app.data.repository.BudgetRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.util.MonthUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BudgetUiState(
    val month: String = MonthUtils.currentMonthKey(),
    val from: Long = 0L,
    val to: Long = Long.MAX_VALUE,
    val overall: BudgetEntity? = null,
    val categoryBudgets: List<BudgetEntity> = emptyList(),
    val totalSpent: Double = 0.0,
    /** Spend per categoryId (null key = uncategorized) for the selected month. */
    val spentByCategory: Map<Long?, Double> = emptyMap()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BudgetViewModel @Inject constructor(
    private val budgets: BudgetRepository,
    transactions: TransactionRepository,
    categoryDao: CategoryDao
) : ViewModel() {

    private val _month = MutableStateFlow(MonthUtils.currentMonthKey())
    val month: StateFlow<String> = _month

    val categories: StateFlow<List<CategoryEntity>> = categoryDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val budgetsInMonth: StateFlow<List<BudgetEntity>> = _month
        .flatMapLatest { budgets.observeForMonth(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val allTransactions = transactions.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<BudgetUiState> = combine(
        _month, budgetsInMonth, allTransactions
    ) { month, list, txs ->
        val (from, to) = MonthUtils.monthRange(month)
        var total = 0.0
        val byCat = mutableMapOf<Long?, Double>()
        for (tx in txs) {
            if (tx.type != "expense") continue
            if (tx.date < from || tx.date >= to) continue
            total += tx.amount
            byCat[tx.categoryId] = (byCat[tx.categoryId] ?: 0.0) + tx.amount
        }
        BudgetUiState(
            month = month,
            from = from,
            to = to,
            overall = list.firstOrNull { it.scope == "overall" },
            categoryBudgets = list.filter { it.scope == "category" },
            totalSpent = total,
            spentByCategory = byCat
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetUiState())

    fun setMonth(month: String) {
        if (MonthUtils.isValidMonthKey(month)) _month.value = month
    }

    fun prevMonth() {
        _month.value = MonthUtils.prevMonth(_month.value)
    }

    fun nextMonth() {
        _month.value = MonthUtils.nextMonth(_month.value)
    }

    fun goToCurrentMonth() {
        _month.value = MonthUtils.currentMonthKey()
    }

    fun saveBudget(
        scope: String,
        categoryId: Long?,
        month: String,
        limit: Double,
        alertAt: Double,
        editingId: Long? = null
    ) {
        if (limit <= 0 || !MonthUtils.isValidMonthKey(month)) return
        val entity = BudgetEntity(
            id = editingId ?: 0L,
            scope = scope,
            categoryId = if (scope == "category") categoryId else null,
            month = month,
            limit = limit,
            alertAt = alertAt.coerceIn(0.0, 1.0)
        )
        viewModelScope.launch { budgets.upsert(entity) }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch { budgets.delete(budget) }
    }
}
