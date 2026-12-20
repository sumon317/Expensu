package com.expensu.app.ui.wealth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Replay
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expensu.app.data.local.entity.InsurancePolicyEntity
import com.expensu.app.data.local.entity.InvestmentEntity
import com.expensu.app.ui.theme.expenseColor
import com.expensu.app.ui.theme.incomeColor
import com.expensu.app.ui.theme.warningColor
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.HoldingSuggestion
import com.expensu.app.util.MoneyParser
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WealthScreen(
    onOpenGoalsBudgets: () -> Unit,
    onOpenLoans: () -> Unit,
    onOpenRefunds: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenInvestment: (Long) -> Unit,
    viewModel: WealthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    var editingInvestment by remember { mutableStateOf<InvestmentEntity?>(null) }
    var showInvestmentSheet by remember { mutableStateOf(false) }
    var editingPolicy by remember { mutableStateOf<InsurancePolicyEntity?>(null) }
    var showPolicySheet by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "Wealth & Net Worth",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Assets, investments, insurance & planning",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Fold-style Net Worth Hero Card
            item(key = "net_worth_hero") {
                val nw = state.netWorth
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "NET WORTH",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = CurrencyFormatter.format(nw.netWorth, state.currencyCode),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Assets", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = CurrencyFormatter.format(nw.totalAssets, state.currencyCode),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = incomeColor()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Liabilities", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = CurrencyFormatter.format(nw.totalLiabilities, state.currencyCode),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = expenseColor()
                                )
                            }
                        }
                        val denom = (nw.totalAssets + nw.totalLiabilities).coerceAtLeast(1.0)
                        val assetRatio = (nw.totalAssets / denom).toFloat().coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { assetRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = incomeColor(),
                            trackColor = expenseColor().copy(alpha = 0.35f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Liquid ${CurrencyFormatter.format(nw.liquidCashAndBank, state.currencyCode)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "Invested ${CurrencyFormatter.format(nw.investmentsValue, state.currencyCode)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // 2. Quick Hub Cards (Goals/Budgets, Loans, Refund Center, Bill Calendar)
            item(key = "hub_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HubTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Flag,
                            title = "Goals & Budgets",
                            subtitle = "${state.activeGoalsCount} active goals",
                            onClick = onOpenGoalsBudgets
                        )
                        HubTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.AccountBalance,
                            title = "Loans & Debts",
                            subtitle = "${state.activeLoansCount} open records",
                            onClick = onOpenLoans
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HubTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Replay,
                            title = "Refund Center",
                            subtitle = if (state.refundSummary.pendingRefund > 0) {
                                "${CurrencyFormatter.format(state.refundSummary.pendingRefund, state.currencyCode)} pending"
                            } else {
                                "All settled"
                            },
                            onClick = onOpenRefunds
                        )
                        HubTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                            title = "Bill Calendar",
                            subtitle = "EMIs, cards & bills",
                            onClick = onOpenRecurring
                        )
                    }
                }
            }

            // 3. Investments Portfolio Header
            item(key = "portfolio_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Investments & Assets",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val p = state.portfolio
                        if (state.investments.isNotEmpty()) {
                            val sign = if (p.totalProfitLoss >= 0) "+" else ""
                            Text(
                                text = "${CurrencyFormatter.format(p.totalCurrentValue, state.currencyCode)} ($sign${String.format(Locale.US, "%.1f%%", p.returnPct)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (p.totalProfitLoss >= 0) incomeColor() else expenseColor()
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = { viewModel.refreshPrices() }) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Refresh prices",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                editingInvestment = null
                                showInvestmentSheet = true
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Add")
                        }
                    }
                }
            }

            if (state.portfolio.allocations.isNotEmpty()) {
                item(key = "alloc_chips") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.portfolio.allocations.forEach { slice ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "${slice.assetType} · ${String.format(Locale.US, "%.0f%%", slice.sharePct)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (state.investments.isEmpty()) {
                item(key = "inv_empty") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Track MF, Stocks, EPF, NPS, FD, PPF, RD, Gold & more", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Add holdings manually to calculate your full net worth and portfolio P&L 100% offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.investments, key = { "inv_${it.id}" }) { inv ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenInvestment(inv.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = inv.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOf(inv.assetType, inv.institution).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.format(inv.currentValue, state.currencyCode),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val pnl = inv.profitLoss
                                val sign = if (pnl >= 0) "+" else ""
                                Text(
                                    text = "$sign${CurrencyFormatter.format(pnl, state.currencyCode)} (${String.format(Locale.US, "%.1f%%", inv.returnPct)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pnl >= 0) incomeColor() else expenseColor()
                                )
                                inv.dayPnl?.let { day ->
                                    val daySign = if (day >= 0) "+" else ""
                                    val pct = inv.dayChangePct?.let { " (${String.format(Locale.US, "%.2f%%", it)})" } ?: ""
                                    Text(
                                        text = "Today $daySign${CurrencyFormatter.format(day, state.currencyCode)}$pct",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (day >= 0) incomeColor() else expenseColor()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Insurance Policies Section
            item(key = "insurance_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Insurance Policies",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.totalSumAssured > 0) {
                            Text(
                                text = "Total cover: ${CurrencyFormatter.format(state.totalSumAssured, state.currencyCode)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            editingPolicy = null
                            showPolicySheet = true
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Add")
                    }
                }
            }

            if (state.policies.isEmpty()) {
                item(key = "ins_empty") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Keep Health, Term Life, and Vehicle policies with sum assured and renewal reminders in one offline vault.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.policies, key = { "pol_${it.id}" }) { pol ->
                    val renewalLocal = Instant.ofEpochMilli(pol.renewalDate).atZone(ZoneId.systemDefault()).toLocalDate()
                    val daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), renewalLocal)
                    val renewalText = renewalLocal.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingPolicy = pol
                                showPolicySheet = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pol.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${pol.policyType} · ${pol.insurer.ifBlank { "Insurer" }} · Cover ${CurrencyFormatter.format(pol.sumAssured, state.currencyCode)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Renews $renewalText (${if (daysLeft >= 0) "in $daysLeft days" else "overdue"})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (daysLeft <= 30) warningColor() else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.format(pol.premiumAmount, state.currencyCode),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = pol.frequency,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInvestmentSheet) {
        InvestmentEditorSheet(
            initial = editingInvestment,
            suggestions = suggestions,
            onQueryChange = viewModel::suggestHoldings,
            currencyCode = state.currencyCode,
            onDismiss = {
                showInvestmentSheet = false
                viewModel.clearSuggestions()
            },
            onSave = {
                viewModel.saveInvestment(it)
                viewModel.clearSuggestions()
                showInvestmentSheet = false
            },
            onDelete = editingInvestment?.let { item ->
                {
                    viewModel.deleteInvestment(item.id)
                    viewModel.clearSuggestions()
                    showInvestmentSheet = false
                }
            }
        )
    }

    if (showPolicySheet) {
        InsuranceEditorSheet(
            initial = editingPolicy,
            onDismiss = { showPolicySheet = false },
            onSave = {
                viewModel.savePolicy(it)
                showPolicySheet = false
            },
            onDelete = editingPolicy?.let { pol ->
                {
                    viewModel.deletePolicy(pol.id)
                    showPolicySheet = false
                }
            }
        )
    }
}

@Composable
private fun HubTile(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun InvestmentEditorSheet(
    initial: InvestmentEntity?,
    suggestions: List<HoldingSuggestion>,
    onQueryChange: (String) -> Unit,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (InvestmentEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var assetType by remember { mutableStateOf(initial?.assetType ?: "Mutual Fund") }
    var institution by remember { mutableStateOf(initial?.institution ?: "") }
    var invested by remember { mutableStateOf(initial?.investedAmount?.toString() ?: "") }
    var current by remember { mutableStateOf(initial?.currentValue?.toString() ?: "") }
    var units by remember { mutableStateOf(initial?.units?.toString() ?: "") }
    var ticker by remember { mutableStateOf(initial?.ticker ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }

    val investedAmt = MoneyParser.parse(invested) ?: 0.0
    val currentAmt = MoneyParser.parse(current) ?: investedAmt
    val delta = currentAmt - investedAmt

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (initial == null) "New holding" else "Edit holding",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "Offline by default · live prices optional",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = expenseColor())
                    }
                }
            }

            SheetField(
                value = name,
                onValueChange = {
                    name = it
                    onQueryChange(it)
                },
                label = "Holding name",
                placeholder = "e.g. Nifty 50 Index Fund, SBI FD",
                modifier = Modifier.fillMaxWidth()
            )
            if (suggestions.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    suggestions.forEach { s ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    name = s.name
                                    ticker = s.ticker
                                    assetType = s.assetType
                                    onQueryChange("")
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${s.assetType} · ${s.source}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (s.ticker.isNotBlank()) {
                                    Text(
                                        text = s.ticker,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SheetSectionLabel("Type")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                InvestmentEntity.ASSET_TYPES.forEach { t ->
                    FilterChip(
                        selected = assetType == t,
                        onClick = { assetType = t },
                        label = { Text(t) }
                    )
                }
            }

            SheetSectionLabel("Market link")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SheetField(
                    value = units,
                    onValueChange = { units = it },
                    label = "Units / Qty",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
                SheetField(
                    value = ticker,
                    onValueChange = { ticker = it.uppercase() },
                    label = "Ticker",
                    placeholder = "RELIANCE.NS",
                    modifier = Modifier.weight(1f)
                )
            }

            SheetSectionLabel("Valuation")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SheetField(
                    value = invested,
                    onValueChange = { invested = it },
                    label = "Invested",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
                SheetField(
                    value = current,
                    onValueChange = { current = it },
                    label = "Current value",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (delta >= 0) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Profit / loss",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = (if (delta >= 0) "+" else "") + CurrencyFormatter.format(delta, currencyCode),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (delta >= 0) incomeColor() else expenseColor()
                    )
                }
            }

            SheetSectionLabel("Details")
            SheetField(
                value = institution,
                onValueChange = { institution = it },
                label = "Broker / bank",
                placeholder = "optional, e.g. Zerodha",
                modifier = Modifier.fillMaxWidth()
            )
            SheetField(
                value = note,
                onValueChange = { note = it },
                label = "Note / folio / interest rate",
                placeholder = "optional",
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val invAmt = MoneyParser.parse(invested) ?: 0.0
                    val curAmt = MoneyParser.parse(current) ?: invAmt
                    if (name.isNotBlank() && curAmt >= 0.0) {
                        onSave(
                            (initial ?: InvestmentEntity(name = "", investedAmount = 0.0, currentValue = 0.0)).copy(
                                name = name.trim(),
                                assetType = assetType,
                                institution = institution.trim(),
                                investedAmount = invAmt,
                                currentValue = curAmt,
                                units = MoneyParser.parse(units) ?: 0.0,
                                ticker = ticker.trim().uppercase(),
                                note = note.trim()
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Save holding", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SheetSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder != null) {
            { Text(placeholder) }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = Color.Transparent
        ),
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun InsuranceEditorSheet(
    initial: InsurancePolicyEntity?,
    onDismiss: () -> Unit,
    onSave: (InsurancePolicyEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var policyType by remember { mutableStateOf(initial?.policyType ?: "Health") }
    var insurer by remember { mutableStateOf(initial?.insurer ?: "") }
    var sumAssured by remember { mutableStateOf(initial?.sumAssured?.toString() ?: "") }
    var premium by remember { mutableStateOf(initial?.premiumAmount?.toString() ?: "") }
    var daysUntilRenewal by remember {
        val defaultDays = if (initial != null) {
            ChronoUnit.DAYS.between(
                LocalDate.now(),
                Instant.ofEpochMilli(initial.renewalDate).atZone(ZoneId.systemDefault()).toLocalDate()
            ).toString()
        } else "180"
        mutableStateOf(defaultDays)
    }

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
                    if (initial == null) "Add Insurance Policy" else "Edit Policy",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = expenseColor())
                    }
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Policy name (e.g. Family Floater, Term Plan)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InsurancePolicyEntity.POLICY_TYPES.forEach { t ->
                    FilterChip(selected = policyType == t, onClick = { policyType = t }, label = { Text(t) })
                }
            }
            OutlinedTextField(
                value = insurer,
                onValueChange = { insurer = it },
                label = { Text("Insurer (e.g. HDFC Ergo, LIC, Star Health)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = sumAssured,
                    onValueChange = { sumAssured = it },
                    label = { Text("Sum Assured") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = premium,
                    onValueChange = { premium = it },
                    label = { Text("Premium") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = daysUntilRenewal,
                onValueChange = { daysUntilRenewal = it },
                label = { Text("Days until next renewal") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val cover = MoneyParser.parse(sumAssured) ?: 0.0
                    val prem = MoneyParser.parse(premium) ?: 0.0
                    val days = daysUntilRenewal.toLongOrNull() ?: 365L
                    val renewalMillis = LocalDate.now().plusDays(days)
                        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    if (title.isNotBlank() && prem >= 0.0) {
                        onSave(
                            (initial ?: InsurancePolicyEntity(
                                title = "",
                                sumAssured = 0.0,
                                premiumAmount = 0.0,
                                renewalDate = renewalMillis
                            )).copy(
                                title = title.trim(),
                                policyType = policyType,
                                insurer = insurer.trim(),
                                sumAssured = cover,
                                premiumAmount = prem,
                                renewalDate = renewalMillis
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Save Policy")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
