package com.expensu.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.repository.CategoryRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.util.MonthUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    val transactions: TransactionRepository,
    val settings: SettingsRepository,
    private val categories: CategoryRepository
) : ViewModel() {

    val monthAnchor = MutableStateFlow(System.currentTimeMillis())

    val currencyCode: StateFlow<String> = settings.currencyCode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "INR")

    @OptIn(ExperimentalCoroutinesApi::class)
    val monthTransactions: StateFlow<List<TransactionEntity>> = monthAnchor
        .flatMapLatest { anchor ->
            val (start, end) = MonthUtils.monthBounds(anchor)
            transactions.observeByMonth(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val totalIncome: StateFlow<Double> = monthTransactions
        .map { txs -> txs.filter { it.type == "income" }.sumOf { it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    val totalExpense: StateFlow<Double> = monthTransactions
        .map { txs -> txs.filter { it.type == "expense" }.sumOf { it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    val balance: StateFlow<Double> =
        combine(totalIncome, totalExpense) { income, expense -> income - expense }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    /** Daily expense totals for the visible month, index = dayOfMonth - 1. */
    val dailyExpense: StateFlow<List<Float>> =
        combine(monthTransactions, monthAnchor) { txs, anchor ->
            val days = MonthUtils.daysInMonth(anchor)
            val buckets = FloatArray(days)
            txs.filter { it.type == "expense" }.forEach { tx ->
                val day = MonthUtils.dayOfMonth(tx.date)
                if (day in 1..days) buckets[day - 1] += tx.amount.toFloat()
            }
            buckets.toList()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Most recent 5 transactions of the visible month. */
    val recent: StateFlow<List<TransactionEntity>> = monthTransactions
        .map { txs -> txs.sortedByDescending { it.date }.take(5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { categories.ensureSeeded() }
    }

    fun prevMonth() {
        monthAnchor.value = MonthUtils.shiftMonth(monthAnchor.value, -1)
    }

    fun nextMonth() {
        monthAnchor.value = MonthUtils.shiftMonth(monthAnchor.value, 1)
    }
}
