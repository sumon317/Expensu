package com.expensu.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.seed.DemoDataSeeder
import com.expensu.app.data.repository.AppSettings
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.ui.theme.AppThemePalette
import com.expensu.app.ui.theme.ThemeMode
import com.expensu.app.util.BackupHelper
import com.expensu.app.util.CsvExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val transactionRepo: TransactionRepository,
    private val backupHelper: BackupHelper,
    private val demoSeeder: DemoDataSeeder
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    fun dismissMessage() {
        _message.value = null
    }

    fun setPalette(palette: AppThemePalette) {
        viewModelScope.launch { settingsRepo.setThemePalette(palette) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch { settingsRepo.setCurrencyCode(code) }
    }

    fun setUserName(name: String) {
        viewModelScope.launch { settingsRepo.setUserName(name) }
    }

    fun setAutoMirror(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoMirrorGroupShare(enabled) }
    }

    fun exportCsvToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val list = transactionRepo.observeAll().first()
                val csv = CsvExporter.transactionsToCsv(list)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(csv)
                } ?: error("Cannot open output stream")
                list.size
            }.onSuccess { count ->
                _message.value = "Exported $count transactions to CSV"
            }.onFailure { err ->
                _message.value = "Export failed: ${err.message}"
            }
        }
    }

    fun exportJsonBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = backupHelper.exportToJson()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(json)
                } ?: error("Cannot open output stream")
            }.onSuccess {
                _message.value = "Full backup saved cleanly"
            }.onFailure { err ->
                _message.value = "Backup failed: ${err.message}"
            }
        }
    }

    fun importJsonBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read backup file")
                backupHelper.importFromJson(json)
            }.onSuccess { count ->
                _message.value = "Restored $count records from backup"
            }.onFailure { err ->
                _message.value = "Restore failed: ${err.message}"
            }
        }
    }

    fun loadDemoData() {
        viewModelScope.launch {
            demoSeeder.seedAll()
            _message.value = "Sample budget, bills, card & Goa trip loaded"
        }
    }
}
