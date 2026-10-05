package com.expensu.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.dao.CategoryDao
import com.expensu.app.data.local.dao.TransactionDao
import com.expensu.app.ui.reports.ReportsViewModel
import com.expensu.app.util.CsvExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

/**
 * Builds CSV payloads for the Settings export buttons.
 * The actual SAF createDocument/openDocument launchers live in SettingsScreen;
 * this VM only prepares the text (or reports status messages).
 */
@HiltViewModel
class ExportViewModel @Inject constructor(
    private val txDao: TransactionDao,
    private val categoryDao: CategoryDao
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() { _message.value = null }

    /** Calls [onReady] with CSV for [month] (or all when null). */
    fun prepareCsv(month: YearMonth?, onReady: (filename: String, csv: String) -> Unit) {
        viewModelScope.launch {
            try {
                val txs = if (month == null) {
                    txDao.getAllOnce()
                } else {
                    val (from, to) = ReportsViewModel.monthBounds(month)
                    txDao.getInRange(from, to)
                }
                val cats = categoryDao.observeAll().first().associateBy { it.id }
                val csv = CsvExporter.transactionsToCsv(txs, cats)
                val name = if (month == null) "expensu-all.csv"
                else "expensu-${month.year}-${month.monthValue.toString().padStart(2, '0')}.csv"
                onReady(name, csv)
            } catch (e: Exception) {
                _message.value = e.message ?: "Export failed"
            }
        }
    }

    fun notify(msg: String) { _message.value = msg }
}
