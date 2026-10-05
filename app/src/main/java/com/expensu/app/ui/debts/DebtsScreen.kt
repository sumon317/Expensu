package com.expensu.app.ui.debts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expensu.app.data.repository.DebtWithPayments
import com.expensu.app.ui.debts.DebtsViewModel.Companion.formatDate
import com.expensu.app.util.DebtCalc

@Composable
fun DebtsScreen(viewModel: DebtsViewModel = hiltViewModel()) {
    val debts by viewModel.debts.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val error by viewModel.error.collectAsState()
    val snack = remember { SnackbarHostState() }

    var showDebtDialog by mutableStateOf(false)
    var editingForm by mutableStateOf<DebtFormState?>(null)
    var payTarget by mutableStateOf<DebtWithPayments?>(null)

    LaunchedEffect(error) {
        if (error != null) {
            snack.showSnackbar(error!!)
            viewModel.clearError()
        }
    }

    val visible = remember(debts, filter) { viewModel.filtered(debts, filter) }

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editingForm = DebtFormState()
                showDebtDialog = true
            }) { Icon(Icons.Filled.Add, contentDescription = "Add debt") }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Debts", style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DebtFilter.values().forEach { f ->
                    AssistChip(
                        onClick = { viewModel.setFilter(f) },
                        label = { Text(f.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            if (visible.isEmpty()) {
                Text("No debts here yet.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visible, key = { it.debt.id }) { item ->
                        DebtCard(
                            item = item,
                            onPay = { payTarget = item },
                            onEdit = {
                                val d = item.debt
                                editingForm = DebtFormState(
                                    id = d.id,
                                    personName = d.name,
                                    type = DebtCalc.normalizeType(d.type),
                                    principal = d.principal.toString(),
                                    hasInterest = DebtCalc.hasInterest(d),
                                    ratePercent = DebtCalc.ratePercent(d).toString(),
                                    rateMode = DebtCalc.rateMode(d),
                                    dueDateText = if (d.dueDate != null) formatDate(d.dueDate) else "",
                                    note = d.note
                                )
                                showDebtDialog = true
                            },
                            onDelete = { viewModel.deleteDebt(item.debt) },
                            onToggleSettled = {
                                viewModel.setSettled(item.debt.id, !item.debt.isSettled)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showDebtDialog && editingForm != null) {
        DebtDialog(
            form = editingForm!!,
            onDismiss = { showDebtDialog = false },
            onSave = { form ->
                viewModel.saveDebt(form) { showDebtDialog = false }
            }
        )
    }

    payTarget?.let { target ->
        PaymentDialog(
            personName = target.debt.name,
            remaining = target.remaining(),
            onDismiss = { payTarget = null },
            onSave = { amount, note ->
                viewModel.addPayment(target.debt.id, amount, note) { payTarget = null }
            }
        )
    }
}

@Composable
private fun DebtCard(
    item: DebtWithPayments,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleSettled: () -> Unit
) {
    val d = item.debt
    val now = System.currentTimeMillis()
    val interest = DebtCalc.interest(d, now)
    val remaining = item.remaining(now)
    val settled = item.isSettled(now)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(d.name, style = MaterialTheme.typography.titleMedium)
                AssistChip(
                    onClick = {},
                    label = { Text(if (d.type == "lent") "Lent" else "Borrowed") }
                )
            }
            Text("Principal: ${d.principal}   Interest: $interest")
            Text("Paid: ${item.paid}   Remaining owed: $remaining")
            Text("Due: ${formatDate(d.dueDate)}", style = MaterialTheme.typography.bodySmall)
            if (d.note.isNotBlank()) Text(d.note, style = MaterialTheme.typography.bodySmall)
            if (settled) {
                AssistChip(onClick = {}, label = { Text("Settled") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPay, enabled = !settled) { Text("Pay") }
                OutlinedButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit")
                    Text("Edit")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete")
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onToggleSettled) {
                    Text(if (settled) "Reopen" else "Settle")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtDialog(form: DebtFormState, onDismiss: () -> Unit, onSave: (DebtFormState) -> Unit) {
    var state by remember(form) { mutableStateOf(form) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (state.id == 0L) "Add debt" else "Edit debt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.personName, onValueChange = { state = state.copy(personName = it) },
                    label = { Text("Person name") }, singleLine = true
                )
                TypeDropdown(
                    selected = state.type,
                    onSelect = { state = state.copy(type = it) }
                )
                OutlinedTextField(
                    value = state.principal, onValueChange = { state = state.copy(principal = it) },
                    label = { Text("Principal") }, singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = state.hasInterest,
                        onCheckedChange = { state = state.copy(hasInterest = it) }
                    )
                    Text("Has interest")
                }
                if (state.hasInterest) {
                    OutlinedTextField(
                        value = state.ratePercent,
                        onValueChange = { state = state.copy(ratePercent = it) },
                        label = { Text("Rate %") }, singleLine = true
                    )
                    RateModeDropdown(
                        selected = state.rateMode,
                        onSelect = { state = state.copy(rateMode = it) }
                    )
                }
                OutlinedTextField(
                    value = state.dueDateText,
                    onValueChange = { state = state.copy(dueDateText = it) },
                    label = { Text("Due date (yyyy-MM-dd, optional)") }, singleLine = true
                )
                OutlinedTextField(
                    value = state.note, onValueChange = { state = state.copy(note = it) },
                    label = { Text("Note") }
                )
            }
        },
        confirmButton = { Button(onClick = { onSave(state) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf("lent" to "Lent (receivable)", "borrowed" to "Borrowed (payable)")
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = options.firstOrNull { it.first == selected }?.second ?: selected,
            onValueChange = {}, readOnly = true,
            label = { Text("Type") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor()
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = { onSelect(value); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RateModeDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(
        DebtCalc.RATE_MODE_ONE_TIME to "One-time",
        DebtCalc.RATE_MODE_PER_MONTH to "Per-month simple"
    )
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = options.firstOrNull { it.first == selected }?.second ?: selected,
            onValueChange = {}, readOnly = true,
            label = { Text("Rate mode") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor()
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = { onSelect(value); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun PaymentDialog(
    personName: String,
    remaining: Double,
    onDismiss: () -> Unit,
    onSave: (amount: String, note: String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Payment — $personName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Remaining owed: $remaining", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("Amount") }, singleLine = true
                )
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("Note (optional)") }
                )
                Spacer(modifier = Modifier.height(0.dp))
            }
        },
        confirmButton = { Button(onClick = { onSave(amount, note) }) { Text("Add payment") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
