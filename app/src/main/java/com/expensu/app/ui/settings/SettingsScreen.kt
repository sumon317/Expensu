package com.expensu.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expensu.app.util.BackupHelper
import kotlinx.coroutines.launch
import java.time.YearMonth

private val SUPPORTED_CURRENCIES = listOf("INR", "USD", "EUR", "GBP", "JPY")

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    exportViewModel: ExportViewModel = hiltViewModel()
) {
    val current by viewModel.currencyCode.collectAsState()
    val message by exportViewModel.message.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Pending payloads while the SAF picker is open.
    var pendingCsv by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingBackupName by remember { mutableStateOf("expensu-backup.db") }

    val csvPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null && pendingCsv != null) {
            scope.launch {
                try {
                    BackupHelper.writeText(context, uri, pendingCsv!!.second)
                    exportViewModel.notify("CSV exported")
                } catch (e: Exception) {
                    exportViewModel.notify(e.message ?: "Export failed")
                } finally {
                    pendingCsv = null
                }
            }
        }
    }

    val backupPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    BackupHelper.backupTo(context, uri)
                    exportViewModel.notify("Backup saved")
                } catch (e: Exception) {
                    exportViewModel.notify(e.message ?: "Backup failed")
                }
            }
        }
    }

    val restorePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    BackupHelper.restoreFrom(context, uri)
                    exportViewModel.notify("Restored — restart the app")
                } catch (e: Exception) {
                    exportViewModel.notify(e.message ?: "Restore failed")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (message != null) {
            Text(message!!, style = MaterialTheme.typography.bodyMedium)
        }
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Text("Currency: $current", style = MaterialTheme.typography.bodyLarge)
        SUPPORTED_CURRENCIES.forEach { code ->
            Button(onClick = { viewModel.setCurrency(code) }) {
                Text(code)
            }
        }

        Divider(modifier = Modifier.padding(vertical = 8.dp))

        // ---- P3: Export / Backup ----
        Text("Export / Backup", style = MaterialTheme.typography.titleMedium)
        val thisMonth = YearMonth.now()
        OutlinedButton(onClick = {
            exportViewModel.prepareCsv(thisMonth) { name, csv ->
                pendingCsv = name to csv
                csvPicker.launch(name)
            }
        }) { Text("Export this month (CSV)") }
        OutlinedButton(onClick = {
            exportViewModel.prepareCsv(null) { name, csv ->
                pendingCsv = name to csv
                csvPicker.launch(name)
            }
        }) { Text("Export all (CSV)") }
        OutlinedButton(onClick = {
            pendingBackupName = "expensu-backup.db"
            backupPicker.launch(pendingBackupName)
        }) { Text("Backup database") }
        OutlinedButton(onClick = {
            restorePicker.launch(arrayOf("application/octet-stream", "*/*"))
        }) { Text("Restore database") }
        Text(
            "Restore overwrites local data; restart the app afterwards.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
