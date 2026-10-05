package com.expensu.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.CategoryEntity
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

data class HistoryRow(
    val tx: TransactionEntity,
    val categoryName: String
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    categories: CategoryRepository,
    settings: SettingsRepository
) : ViewModel() {

    val monthAnchor = MutableStateFlow(System.currentTimeMillis())
    val typeFilter = MutableStateFlow("all")
    val categoryFilterId = MutableStateFlow<Long?>(null)
    val query = MutableStateFlow("")

    val allCategories: StateFlow<List<CategoryEntity>> = categories.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currencyCode: StateFlow<String> = settings.currencyCode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "INR")

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthTransactions: StateFlow<List<TransactionEntity>> = monthAnchor
        .flatMapLatest { anchor ->
            val (start, end) = MonthUtils.monthBounds(anchor)
            transactions.observeByMonth(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Filtered rows, newest first, with resolved category names. */
    val rows: StateFlow<List<HistoryRow>> =
        combine(monthTransactions, allCategories, typeFilter, categoryFilterId, query) {
                txs, cats, type, catId, q ->
            val names = cats.associate { it.id to it.name }
            txs.asSequence()
                .filter { type == "all" || it.type == type }
                .filter { catId == null || it.categoryId == catId }
                .filter { q.isBlank() || it.note.contains(q.trim(), ignoreCase = true) }
                .map { HistoryRow(it, names[it.categoryId] ?: "—") }
                .toList()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Rows grouped by calendar day (date desc), preserving order. */
    val grouped: StateFlow<List<Pair<String, List<HistoryRow>>>> = rows
        .map { list ->
            list.groupBy { MonthUtils.dayKey(it.tx.date) }
                .toList()
                .sortedByDescending { it.first }
        }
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

    fun goToCurrentMonth() {
        monthAnchor.value = System.currentTimeMillis()
    }

    fun delete(id: Long) {
        viewModelScope.launch { transactions.deleteById(id) }
    }
}
