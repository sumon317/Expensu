package com.expensu.app.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expensu.app.ui.reports.ReportsViewModel.Companion.monthLabel
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.core.entry.entriesOf
import com.patrykandpatrick.vico.core.entry.entryModelOf

/**
 * Reports: month selector, expense-by-category bar chart, and
 * income-vs-expense trend (last 6 months) line chart.
 */
@Composable
fun ReportsScreen(viewModel: ReportsViewModel = hiltViewModel()) {
    val ui by viewModel.ui.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Reports", style = MaterialTheme.typography.headlineMedium)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.prevMonth() }) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(monthLabel(ui.month), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { viewModel.nextMonth() }) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Next month")
            }
        }

        if (ui.loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Text(
            "Income: ${ui.monthIncome}   Expense: ${ui.monthExpense}   Net: ${ui.monthIncome - ui.monthExpense}",
            style = MaterialTheme.typography.bodyMedium
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Expense by category", style = MaterialTheme.typography.titleMedium)
                if (ui.byCategory.isEmpty()) {
                    Text("No expenses this month.", style = MaterialTheme.typography.bodySmall)
                } else {
                    val model = remember(ui.byCategory) {
                        entryModelOf(entriesOf(*ui.byCategory.map { it.total.toFloat() }.toTypedArray()))
                    }
                    Chart(
                        chart = columnChart(),
                        model = model,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    )
                    ui.byCategory.forEach { slice ->
                        Text("${slice.label}: ${slice.total}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Income vs expense — last 6 months", style = MaterialTheme.typography.titleMedium)
                if (ui.trend.isEmpty()) {
                    Text("No data yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    val model = remember(ui.trend) {
                        entryModelOf(
                            entriesOf(*ui.trend.map { it.income.toFloat() }.toTypedArray()),
                            entriesOf(*ui.trend.map { it.expense.toFloat() }.toTypedArray())
                        )
                    }
                    Chart(
                        chart = lineChart(),
                        model = model,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                    Text(
                        ui.trend.joinToString("  ") { "${it.label}: +${it.income}/-${it.expense}" },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
