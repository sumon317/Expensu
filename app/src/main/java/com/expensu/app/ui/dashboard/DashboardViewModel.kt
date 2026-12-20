package com.expensu.app.ui.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.BudgetPeriodEntity
import com.expensu.app.data.local.entity.SavingsGoalEntity
import com.expensu.app.data.local.entity.RecurringBillEntity
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.repository.BudgetRepository
import com.expensu.app.data.repository.PlanningRepository
import com.expensu.app.data.repository.RecurringRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.SplitGroupRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.util.BudgetPeriodCalc
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.GroupSettlementCalc
import com.expensu.app.widget.WidgetRenderer
import com.expensu.app.widget.WidgetSnapshot
import com.expensu.app.widget.WidgetSnapshotStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

enum class TxFilter(val label: String) {
    ALL("All"),
    EXPENSES("Expenses"),
    INCOME("Income"),
    GROUP_SHARES("Group Shares")
}

data class UpcomingBillBanner(
    val bill: RecurringBillEntity,
    val dueMillis: Long,
    val daysLeft: Int
)

data class DashboardUiState(
    val currencyCode: String = "INR",
    val activePeriod: BudgetPeriodEntity? = null,
    val allPeriods: List<BudgetPeriodEntity> = emptyList(),
    val periodSummary: BudgetPeriodCalc.PeriodSummary = BudgetPeriodCalc.summarizePeriod(
        budgetAmount = 0.0,
        startMillis = 0L,
        endMillis = 86_400_000L,
        spentInPeriod = 0.0,
        incomeInPeriod = 0.0,
        spentToday = 0.0
    ),
    val transactions: List<TransactionEntity> = emptyList(),
    val filter: TxFilter = TxFilter.ALL,
    val searchQuery: String = "",
    val upcomingBill: UpcomingBillBanner? = null,
    val primaryGoal: SavingsGoalEntity? = null,
    val netGroupBalance: Double = 0.0,
    val activeGroupCount: Int = 0
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val transactionRepo: TransactionRepository,
    private val budgetRepo: BudgetRepository,
    private val recurringRepo: RecurringRepository,
    private val groupRepo: SplitGroupRepository,
    private val planningRepo: PlanningRepository,
    settingsRepo: SettingsRepository,
    @param:ApplicationContext private val appContext: Context
) : ViewModel() {

    private val filterFlow = MutableStateFlow(TxFilter.ALL)
    private val searchFlow = MutableStateFlow("")

    init {
        viewModelScope.launch {
            budgetRepo.ensureCurrentPeriod()
            recurringRepo.processAutoPostDue()
        }
    }

    private val basePersonalFlow = combine(
        transactionRepo.observeAll(),
        budgetRepo.observeActive(),
        budgetRepo.observeAll(),
        recurringRepo.observeAll(),
        settingsRepo.settingsFlow
    ) { txs, active, allPeriods, bills, settings ->
        PersonalBundle(txs, active, allPeriods, bills, settings.currencyCode, settings.txSortOrder)
    }

    private val groupMetaFlow = combine(
        groupRepo.observeAllGroups(),
        groupRepo.observeAllMembers(),
        groupRepo.observeAllExpenses(),
        groupRepo.observeAllSplits()
    ) { groups, members, expenses, splits ->
        val activeGroups = groups.filter { !it.isArchived }
        var netMe = 0.0
        val splitsByExp = splits.groupBy { it.expenseId }
        val membersByGroup = members.groupBy { it.groupId }
        val expensesByGroup = expenses.groupBy { it.groupId }

        activeGroups.forEach { g ->
            val gMembers = membersByGroup[g.id].orEmpty()
            val me = gMembers.firstOrNull { it.isMe } ?: return@forEach
            val gExpenses = expensesByGroup[g.id].orEmpty().map { e ->
                GroupSettlementCalc.ExpenseInput(
                    paidByMemberId = e.paidByMemberId,
                    amountPrimary = e.amountPrimary,
                    isSettlement = e.isSettlement,
                    splits = splitsByExp[e.id].orEmpty().map { s ->
                        GroupSettlementCalc.SplitShare(s.memberId, s.shareAmount)
                    }
                )
            }
            val balances = GroupSettlementCalc.calculateBalances(
                gMembers.map { it.id to it.name },
                gExpenses
            )
            netMe += balances.firstOrNull { it.memberId == me.id }?.netBalance ?: 0.0
        }
        activeGroups.size to netMe
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        basePersonalFlow,
        groupMetaFlow,
        filterFlow,
        searchFlow,
        planningRepo.observeGoals()
    ) { personal, (groupCount, netGroup), filter, query, goals ->
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val tomorrowStart = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val active = personal.activePeriod
        val (pStart, pEnd) = if (active != null) {
            active.startDate to active.endDate
        } else {
            BudgetPeriodCalc.boundsFor(BudgetPeriodCalc.MONTHLY, now, zone)
        }

        val inPeriod = personal.txs.filter { it.date in pStart until pEnd }
        val spentInPeriod = inPeriod.filter { it.type == "expense" }.sumOf { it.amount }
        val incomeInPeriod = inPeriod.filter { it.type == "income" && it.refundOfTransactionId == null }.sumOf { it.amount }
        val spentToday = personal.txs
            .filter { it.type == "expense" && it.date in todayStart until tomorrowStart }
            .sumOf { it.amount }

        val summary = BudgetPeriodCalc.summarizePeriod(
            budgetAmount = active?.budgetAmount ?: 0.0,
            startMillis = pStart,
            endMillis = pEnd,
            spentInPeriod = spentInPeriod,
            incomeInPeriod = incomeInPeriod,
            spentToday = spentToday,
            nowMillis = now,
            zone = zone
        )

        val upcoming = personal.bills
            .filter { it.isActive }
            .map { bill ->
                val due = if (bill.kind == "credit_card" && bill.dueDay != null) {
                    BudgetPeriodCalc.nextCreditCardDueMillis(bill.dueDay, now, zone)
                } else {
                    BudgetPeriodCalc.nextDueFrom(bill.anchorDate, bill.lastRunDate, bill.frequency, zone)
                }
                val days = ChronoUnit.DAYS.between(
                    today,
                    Instant.ofEpochMilli(due).atZone(zone).toLocalDate()
                ).toInt()
                UpcomingBillBanner(bill, due, days)
            }
            .filter { it.daysLeft >= 0 }
            .minByOrNull { it.dueMillis }

        val filtered = personal.txs.filter { tx ->
            val typeOk = when (filter) {
                TxFilter.ALL -> true
                TxFilter.EXPENSES -> tx.type == "expense"
                TxFilter.INCOME -> tx.type == "income"
                TxFilter.GROUP_SHARES -> tx.linkedGroupExpenseId != null
            }
            val q = query.trim().lowercase()
            val queryOk = q.isEmpty() ||
                tx.note.lowercase().contains(q) ||
                tx.category.lowercase().contains(q) ||
                tx.place.lowercase().contains(q)
            typeOk && queryOk
        }

        val sorted = when (personal.sortOrder) {
            "date_asc" -> filtered.sortedBy { it.date }
            "amount_desc" -> filtered.sortedByDescending { it.amount }
            "amount_asc" -> filtered.sortedBy { it.amount }
            else -> filtered.sortedByDescending { it.date }
        }

        DashboardUiState(
            currencyCode = personal.currencyCode,
            activePeriod = active,
            allPeriods = personal.allPeriods,
            periodSummary = summary,
            transactions = sorted,
            filter = filter,
            searchQuery = query,
            upcomingBill = upcoming,
            netGroupBalance = netGroup,
            activeGroupCount = groupCount,
            primaryGoal = goals.firstOrNull { !it.isCompleted }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    init {
        viewModelScope.launch {
            uiState.collect { s ->
                val snapshot = WidgetSnapshot(
                    currencyCode = s.currencyCode,
                    todaySpent = s.periodSummary.spentToday,
                    periodSpent = s.periodSummary.totalSpent,
                    remainingBudget = s.periodSummary.remainingBudget,
                    totalBudget = s.periodSummary.totalBudget,
                    periodName = s.activePeriod?.name ?: "Monthly Budget",
                    netGroupBalance = s.netGroupBalance,
                    activeGroupCount = s.activeGroupCount,
                    recentTransactions = s.transactions.take(3).map { tx ->
                        val sign = if (tx.type == "expense") "-" else "+"
                        "${tx.note.ifBlank { tx.category }} · $sign${CurrencyFormatter.format(tx.amount, s.currencyCode)}"
                    },
                    nextBill = s.upcomingBill?.let { b ->
                        "${b.bill.title} · ${if (b.daysLeft <= 0) "due" else "in ${b.daysLeft}d"} · ${CurrencyFormatter.format(b.bill.amount, s.currencyCode)}"
                    } ?: "",
                    goalName = s.primaryGoal?.name ?: "",
                    goalSaved = s.primaryGoal?.savedAmount ?: 0.0,
                    goalTarget = s.primaryGoal?.targetAmount ?: 0.0
                )
                if (WidgetSnapshotStore.save(appContext, snapshot)) {
                    WidgetRenderer.updateAll(appContext)
                }
            }
        }
    }

    fun setFilter(filter: TxFilter) {
        filterFlow.value = filter
    }

    fun setSearchQuery(query: String) {
        searchFlow.value = query
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            transactionRepo.deleteById(id)
        }
    }

    fun updateBudgetPeriod(
        periodType: String,
        amount: Double,
        name: String?,
        carryRollover: Boolean
    ) {
        viewModelScope.launch {
            val rollover = if (carryRollover) {
                uiState.value.periodSummary.remainingBudget.coerceAtLeast(0.0)
            } else 0.0
            budgetRepo.startPeriod(
                periodType = periodType,
                budgetAmount = amount,
                customName = name,
                rolloverAmount = rollover
            )
        }
    }

    private data class PersonalBundle(
        val txs: List<TransactionEntity>,
        val activePeriod: BudgetPeriodEntity?,
        val allPeriods: List<BudgetPeriodEntity>,
        val bills: List<RecurringBillEntity>,
        val currencyCode: String,
        val sortOrder: String = "date_desc"
    )
}
