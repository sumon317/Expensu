package com.expensu.app.ui.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.GroupExpenseEntity
import com.expensu.app.data.local.entity.GroupExpenseSplitEntity
import com.expensu.app.data.local.entity.GroupMemberEntity
import com.expensu.app.data.local.entity.SplitGroupEntity
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.SplitGroupRepository
import com.expensu.app.util.CsvExporter
import com.expensu.app.util.GroupSettlementCalc
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GroupCardModel(
    val group: SplitGroupEntity,
    val members: List<GroupMemberEntity>,
    val expenses: List<GroupExpenseEntity>,
    val splitsByExpense: Map<Long, List<GroupExpenseSplitEntity>>,
    val totalSpent: Double,
    val myNetBalance: Double,
    val balances: List<GroupSettlementCalc.MemberBalance>,
    val suggestions: List<GroupSettlementCalc.SettlementSuggestion>
)

data class GroupsUiState(
    val defaultCurrency: String = "INR",
    val myName: String = "Me",
    val autoMirrorDefault: Boolean = true,
    val groups: List<GroupCardModel> = emptyList()
)

@HiltViewModel
class GroupsViewModel @Inject constructor(
    private val groupRepo: SplitGroupRepository,
    settingsRepo: SettingsRepository
) : ViewModel() {

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast

    val uiState: StateFlow<GroupsUiState> = combine(
        groupRepo.observeAllGroups(),
        groupRepo.observeAllMembers(),
        groupRepo.observeAllExpenses(),
        groupRepo.observeAllSplits(),
        settingsRepo.settingsFlow
    ) { groups, members, expenses, splits, settings ->
        val membersByGroup = members.groupBy { it.groupId }
        val expensesByGroup = expenses.groupBy { it.groupId }
        val splitsByExpense = splits.groupBy { it.expenseId }

        val cards = groups.map { g ->
            val gMembers = membersByGroup[g.id].orEmpty()
            val gExpenses = expensesByGroup[g.id].orEmpty()
            val calcInputs = gExpenses.map { e ->
                GroupSettlementCalc.ExpenseInput(
                    paidByMemberId = e.paidByMemberId,
                    amountPrimary = e.amountPrimary,
                    isSettlement = e.isSettlement,
                    splits = splitsByExpense[e.id].orEmpty().map { s ->
                        GroupSettlementCalc.SplitShare(s.memberId, s.shareAmount)
                    }
                )
            }
            val balances = GroupSettlementCalc.calculateBalances(
                gMembers.map { it.id to it.name },
                calcInputs
            )
            val suggestions = GroupSettlementCalc.simplifyDebts(balances)
            val me = gMembers.firstOrNull { it.isMe }
            val myNet = balances.firstOrNull { it.memberId == me?.id }?.netBalance ?: 0.0
            val totalSpent = gExpenses.filter { !it.isSettlement }.sumOf { it.amountPrimary }

            GroupCardModel(
                group = g,
                members = gMembers,
                expenses = gExpenses,
                splitsByExpense = splitsByExpense.filterKeys { expId -> gExpenses.any { it.id == expId } },
                totalSpent = totalSpent,
                myNetBalance = myNet,
                balances = balances,
                suggestions = suggestions
            )
        }

        GroupsUiState(
            defaultCurrency = settings.currencyCode,
            myName = settings.userName,
            autoMirrorDefault = settings.autoMirrorGroupShare,
            groups = cards
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GroupsUiState())

    fun dismissToast() {
        _toast.value = null
    }

    fun createGroup(
        name: String,
        emoji: String,
        tintIndex: Int,
        primaryCurrency: String,
        secondaryCurrency: String?,
        exchangeRate: Double,
        budgetAmount: Double?,
        memberNames: List<String>
    ) {
        viewModelScope.launch {
            groupRepo.createGroupWithMembers(
                group = SplitGroupEntity(
                    name = name.trim().ifBlank { "Untitled Group" },
                    emoji = emoji,
                    tintIndex = tintIndex,
                    primaryCurrency = primaryCurrency,
                    secondaryCurrency = secondaryCurrency?.takeIf { it.isNotBlank() && it != primaryCurrency },
                    exchangeRate = exchangeRate.takeIf { it > 0.0 } ?: 1.0,
                    budgetAmount = budgetAmount?.takeIf { it > 0.0 }
                ),
                memberNames = memberNames,
                meName = uiState.value.myName
            )
        }
    }

    fun deleteGroup(groupId: Long) {
        viewModelScope.launch {
            groupRepo.deleteGroup(groupId)
        }
    }

    fun toggleArchive(group: SplitGroupEntity) {
        viewModelScope.launch {
            groupRepo.updateGroup(group.copy(isArchived = !group.isArchived))
        }
    }

    fun addMember(groupId: Long, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            groupRepo.addMember(groupId, name.trim())
        }
    }

    fun saveGroupExpense(
        group: SplitGroupEntity,
        members: List<GroupMemberEntity>,
        title: String,
        amountOriginal: Double,
        currencyCode: String,
        paidByMemberId: Long,
        category: String,
        place: String,
        note: String,
        attachmentUri: String,
        splitMode: String,
        selectedMemberIds: Set<Long>,
        weightsByMember: Map<Long, Double>,
        exactByMember: Map<Long, Double>,
        mirrorToPersonal: Boolean,
        editingExpenseId: Long? = null
    ) {
        viewModelScope.launch {
            val amountPrimary = if (currencyCode == group.secondaryCurrency && group.exchangeRate > 0.0) {
                kotlin.math.round(amountOriginal * group.exchangeRate * 100.0) / 100.0
            } else {
                amountOriginal
            }

            val splitMap: Map<Long, Double> = when (splitMode) {
                "shares" -> GroupSettlementCalc.splitByShares(
                    amountPrimary,
                    weightsByMember.filterKeys { it in selectedMemberIds }
                )
                "exact" -> exactByMember.filterKeys { it in selectedMemberIds }.filterValues { it > 0.0 }
                else -> GroupSettlementCalc.splitEqually(amountPrimary, selectedMemberIds.toList())
            }

            val finalSplits = if (splitMap.isEmpty()) {
                GroupSettlementCalc.splitEqually(amountPrimary, members.map { it.id })
            } else {
                splitMap
            }

            val expense = GroupExpenseEntity(
                id = editingExpenseId ?: 0L,
                groupId = group.id,
                title = title.trim().ifBlank { category },
                amountOriginal = amountOriginal,
                currencyCode = currencyCode,
                amountPrimary = amountPrimary,
                paidByMemberId = paidByMemberId,
                category = category,
                date = System.currentTimeMillis(),
                place = place.trim(),
                note = note.trim(),
                attachmentUri = attachmentUri,
                isSettlement = false,
                splitMode = splitMode,
                mirrorToPersonal = mirrorToPersonal
            )

            val splitEntities = finalSplits.map { (mId, share) ->
                GroupExpenseSplitEntity(
                    expenseId = editingExpenseId ?: 0L,
                    memberId = mId,
                    shareAmount = share,
                    weight = weightsByMember[mId] ?: 1.0
                )
            }
            val me = members.firstOrNull { it.isMe }
            groupRepo.saveExpenseWithSplits(
                expense = expense,
                splits = splitEntities,
                groupName = group.name,
                myMemberId = me?.id
            )
        }
    }

    fun recordSettlement(
        group: SplitGroupEntity,
        members: List<GroupMemberEntity>,
        fromMemberId: Long,
        toMemberId: Long,
        amount: Double
    ) {
        if (amount <= 0.0 || fromMemberId == toMemberId) return
        viewModelScope.launch {
            val fromName = members.firstOrNull { it.id == fromMemberId }?.name ?: "Member"
            val toName = members.firstOrNull { it.id == toMemberId }?.name ?: "Member"
            val expense = GroupExpenseEntity(
                groupId = group.id,
                title = "$fromName paid $toName",
                amountOriginal = amount,
                currencyCode = group.primaryCurrency,
                amountPrimary = amount,
                paidByMemberId = fromMemberId,
                category = "Group Split",
                date = System.currentTimeMillis(),
                isSettlement = true,
                splitMode = "exact",
                mirrorToPersonal = false
            )
            val split = listOf(
                GroupExpenseSplitEntity(
                    expenseId = 0L,
                    memberId = toMemberId,
                    shareAmount = amount
                )
            )
            groupRepo.saveExpenseWithSplits(expense, split, group.name, members.firstOrNull { it.isMe }?.id)
            _toast.value = "Settlement recorded"
        }
    }

    fun deleteGroupExpense(expenseId: Long) {
        viewModelScope.launch {
            groupRepo.deleteExpense(expenseId)
        }
    }

    fun importCsvIntoNewGroup(groupName: String, csvText: String) {
        val rows = CsvExporter.parseCsvImport(csvText)
        if (rows.isEmpty()) {
            _toast.value = "No valid rows found in CSV"
            return
        }
        viewModelScope.launch {
            val payerNames = rows.mapNotNull { it.payerName }.distinct()
            val members = (listOf(uiState.value.myName) + payerNames).distinct()
            val gid = groupRepo.createGroupWithMembers(
                group = SplitGroupEntity(
                    name = groupName.trim().ifBlank { "Imported Group" },
                    emoji = "📥",
                    tintIndex = 2,
                    primaryCurrency = uiState.value.defaultCurrency
                ),
                memberNames = members,
                meName = uiState.value.myName
            )
            val count = groupRepo.importCsvRowsIntoGroup(gid, rows, uiState.value.defaultCurrency)
            _toast.value = "Imported $count expenses into $groupName"
        }
    }

    fun buildShareSummary(card: GroupCardModel): String {
        val cur = card.group.primaryCurrency
        val sb = StringBuilder()
        sb.appendLine("${card.group.emoji} ${card.group.name}")
        sb.appendLine("Total Spent: ${com.expensu.app.util.CurrencyFormatter.format(card.totalSpent, cur)}")
        sb.appendLine()
        sb.appendLine("Balances:")
        card.balances.forEach { b ->
            val tag = when {
                b.netBalance > 0.01 -> "+${com.expensu.app.util.CurrencyFormatter.format(b.netBalance, cur)} (owed)"
                b.netBalance < -0.01 -> "-${com.expensu.app.util.CurrencyFormatter.format(-b.netBalance, cur)} (owes)"
                else -> "settled"
            }
            sb.appendLine("• ${b.name}: $tag")
        }
        if (card.suggestions.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Suggested Settle-Up:")
            card.suggestions.forEach { s ->
                sb.appendLine("→ ${s.fromName} pays ${s.toName}: ${com.expensu.app.util.CurrencyFormatter.format(s.amount, cur)}")
            }
        }
        return sb.toString()
    }
}
