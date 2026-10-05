package com.expensu.app.ui.budget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expensu.app.data.local.entity.BudgetEntity
import com.expensu.app.data.local.entity.CategoryEntity
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.MonthUtils

@Composable
fun BudgetScreen(viewModel: BudgetViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val categories by viewModel.categories.collectAsState()
    var editing by remember { mutableStateOf<BudgetEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add budget")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Budgets", style = MaterialTheme.typography.headlineMedium)
            MonthNavigator(
                month = state.month,
                onPrev = { viewModel.prevMonth() },
                onNext = { viewModel.nextMonth() },
                onCurrent = { viewModel.goToCurrentMonth() }
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OverallBudgetCard(
                        budget = state.overall,
                        spent = state.totalSpent,
                        onEdit = { editing = it; showDialog = true }
                    )
                }
                item {
                    Text(
                        "Per-category",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (state.categoryBudgets.isEmpty()) {
                    item {
                        Text(
                            "No category budgets for this month.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    items(state.categoryBudgets, key = { it.id }) { budget ->
                        val catName = categories.firstOrNull { it.id == budget.categoryId }?.name
                            ?: "Uncategorized"
                        CategoryBudgetRow(
                            name = catName,
                            budget = budget,
                            spent = state.spentByCategory[budget.categoryId] ?: 0.0,
                            onEdit = { editing = budget; showDialog = true },
                            onDelete = { viewModel.deleteBudget(budget) }
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        BudgetDialog(
            editing = editing,
            month = state.month,
            categories = categories,
            onDismiss = { showDialog = false },
            onSave = { scope, categoryId, month, limit, alertAt ->
                viewModel.saveBudget(scope, categoryId, month, limit, alertAt, editing?.id?.takeIf { it != 0L })
                showDialog = false
            }
        )
    }
}

@Composable
private fun MonthNavigator(
    month: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onCurrent: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(onClick = onPrev) { Text("Prev") }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(month, style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onCurrent) { Text("This month") }
        }
        OutlinedButton(onClick = onNext) { Text("Next") }
    }
}

@Composable
private fun OverallBudgetCard(
    budget: BudgetEntity?,
    spent: Double,
    onEdit: (BudgetEntity?) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Overall budget", style = MaterialTheme.typography.titleMedium)
                if (budget != null) {
                    IconButton(onClick = { onEdit(budget) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit overall budget")
                    }
                }
            }
            if (budget == null) {
                Text("No overall budget set for this month.", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { onEdit(null) }) { Text("Set budget") }
            } else {
                val ratio = if (budget.limit > 0) (spent / budget.limit).toFloat() else 0f
                val over = spent > budget.limit
                val nearAlert = !over && ratio >= budget.alertAt.toFloat()
                Text(
                    "${CurrencyFormatter.format(spent, "INR")} / ${CurrencyFormatter.format(budget.limit, "INR")}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                LinearProgressIndicator(
                    progress = { ratio.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = when {
                        over -> MaterialTheme.colorScheme.error
                        nearAlert -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
                if (over) {
                    Text(
                        "Over budget!",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else if (nearAlert) {
                    Text(
                        "Above ${(budget.alertAt * 100).toInt()}% of budget.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(
                    "${(ratio * 100).toInt()}% used",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun CategoryBudgetRow(
    name: String,
    budget: BudgetEntity,
    spent: Double,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val over = spent > budget.limit
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (over) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        } else {
            CardDefaults.cardColors()
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, style = MaterialTheme.typography.titleSmall)
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit budget")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete budget")
                    }
                }
            }
            val ratio = if (budget.limit > 0) (spent / budget.limit).toFloat() else 0f
            Text(
                "${CurrencyFormatter.format(spent, "INR")} / ${CurrencyFormatter.format(budget.limit, "INR")}",
                style = MaterialTheme.typography.bodyMedium,
                color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            if (over) {
                Text(
                    "Over budget",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetDialog(
    editing: BudgetEntity?,
    month: String,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (scope: String, categoryId: Long?, month: String, limit: Double, alertAt: Double) -> Unit
) {
    var scope by remember(editing) { mutableStateOf(editing?.scope ?: "overall") }
    var categoryId by remember(editing) { mutableStateOf(editing?.categoryId) }
    var monthText by remember(editing, month) { mutableStateOf(editing?.month ?: month) }
    var limitText by remember(editing) {
        mutableStateOf(editing?.limit?.takeIf { it > 0 }?.toString() ?: "")
    }
    var alertText by remember(editing) {
        mutableStateOf(editing?.alertAt?.toString() ?: "0.8")
    }
    var error by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Add budget" else "Edit budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { scope = "overall" },
                        enabled = scope != "overall"
                    ) { Text("Overall") }
                    OutlinedButton(
                        onClick = { scope = "category" },
                        enabled = scope != "category"
                    ) { Text("Category") }
                }
                if (scope == "category") {
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = categories.firstOrNull { it.id == categoryId }?.name ?: "Select category",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = { categoryId = cat.id; expanded = false }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = monthText,
                    onValueChange = { monthText = it.trim() },
                    label = { Text("Month (YYYY-MM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.trim() },
                    label = { Text("Limit amount") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = alertText,
                    onValueChange = { alertText = it.trim() },
                    label = { Text("Alert threshold (0-1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val limit = limitText.toDoubleOrNull()
                val alertAt = alertText.toDoubleOrNull() ?: 0.8
                error = when {
                    !MonthUtils.isValidMonthKey(monthText) -> "Month must be YYYY-MM."
                    limit == null || limit <= 0 -> "Enter a valid limit."
                    scope == "category" && categoryId == null -> "Pick a category."
                    else -> null
                }
                if (error == null) {
                    onSave(scope, categoryId, monthText, limit!!, alertAt.coerceIn(0.0, 1.0))
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
