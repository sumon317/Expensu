package com.expensu.app.ui.groups

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expensu.app.data.local.entity.GroupExpenseEntity
import com.expensu.app.data.local.entity.GroupMemberEntity
import com.expensu.app.data.local.entity.SplitGroupEntity
import com.expensu.app.ui.components.CategoryAvatar
import com.expensu.app.ui.components.CategoryDonutChart
import com.expensu.app.ui.components.CategorySlice
import com.expensu.app.ui.components.ReceiptDialog
import com.expensu.app.ui.theme.ExpensuChartColors
import com.expensu.app.ui.theme.expenseColor
import com.expensu.app.ui.theme.groupTintColor
import com.expensu.app.ui.theme.incomeColor
import com.expensu.app.ui.theme.isExpensuDark
import com.expensu.app.util.CategoryCatalog
import com.expensu.app.util.CurrencyFormatter
import com.expensu.app.util.MoneyParser
import com.expensu.app.util.QuickExpenseParser
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    groupId: Long,
    onBack: () -> Unit,
    viewModel: GroupsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()
    val card = state.groups.firstOrNull { it.group.id == groupId }
    val snack = remember { SnackbarHostState() }
    val context = LocalContext.current
    val darkTheme = isExpensuDark()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<GroupExpenseEntity?>(null) }
    var showSettleDialog by remember { mutableStateOf(false) }
    var showAddMemberSheet by remember { mutableStateOf(false) }

    LaunchedEffect(toast) {
        toast?.let {
            snack.showSnackbar(it)
            viewModel.dismissToast()
        }
    }

    if (card == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Group not found")
        }
        return
    }

    val tint = groupTintColor(card.group.tintIndex, darkTheme)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(card.group.emoji, fontSize = 22.sp)
                        Text(card.group.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddMemberSheet = true }) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = "Add member")
                    }
                    IconButton(onClick = {
                        val summary = viewModel.buildShareSummary(card)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, summary)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Group Summary"))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share summary")
                    }
                    IconButton(onClick = { viewModel.toggleArchive(card.group) }) {
                        Icon(Icons.Rounded.Archive, contentDescription = "Archive group")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingExpense = null
                    showAddExpenseSheet = true
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Split") }
            )
        },
        snackbarHost = { SnackbarHost(snack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Group Hero Header Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(24.dp),
                color = tint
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
                        Column {
                            Text(
                                text = "Total group spend",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.format(card.totalSpent, card.group.primaryCurrency),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = { showSettleDialog = true },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Settle Up")
                        }
                    }

                    card.group.budgetAmount?.takeIf { it > 0.0 }?.let { budget ->
                        val remaining = budget - card.totalSpent
                        val pct = (card.totalSpent / budget).toFloat().coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = if (remaining >= 0.0) {
                                "${CurrencyFormatter.format(remaining, card.group.primaryCurrency)} left of ${CurrencyFormatter.format(budget, card.group.primaryCurrency)} budget"
                            } else {
                                "Over group budget by ${CurrencyFormatter.format(-remaining, card.group.primaryCurrency)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (remaining < 0.0) expenseColor() else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Expenses") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Balances") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Breakdown") })
            }

            when (selectedTab) {
                0 -> GroupExpensesTab(
                    card = card,
                    onEdit = { exp ->
                        editingExpense = exp
                        showAddExpenseSheet = true
                    },
                    onDelete = { id -> viewModel.deleteGroupExpense(id) }
                )
                1 -> GroupBalancesTab(
                    card = card,
                    onQuickSettle = { s ->
                        viewModel.recordSettlement(card.group, card.members, s.fromMemberId, s.toMemberId, s.amount)
                    }
                )
                else -> GroupBreakdownTab(card = card)
            }
        }
    }

    if (showAddExpenseSheet) {
        GroupExpenseEditorSheet(
            group = card.group,
            members = card.members,
            defaultMirror = state.autoMirrorDefault,
            existing = editingExpense,
            existingSplits = editingExpense?.let { card.splitsByExpense[it.id] }.orEmpty(),
            onDismiss = { showAddExpenseSheet = false },
            onSave = { title, amt, cur, paidBy, cat, place, note, att, mode, selectedIds, weights, exacts, mirror ->
                viewModel.saveGroupExpense(
                    group = card.group,
                    members = card.members,
                    title = title,
                    amountOriginal = amt,
                    currencyCode = cur,
                    paidByMemberId = paidBy,
                    category = cat,
                    place = place,
                    note = note,
                    attachmentUri = att,
                    splitMode = mode,
                    selectedMemberIds = selectedIds,
                    weightsByMember = weights,
                    exactByMember = exacts,
                    mirrorToPersonal = mirror,
                    editingExpenseId = editingExpense?.id
                )
                showAddExpenseSheet = false
            }
        )
    }

    if (showSettleDialog) {
        RecordPaymentSheet(
            group = card.group,
            members = card.members,
            onDismiss = { showSettleDialog = false },
            onRecord = { fromId, toId, amount ->
                viewModel.recordSettlement(card.group, card.members, fromId, toId, amount)
                showSettleDialog = false
            }
        )
    }

    if (showAddMemberSheet) {
        AddMemberSheet(
            onDismiss = { showAddMemberSheet = false },
            onAdd = { name ->
                viewModel.addMember(card.group.id, name)
                showAddMemberSheet = false
            }
        )
    }
}

