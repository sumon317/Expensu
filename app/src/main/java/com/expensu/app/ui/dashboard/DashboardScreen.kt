package com.expensu.app.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.ui.components.CategoryAvatar
import com.expensu.app.ui.components.LiquidBudgetHeroCard
import com.expensu.app.ui.components.MetaBadge
import com.expensu.app.ui.components.PaymentMethodIcon
import com.expensu.app.ui.theme.expenseColor
import com.expensu.app.ui.theme.incomeColor
import com.expensu.app.ui.theme.splitColor
import com.expensu.app.util.BudgetPeriodCalc
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.MoneyParser
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DashboardScreen(
    onAddClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenGroups: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSearch by remember { mutableStateOf(false) }
    var showBudgetSheet by remember { mutableStateOf(false) }

    val zone = remember { ZoneId.systemDefault() }
    val grouped = remember(state.transactions) {
        state.transactions.groupBy { tx ->
            Instant.ofEpochMilli(tx.date).atZone(zone).toLocalDate()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "Expensu",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = LocalDate.now(zone).format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            actions = {
                IconButton(onClick = {
                    showSearch = !showSearch
                    if (!showSearch) viewModel.setSearchQuery("")
                }) {
                    Icon(
                        imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search"
                    )
                }
                IconButton(onClick = { showBudgetSheet = true }) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Configure budget")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::setSearchQuery,
                placeholder = { Text("Search note, category, or place…") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero") {
                LiquidBudgetHeroCard(
                    periodTitle = state.activePeriod?.name ?: "Monthly Budget",
                    currencyCode = state.currencyCode,
                    summary = state.periodSummary,
                    onEditPeriodClick = { showBudgetSheet = true }
                )
            }

            // Dual bridge strip: Upcoming Bill/Card + Group Balance
            item(key = "bridge_strip") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val bill = state.upcomingBill
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenRecurring),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (bill?.bill?.kind == "credit_card") Icons.Rounded.CreditCard else Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = bill?.bill?.title ?: "Bills & Cards",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = if (bill != null) {
                                        val whenStr = when (bill.daysLeft) {
                                            0 -> "Due today"
                                            1 -> "Due tomorrow"
                                            else -> "In ${bill.daysLeft}d"
                                        }
                                        "$whenStr · ${CurrencyFormatter.formatCompact(bill.bill.amount, state.currencyCode)}"
                                    } else "Tap to add bills",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenGroups),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = if (state.activeGroupCount == 0) "Split Groups" else "${state.activeGroupCount} Active Groups",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                val net = state.netGroupBalance
                                val netText = when {
                                    state.activeGroupCount == 0 -> "Trips & bills"
                                    net > 0.01 -> "Owed ${CurrencyFormatter.formatCompact(net, state.currencyCode)}"
                                    net < -0.01 -> "You owe ${CurrencyFormatter.formatCompact(-net, state.currencyCode)}"
                                    else -> "All settled up"
                                }
                                Text(
                                    text = netText,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // Filter Pills
            item(key = "filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TxFilter.entries) { f ->
                        FilterChip(
                            selected = state.filter == f,
                            onClick = { viewModel.setFilter(f) },
                            label = { Text(f.label) },
                            shape = CircleShape
                        )
                    }
                }
            }

            if (grouped.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "No transactions yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Use the calculator + button to log expenses in seconds, or load sample data in Vault.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = onAddClick, shape = CircleShape) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add Expense")
                            }
                        }
                    }
                }
            } else {
                grouped.forEach { (date, dayTxs) ->
                    val daySpent = dayTxs.filter { it.type == "expense" }.sumOf { it.amount }
                    val dayHeader = when (date) {
                        LocalDate.now(zone) -> "Today"
                        LocalDate.now(zone).minusDays(1) -> "Yesterday"
                        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
                    }

                    stickyHeader(key = "hdr_$date") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dayHeader,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (daySpent > 0.0) {
                                Text(
                                    text = "Spent ${CurrencyFormatter.format(daySpent, state.currencyCode)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(dayTxs, key = { it.id }) { tx ->
                        TransactionRowCard(
                            tx = tx,
                            currencyCode = state.currencyCode,
                            onClick = { onEditClick(tx.id) },
                            onDelete = { viewModel.deleteTransaction(tx.id) }
                        )
                    }
                }
            }
        }
    }

    if (showBudgetSheet) {
        BudgetPeriodSheet(
            current = state.activePeriod,
            remainingCurrent = state.periodSummary.remainingBudget,
            currencyCode = state.currencyCode,
            pastPeriods = state.allPeriods.filter { !it.isActive },
            onDismiss = { showBudgetSheet = false },
            onSave = { type, amount, name, rollover ->
                viewModel.updateBudgetPeriod(type, amount, name, rollover)
                showBudgetSheet = false
            }
        )
    }
}

