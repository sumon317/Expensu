package com.expensu.app.ui.refunds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.ui.components.CategoryAvatar
import com.expensu.app.ui.theme.incomeColor
import com.expensu.app.ui.theme.warningColor
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.MoneyParser
import com.expensu.app.util.RefundCalc

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefundCenterScreen(
    onBack: () -> Unit,
    viewModel: RefundCenterViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("pending") }
    var refundingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val items = remember(state.refundableTransactions, filter) {
        when (filter) {
            "pending" -> state.refundableTransactions.filter { RefundCalc.pendingFor(it) > 0.01 }
            "settled" -> state.refundableTransactions.filter { RefundCalc.pendingFor(it) <= 0.01 }
            else -> state.refundableTransactions
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Refund Center", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Pending Reimbursements", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                CurrencyFormatter.format(state.summary.pendingRefund, state.currencyCode),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = warningColor()
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Recovered", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                CurrencyFormatter.format(state.summary.totalRefunded, state.currencyCode),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = incomeColor()
                            )
                        }
                    }
                }
            }

            item(key = "chips") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filter == "pending", onClick = { filter = "pending" }, label = { Text("Pending (${state.summary.pendingCount})") })
                    FilterChip(selected = filter == "settled", onClick = { filter = "settled" }, label = { Text("Settled (${state.summary.settledCount})") })
                    FilterChip(selected = filter == "all", onClick = { filter = "all" }, label = { Text("All") })
                }
            }

            if (items.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Toggle \"Refundable / Reimbursable\" when adding an expense (work travel, shared tickets, returns) to track reimbursements here and keep your net spend accurate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(items, key = { it.id }) { tx ->
                    val pending = RefundCalc.pendingFor(tx)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CategoryAvatar(categoryName = tx.category, size = 38.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(tx.note.ifBlank { tx.category }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Spent ${CurrencyFormatter.format(tx.amount, state.currencyCode)} · Refunded ${CurrencyFormatter.format(tx.refundedAmount, state.currencyCode)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (pending > 0.01) {
                                AssistChip(
                                    onClick = { refundingTx = tx },
                                    label = { Text("Refund ${CurrencyFormatter.format(pending, state.currencyCode)}") }
                                )
                            } else {
                                Text("Settled", style = MaterialTheme.typography.labelMedium, color = incomeColor(), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    refundingTx?.let { tx ->
        val pending = RefundCalc.pendingFor(tx)
        var amtInput by remember(tx.id) { mutableStateOf(pending.toString()) }
        var noteInput by remember(tx.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { refundingTx = null },
            title = { Text("Log Refund Received") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Matches against \"${tx.note.ifBlank { tx.category }}\" and logs an incoming refund transaction.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = amtInput,
                        onValueChange = { amtInput = it },
                        label = { Text("Refund amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Note (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = MoneyParser.parse(amtInput) ?: 0.0
                    if (amt > 0.0) viewModel.logRefund(tx.id, amt, noteInput)
                    refundingTx = null
                }) { Text("Match Refund") }
            },
            dismissButton = {
                TextButton(onClick = { refundingTx = null }) { Text("Cancel") }
            }
        )
    }
}
