package com.expensu.app.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.MonthUtils
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.core.entry.ChartEntryModel
import com.patrykandpatrick.vico.core.entry.entriesOf
import com.patrykandpatrick.vico.core.entry.entryModelOf

/**
 * Dashboard: real month totals (income / expense / balance) plus a Vico
 * line chart of daily expense totals for the visible month.
 */
@Composable
fun DashboardScreen(viewModel: DashboardViewModel = hiltViewModel()) {
    val income by viewModel.totalIncome.collectAsState()
    val expense by viewModel.totalExpense.collectAsState()
    val balance by viewModel.balance.collectAsState()
    val daily by viewModel.dailyExpense.collectAsState()
    val currency by viewModel.currencyCode.collectAsState()
    val monthAnchor by viewModel.monthAnchor.collectAsState()
    val recent by viewModel.recent.collectAsState()

    // Vico model from real daily totals; fall back to zeros so the chart always renders.
    val chartModel: ChartEntryModel = remember(daily) {
        val values = daily.ifEmpty { listOf(0f) }
        entryModelOf(entriesOf(*values.toTypedArray()))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Dashboard", style = MaterialTheme.typography.headlineMedium)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { viewModel.prevMonth() }) { Text("‹ Prev") }
            Text(
                MonthUtils.formatMonthTitle(monthAnchor),
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(onClick = { viewModel.nextMonth() }) { Text("Next ›") }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Card(modifier = Modifier.weight(1f)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Income", style = MaterialTheme.typography.labelMedium)
                    Text(
                        CurrencyFormatter.format(income, currency),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Card(modifier = Modifier.weight(1f)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Expense", style = MaterialTheme.typography.labelMedium)
                    Text(
                        CurrencyFormatter.format(expense, currency),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Card(modifier = Modifier.weight(1f)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Balance", style = MaterialTheme.typography.labelMedium)
                    Text(
                        CurrencyFormatter.format(balance, currency),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        Text("Daily spending", style = MaterialTheme.typography.titleMedium)
        Chart(
            chart = lineChart(),
            model = chartModel,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        )

        Text("Recent", style = MaterialTheme.typography.titleMedium)
        if (recent.isEmpty()) {
            Text("No transactions this month.", style = MaterialTheme.typography.bodyMedium)
        } else {
            recent.forEach { tx ->
                val prefix = when (tx.type) {
                    "income" -> "+"
                    "expense" -> "−"
                    else -> ""
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        tx.note.ifBlank { tx.type },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "$prefix${CurrencyFormatter.format(tx.amount, currency)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
