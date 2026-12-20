package com.expensu.app.ui.wealth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.InvestmentEntity
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.WealthRepository
import com.expensu.app.util.MarketDataClient
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InvestmentDetailViewModel @Inject constructor(
    private val wealthRepo: WealthRepository,
    settingsRepo: SettingsRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val investmentId: Long = savedStateHandle.get<Long>("investmentId") ?: 0L

    val investment: StateFlow<InvestmentEntity?> = wealthRepo.observeInvestment(investmentId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val currencyCode: StateFlow<String> = settingsRepo.settingsFlow
        .map { it.currencyCode }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "INR")

    data class ChartRange(val label: String, val range: String, val interval: String)

    val chartRanges: List<ChartRange> = listOf(
        ChartRange("Today", "1d", "5m"),
        ChartRange("1M", "1mo", "1d"),
        ChartRange("3M", "3mo", "1d"),
        ChartRange("6M", "6mo", "1d"),
        ChartRange("1Y", "1y", "1d"),
        ChartRange("5Y", "5y", "1wk")
    )

    private val _selectedRange = MutableStateFlow(chartRanges[4])
    val selectedRange: StateFlow<ChartRange> = _selectedRange

    private val _history = MutableStateFlow<List<Pair<Long, Double>>>(emptyList())
    val history: StateFlow<List<Pair<Long, Double>>> = _history

    private val _loadingHistory = MutableStateFlow(false)
    val loadingHistory: StateFlow<Boolean> = _loadingHistory

    private val historyCache = mutableMapOf<String, List<Pair<Long, Double>>>()
    private var historyJob: kotlinx.coroutines.Job? = null
    private var liveJob: kotlinx.coroutines.Job? = null

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    init {
        viewModelScope.launch {
            val inv = investment.filterNotNull().first()
            if (inv.ticker.isNotBlank()) loadHistory()
        }
    }

    fun selectRange(range: ChartRange) {
        if (_selectedRange.value == range) return
        _selectedRange.value = range
        historyCache[range.label]?.let {
            _history.value = it
        } ?: loadHistory()
    }

    private fun loadHistory() {
        val inv = investment.value ?: return
        if (inv.ticker.isBlank()) return
        val range = _selectedRange.value
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            _loadingHistory.value = true
            val data = runCatching {
                MarketDataClient().fetchYahooHistory(inv.ticker, range.range, range.interval)
            }.getOrElse { emptyList() }
            historyCache[range.label] = data
            if (_selectedRange.value == range) _history.value = data
            _loadingHistory.value = false
        }
    }

    fun refresh() {
        val inv = investment.value ?: return
        viewModelScope.launch {
            _refreshing.value = true
            fetchAndStore(inv, announce = true)
            _refreshing.value = false
        }
    }

    /** Polls the quote while the screen is visible, like a trading app's live ticker. */
    fun startLiveUpdates() {
        if (liveJob != null) return
        liveJob = viewModelScope.launch {
            while (true) {
                val inv = investment.value
                if (inv != null && inv.ticker.isNotBlank()) {
                    runCatching { fetchAndStore(inv, announce = false) }
                    if (_selectedRange.value.label == "Today") loadHistory()
                }
                delay(LIVE_INTERVAL_MS)
            }
        }
    }

    fun stopLiveUpdates() {
        liveJob?.cancel()
        liveJob = null
    }

    private suspend fun fetchAndStore(inv: InvestmentEntity, announce: Boolean) {
        val quote = if (inv.ticker.isNotBlank()) {
            runCatching { MarketDataClient().fetchYahooQuote(inv.ticker) }.getOrNull()
        } else null
        if (quote != null && inv.units > 0.0) {
            wealthRepo.upsertInvestment(
                inv.copy(
                    currentValue = quote.price * inv.units,
                    dayPnl = quote.previousClose?.let { (quote.price - it) * inv.units },
                    dayChangePct = quote.changePct,
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (announce) _message.value = "Price updated"
        } else if (announce) {
            _message.value = if (inv.ticker.isBlank()) "Add a ticker to refresh prices" else "Could not fetch the quote"
        }
    }

    fun save(item: InvestmentEntity) {
        viewModelScope.launch {
            wealthRepo.upsertInvestment(item.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            wealthRepo.deleteInvestment(investmentId)
            onDone()
        }
    }

    fun dismissMessage() {
        _message.value = null
    }

    private companion object {
        const val LIVE_INTERVAL_MS = 20_000L
    }
}
