package com.expensu.app.ui.loans

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expensu.app.data.local.entity.DebtLoanEntity
import com.expensu.app.ui.components.EmptyStateCard
import com.expensu.app.ui.theme.expenseColor
import com.expensu.app.ui.theme.incomeColor
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.LoanEmiCalc
import com.expensu.app.util.MoneyParser
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LoansScreen(
    onBack: () -> Unit,
    viewModel: LoansViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var filterKind by remember { mutableStateOf("all") }
    var showEditor by remember { mutableStateOf(false) }
    var editingLoan by remember { mutableStateOf<DebtLoanEntity?>(null) }
    var payingLoan by remember { mutableStateOf<DebtLoanEntity?>(null) }
    var scheduleLoan by remember { mutableStateOf<DebtLoanEntity?>(null) }

    val filtered = remember(state.loans, filterKind) {
        if (filterKind == "all") state.loans else state.loans.filter { it.kind == filterKind }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Loans & Lend / Borrow", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingLoan = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add loan or debt")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "summary") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("You owe", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                CurrencyFormatter.format(state.totalYouOwe, state.currencyCode),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = expenseColor()
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Owed to you", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                CurrencyFormatter.format(state.totalOwedToYou, state.currencyCode),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = incomeColor()
                            )
                        }
                    }
                }
            }

            item(key = "filters") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "all" to "All",
                        DebtLoanEntity.KIND_BANK_LOAN to "Bank Loans",
                        DebtLoanEntity.KIND_LENT to "Lent",
                        DebtLoanEntity.KIND_BORROWED to "Borrowed"
                    ).forEach { (k, label) ->
                        FilterChip(
                            selected = filterKind == k,
                            onClick = { filterKind = k },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalance,
                        title = "No loans or debts yet",
                        message = "Track bank loans with an automatic EMI & amortization schedule, or money lent to and borrowed from friends with partial repayments.",
                        primaryAction = {
                            Button(
                                onClick = {
                                    editingLoan = null
                                    showEditor = true
                                },
                                shape = CircleShape
                            ) { Text("Add Loan") }
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { loan ->
                    val frac = if (loan.principalAmount > 0.0) {
                        (loan.paidAmount / loan.principalAmount).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    val kindLabel = when (loan.kind) {
                        DebtLoanEntity.KIND_BANK_LOAN -> "Bank Loan"
                        DebtLoanEntity.KIND_LENT -> "Lent"
                        else -> "Borrowed"
                    }
                    val accent = if (loan.kind == DebtLoanEntity.KIND_LENT) incomeColor() else expenseColor()

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingLoan = loan
                                showEditor = true
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(loan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        listOf(kindLabel, loan.counterparty).filter { it.isNotBlank() }.joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        CurrencyFormatter.format(loan.remainingAmount, state.currencyCode),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        if (loan.isClosed) "Closed" else "remaining",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (loan.kind == DebtLoanEntity.KIND_BANK_LOAN && loan.emiAmount > 0.0) {
                                Text(
                                    "EMI ${CurrencyFormatter.format(loan.emiAmount, state.currencyCode)}/mo · ${String.format(Locale.US, "%.2f%%", loan.annualInterestRate)} APR · ${loan.tenureMonths}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = accent
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Paid ${CurrencyFormatter.format(loan.paidAmount, state.currencyCode)} / ${CurrencyFormatter.format(loan.principalAmount, state.currencyCode)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                if (loan.kind == DebtLoanEntity.KIND_BANK_LOAN && loan.tenureMonths > 0) {
                                    AssistChip(
                                        onClick = { scheduleLoan = loan },
                                        label = { Text("Schedule") }
                                    )
                                }
                                if (!loan.isClosed) {
                                    AssistChip(
                                        onClick = { payingLoan = loan },
                                        label = { Text("Pay") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        LoanEditorSheet(
            initial = editingLoan,
            onDismiss = { showEditor = false },
            onSave = {
                viewModel.saveLoan(it)
                showEditor = false
            },
            onDelete = editingLoan?.let { l ->
                {
                    viewModel.deleteLoan(l.id)
                    showEditor = false
                }
            }
        )
    }

    payingLoan?.let { loan ->
        var amountInput by remember(loan.id) {
            mutableStateOf(if (loan.emiAmount > 0.0) loan.emiAmount.toString() else loan.remainingAmount.toString())
        }
        var noteInput by remember(loan.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { payingLoan = null },
            title = { Text("Record Payment — ${loan.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Amount") },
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
                    val amt = MoneyParser.parse(amountInput) ?: 0.0
                    if (amt > 0.0) viewModel.recordPayment(loan.id, amt, noteInput)
                    payingLoan = null
                }) { Text("Record") }
            },
            dismissButton = {
                TextButton(onClick = { payingLoan = null }) { Text("Cancel") }
            }
        )
    }

    scheduleLoan?.let { loan ->
        val summary = remember(loan) {
            LoanEmiCalc.calculate(loan.principalAmount, loan.annualInterestRate, loan.tenureMonths)
        }
        ModalBottomSheet(onDismissRequest = { scheduleLoan = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${loan.title} — EMI Schedule", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Monthly EMI: ${CurrencyFormatter.format(summary.monthlyEmi, state.currencyCode)} · Total Interest: ${CurrencyFormatter.format(summary.totalInterest, state.currencyCode)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(summary.schedule, key = { it.month }) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("M${row.month}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text("P: ${CurrencyFormatter.format(row.principalPaid, state.currencyCode)}", style = MaterialTheme.typography.labelSmall)
                            Text("I: ${CurrencyFormatter.format(row.interestPaid, state.currencyCode)}", style = MaterialTheme.typography.labelSmall, color = expenseColor())
                            Text("Bal: ${CurrencyFormatter.format(row.closingBalance, state.currencyCode)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LoanEditorSheet(
    initial: DebtLoanEntity?,
    onDismiss: () -> Unit,
    onSave: (DebtLoanEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var kind by remember { mutableStateOf(initial?.kind ?: DebtLoanEntity.KIND_BANK_LOAN) }
    var counterparty by remember { mutableStateOf(initial?.counterparty ?: "") }
    var principal by remember { mutableStateOf(initial?.principalAmount?.toString() ?: "") }
    var rate by remember { mutableStateOf(initial?.annualInterestRate?.toString() ?: "9.5") }
    var tenure by remember { mutableStateOf(initial?.tenureMonths?.takeIf { it > 0 }?.toString() ?: "24") }
    var dueDay by remember { mutableStateOf(initial?.dueDay?.toString() ?: "5") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (initial == null) "Add Loan / Lend / Borrow" else "Edit Record",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = expenseColor())
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    DebtLoanEntity.KIND_BANK_LOAN to "Bank Loan",
                    DebtLoanEntity.KIND_LENT to "Lent Money",
                    DebtLoanEntity.KIND_BORROWED to "Borrowed"
                ).forEach { (k, label) ->
                    FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(label) })
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title (e.g. Home Loan, Bike Loan, Lent to Rahul)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = counterparty,
                onValueChange = { counterparty = it },
                label = { Text(if (kind == DebtLoanEntity.KIND_BANK_LOAN) "Bank / Lender" else "Person name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = principal,
                onValueChange = { principal = it },
                label = { Text("Principal amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (kind == DebtLoanEntity.KIND_BANK_LOAN) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rate,
                        onValueChange = { rate = it },
                        label = { Text("APR %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tenure,
                        onValueChange = { tenure = it },
                        label = { Text("Months") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dueDay,
                        onValueChange = { dueDay = it },
                        label = { Text("Due day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
            Button(
                onClick = {
                    val p = MoneyParser.parse(principal) ?: 0.0
                    val r = rate.toDoubleOrNull() ?: 0.0
                    val t = tenure.toIntOrNull() ?: 0
                    val d = dueDay.toIntOrNull()?.coerceIn(1, 31)
                    if (title.isNotBlank() && p > 0.0) {
                        onSave(
                            (initial ?: DebtLoanEntity(title = "", principalAmount = p)).copy(
                                title = title.trim(),
                                kind = kind,
                                counterparty = counterparty.trim(),
                                principalAmount = p,
                                annualInterestRate = if (kind == DebtLoanEntity.KIND_BANK_LOAN) r else 0.0,
                                tenureMonths = if (kind == DebtLoanEntity.KIND_BANK_LOAN) t else 0,
                                emiAmount = 0.0,
                                dueDay = if (kind == DebtLoanEntity.KIND_BANK_LOAN) d else null
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) { Text("Save") }
            Spacer(Modifier.height(20.dp))
        }
    }
}
