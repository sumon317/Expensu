package com.expensu.app.ui.planning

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.expensu.app.data.local.entity.CategoryBudgetEntity
import com.expensu.app.data.local.entity.SavingsGoalEntity
import com.expensu.app.ui.components.CategoryAvatar
import com.expensu.app.ui.theme.expenseColor
import com.expensu.app.ui.theme.incomeColor
import com.expensu.app.ui.theme.warningColor
import com.expensu.app.util.CategoryCatalog
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.MoneyParser
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsBudgetsScreen(
    onBack: () -> Unit,
    viewModel: GoalsBudgetsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showBudgetSheet by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<CategoryBudgetEntity?>(null) }
    var showGoalSheet by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var contributingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Goals & Category Budgets", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "cat_budgets_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Category Budgets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = {
                            editingBudget = null
                            showBudgetSheet = true
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Add Budget")
                    }
                }
            }

            if (state.categoryBudgets.isEmpty()) {
                item(key = "cat_budgets_empty") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Set per-category spending limits (Food, Shopping, Travel...) with daily/weekly/monthly/yearly periods and automatic rollover carry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.categoryBudgets, key = { "cb_${it.budget.id}" }) { row ->
                    val barColor = when {
                        row.isOverBudget -> expenseColor()
                        row.isNearLimit -> warningColor()
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingBudget = row.budget
                                showBudgetSheet = true
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CategoryAvatar(categoryName = row.budget.category, size = 34.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.budget.category, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${row.budget.periodType.replaceFirstChar { it.uppercase() }}" +
                                            if (row.budget.rolloverEnabled) " · Rollover on" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${CurrencyFormatter.format(row.spent, state.currencyCode)} / ${CurrencyFormatter.format(row.effectiveLimit, state.currencyCode)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = barColor
                                    )
                                    Text(
                                        if (row.remaining >= 0) "${CurrencyFormatter.format(row.remaining, state.currencyCode)} left"
                                        else "${CurrencyFormatter.format(-row.remaining, state.currencyCode)} over",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = barColor
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { row.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = barColor
                            )
                        }
                    }
                }
            }

            item(key = "goals_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Savings Goals", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = {
                            editingGoal = null
                            showGoalSheet = true
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("New Goal")
                    }
                }
            }

            if (state.goals.isEmpty()) {
                item(key = "goals_empty") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Create savings goals (Emergency Fund, Trip, New Laptop) and log quick contributions as you save.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.goals, key = { "goal_${it.id}" }) { goal ->
                    val frac = if (goal.targetAmount > 0) (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingGoal = goal
                                showGoalSheet = true
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${goal.emoji} ${goal.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${String.format(Locale.US, "%.0f%%", frac * 100f)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = incomeColor()
                                )
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = incomeColor()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${CurrencyFormatter.format(goal.savedAmount, state.currencyCode)} of ${CurrencyFormatter.format(goal.targetAmount, state.currencyCode)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                AssistChip(
                                    onClick = { contributingGoal = goal },
                                    label = { Text("+ Add Savings") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetSheet) {
        CategoryBudgetSheet(
            initial = editingBudget,
            onDismiss = { showBudgetSheet = false },
            onSave = {
                viewModel.saveCategoryBudget(it)
                showBudgetSheet = false
            },
            onDelete = editingBudget?.let { b ->
                {
                    viewModel.deleteCategoryBudget(b.id)
                    showBudgetSheet = false
                }
            }
        )
    }

    if (showGoalSheet) {
        SavingsGoalSheet(
            initial = editingGoal,
            onDismiss = { showGoalSheet = false },
            onSave = {
                viewModel.saveGoal(it)
                showGoalSheet = false
            },
            onDelete = editingGoal?.let { g ->
                {
                    viewModel.deleteGoal(g.id)
                    showGoalSheet = false
                }
            }
        )
    }

    contributingGoal?.let { g ->
        var amountInput by remember(g.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { contributingGoal = null },
            title = { Text("Add to ${g.emoji} ${g.name}") },
            text = {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = { Text("Contribution amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val amt = MoneyParser.parse(amountInput) ?: 0.0
                    if (amt > 0.0) viewModel.contributeToGoal(g.id, amt)
                    contributingGoal = null
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { contributingGoal = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CategoryBudgetSheet(
    initial: CategoryBudgetEntity?,
    onDismiss: () -> Unit,
    onSave: (CategoryBudgetEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var category by remember { mutableStateOf(initial?.category ?: "Food") }
    var limitText by remember { mutableStateOf(initial?.limitAmount?.toString() ?: "") }
    var periodType by remember { mutableStateOf(initial?.periodType ?: "monthly") }
    var rollover by remember { mutableStateOf(initial?.rolloverEnabled ?: true) }
    var rolloverCarry by remember { mutableStateOf(initial?.rolloverCarry?.toString() ?: "0") }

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
                    if (initial == null) "New Category Budget" else "Edit Category Budget",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = expenseColor())
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CategoryCatalog.expenseCategories.forEach { cat ->
                    FilterChip(
                        selected = category == cat.name,
                        onClick = { category = cat.name },
                        label = { Text(cat.name) }
                    )
                }
            }
            OutlinedTextField(
                value = limitText,
                onValueChange = { limitText = it },
                label = { Text("Budget limit") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryBudgetEntity.PERIOD_TYPES.forEach { p ->
                    FilterChip(
                        selected = periodType == p,
                        onClick = { periodType = p },
                        label = { Text(p.replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Rollover unspent balance", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text("Carry surplus or overspend into next period", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = rollover, onCheckedChange = { rollover = it })
            }
            if (rollover) {
                OutlinedTextField(
                    value = rolloverCarry,
                    onValueChange = { rolloverCarry = it },
                    label = { Text("Rollover carry amount (+ or -)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Button(
                onClick = {
                    val limit = MoneyParser.parse(limitText) ?: 0.0
                    val carry = rolloverCarry.toDoubleOrNull() ?: 0.0
                    if (limit > 0.0) {
                        onSave(
                            (initial ?: CategoryBudgetEntity(category = category, limitAmount = limit)).copy(
                                category = category,
                                limitAmount = limit,
                                periodType = periodType,
                                rolloverEnabled = rollover,
                                rolloverCarry = carry
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) { Text("Save Budget") }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavingsGoalSheet(
    initial: SavingsGoalEntity?,
    onDismiss: () -> Unit,
    onSave: (SavingsGoalEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var emoji by remember { mutableStateOf(initial?.emoji ?: "🎯") }
    var target by remember { mutableStateOf(initial?.targetAmount?.toString() ?: "") }
    var saved by remember { mutableStateOf(initial?.savedAmount?.toString() ?: "0") }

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
                    if (initial == null) "New Savings Goal" else "Edit Goal",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = expenseColor())
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { if (it.length <= 2) emoji = it },
                    label = { Text("Icon") },
                    singleLine = true,
                    modifier = Modifier.weight(0.28f)
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal name") },
                    singleLine = true,
                    modifier = Modifier.weight(0.72f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("Target amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = saved,
                    onValueChange = { saved = it },
                    label = { Text("Saved so far") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = {
                    val t = MoneyParser.parse(target) ?: 0.0
                    val s = MoneyParser.parse(saved) ?: 0.0
                    if (name.isNotBlank() && t > 0.0) {
                        onSave(
                            (initial ?: SavingsGoalEntity(name = "", targetAmount = t)).copy(
                                name = name.trim(),
                                emoji = emoji.ifBlank { "🎯" },
                                targetAmount = t,
                                savedAmount = s,
                                isCompleted = s + 0.01 >= t
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) { Text("Save Goal") }
            Spacer(Modifier.height(20.dp))
        }
    }
}
