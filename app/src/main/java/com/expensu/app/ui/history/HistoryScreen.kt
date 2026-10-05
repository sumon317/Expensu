package com.expensu.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.MonthUtils

private val TYPE_FILTERS = listOf("all", "expense", "income", "transfer")

@Composable
fun HistoryScreen(
    onEdit: (Long) -> Unit = {},
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val grouped by viewModel.grouped.collectAsState()
    val monthAnchor by viewModel.monthAnchor.collectAsState()
    val typeFilter by viewModel.typeFilter.collectAsState()
    val categoryFilterId by viewModel.categoryFilterId.collectAsState()
    val query by viewModel.query.collectAsState()
    val categories by viewModel.allCategories.collectAsState()
    val currency by viewModel.currencyCode.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("History", style = MaterialTheme.typography.headlineMedium)

        // Month navigator (current month default, prev/next)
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

        // Type filter chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TYPE_FILTERS) { t ->
                FilterChip(
                    selected = typeFilter == t,
                    onClick = { viewModel.typeFilter.value = t },
                    label = { Text(t.replaceFirstChar { it.uppercase() }) }
                )
            }
        }

        // Category filter chips (All + each category)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = categoryFilterId == null,
                    onClick = { viewModel.categoryFilterId.value = null },
                    label = { Text("All categories") }
                )
            }
            items(categories, key = { it.id }) { cat ->
                FilterChip(
                    selected = categoryFilterId == cat.id,
                    onClick = {
                        viewModel.categoryFilterId.value =
                            if (categoryFilterId == cat.id) null else cat.id
                    },
                    label = { Text(cat.name) }
                )
            }
        }

        // Search by note
        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.query.value = it },
            label = { Text("Search notes") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (grouped.isEmpty()) {
            Text(
                "No transactions found.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            grouped.forEach { (dayKey, rows) ->
                item(key = "header-$dayKey") {
                    Text(
                        MonthUtils.formatDay(rows.first().tx.date),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(rows, key = { it.tx.id }) { row ->
                    val tx = row.tx
                    val signed = when (tx.type) {
                        "income" -> "+"
                        "expense" -> "−"
                        else -> ""
                    }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    row.categoryName,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (tx.note.isNotBlank()) {
                                    Text(
                                        tx.note,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Text(
                                    "${tx.type} · ${tx.paymentMethod.ifEmpty { "—" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "$signed${CurrencyFormatter.format(tx.amount, currency)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = when (tx.type) {
                                    "income" -> MaterialTheme.colorScheme.primary
                                    "expense" -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            IconButton(onClick = { onEdit(tx.id) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { viewModel.delete(tx.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
    }
}
