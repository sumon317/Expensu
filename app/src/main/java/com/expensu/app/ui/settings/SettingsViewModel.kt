package com.expensu.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.AccountEntity
import com.expensu.app.data.local.entity.ProfileEntity
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.local.seed.DemoDataSeeder
import com.expensu.app.data.repository.AccountRepository
import com.expensu.app.data.repository.AppSettings
import com.expensu.app.data.repository.PlanningRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.ui.theme.AppThemePalette
import com.expensu.app.ui.theme.ThemeMode
import com.expensu.app.util.AccountBalanceCalc
import com.expensu.app.util.BackupHelper
import com.expensu.app.util.CsvExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountRow(
    val account: AccountEntity,
    val balance: Double
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val transactionRepo: TransactionRepository,
    private val accountRepo: AccountRepository,
    private val planningRepo: PlanningRepository,
    private val backupHelper: BackupHelper,
    private val demoSeeder: DemoDataSeeder
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val profiles: StateFlow<List<ProfileEntity>> = planningRepo.observeProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val accounts: StateFlow<List<AccountRow>> =
        combine(accountRepo.observeAll(), transactionRepo.observeAll()) { accounts, txs ->
            val balances = AccountBalanceCalc.balances(accounts, txs)
            accounts.map { AccountRow(it, balances[it.id] ?: it.openingBalance) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    init {
        viewModelScope.launch {
            planningRepo.ensureDefaultProfile()
        }
    }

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

    fun setDailyReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDailyReminderEnabled(enabled) }
    }

    fun setDailyReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch { settingsRepo.setDailyReminderTime(hour, minute) }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setBiometricLockEnabled(enabled)
            _message.value = if (enabled) "Biometric app lock enabled" else "Biometric app lock disabled"
        }
    }

    fun setSortOrder(order: String) {
        viewModelScope.launch { settingsRepo.setTxSortOrder(order) }
    }

    fun selectProfile(profile: ProfileEntity) {
        viewModelScope.launch {
            settingsRepo.setActiveProfileId(profile.id)
            settingsRepo.setCurrencyCode(profile.currencyCode)
            _message.value = "Switched to ${profile.emoji} ${profile.name} (${profile.currencyCode})"
        }
    }

    fun addProfile(name: String, emoji: String, currencyCode: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = planningRepo.upsertProfile(
                ProfileEntity(
                    name = clean,
                    emoji = emoji.ifBlank { "💼" },
                    currencyCode = currencyCode,
                    isDefault = false
                )
            )
            settingsRepo.setActiveProfileId(id)
            settingsRepo.setCurrencyCode(currencyCode)
            _message.value = "Created book \"$clean\""
        }
    }

    fun deleteProfile(id: Long) {
        viewModelScope.launch {
            planningRepo.deleteProfile(id)
            if (settings.value.activeProfileId == id) {
                settingsRepo.setActiveProfileId(1L)
            }
            _message.value = "Profile removed"
        }
    }

    fun saveAccount(existing: AccountEntity?, name: String, type: String, openingBalance: Double) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            _message.value = "Give the account a name"
            return
        }
        viewModelScope.launch {
            val colorIndex = existing?.colorIndex ?: (accounts.value.size % 6)
            accountRepo.upsert(
                AccountEntity(
                    id = existing?.id ?: 0L,
                    name = clean,
                    type = type,
                    openingBalance = openingBalance,
                    colorIndex = colorIndex,
                    isArchived = existing?.isArchived ?: false,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                )
            )
            _message.value = if (existing == null) "Account added" else "Account updated"
        }
    }

    fun deleteAccount(id: Long) {
        viewModelScope.launch {
            transactionRepo.clearAccountLink(id)
            accountRepo.deleteById(id)
            _message.value = "Account removed"
        }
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

    fun importCsvFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val csv = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read CSV file")
                val rows = CsvExporter.parseCsvImport(csv)
                val profileId = settings.value.activeProfileId
                rows.forEach { row ->
                    transactionRepo.upsert(
                        TransactionEntity(
                            type = "expense",
                            amount = row.amount,
                            date = row.dateMillis,
                            category = row.category,
                            note = row.title,
                            paymentMethod = "Bank",
                            profileId = profileId
                        )
                    )
                }
                rows.size
            }.onSuccess { count ->
                _message.value = "Imported $count transactions from CSV"
            }.onFailure { err ->
                _message.value = "CSV import failed: ${err.message}"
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
                settingsRepo.clearDemoIds()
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
            _message.value = "Sample budget, accounts, bills, trip & receipts loaded"
        }
    }

    fun removeDemoData() {
        viewModelScope.launch {
            val removed = demoSeeder.removeDemoData()
            _message.value = if (removed) "Sample data removed" else "No sample data to remove"
        }
    }
}
