package com.expensu.app.ui.insights

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.repository.AccountRepository
import com.expensu.app.data.repository.BudgetRepository
import com.expensu.app.data.repository.DebtLoanRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.SplitGroupRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.data.repository.WealthRepository
import com.expensu.app.ui.components.CategorySlice
import com.expensu.app.ui.components.DailyBarPoint
import com.expensu.app.ui.theme.ExpensuChartColors
import com.expensu.app.util.BudgetPeriodCalc
import com.expensu.app.util.InsightBrief
import com.expensu.app.util.InsightEngine
import com.expensu.app.util.NetWorthCalc
import com.expensu.app.util.PdfReportData
import com.expensu.app.util.PdfReportExporter
import com.expensu.app.util.RefundCalc
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

enum class ReportGroupBy(val label: String) {
    CATEGORY("Category"),
    ACCOUNT("Account"),
    TAG("Tag"),
    PLACE("Place"),
    PERSON("Person")
}

data class InsightsUiState(
    val currencyCode: String = "INR",
    val periodName: String = "Current Period",
    val totalSpent: Double = 0.0,
    val previousPeriodSpent: Double = 0.0,
    val periodDeltaPct: Double? = null,
    val totalIncome: Double = 0.0,
    val expenseCount: Int = 0,
    val dailyAverage: Double = 0.0,
    val availablePercent: Int = 100,
    val minExpense: TransactionEntity? = null,
    val maxExpense: TransactionEntity? = null,
    val categorySlices: List<CategorySlice> = emptyList(),
    val groupedSlices: List<CategorySlice> = emptyList(),
    val groupBy: ReportGroupBy = ReportGroupBy.CATEGORY,
    val searchQuery: String = "",
    val searchMatches: List<TransactionEntity> = emptyList(),
    val last7Days: List<DailyBarPoint> = emptyList(),
    val topCategoryName: String? = null,
    val monthlyTrimSavings: Double = 0.0,
    val totalGroupSpendAllGroups: Double = 0.0,
    val briefs: List<InsightBrief> = emptyList()
)

