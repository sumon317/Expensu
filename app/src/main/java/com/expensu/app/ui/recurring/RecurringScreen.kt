package com.expensu.app.ui.recurring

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import com.expensu.app.data.local.entity.CategoryEntity
import com.expensu.app.data.local.entity.RecurringEntity
import com.expensu.app.data.recurring.RecurringSchedule
import com.expensu.app.util.CurrencyFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

private fun formatDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().format(DATE_FORMAT)

private fun parseDate(text: String): Long? = try {
    LocalDate.parse(text.trim(), DATE_FORMAT)
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
} catch (_: Exception) {
    null
}

@Composable
fun RecurringScreen(viewModel: RecurringViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val names = remember(categories) { categories.associate { it.id to it.name } }
    var editing by remember { mutableStateOf<RecurringEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add recurring")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Recurring", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Templates post automatically every day on app start.",
                style = MaterialTheme.typography.bodyMedium
            )
            if (items.isEmpty()) {
                Text("No recurring templates yet.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        RecurringRow(
                            item = item,
                            categoryName = item.categoryId?.let { names[it] } ?: "Uncategorized",
                            nextDue = viewModel.nextDueOf(item),
                            onToggle = { viewModel.toggleActive(item) },
                            onEdit = { editing = item; showDialog = true },
                            onDelete = { viewModel.delete(item) }
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        RecurringDialog(
            editing = editing,
            categories = categories,
            onDismiss = { showDialog = false },
            onSave = { item ->
                viewModel.save(item)
                showDialog = false
            }
        )
    }
}

@Composable
private fun RecurringRow(
    item: RecurringEntity,
    categoryName: String,
    nextDue: Long,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${item.type.replaceFirstChar { it.uppercase() }} • ${CurrencyFormatter.format(item.amount, "INR")}",
                    style = MaterialTheme.typography.titleSmall
                )
                Switch(checked = item.isActive, onCheckedChange = { onToggle() })
            }
            Text(
                "$categoryName • ${item.frequency} • Next due ${formatDate(nextDue)}",
                style = MaterialTheme.typography.bodyMedium
            )
            if (item.note.isNotBlank()) {
                Text(item.note, style = MaterialTheme.typography.bodySmall)
            }
            if (item.paymentMethod.isNotBlank()) {
                Text("via ${item.paymentMethod}", style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit recurring")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete recurring")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringDialog(
    editing: RecurringEntity?,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (RecurringEntity) -> Unit
) {
    var amountText by remember(editing) {
        mutableStateOf(editing?.amount?.takeIf { it > 0 }?.toString() ?: "")
    }
    var type by remember(editing) { mutableStateOf(editing?.type ?: "expense") }
    var categoryId by remember(editing) { mutableStateOf(editing?.categoryId) }
    var note by remember(editing) { mutableStateOf(editing?.note ?: "") }
    var frequency by remember(editing) { mutableStateOf(editing?.frequency ?: RecurringSchedule.MONTHLY) }
    var nextDueText by remember(editing) {
        mutableStateOf(
            if (editing != null) formatDate(RecurringSchedule.nextDue(editing))
            else LocalDate.now().format(DATE_FORMAT)
        )
    }
    var paymentMethod by remember(editing) { mutableStateOf(editing?.paymentMethod ?: "") }
    var isActive by remember(editing) { mutableStateOf(editing?.isActive ?: true) }
    var error by remember { mutableStateOf<String?>(null) }
    var expandedCat by remember { mutableStateOf(false) }
    var expandedFreq by remember { mutableStateOf(false) }
    var expandedType by remember { mutableStateOf(false) }
    val types = listOf("expense", "income")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Add recurring" else "Edit recurring") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.trim() },
                    label = { Text("Amount") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(expanded = expandedType, onExpandedChange = { expandedType = !expandedType }) {
                    OutlinedTextField(
                        value = type,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandedType) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expandedType, onDismissRequest = { expandedType = false }) {
                        types.forEach { t ->
                            DropdownMenuItem(text = { Text(t) }, onClick = { type = t; expandedType = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = expandedCat, onExpandedChange = { expandedCat = !expandedCat }) {
                    OutlinedTextField(
                        value = categories.firstOrNull { it.id == categoryId }?.name ?: "No category",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category (optional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandedCat) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expandedCat, onDismissRequest = { expandedCat = false }) {
                        DropdownMenuItem(text = { Text("No category") }, onClick = { categoryId = null; expandedCat = false })
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = { categoryId = cat.id; expandedCat = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(expanded = expandedFreq, onExpandedChange = { expandedFreq = !expandedFreq }) {
                    OutlinedTextField(
                        value = frequency,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Frequency") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandedFreq) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expandedFreq, onDismissRequest = { expandedFreq = false }) {
                        RecurringSchedule.FREQUENCIES.forEach { f ->
                            DropdownMenuItem(
                                text = { Text(f) },
                                onClick = { frequency = f; expandedFreq = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = nextDueText,
                    onValueChange = { nextDueText = it.trim() },
                    label = { Text("Next due (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = paymentMethod,
                    onValueChange = { paymentMethod = it },
                    label = { Text("Payment method") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                    Text("Active")
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amount = amountText.toDoubleOrNull()
                val due = parseDate(nextDueText)
                error = when {
                    amount == null || amount <= 0 -> "Enter a valid amount."
                    due == null -> "Next due must be YYYY-MM-DD."
                    else -> null
                }
                if (error == null) {
                    // nextDue is derived (startDate when never run, else advance(lastRun)),
                    // so map the chosen due back onto the anchor exactly.
                    val base = editing
                    val startLastRun: Pair<Long, Long?> = if (base == null || base.lastRun == null) {
                        Pair(due!!, null)
                    } else {
                        val anchor = RecurringSchedule.rewind(due!!, frequency)
                        if (anchor < base.startDate) Pair(due, null) else Pair(base.startDate, anchor)
                    }
                    val startDate = startLastRun.first
                    val lastRun = startLastRun.second
                    onSave(
                        RecurringEntity(
                            id = base?.id ?: 0L,
                            type = type,
                            amount = amount!!,
                            categoryId = categoryId,
                            note = note.trim(),
                            paymentMethod = paymentMethod.trim(),
                            frequency = frequency,
                            startDate = startDate,
                            endDate = base?.endDate,
                            lastRun = lastRun,
                            isActive = isActive
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
