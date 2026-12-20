package com.expensu.app.ui.refunds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.util.RefundCalc
import com.expensu.app.util.RefundSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RefundCenterUiState(
    val currencyCode: String = "INR",
    val summary: RefundSummary = RefundSummary(0.0, 0.0, 0.0, 0, 0),
    val refundableTransactions: List<TransactionEntity> = emptyList()
)

@HiltViewModel
class RefundCenterViewModel @Inject constructor(
    private val txRepo: TransactionRepository,
    settingsRepo: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<RefundCenterUiState> = combine(
        txRepo.observeRefundable(),
        settingsRepo.settingsFlow
    ) { list, settings ->
        RefundCenterUiState(
            currencyCode = settings.currencyCode,
            summary = RefundCalc.summarize(list),
            refundableTransactions = list
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RefundCenterUiState())

    fun logRefund(originalTxId: Long, amount: Double, note: String) {
        viewModelScope.launch {
            txRepo.recordRefund(originalTxId, amount, note)
        }
    }
}