@Composable
private fun TransactionRowCard(
    tx: TransactionEntity,
    currencyCode: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isExpense = tx.type == "expense"
    val amountColor = if (isExpense) expenseColor() else incomeColor()
    val sign = if (isExpense) "-" else "+"
    val timeStr = remember(tx.date) {
        Instant.ofEpochMilli(tx.date)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryAvatar(categoryName = tx.category, size = 44.dp)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tx.note.ifBlank { tx.category },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PaymentMethodIcon(
                        method = tx.paymentMethod,
                        currencyCode = currencyCode
                    )
                    Text(
                        text = tx.paymentMethod,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (tx.place.isNotBlank()) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = tx.place,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (tx.linkedGroupExpenseId != null) {
                        MetaBadge(
                            text = "Split",
                            icon = Icons.Rounded.Group,
                            color = splitColor()
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$sign${CurrencyFormatter.format(tx.amount, currencyCode)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetPeriodSheet(
    current: com.expensu.app.data.local.entity.BudgetPeriodEntity?,
    remainingCurrent: Double,
    currencyCode: String,
    pastPeriods: List<com.expensu.app.data.local.entity.BudgetPeriodEntity>,
    onDismiss: () -> Unit,
    onSave: (String, Double, String?, Boolean) -> Unit
) {
    var selectedType by remember { mutableStateOf(current?.periodType ?: BudgetPeriodCalc.MONTHLY) }
    var amountText by remember {
        mutableStateOf(
            current?.budgetAmount?.takeIf { it > 0.0 }?.toLong()?.toString() ?: "25000"
        )
    }
    var customName by remember { mutableStateOf("") }
    var carryRollover by remember { mutableStateOf(false) }

    val periodTypes = listOf(
        BudgetPeriodCalc.DAILY to "Daily",
        BudgetPeriodCalc.WEEKLY to "Weekly",
        BudgetPeriodCalc.BIWEEKLY to "Biweekly",
        BudgetPeriodCalc.MONTHLY to "Monthly"
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Smart Budget Period",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Expensu breaks your period into a safe daily pace and transitions automatically when the period ends.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(periodTypes) { (key, label) ->
                    FilterChip(
                        selected = selectedType == key,
                        onClick = { selectedType = key },
                        label = { Text(label) },
                        shape = CircleShape
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Budget amount ($currencyCode)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = customName,
                onValueChange = { customName = it },
                label = { Text("Label (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (remainingCurrent > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rollover unspent balance", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "+${CurrencyFormatter.format(remainingCurrent, currencyCode)} carried forward",
                            style = MaterialTheme.typography.bodySmall,
                            color = incomeColor()
                        )
                    }
                    Switch(checked = carryRollover, onCheckedChange = { carryRollover = it })
                }
            }

            if (pastPeriods.isNotEmpty()) {
                Text(
                    text = "Recent Archived Periods (${pastPeriods.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                pastPeriods.take(3).forEach { p ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(p.name, style = MaterialTheme.typography.bodySmall)
                        Text(
                            CurrencyFormatter.format(p.budgetAmount, currencyCode),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val amt = MoneyParser.parse(amountText)?.coerceAtLeast(0.0) ?: 0.0
                        onSave(selectedType, amt, customName.ifBlank { null }, carryRollover)
                    },
                    shape = CircleShape
                ) {
                    Text("Start Period")
                }
            }
        }
    }
}
