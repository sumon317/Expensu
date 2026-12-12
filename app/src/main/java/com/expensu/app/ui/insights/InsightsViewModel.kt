package com.expensu.app.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.repository.BudgetRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.SplitGroupRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.ui.components.CategorySlice
import com.expensu.app.ui.components.DailyBarPoint
import com.expensu.app.ui.theme.ExpensuChartColors
import com.expensu.app.util.BudgetPeriodCalc
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class InsightsUiState(
    val currencyCode: String = "INR",
    val periodName: String = "Current Period",
    val totalSpent: Double = 0.0,
    val totalIncome: Double = 0.0,
    val expenseCount: Int = 0,
    val dailyAverage: Double = 0.0,
    val availablePercent: Int = 100,
    val minExpense: TransactionEntity? = null,
    val maxExpense: TransactionEntity? = null,
    val categorySlices: List<CategorySlice> = emptyList(),
    val last7Days: List<DailyBarPoint> = emptyList(),
    val topCategoryName: String? = null,
    val monthlyTrimSavings: Double = 0.0,
    val totalGroupSpendAllGroups: Double = 0.0
)

@HiltViewModel
class InsightsViewModel @Inject constructor(
    transactionRepo: TransactionRepository,
    budgetRepo: BudgetRepository,
    groupRepo: SplitGroupRepository,
    settingsRepo: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<InsightsUiState> = combine(
        transactionRepo.observeAll(),
        budgetRepo.observeActive(),
        groupRepo.observeAllExpenses(),
        settingsRepo.settingsFlow
    ) { txs, active, groupExpenses, settings ->
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val (pStart, pEnd) = if (active != null) {
            active.startDate to active.endDate
        } else {
            BudgetPeriodCalc.boundsFor(BudgetPeriodCalc.MONTHLY, now, zone)
        }

        val inPeriod = txs.filter { it.date in pStart until pEnd }
        val expenses = inPeriod.filter { it.type == "expense" }
        val income = inPeriod.filter { it.type == "income" }.sumOf { it.amount }
        val totalSpent = expenses.sumOf { it.amount }

        val summary = BudgetPeriodCalc.summarizePeriod(
            budgetAmount = active?.budgetAmount ?: 0.0,
            startMillis = pStart,
            endMillis = pEnd,
            spentInPeriod = totalSpent,
            incomeInPeriod = income,
            spentToday = 0.0,
            nowMillis = now,
            zone = zone
        )

        val slices = expenses.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .mapIndexed { idx, (cat, amt) ->
                CategorySlice(cat, amt, ExpensuChartColors[idx % ExpensuChartColors.size])
            }

        val today = LocalDate.now(zone)
        val dayFmt = DateTimeFormatter.ofPattern("EEE", Locale.US)
        val last7 = (6L downTo 0L).map { offset ->
            val d = today.minusDays(offset)
            val dStart = d.atStartOfDay(zone).toInstant().toEpochMilli()
            val dEnd = d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val amt = txs.filter { it.type == "expense" && it.date in dStart until dEnd }.sumOf { it.amount }
            DailyBarPoint(d.format(dayFmt), amt)
        }

        val topCat = slices.firstOrNull()
        val availablePct = if (summary.totalBudget > 0.0) {
            ((1f - summary.usedFraction).coerceIn(0f, 1f) * 100f).toInt()
        } else 100

        InsightsUiState(
            currencyCode = settings.currencyCode,
            periodName = active?.name ?: "Monthly",
            totalSpent = totalSpent,
            totalIncome = income,
            expenseCount = expenses.size,
            dailyAverage = summary.dailyAverage,
            availablePercent = availablePct,
            minExpense = expenses.minByOrNull { it.amount },
            maxExpense = expenses.maxByOrNull { it.amount },
            categorySlices = slices,
            last7Days = last7,
            topCategoryName = topCat?.category,
            monthlyTrimSavings = (topCat?.amount ?: 0.0) * 0.15,
            totalGroupSpendAllGroups = groupExpenses.filter { !it.isSettlement }.sumOf { it.amountPrimary }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())
}
