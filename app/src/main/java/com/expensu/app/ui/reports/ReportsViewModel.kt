package com.expensu.app.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.dao.CategoryDao
import com.expensu.app.data.local.dao.TransactionDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

/** Expense slice with a resolved display name (null categoryId -> "Uncategorized"). */
data class ExpenseSlice(val label: String, val total: Double)

/** One month of income vs expense. */
data class MonthTrend(val label: String, val income: Double, val expense: Double)

data class ReportsUiState(
    val month: YearMonth = YearMonth.now(),
    val loading: Boolean = false,
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val byCategory: List<ExpenseSlice> = emptyList(),
    val trend: List<MonthTrend> = emptyList()
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val txDao: TransactionDao,
    private val categoryDao: CategoryDao
) : ViewModel() {

    private val _ui = MutableStateFlow(ReportsUiState())
    val ui: StateFlow<ReportsUiState> = _ui.asStateFlow()

    init {
        refresh()
    }

    fun prevMonth() {
        _ui.value = _ui.value.copy(month = _ui.value.month.minusMonths(1))
        refresh()
    }

    fun nextMonth() {
        _ui.value = _ui.value.copy(month = _ui.value.month.plusMonths(1))
        refresh()
    }

    fun setMonth(m: YearMonth) {
        _ui.value = _ui.value.copy(month = m)
        refresh()
    }

    fun refresh() {
        val month = _ui.value.month
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true)
            try {
                val (from, to) = monthBounds(month)
                val income = txDao.sumByTypeInRange("income", from, to)
                val expense = txDao.sumByTypeInRange("expense", from, to)
                val raw = txDao.sumExpenseByCategoryInRange(from, to)
                val slices = raw.map { row ->
                    val name = if (row.categoryId == null) "Uncategorized"
                    else categoryDao.getById(row.categoryId)?.name ?: "Deleted"
                    ExpenseSlice(name, row.total)
                }.sortedByDescending { it.total }

                // Last 6 months trend ending at selected month.
                val trend = (5 downTo 0).map { back ->
                    val m = month.minusMonths(back.toLong())
                    val (f, t) = monthBounds(m)
                    MonthTrend(
                        label = m.month.name.take(3).lowercase()
                            .replaceFirstChar { it.uppercase() } + " " + (m.year % 100),
                        income = txDao.sumByTypeInRange("income", f, t),
                        expense = txDao.sumByTypeInRange("expense", f, t)
                    )
                }
                _ui.value = _ui.value.copy(
                    loading = false,
                    monthIncome = income,
                    monthExpense = expense,
                    byCategory = slices,
                    trend = trend
                )
            } catch (_: Exception) {
                _ui.value = _ui.value.copy(loading = false)
            }
        }
    }

    companion object {
        fun monthBounds(month: YearMonth): Pair<Long, Long> {
            val zone = ZoneId.systemDefault()
            val start: LocalDate = month.atDay(1)
            val from = start.atStartOfDay(zone).toInstant().toEpochMilli()
            val to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
            return from to to
        }

        fun monthLabel(month: YearMonth): String =
            month.month.name.lowercase().replaceFirstChar { it.uppercase() } + " " + month.year

        @Suppress("unused")
        fun millisToYearMonth(millis: Long): YearMonth {
            val zone = ZoneId.systemDefault()
            return YearMonth.from(Instant.ofEpochMilli(millis).atZone(zone).toLocalDate())
        }
    }
}
