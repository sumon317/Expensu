package com.expensu.app.ui.planning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.CategoryBudgetEntity
import com.expensu.app.data.local.entity.SavingsGoalEntity
import com.expensu.app.data.repository.PlanningRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.util.RefundCalc
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class CategoryBudgetProgress(
    val budget: CategoryBudgetEntity,
    val effectiveLimit: Double,
    val spent: Double,
    val remaining: Double,
    val progressFraction: Float,
    val isNearLimit: Boolean,
    val isOverBudget: Boolean
)

data class GoalsBudgetsUiState(
    val currencyCode: String = "INR",
    val categoryBudgets: List<CategoryBudgetProgress> = emptyList(),
    val goals: List<SavingsGoalEntity> = emptyList()
)

@HiltViewModel
class GoalsBudgetsViewModel @Inject constructor(
    private val planningRepo: PlanningRepository,
    txRepo: TransactionRepository,
    settingsRepo: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<GoalsBudgetsUiState> = combine(
        planningRepo.observeCategoryBudgets(),
        planningRepo.observeGoals(),
        txRepo.observeAll(),
        settingsRepo.settingsFlow
    ) { budgets, goals, txs, settings ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        val progressList = budgets.map { b ->
            val startDate = when (b.periodType) {
                "daily" -> today
                "weekly" -> today.with(DayOfWeek.MONDAY)
                "yearly" -> today.withDayOfYear(1)
                else -> today.withDayOfMonth(1)
            }
            val startMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
            val spent = txs
                .filter { it.type == "expense" && it.category.equals(b.category, ignoreCase = true) && it.date >= startMillis }
                .sumOf { RefundCalc.netSpend(it) }
            val effective = (b.limitAmount + if (b.rolloverEnabled) b.rolloverCarry else 0.0).coerceAtLeast(1.0)
            val pct = (spent / effective) * 100.0
            CategoryBudgetProgress(
                budget = b,
                effectiveLimit = effective,
                spent = spent,
                remaining = effective - spent,
                progressFraction = (spent / effective).toFloat().coerceIn(0f, 1f),
                isNearLimit = pct >= b.alertThresholdPct && spent <= effective,
                isOverBudget = spent > effective
            )
        }

        GoalsBudgetsUiState(
            currencyCode = settings.currencyCode,
            categoryBudgets = progressList,
            goals = goals
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GoalsBudgetsUiState())

    fun saveCategoryBudget(budget: CategoryBudgetEntity) {
        viewModelScope.launch { planningRepo.upsertCategoryBudget(budget) }
    }

    fun deleteCategoryBudget(id: Long) {
        viewModelScope.launch { planningRepo.deleteCategoryBudget(id) }
    }

    fun saveGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch { planningRepo.upsertGoal(goal) }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch { planningRepo.deleteGoal(id) }
    }

    fun contributeToGoal(goalId: Long, amount: Double) {
        viewModelScope.launch { planningRepo.contributeToGoal(goalId, amount) }
    }
}