@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val transactionRepo: TransactionRepository,
    private val budgetRepo: BudgetRepository,
    private val groupRepo: SplitGroupRepository,
    private val accountRepo: AccountRepository,
    private val wealthRepo: WealthRepository,
    private val loanRepo: DebtLoanRepository,
    private val settingsRepo: SettingsRepository
) : ViewModel() {

    private val _groupBy = MutableStateFlow(ReportGroupBy.CATEGORY)
    private val _searchQuery = MutableStateFlow("")
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    fun setGroupBy(mode: ReportGroupBy) {
        _groupBy.value = mode
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun dismissMessage() {
        _message.value = null
    }

    private val baseData = combine(
        transactionRepo.observeAll(),
        budgetRepo.observeActive(),
        groupRepo.observeAllExpenses(),
        accountRepo.observeAll(),
        settingsRepo.settingsFlow
    ) { txs, active, groupExpenses, accounts, settings ->
        BaseInputs(txs, active, groupExpenses, accounts, settings)
    }

    val uiState: StateFlow<InsightsUiState> = combine(
        baseData,
        _groupBy,
        _searchQuery
    ) { base, groupBy, query ->
        val txs = base.txs
        val active = base.active
        val groupExpenses = base.groupExpenses
        val accountMap = base.accounts.associateBy { it.id }
        val settings = base.settings

        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val (pStart, pEnd) = if (active != null) {
            active.startDate to active.endDate
        } else {
            BudgetPeriodCalc.boundsFor(BudgetPeriodCalc.MONTHLY, now, zone)
        }
        val periodLen = (pEnd - pStart).coerceAtLeast(86_400_000L)
        val prevStart = pStart - periodLen

        val inPeriod = txs.filter { it.date in pStart until pEnd }
        val expenses = inPeriod.filter { it.type == "expense" }
        val prevExpenses = txs.filter { it.type == "expense" && it.date in prevStart until pStart }
        val income = inPeriod.filter { it.type == "income" && it.refundOfTransactionId == null }.sumOf { it.amount }
        val totalSpent = expenses.sumOf { RefundCalc.netSpend(it) }
        val prevSpent = prevExpenses.sumOf { RefundCalc.netSpend(it) }
        val deltaPct = if (prevSpent > 0.0) ((totalSpent - prevSpent) / prevSpent) * 100.0 else null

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

        val categorySlices = expenses.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { RefundCalc.netSpend(it) } }
            .entries
            .sortedByDescending { it.value }
            .mapIndexed { idx, (cat, amt) ->
                CategorySlice(cat, amt, ExpensuChartColors[idx % ExpensuChartColors.size])
            }

        val groupedMap: Map<String, Double> = when (groupBy) {
            ReportGroupBy.CATEGORY -> expenses.groupBy { it.category }.mapValues { (_, l) -> l.sumOf { RefundCalc.netSpend(it) } }
            ReportGroupBy.ACCOUNT -> expenses.groupBy { accountMap[it.accountId]?.name ?: it.paymentMethod }.mapValues { (_, l) -> l.sumOf { RefundCalc.netSpend(it) } }
            ReportGroupBy.TAG -> {
                val acc = mutableMapOf<String, Double>()
                expenses.forEach { tx ->
                    val tags = tx.tagList().ifEmpty { listOf("Untagged") }
                    tags.forEach { tag -> acc[tag] = (acc[tag] ?: 0.0) + RefundCalc.netSpend(tx) }
                }
                acc
            }
            ReportGroupBy.PLACE -> expenses.groupBy { it.place.ifBlank { "No place" } }.mapValues { (_, l) -> l.sumOf { RefundCalc.netSpend(it) } }
            ReportGroupBy.PERSON -> expenses.groupBy { it.personName.ifBlank { "Personal" } }.mapValues { (_, l) -> l.sumOf { RefundCalc.netSpend(it) } }
        }
        val groupedSlices = groupedMap.entries
            .sortedByDescending { it.value }
            .mapIndexed { idx, (label, amt) ->
                CategorySlice(label, amt, ExpensuChartColors[idx % ExpensuChartColors.size])
            }

        val q = query.trim().lowercase(Locale.US)
        val matches = if (q.isEmpty()) emptyList() else txs.filter { tx ->
            tx.note.lowercase(Locale.US).contains(q) ||
                tx.category.lowercase(Locale.US).contains(q) ||
                tx.subCategory.lowercase(Locale.US).contains(q) ||
                tx.place.lowercase(Locale.US).contains(q) ||
                tx.personName.lowercase(Locale.US).contains(q) ||
                tx.assetName.lowercase(Locale.US).contains(q) ||
                tx.tagsCsv.lowercase(Locale.US).contains(q) ||
                tx.amount.toString().contains(q)
        }.take(25)

        val today = LocalDate.now(zone)
        val dayFmt = DateTimeFormatter.ofPattern("EEE", Locale.US)
        val last7 = (6L downTo 0L).map { offset ->
            val d = today.minusDays(offset)
            val dStart = d.atStartOfDay(zone).toInstant().toEpochMilli()
            val dEnd = d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val amt = txs.filter { it.type == "expense" && it.date in dStart until dEnd }.sumOf { RefundCalc.netSpend(it) }
            DailyBarPoint(d.format(dayFmt), amt)
        }

        val topCat = categorySlices.firstOrNull()
        val availablePct = if (summary.totalBudget > 0.0) {
            ((1f - summary.usedFraction).coerceIn(0f, 1f) * 100f).toInt()
        } else 100

        val briefs = InsightEngine.build(
            totalSpent = totalSpent,
            prevSpent = prevSpent,
            totalIncome = income,
            totalBudget = summary.totalBudget,
            dailyAverage = summary.dailyAverage,
            dailySafeToSpend = summary.dailySafeToSpend,
            topCategory = topCat?.let { it.category to it.amount },
            expenseCount = expenses.size,
            currencyCode = settings.currencyCode
        )

        InsightsUiState(
            currencyCode = settings.currencyCode,
            periodName = active?.name ?: "Monthly",
            totalSpent = totalSpent,
            previousPeriodSpent = prevSpent,
            periodDeltaPct = deltaPct,
            totalIncome = income,
            expenseCount = expenses.size,
            dailyAverage = summary.dailyAverage,
            availablePercent = availablePct,
            minExpense = expenses.minByOrNull { it.amount },
            maxExpense = expenses.maxByOrNull { it.amount },
            categorySlices = categorySlices,
            groupedSlices = groupedSlices,
            groupBy = groupBy,
            searchQuery = query,
            searchMatches = matches,
            last7Days = last7,
            topCategoryName = topCat?.category,
            monthlyTrimSavings = (topCat?.amount ?: 0.0) * 0.15,
            totalGroupSpendAllGroups = groupExpenses.filter { !it.isSettlement }.sumOf { it.amountPrimary },
            briefs = briefs
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())

    fun exportPdfReport(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val state = uiState.value
                val txs = transactionRepo.observeAll().first()
                val accounts = accountRepo.observeAll().first()
                val investments = wealthRepo.observeInvestments().first()
                val loans = loanRepo.observeAllLoans().first()
                val nw = NetWorthCalc.compute(accounts, txs, investments, loans)
                val ok = PdfReportExporter.writePdf(
                    context = context,
                    uri = uri,
                    data = PdfReportData(
                        title = "Expensu Financial Report",
                        periodLabel = state.periodName,
                        currencyCode = state.currencyCode,
                        totalIncome = state.totalIncome,
                        totalExpense = state.totalSpent,
                        netWorth = nw,
                        categoryTotals = state.categorySlices.map { it.category to it.amount },
                        transactions = txs
                    )
                )
                if (!ok) error("Could not write PDF")
            }.onSuccess {
                _message.value = "PDF financial report exported"
            }.onFailure { err ->
                _message.value = "PDF export failed: ${err.message}"
            }
        }
    }

    private data class BaseInputs(
        val txs: List<TransactionEntity>,
        val active: com.expensu.app.data.local.entity.BudgetPeriodEntity?,
        val groupExpenses: List<com.expensu.app.data.local.entity.GroupExpenseEntity>,
        val accounts: List<com.expensu.app.data.local.entity.AccountEntity>,
        val settings: com.expensu.app.data.repository.AppSettings
    )
}
