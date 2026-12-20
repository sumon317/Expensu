package com.expensu.app.ui.recurring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.expensu.app.ui.components.CategoryAvatar
import com.expensu.app.util.BudgetPeriodCalc
import com.expensu.app.util.CategoryCatalog
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.MoneyParser
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextAlign
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(
    onBack: () -> Unit,
    viewModel: RecurringViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bills & Credit Cards") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add bill or card")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Fold-style Recurring Bill Calendar
            item(key = "bill_calendar") {
                val zone = ZoneId.systemDefault()
                val today = LocalDate.now(zone)
                val firstOfMonth = today.withDayOfMonth(1)
                val daysInMonth = today.lengthOfMonth()
                val dueDays = remember(state.cards, state.bills) {
                    val set = mutableSetOf<Int>()
                    state.cards.forEach { c ->
                        c.bill.dueDay?.let { set += it }
                            ?: run {
                                val d = Instant.ofEpochMilli(c.nextDueMillis).atZone(zone).toLocalDate()
                                if (d.month == today.month && d.year == today.year) set += d.dayOfMonth
                            }
                    }
                    state.bills.forEach { b ->
                        val d = Instant.ofEpochMilli(b.second).atZone(zone).toLocalDate()
                        if (d.month == today.month && d.year == today.year) set += d.dayOfMonth
                    }
                    set
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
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
                            Text(
                                text = "Bill Calendar · ${firstOfMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${dueDays.size} due days",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        val leadingEmpty = (firstOfMonth.dayOfWeek.value - 1).coerceIn(0, 6)
                        val totalCells = leadingEmpty + daysInMonth
                        val rows = (totalCells + 6) / 7
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                for (c in 0 until 7) {
                                    val dayNum = r * 7 + c - leadingEmpty + 1
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (dayNum in 1..daysInMonth) {
                                            val isDue = dayNum in dueDays
                                            val isToday = dayNum == today.dayOfMonth
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isDue -> MaterialTheme.colorScheme.primaryContainer
                                                            isToday -> MaterialTheme.colorScheme.secondaryContainer
                                                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = dayNum.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isDue || isToday) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isDue) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "cards_hdr") {
                Text("Credit Cards & Due Dates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (state.cards.isEmpty()) {
                item(key = "no_cards") {
                    Text(
                        text = "Add a credit card to track cycle spend, credit limit utilization, and due date reminders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(state.cards, key = { it.bill.id }) { card ->
                    val dueStr = Instant.ofEpochMilli(card.nextDueMillis).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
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
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.CreditCard, contentDescription = null)
                                    Column {
                                        Text(card.bill.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("Due $dueStr · Day ${card.bill.dueDay ?: 15}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Button(
                                        onClick = { viewModel.payNow(card.bill, card.cycleSpent) },
                                        enabled = card.cycleSpent > 0.0,
                                        shape = CircleShape
                                    ) {
                                        Text("Pay")
                                    }
                                    IconButton(onClick = { viewModel.deleteBill(card.bill.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                                    }
                                }
                            }
                            Text(
                                text = "Current due / cycle: ${CurrencyFormatter.format(card.cycleSpent, state.currencyCode)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            card.bill.creditLimit?.takeIf { it > 0.0 }?.let { limit ->
                                val util = (card.cycleSpent / limit).toFloat().coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { util },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                )
                                Text(
                                    text = "${(util * 100).toInt()}% of ${CurrencyFormatter.formatCompact(limit, state.currencyCode)} limit",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            item(key = "bills_hdr") {
                Spacer(Modifier.height(4.dp))
                Text("Recurring Subscriptions & Bills", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (state.bills.isEmpty()) {
                item(key = "no_bills") {
                    Text(
                        text = "No subscriptions or recurring bills yet. Tap + to add one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(state.bills, key = { it.first.id }) { (bill, nextDue) ->
                    val dueStr = Instant.ofEpochMilli(nextDue).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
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
                            CategoryAvatar(categoryName = bill.category, size = 42.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bill.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${bill.frequency.replaceFirstChar { it.uppercase() }} · Next: $dueStr" +
                                        if (bill.autoPost) " · Auto" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = CurrencyFormatter.format(bill.amount, state.currencyCode),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            bill.installmentMonths?.let { months ->
                                Text(
                                    text = "${bill.installmentPaid}/$months",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            TextButton(onClick = { viewModel.payNow(bill) }) {
                                Text("Log")
                            }
                            IconButton(onClick = { viewModel.deleteBill(bill.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddBillOrCardSheet(
            currencyCode = state.currencyCode,
            onDismiss = { showAddSheet = false },
            onSave = { title, kind, amount, cat, freq, autoPost, limit, dueDay, months ->
                viewModel.saveBill(title, kind, amount, cat, freq, autoPost, limit, dueDay, months)
                showAddSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBillOrCardSheet(
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String, String, Boolean, Double?, Int?, Int?) -> Unit
) {
    var kind by remember { mutableStateOf("subscription") }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Bills") }
    var frequency by remember { mutableStateOf(BudgetPeriodCalc.FREQ_MONTHLY) }
    var autoPost by remember { mutableStateOf(true) }
    var limitText by remember { mutableStateOf("") }
    var dueDayText by remember { mutableStateOf("15") }
    var monthsText by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Add Bill or Card", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        "subscription" to "Subscription",
                        "bill" to "Bill",
                        "credit_card" to "Credit Card",
                        "income" to "Recurring Income"
                    )
                ) { (k, label) ->
                    FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(label) }, shape = CircleShape)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (kind == "credit_card") "Card name" else "Title (e.g. Rent, Netflix)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text(if (kind == "credit_card") "Current statement due ($currencyCode)" else "Amount ($currencyCode)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (kind == "credit_card") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { dueDayText = it },
                        label = { Text("Due day (1-31)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { Text("Credit limit (opt)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1.3f)
                    )
                }
                OutlinedTextField(
                    value = monthsText,
                    onValueChange = { monthsText = it },
                    label = { Text("Installment months (opt, e.g. 12)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            BudgetPeriodCalc.FREQ_WEEKLY to "Weekly",
                            BudgetPeriodCalc.FREQ_BIWEEKLY to "Biweekly",
                            BudgetPeriodCalc.FREQ_MONTHLY to "Monthly",
                            BudgetPeriodCalc.FREQ_YEARLY to "Yearly"
                        )
                    ) { (f, label) ->
                        FilterChip(selected = frequency == f, onClick = { frequency = f }, label = { Text(label) }, shape = CircleShape)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CategoryCatalog.all.take(8)) { cat ->
                        FilterChip(selected = category == cat.name, onClick = { category = cat.name }, label = { Text(cat.name) }, shape = CircleShape)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-log when due", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = autoPost, onCheckedChange = { autoPost = it })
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
                        val amt = MoneyParser.parse(amountText) ?: 0.0
                        val limit = MoneyParser.parse(limitText)
                        val day = dueDayText.toIntOrNull()?.coerceIn(1, 31)
                        val months = monthsText.toIntOrNull()?.takeIf { it > 0 }
                        onSave(title, kind, amt, category, frequency, autoPost, limit, day, months)
                    },
                    enabled = title.isNotBlank(),
                    shape = CircleShape
                ) {
                    Text("Save")
                }
            }
        }
    }
}