@Composable
private fun GroupExpensesTab(
    card: GroupCardModel,
    onEdit: (GroupExpenseEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    if (card.expenses.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Tap Add Split to log the first group expense",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val memberMap = remember(card.members) { card.members.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(card.expenses, key = { it.id }) { exp ->
            val payer = memberMap[exp.paidByMemberId]?.name ?: "Someone"
            val dateStr = remember(exp.date) {
                Instant.ofEpochMilli(exp.date).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("MMM d, hh:mm a", Locale.US))
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(enabled = !exp.isSettlement) { onEdit(exp) },
                shape = RoundedCornerShape(20.dp),
                color = if (exp.isSettlement) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CategoryAvatar(categoryName = exp.category, size = 42.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = exp.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val splitLabel = if (exp.isSettlement) "Settlement" else "$payer paid · ${exp.splitMode}"
                        Text(
                            text = "$splitLabel · $dateStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (exp.place.isNotBlank() || exp.mirrorToPersonal) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (exp.place.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(exp.place, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                if (exp.mirrorToPersonal) {
                                    Text("In Personal Budget", style = MaterialTheme.typography.labelSmall, color = incomeColor())
                                }
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = CurrencyFormatter.format(exp.amountPrimary, card.group.primaryCurrency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (exp.currencyCode != card.group.primaryCurrency) {
                            Text(
                                text = CurrencyFormatter.format(exp.amountOriginal, exp.currencyCode),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { onDelete(exp.id) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupBalancesTab(
    card: GroupCardModel,
    onQuickSettle: (com.expensu.app.util.GroupSettlementCalc.SettlementSuggestion) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "settle_hdr") {
            Text(
                text = "Suggested Transfers",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (card.suggestions.isEmpty()) {
            item(key = "settled_ok") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = incomeColor())
                        Text("Everyone is completely settled up!", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        } else {
            items(card.suggestions) { s ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${s.fromName} → ${s.toName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = CurrencyFormatter.format(s.amount, card.group.primaryCurrency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(onClick = { onQuickSettle(s) }, shape = CircleShape) {
                            Text("Mark Paid")
                        }
                    }
                }
            }
        }

        item(key = "members_hdr") {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Member Balances",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(card.balances, key = { it.memberId }) { b ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(b.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Paid ${CurrencyFormatter.formatCompact(b.totalPaid, card.group.primaryCurrency)} · Share ${CurrencyFormatter.formatCompact(b.totalOwed, card.group.primaryCurrency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val (label, clr) = when {
                        b.netBalance > 0.01 -> "+${CurrencyFormatter.format(b.netBalance, card.group.primaryCurrency)}" to incomeColor()
                        b.netBalance < -0.01 -> "-${CurrencyFormatter.format(-b.netBalance, card.group.primaryCurrency)}" to expenseColor()
                        else -> "Settled" to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = clr)
                }
            }
        }
    }
}

@Composable
private fun GroupBreakdownTab(card: GroupCardModel) {
    val nonSettlement = remember(card.expenses) { card.expenses.filter { !it.isSettlement } }
    val slices = remember(nonSettlement) {
        nonSettlement.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amountPrimary } }
            .entries
            .sortedByDescending { it.value }
            .mapIndexed { idx, entry ->
                CategorySlice(entry.key, entry.value, ExpensuChartColors[idx % ExpensuChartColors.size])
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (slices.isEmpty()) {
            Text("Add group expenses to see category analytics.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Spending by Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    CategoryDonutChart(
                        slices = slices,
                        currencyCode = card.group.primaryCurrency,
                        centerLabel = "Total",
                        centerValue = CurrencyFormatter.formatCompact(card.totalSpent, card.group.primaryCurrency)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupExpenseEditorSheet(
    group: SplitGroupEntity,
    members: List<GroupMemberEntity>,
    defaultMirror: Boolean,
    existing: GroupExpenseEntity?,
    existingSplits: List<com.expensu.app.data.local.entity.GroupExpenseSplitEntity>,
    onDismiss: () -> Unit,
    onSave: (String, Double, String, Long, String, String, String, String, String, Set<Long>, Map<Long, Double>, Map<Long, Double>, Boolean) -> Unit
) {
    var quickPhrase by remember { mutableStateOf("") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountText by remember { mutableStateOf(existing?.amountOriginal?.toString() ?: "") }
    var currency by remember { mutableStateOf(existing?.currencyCode ?: group.primaryCurrency) }
    var paidById by remember { mutableStateOf(existing?.paidByMemberId ?: members.firstOrNull()?.id ?: 0L) }
    var category by remember { mutableStateOf(existing?.category ?: "Food") }
    var place by remember { mutableStateOf(existing?.place ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var attachmentUri by remember { mutableStateOf(existing?.attachmentUri ?: "") }
    var showReceipt by remember { mutableStateOf(false) }
    var splitMode by remember { mutableStateOf(existing?.splitMode ?: "equal") }
    var mirrorToPersonal by remember { mutableStateOf(existing?.mirrorToPersonal ?: defaultMirror) }

    val selectedMembers = remember {
        mutableStateMapOf<Long, Boolean>().apply {
            val existingIds = existingSplits.map { it.memberId }.toSet()
            members.forEach { m ->
                this[m.id] = if (existingIds.isNotEmpty()) m.id in existingIds else true
            }
        }
    }
    val weightTexts = remember {
        mutableStateMapOf<Long, String>().apply {
            members.forEach { m ->
                val w = existingSplits.firstOrNull { it.memberId == m.id }?.weight ?: 1.0
                this[m.id] = if (w % 1.0 == 0.0) w.toInt().toString() else w.toString()
            }
        }
    }
    val exactTexts = remember {
        mutableStateMapOf<Long, String>().apply {
            members.forEach { m ->
                val amt = existingSplits.firstOrNull { it.memberId == m.id }?.shareAmount
                this[m.id] = amt?.toString() ?: ""
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                val parsed = QuickExpenseParser.parse(spoken)
                quickPhrase = spoken
                parsed.amount?.let { amountText = it.toString() }
                category = parsed.category
                if (parsed.place.isNotBlank()) place = parsed.place
                if (parsed.note.isNotBlank()) title = parsed.note
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) attachmentUri = uri.toString()
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Add Group Expense" else "Edit Group Expense",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = quickPhrase,
                onValueChange = { quickPhrase = it },
                placeholder = { Text("Voice or type \"1200 dinner at Beach Shack\"") },
                singleLine = true,
                shape = CircleShape,
                trailingIcon = {
                    Row {
                        if (quickPhrase.isNotBlank()) {
                            IconButton(onClick = {
                                val parsed = QuickExpenseParser.parse(quickPhrase)
                                parsed.amount?.let { amountText = it.toString() }
                                category = parsed.category
                                if (parsed.place.isNotBlank()) place = parsed.place
                                if (parsed.note.isNotBlank()) title = parsed.note
                            }) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "Auto-fill")
                            }
                        }
                        IconButton(onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            }
                            runCatching { voiceLauncher.launch(intent) }
                        }) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Voice")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.4f)
                )
                if (group.secondaryCurrency != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(group.primaryCurrency, group.secondaryCurrency).forEach { cur ->
                            FilterChip(
                                selected = currency == cur,
                                onClick = { currency = cur },
                                label = { Text(cur) },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Description (e.g. Ferry tickets)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Who paid?", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(members) { m ->
                    FilterChip(
                        selected = paidById == m.id,
                        onClick = { paidById = m.id },
                        label = { Text(m.name) },
                        shape = CircleShape
                    )
                }
            }

            Text("Split method", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("equal" to "Equal", "subset" to "Subset", "shares" to "Shares", "exact" to "Exact")) { (k, label) ->
                    FilterChip(
                        selected = splitMode == k,
                        onClick = { splitMode = k },
                        label = { Text(label) },
                        shape = CircleShape
                    )
                }
            }

            members.forEach { m ->
                val checked = selectedMembers[m.id] ?: true
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Checkbox(checked = checked, onCheckedChange = { selectedMembers[m.id] = it })
                        Text(m.name, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (checked && splitMode == "shares") {
                        OutlinedTextField(
                            value = weightTexts[m.id] ?: "1",
                            onValueChange = { weightTexts[m.id] = it },
                            label = { Text("x") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.width(80.dp)
                        )
                    } else if (checked && splitMode == "exact") {
                        OutlinedTextField(
                            value = exactTexts[m.id] ?: "",
                            onValueChange = { exactTexts[m.id] = it },
                            label = { Text(group.primaryCurrency) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.width(105.dp)
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CategoryCatalog.expenseCategories) { cat ->
                    FilterChip(
                        selected = category == cat.name,
                        onClick = { category = cat.name },
                        label = { Text(cat.name) },
                        shape = CircleShape
                    )
                }
            }

            OutlinedTextField(
                value = place,
                onValueChange = { place = it },
                label = { Text("Place (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Count my share in personal budget", style = MaterialTheme.typography.titleSmall)
                    Text("Syncs your portion with Today's Safe-to-Spend", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = mirrorToPersonal, onCheckedChange = { mirrorToPersonal = it })
            }

            AssistChip(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                label = { Text(if (attachmentUri.isBlank()) "Attach Receipt Photo" else "Receipt Attached") },
                leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                shape = CircleShape
            )

            if (attachmentUri.isNotBlank()) {
                TextButton(onClick = { showReceipt = true }) { Text("View Receipt") }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                val amt = MoneyParser.parse(amountText) ?: 0.0
                Button(
                    onClick = {
                        val activeIds = selectedMembers.filterValues { it }.keys
                        val weights = weightTexts.mapValues { MoneyParser.parse(it.value) ?: 1.0 }
                        val exacts = exactTexts.mapValues { MoneyParser.parse(it.value) ?: 0.0 }
                        onSave(title, amt, currency, paidById, category, place, note, attachmentUri, splitMode, activeIds, weights, exacts, mirrorToPersonal)
                    },
                    enabled = amt > 0.0 && selectedMembers.any { it.value },
                    shape = CircleShape
                ) {
                    Text("Save")
                }
            }
        }
    }

    if (showReceipt && attachmentUri.isNotBlank()) {
        ReceiptDialog(uriString = attachmentUri, onDismiss = { showReceipt = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordPaymentSheet(
    group: SplitGroupEntity,
    members: List<GroupMemberEntity>,
    onDismiss: () -> Unit,
    onRecord: (Long, Long, Double) -> Unit
) {
    var fromId by remember { mutableStateOf(members.firstOrNull()?.id ?: 0L) }
    var toId by remember { mutableStateOf(members.lastOrNull()?.id ?: 0L) }
    var amountText by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Record Direct Payment", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Payer", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(members) { m ->
                    FilterChip(selected = fromId == m.id, onClick = { fromId = m.id }, label = { Text(m.name) }, shape = CircleShape)
                }
            }
            Text("Recipient", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(members) { m ->
                    FilterChip(selected = toId == m.id, onClick = { toId = m.id }, label = { Text(m.name) }, shape = CircleShape)
                }
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (${group.primaryCurrency})") },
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
                val amt = MoneyParser.parse(amountText) ?: 0.0
                Button(
                    onClick = { onRecord(fromId, toId, amt) },
                    enabled = amt > 0.0 && fromId != toId,
                    shape = CircleShape
                ) {
                    Text("Record")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMemberSheet(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Add Participant", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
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
                Button(onClick = { onAdd(name) }, enabled = name.isNotBlank(), shape = CircleShape) {
                    Text("Add")
                }
            }
        }
    }
}
