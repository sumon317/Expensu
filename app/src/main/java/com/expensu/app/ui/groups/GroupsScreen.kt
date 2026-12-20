package com.expensu.app.ui.groups

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Group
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expensu.app.ui.theme.GroupTints
import com.expensu.app.ui.theme.expenseColor
import com.expensu.app.ui.theme.groupTintColor
import com.expensu.app.ui.theme.incomeColor
import com.expensu.app.ui.theme.isExpensuDark
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.MoneyParser

private val GROUP_EMOJIS = listOf("✈️", "🌴", "🏠", "🍽️", "🎉", "🚗", "🏔️", "🛍️", "🎸", "⛵")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreen(
    onOpenGroup: (Long) -> Unit,
    viewModel: GroupsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    val darkTheme = isExpensuDark()

    var showCreateSheet by remember { mutableStateOf(false) }
    var showImportSheet by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }

    LaunchedEffect(toast) {
        toast?.let {
            snack.showSnackbar(it)
            viewModel.dismissToast()
        }
    }

    val visibleGroups = remember(state.groups, showArchived) {
        state.groups.filter { it.group.isArchived == showArchived }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Split Groups",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Trips, roommates & shared bills · offline-first",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showImportSheet = true }) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = "Import Splitwise/CSV")
                    }
                    IconButton(onClick = { showCreateSheet = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create group")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )

            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showArchived,
                    onClick = { showArchived = false },
                    label = { Text("Active (${state.groups.count { !it.group.isArchived }})") },
                    shape = CircleShape
                )
                FilterChip(
                    selected = showArchived,
                    onClick = { showArchived = true },
                    label = { Text("Archived (${state.groups.count { it.group.isArchived }})") },
                    shape = CircleShape
                )
            }

            if (visibleGroups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (showArchived) "No archived groups" else "Split bills cleanly",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Create a group for trips or roommates, split equally or among a subset, track dual currencies, and mirror your share to your personal budget.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!showArchived) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { showCreateSheet = true }, shape = CircleShape) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("New Group")
                                    }
                                    OutlinedButton(onClick = { showImportSheet = true }, shape = CircleShape) {
                                        Text("Import CSV")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(visibleGroups, key = { it.group.id }) { card ->
                        val tint = groupTintColor(card.group.tintIndex, darkTheme)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .clickable { onOpenGroup(card.group.id) },
                            shape = RoundedCornerShape(26.dp),
                            color = tint
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(text = card.group.emoji, fontSize = 30.sp)
                                        Column {
                                            Text(
                                                text = card.group.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val curLabel = if (card.group.secondaryCurrency != null) {
                                                "${card.group.primaryCurrency} / ${card.group.secondaryCurrency}"
                                            } else card.group.primaryCurrency
                                            Text(
                                                text = "${card.members.size} ${if (card.members.size == 1) "member" else "members"} · $curLabel · ${card.expenses.size} ${if (card.expenses.size == 1) "entry" else "entries"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                    ) {
                                        val net = card.myNetBalance
                                        val (txt, clr) = when {
                                            net > 0.01 -> "+${CurrencyFormatter.formatCompact(net, card.group.primaryCurrency)}" to incomeColor()
                                            net < -0.01 -> "-${CurrencyFormatter.formatCompact(-net, card.group.primaryCurrency)}" to expenseColor()
                                            else -> "Settled" to MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Text(
                                            text = txt,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = clr,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Group total: ${CurrencyFormatter.format(card.totalSpent, card.group.primaryCurrency)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val pendingCount = card.suggestions.size
                                    Text(
                                        text = if (pendingCount == 0) "Balanced" else "$pendingCount transfer(s) to settle",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                card.group.budgetAmount?.takeIf { it > 0.0 }?.let { budget ->
                                    val pct = (card.totalSpent / budget).toFloat().coerceIn(0f, 1f)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        LinearProgressIndicator(
                                            progress = { pct },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(CircleShape)
                                        )
                                        Text(
                                            text = "${(pct * 100).toInt()}% of ${CurrencyFormatter.format(budget, card.group.primaryCurrency)} group budget",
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
        }

        SnackbarHost(
            hostState = snack,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 88.dp, start = 16.dp, end = 16.dp)
        )
    }

    if (showCreateSheet) {
        CreateGroupSheet(
            defaultCurrency = state.defaultCurrency,
            myName = state.myName,
            onDismiss = { showCreateSheet = false },
            onCreate = { name, emoji, tintIdx, pCur, sCur, rate, budget, members ->
                viewModel.createGroup(name, emoji, tintIdx, pCur, sCur, rate, budget, members)
                showCreateSheet = false
            }
        )
    }

    if (showImportSheet) {
        ImportCsvSheet(
            onDismiss = { showImportSheet = false },
            onImport = { name, csv ->
                viewModel.importCsvIntoNewGroup(name, csv)
                showImportSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateGroupSheet(
    defaultCurrency: String,
    myName: String,
    onDismiss: () -> Unit,
    onCreate: (String, String, Int, String, String?, Double, Double?, List<String>) -> Unit
) {
    val darkTheme = isExpensuDark()
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("✈️") }
    var tintIndex by remember { mutableIntStateOf(0) }
    var primaryCur by remember { mutableStateOf(defaultCurrency) }
    var secondaryCur by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("1.0") }
    var budgetText by remember { mutableStateOf("") }
    var membersText by remember { mutableStateOf("$myName, Alex, Sam") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Create Split Group", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GROUP_EMOJIS) { e ->
                    FilterChip(
                        selected = emoji == e,
                        onClick = { emoji = e },
                        label = { Text(e, fontSize = 18.sp) },
                        shape = CircleShape
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GroupTints) { tint ->
                    val c = if (darkTheme) tint.dark else tint.light
                    val selected = tintIndex == tint.id
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable { tintIndex = tint.id }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Group name (e.g. Tokyo Trip, Flat 4B)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = membersText,
                onValueChange = { membersText = it },
                label = { Text("Participants (comma separated)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = primaryCur,
                    onValueChange = { primaryCur = it.uppercase().take(3) },
                    label = { Text("Currency") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = secondaryCur,
                    onValueChange = { secondaryCur = it.uppercase().take(3) },
                    label = { Text("2nd Currency (opt)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.2f)
                )
                if (secondaryCur.isNotBlank()) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("1 $secondaryCur =") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = budgetText,
                onValueChange = { budgetText = it },
                label = { Text("Group budget (optional, in $primaryCur)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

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
                        val members = membersText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        val rate = MoneyParser.parse(rateText) ?: 1.0
                        val budget = MoneyParser.parse(budgetText)
                        onCreate(name, emoji, tintIndex, primaryCur.ifBlank { defaultCurrency }, secondaryCur.ifBlank { null }, rate, budget, members)
                    },
                    enabled = name.isNotBlank(),
                    shape = CircleShape
                ) {
                    Text("Create")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportCsvSheet(
    onDismiss: () -> Unit,
    onImport: (String, String) -> Unit
) {
    val context = LocalContext.current
    var groupName by remember { mutableStateOf("Splitwise Import") }
    var csvText by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { csvText = it }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Import Splitwise / CSV", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "Load a CSV file or paste rows (e.g. Date,Description,Category,Cost,Paid By).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = groupName,
                onValueChange = { groupName = it },
                label = { Text("New group name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { picker.launch(arrayOf("text/*", "text/csv", "application/csv")) },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Choose .csv File")
            }

            OutlinedTextField(
                value = csvText,
                onValueChange = { csvText = it },
                label = { Text("Or paste CSV text here") },
                minLines = 4,
                maxLines = 6,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onImport(groupName, csvText) },
                    enabled = csvText.isNotBlank(),
                    shape = CircleShape
                ) {
                    Text("Import")
                }
            }
        }
    }
}
