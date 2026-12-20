package com.expensu.app.ui.wealth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.InsurancePolicyEntity
import com.expensu.app.data.local.entity.InvestmentEntity
import com.expensu.app.data.repository.AccountRepository
import com.expensu.app.data.repository.DebtLoanRepository
import com.expensu.app.data.repository.PlanningRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.data.repository.WealthRepository
import com.expensu.app.util.MarketDataClient
import com.expensu.app.util.MarketDataParsers
import com.expensu.app.util.NetWorthCalc
import com.expensu.app.util.NetWorthSnapshot
import com.expensu.app.util.PortfolioCalc
import com.expensu.app.util.PortfolioSummary
import com.expensu.app.util.RefundCalc
import com.expensu.app.util.RefundSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WealthUiState(
    val currencyCode: String = "INR",
    val netWorth: NetWorthSnapshot = NetWorthSnapshot(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0),
    val portfolio: PortfolioSummary = PortfolioSummary(0.0, 0.0, 0.0, 0.0, emptyList()),
    val investments: List<InvestmentEntity> = emptyList(),
    val policies: List<InsurancePolicyEntity> = emptyList(),
    val totalSumAssured: Double = 0.0,
    val refundSummary: RefundSummary = RefundSummary(0.0, 0.0, 0.0, 0, 0),
    val activeGoalsCount: Int = 0,
    val activeLoansCount: Int = 0
)

@HiltViewModel
class WealthViewModel @Inject constructor(
    private val wealthRepo: WealthRepository,
    accountRepo: AccountRepository,
    txRepo: TransactionRepository,
    debtLoanRepo: DebtLoanRepository,
    planningRepo: PlanningRepository,
    settingsRepo: SettingsRepository
) : ViewModel() {

    private val baseFlow = combine(
        accountRepo.observeAll(),
        txRepo.observeAll(),
        wealthRepo.observeInvestments(),
        debtLoanRepo.observeAllLoans()
    ) { accounts, txs, investments, loans ->
        Quad(accounts, txs, investments, loans)
    }

    val uiState: StateFlow<WealthUiState> = combine(
        baseFlow,
        wealthRepo.observeInsurancePolicies(),
        planningRepo.observeGoals(),
        settingsRepo.settingsFlow
    ) { (accounts, txs, investments, loans), policies, goals, settings ->
        val nw = NetWorthCalc.compute(accounts, txs, investments, loans)
        val portfolio = PortfolioCalc.summarize(investments)
        val refunds = RefundCalc.summarize(txs)
        WealthUiState(
            currencyCode = settings.currencyCode,
            netWorth = nw,
            portfolio = portfolio,
            investments = investments,
            policies = policies,
            totalSumAssured = policies.filter { it.isActive }.sumOf { it.sumAssured },
            refundSummary = refunds,
            activeGoalsCount = goals.count { !it.isCompleted },
            activeLoansCount = loans.count { !it.isClosed }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WealthUiState())

    fun saveInvestment(item: InvestmentEntity) {
        viewModelScope.launch {
            wealthRepo.upsertInvestment(item.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteInvestment(id: Long) {
        viewModelScope.launch { wealthRepo.deleteInvestment(id) }
    }

    fun savePolicy(policy: InsurancePolicyEntity) {
        viewModelScope.launch { wealthRepo.upsertPolicy(policy) }
    }

    fun deletePolicy(id: Long) {
        viewModelScope.launch { wealthRepo.deletePolicy(id) }
    }

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    private val _suggestions = MutableStateFlow<List<com.expensu.app.util.HoldingSuggestion>>(emptyList())
    val suggestions: StateFlow<List<com.expensu.app.util.HoldingSuggestion>> = _suggestions
    private var suggestJob: kotlinx.coroutines.Job? = null
    private var amfiIndex: List<com.expensu.app.util.AmfiNavEntry>? = null

    /** Debounced search across Yahoo (stocks/ETFs) and AMFI (mutual funds) while typing. */
    fun suggestHoldings(query: String) {
        suggestJob?.cancel()
        if (query.trim().length < 2) {
            _suggestions.value = emptyList()
            return
        }
        suggestJob = viewModelScope.launch {
            kotlinx.coroutines.delay(350)
            val client = MarketDataClient()
            val amfi = amfiIndex ?: runCatching { client.fetchAmfiNavs() }
                .getOrElse { emptyList() }
                .also { amfiIndex = it }
            _suggestions.value = runCatching { client.searchHoldings(query, amfi) }
                .getOrElse { emptyList() }
        }
    }

    fun clearSuggestions() {
        suggestJob?.cancel()
        _suggestions.value = emptyList()
    }

    fun dismissMessage() {
        _message.value = null
    }

    /**
     * Refreshes holding prices from free, reliable feeds: AMFI's official NAV file for
     * mutual funds (matched by name) and Yahoo Finance quotes for holdings with a ticker.
     */
    fun refreshPrices() {
        val holdings = uiState.value.investments
        if (holdings.isEmpty()) {
            _message.value = "Add a holding first"
            return
        }
        viewModelScope.launch {
            _refreshing.value = true
            val client = MarketDataClient()
            var amfi: List<com.expensu.app.util.AmfiNavEntry>? = null
            var updated = 0
            var skipped = 0
            holdings.forEach { inv ->
                var dayPnl: Double? = null
                var dayPct: Double? = null
                val price: Double? = when {
                    inv.ticker.isNotBlank() -> client.fetchYahooQuote(inv.ticker)?.let { quote ->
                        if (quote.previousClose != null && inv.units > 0.0) {
                            dayPnl = (quote.price - quote.previousClose) * inv.units
                            dayPct = quote.changePct
                        }
                        quote.price
                    }
                    inv.assetType == "Mutual Fund" -> {
                        val entries = amfi ?: runCatching { client.fetchAmfiNavs() }
                            .getOrElse { emptyList() }
                            .also { amfi = it }
                        MarketDataParsers.bestAmfiMatch(inv.name, entries)?.nav
                    }
                    else -> null
                }
                if (price != null && inv.units > 0.0) {
                    wealthRepo.upsertInvestment(
                        inv.copy(
                            currentValue = price * inv.units,
                            dayPnl = dayPnl,
                            dayChangePct = dayPct,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    updated++
                } else {
                    skipped++
                }
            }
            _refreshing.value = false
            _message.value = "Prices refreshed: $updated updated" +
                if (skipped > 0) " · $skipped skipped (no ticker or match)" else ""
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
