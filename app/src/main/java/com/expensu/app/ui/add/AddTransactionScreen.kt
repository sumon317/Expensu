package com.expensu.app.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expensu.app.util.MonthUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TYPES = listOf("expense", "income", "transfer")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: AddTransactionViewModel = hiltViewModel()
) {
    val type by viewModel.type.collectAsState()
    val amountInput by viewModel.amountInput.collectAsState()
    val dateMillis by viewModel.dateMillis.collectAsState()
    val categoryId by viewModel.categoryId.collectAsState()
    val paymentMethod by viewModel.paymentMethod.collectAsState()
    val note by viewModel.note.collectAsState()
    val error by viewModel.error.collectAsState()
    val saved by viewModel.saved.collectAsState()
    val loaded by viewModel.loaded.collectAsState()
    val categories by viewModel.visibleCategories.collectAsState()

    if (saved) {
        LaunchedEffect(Unit) { onNavigateBack() }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var methodExpanded by remember { mutableStateOf(false) }

    val selectedCategory = categories.firstOrNull { it.id == categoryId }
    val dateLabel = remember(dateMillis) {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(Date(dateMillis))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (viewModel.isEditing) "Edit transaction" else "Add transaction",
            style = MaterialTheme.typography.headlineMedium
        )

        if (!loaded) {
            Text("Loading…", style = MaterialTheme.typography.bodyMedium)
            return@Column
        }

        // Type selector
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TYPES.forEach { t ->
                FilterChip(
                    selected = type == t,
                    onClick = {
                        viewModel.type.value = t
                        // Clear category if it doesn't belong to the new type.
                        if (t != "transfer" && selectedCategory != null &&
                            selectedCategory.type != t && selectedCategory.type != "both"
                        ) {
                            viewModel.categoryId.value = null
                        }
                        viewModel.clearError()
                    },
                    label = { Text(t.replaceFirstChar { it.uppercase() }) }
                )
            }
        }

        // Amount
        OutlinedTextField(
            value = amountInput,
            onValueChange = { viewModel.amountInput.value = it; viewModel.clearError() },
            label = { Text("Amount") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            isError = error?.contains("amount", ignoreCase = true) == true,
            modifier = Modifier.fillMaxWidth()
        )

        // Date
        OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Date: $dateLabel")
        }

        // Category dropdown (optional for transfers)
        ExposedDropdownMenuBox(
            expanded = categoryExpanded,
            onExpandedChange = { categoryExpanded = !categoryExpanded }
        ) {
            OutlinedTextField(
                value = selectedCategory?.name ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text(if (type == "transfer") "Category (optional)" else "Category") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = categoryExpanded,
                onDismissRequest = { categoryExpanded = false }
            ) {
                if (type == "transfer") {
                    DropdownMenuItem(
                        text = { Text("None") },
                        onClick = {
                            viewModel.categoryId.value = null
                            categoryExpanded = false
                        }
                    )
                }
                categories.forEach { cat ->
                    DropdownMenuItem(
                        text = { Text(cat.name) },
                        onClick = {
                            viewModel.categoryId.value = cat.id
                            categoryExpanded = false
                            viewModel.clearError()
                        }
                    )
                }
            }
        }

        // Payment method dropdown
        ExposedDropdownMenuBox(
            expanded = methodExpanded,
            onExpandedChange = { methodExpanded = !methodExpanded }
        ) {
            OutlinedTextField(
                value = paymentMethod,
                onValueChange = {},
                readOnly = true,
                label = { Text("Payment method") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = methodExpanded,
                onDismissRequest = { methodExpanded = false }
            ) {
                PAYMENT_METHODS.forEach { method ->
                    DropdownMenuItem(
                        text = { Text(method) },
                        onClick = {
                            viewModel.paymentMethod.value = method
                            methodExpanded = false
                        }
                    )
                }
            }
        }

        // Note
        OutlinedTextField(
            value = note,
            onValueChange = { viewModel.note.value = it },
            label = { Text("Note (optional)") },
            modifier = Modifier.fillMaxWidth()
        )

        if (error != null) {
            Text(error!!, color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = { viewModel.save() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (viewModel.isEditing) "Update" else "Save")
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = MonthUtils.startOfDay(dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { viewModel.dateMillis.value = it }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
