package com.expensu.app.ui.add

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expensu.app.ui.components.CalculatorKeypad
import com.expensu.app.ui.components.CategoryAvatar
import com.expensu.app.ui.components.PaymentMethodIcon
import com.expensu.app.ui.components.ReceiptDialog
import com.expensu.app.ui.theme.expenseColor
import com.expensu.app.ui.theme.incomeColor
import com.expensu.app.ui.theme.splitColor
import com.expensu.app.util.CategoryCatalog
import com.expensu.app.util.CurrencyFormatter
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PAYMENT_METHODS = listOf("UPI", "Cash", "Card", "Bank", "Wallet")
private val QUICK_INCREMENTS = listOf(50.0, 100.0, 200.0, 500.0)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionScreen(
    onNavigateBack: () -> Unit = {},
    prefillType: String? = null,
    prefillAmount: String? = null,
    prefillCategory: String? = null,
    prefillNote: String? = null,
    viewModel: AddTransactionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val creditCards by viewModel.creditCards.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current

    var showDatePicker by remember { mutableStateOf(false) }
    var showOperators by remember { mutableStateOf(true) }
    var showReceipt by remember { mutableStateOf(false) }
    var showMoreDetails by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(prefillType, prefillAmount, prefillCategory, prefillNote) {
        if (prefillType != null || prefillAmount != null || prefillCategory != null || prefillNote != null) {
            viewModel.applyDeepLinkPrefill(prefillType, prefillAmount, prefillCategory, prefillNote)
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.applyQuickPhrase(spoken)
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onAttachmentPicked(uri.toString())
        }
    }

    LaunchedEffect(saved) {
        if (saved) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onNavigateBack()
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snack.showSnackbar(it)
            viewModel.dismissMessage()
        }
    }

    val categories = remember(state.type) {
        if (state.type == "income") CategoryCatalog.incomeCategories else CategoryCatalog.expenseCategories
    }
    val subCategories = remember(state.category) {
        CategoryCatalog.subCategoriesFor(state.category)
    }
    val dateLabel = remember(state.dateMillis) {
        Instant.ofEpochMilli(state.dateMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
        ) {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isEditing) "Edit Entry" else "Quick Entry",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showSaveTemplateDialog = true }) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save as template")
                    }
                    IconButton(onClick = { showOperators = !showOperators }) {
                        Icon(
                            Icons.Rounded.Calculate,
                            contentDescription = "Toggle math operators",
                            tint = if (showOperators) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // One-tap Templates Strip (Paisa-inspired)
                if (templates.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(templates, key = { it.id }) { tpl ->
                            AssistChip(
                                onClick = { viewModel.applyTemplate(tpl) },
                                label = { Text("${tpl.name} · ${CurrencyFormatter.formatCompact(tpl.amount, state.currencyCode)}") },
                                shape = CircleShape
                            )
                        }
                    }
                }

                // Smart Voice / Quick Natural Parse Bar
                OutlinedTextField(
                    value = state.quickPhrase,
                    onValueChange = viewModel::onQuickPhraseChange,
                    placeholder = { Text("Try \"240 coffee at Blue Tokai\"") },
                    singleLine = true,
                    shape = CircleShape,
                    trailingIcon = {
                        Row {
                            if (state.quickPhrase.isNotBlank()) {
                                IconButton(onClick = { viewModel.applyQuickPhrase() }) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Auto-fill")
                                }
                            }
                            IconButton(onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Say expense, e.g. 120 coffee at Blue Tokai")
                                }
                                runCatching { voiceLauncher.launch(intent) }
                            }) {
                                Icon(Icons.Rounded.Mic, contentDescription = "Voice input")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Expense / Income / Transfer Toggle + Date Chip (wraps instead of clipping)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("expense" to "Expense", "income" to "Income", "transfer" to "Transfer").forEach { (key, label) ->
                        FilterChip(
                            selected = state.type == key,
                            onClick = { viewModel.onTypeChange(key) },
                            label = { Text(label) },
                            shape = CircleShape
                        )
                    }
                    AssistChip(
                        onClick = { showDatePicker = true },
                        label = { Text(dateLabel) },
                        leadingIcon = {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        shape = CircleShape
                    )
                }

                // Live Expression Hero Readout
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val symbol = CurrencyFormatter.symbolFor(state.currencyCode)
                        val displayExpr = state.expressionInput.ifBlank { "0" }
                        val heroColor = when (state.type) {
                            "income" -> incomeColor()
                            "transfer" -> splitColor()
                            else -> expenseColor()
                        }
                        Text(
                            text = "$symbol $displayExpr",
                            style = MaterialTheme.typography.displayLarge,
                            color = heroColor,
                            textAlign = TextAlign.End,
                            maxLines = 2
                        )
                        val hasOp = state.expressionInput.any { it in listOf('+', '−', '×', '÷', '%', '*', '/') }
                        if (hasOp && state.evaluatedAmount != null) {
                            Text(
                                text = "= ${CurrencyFormatter.format(state.evaluatedAmount!!, state.currencyCode)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (state.amountError != null) {
                            Text(
                                text = state.amountError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // Quick Increment Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(QUICK_INCREMENTS) { delta ->
                        AssistChip(
                            onClick = { viewModel.addQuickAmount(delta) },
                            label = { Text("+${delta.toInt()}") },
                            shape = CircleShape
                        )
                    }
                }

                // Category + Sub-category Carousel (hidden for transfers)
                if (state.type != "transfer") {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(categories) { cat ->
                            val selected = state.category.equals(cat.name, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { viewModel.onCategoryChange(cat.name) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CategoryAvatar(categoryName = cat.name, size = 30.dp)
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    if (subCategories.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(subCategories) { sub ->
                                val selected = state.subCategory.equals(sub, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.onSubCategoryChange(if (selected) "" else sub) },
                                    label = { Text(sub) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                }

                // Payment Method
                if (state.type != "transfer") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PAYMENT_METHODS) { method ->
                            FilterChip(
                                selected = state.paymentMethod == method,
                                onClick = { viewModel.onPaymentMethodChange(method) },
                                label = { Text(method) },
                                leadingIcon = {
                                    PaymentMethodIcon(
                                        method = method,
                                        currencyCode = state.currencyCode
                                    )
                                },
                                shape = CircleShape
                            )
                        }
                    }
                }

                if (accounts.isNotEmpty()) {
                    Text(
                        text = if (state.type == "transfer") "From Account" else "Account",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(accounts) { account ->
                            val selected = state.accountId == account.id
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    viewModel.onAccountSelected(if (selected) null else account)
                                },
                                label = { Text(account.name) },
                                leadingIcon = {
                                    PaymentMethodIcon(
                                        method = account.type,
                                        currencyCode = state.currencyCode
                                    )
                                },
                                shape = CircleShape
                            )
                        }
                    }

                    if (state.type == "transfer") {
                        Text(
                            text = "To Account",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(accounts.filter { it.id != state.accountId }) { account ->
                                val selected = state.toAccountId == account.id
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        viewModel.onToAccountSelected(if (selected) null else account)
                                    },
                                    label = { Text(account.name) },
                                    leadingIcon = {
                                        PaymentMethodIcon(
                                            method = account.type,
                                            currencyCode = state.currencyCode
                                        )
                                    },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                }

                if (state.type != "transfer" && state.paymentMethod == "Card" && creditCards.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(creditCards) { card ->
                            FilterChip(
                                selected = state.creditCardId == card.id,
                                onClick = {
                                    viewModel.onCreditCardSelected(if (state.creditCardId == card.id) null else card.id)
                                },
                                label = { Text(card.title) },
                                shape = CircleShape
                            )
                        }
                    }
                }

                // Note & Place
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.note,
                        onValueChange = viewModel::onNoteChange,
                        label = { Text("Note") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = state.place,
                        onValueChange = viewModel::onPlaceChange,
                        label = { Text("Place") },
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Autofill hint learned from similar past transactions (Paisa-style)
                state.autoSuggestion?.let { s ->
                    AssistChip(
                        onClick = viewModel::applyAutoSuggestion,
                        label = { Text("Use ${s.category} · ${s.paymentMethod}") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = CircleShape
                    )
                }

                // Collapsible Paisa + Fold Metadata (Tags, Person, Asset, Refundable)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMoreDetails = !showMoreDetails }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tags, Person, Asset & Refundable",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                if (showMoreDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null
                            )
                        }
                        if (showMoreDetails) {
                            Column(
                                modifier = Modifier.padding(bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.tagsCsv,
                                    onValueChange = viewModel::onTagsChange,
                                    label = { Text("Tags (comma separated, e.g. work, tax)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = state.personName,
                                        onValueChange = viewModel::onPersonChange,
                                        label = { Text("Person") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = state.assetName,
                                        onValueChange = viewModel::onAssetChange,
                                        label = { Text("Asset (e.g. Car)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (state.type == "expense") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Refundable / Reimbursable", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text("Track in Refund Center to match reimbursements", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = state.isRefundable,
                                            onCheckedChange = viewModel::onRefundableChange
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Attachment
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AssistChip(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        label = {
                            Text(if (state.attachmentUri.isBlank()) "Attach Receipt" else "Receipt Attached")
                        },
                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        shape = CircleShape
                    )
                    if (state.attachmentUri.isNotBlank()) {
                        TextButton(onClick = { showReceipt = true }) {
                            Text("View")
                        }
                        TextButton(onClick = { viewModel.onAttachmentPicked("") }) {
                            Text("Remove")
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
            }

            // Anchored Tactile Calculator Keypad at bottom
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                tonalElevation = 2.dp
            ) {
                CalculatorKeypad(
                    showOperators = showOperators,
                    onKeyPress = viewModel::onKeypadPress,
                    onBackspace = viewModel::onBackspace,
                    onClear = viewModel::onClearAmount,
                    onConfirm = viewModel::save,
                    confirmEnabled = !state.isLoading && !state.targetMissing && (state.evaluatedAmount ?: 0.0) > 0.0,
                    confirmLabel = if (state.isEditing) "Update" else "Save",
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        SnackbarHost(
            hostState = snack,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    if (showReceipt && state.attachmentUri.isNotBlank()) {
        ReceiptDialog(
            uriString = state.attachmentUri,
            onDismiss = { showReceipt = false }
        )
    }

    if (showSaveTemplateDialog) {
        var tplName by remember { mutableStateOf(state.note.ifBlank { state.category }) }
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = { Text("Save as Quick Template") },
            text = {
                OutlinedTextField(
                    value = tplName,
                    onValueChange = { tplName = it },
                    label = { Text("Template name (e.g. Morning Coffee, Rent)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCurrentAsTemplate(tplName)
                    showSaveTemplateDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToPickerUtcMillis(state.dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        viewModel.onDateChange(pickerUtcToLocalStartOfDay(it))
                    }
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

private fun localMillisToPickerUtcMillis(millis: Long): Long {
    val localDate = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    return localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}

private fun pickerUtcToLocalStartOfDay(utcMillis: Long): Long {
    val localDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
    return localDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
