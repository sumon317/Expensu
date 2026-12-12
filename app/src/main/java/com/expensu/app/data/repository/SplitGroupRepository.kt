package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.SplitGroupDao
import com.expensu.app.data.local.dao.TransactionDao
import com.expensu.app.data.local.entity.GroupExpenseEntity
import com.expensu.app.data.local.entity.GroupExpenseSplitEntity
import com.expensu.app.data.local.entity.GroupMemberEntity
import com.expensu.app.data.local.entity.SplitGroupEntity
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.util.CsvExporter
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SplitGroupRepository @Inject constructor(
    private val dao: SplitGroupDao,
    private val transactionDao: TransactionDao
) {
    fun observeAllGroups(): Flow<List<SplitGroupEntity>> = dao.observeAllGroups()
    fun observeGroup(groupId: Long): Flow<SplitGroupEntity?> = dao.observeGroup(groupId)
    fun observeMembers(groupId: Long): Flow<List<GroupMemberEntity>> = dao.observeMembers(groupId)
    fun observeAllMembers(): Flow<List<GroupMemberEntity>> = dao.observeAllMembers()
    fun observeExpenses(groupId: Long): Flow<List<GroupExpenseEntity>> = dao.observeExpenses(groupId)
    fun observeAllExpenses(): Flow<List<GroupExpenseEntity>> = dao.observeAllExpenses()
    fun observeSplitsForGroup(groupId: Long): Flow<List<GroupExpenseSplitEntity>> = dao.observeSplitsForGroup(groupId)
    fun observeAllSplits(): Flow<List<GroupExpenseSplitEntity>> = dao.observeAllSplits()

    suspend fun createGroupWithMembers(
        group: SplitGroupEntity,
        memberNames: List<String>,
        meName: String = "Me"
    ): Long {
        val groupId = dao.upsertGroup(group)
        val cleaned = memberNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val finalNames = if (cleaned.isEmpty()) listOf(meName) else cleaned
        val members = finalNames.mapIndexed { idx, name ->
            val isMe = name.equals(meName, ignoreCase = true) || (idx == 0 && finalNames.none { it.equals(meName, ignoreCase = true) })
            GroupMemberEntity(groupId = groupId, name = name, isMe = isMe)
        }
        dao.insertMembers(members)
        return groupId
    }

    suspend fun updateGroup(group: SplitGroupEntity) = dao.updateGroup(group)

    suspend fun addMember(groupId: Long, name: String, isMe: Boolean = false): Long =
        dao.upsertMember(GroupMemberEntity(groupId = groupId, name = name.trim(), isMe = isMe))

    suspend fun deleteGroup(groupId: Long) {
        val expenses = dao.getExpensesOnce(groupId)
        expenses.forEach { transactionDao.deleteByLinkedGroupExpenseId(it.id) }
        dao.deleteGroupById(groupId)
    }

    suspend fun saveExpenseWithSplits(
        expense: GroupExpenseEntity,
        splits: List<GroupExpenseSplitEntity>,
        groupName: String,
        myMemberId: Long?
    ): Long {
        val expenseId = dao.saveExpenseWithSplits(expense, splits)
        if (expense.mirrorToPersonal && !expense.isSettlement && myMemberId != null) {
            val myShare = splits.firstOrNull { it.memberId == myMemberId }?.shareAmount ?: 0.0
            if (myShare > 0.0) {
                val existing = transactionDao.getByLinkedGroupExpenseId(expenseId)
                transactionDao.upsert(
                    TransactionEntity(
                        id = existing?.id ?: 0L,
                        type = "expense",
                        amount = myShare,
                        date = expense.date,
                        category = expense.category,
                        note = "${expense.title} ($groupName share)",
                        place = expense.place,
                        paymentMethod = "Group Split",
                        attachmentUri = expense.attachmentUri,
                        linkedGroupExpenseId = expenseId
                    )
                )
            } else {
                transactionDao.deleteByLinkedGroupExpenseId(expenseId)
            }
        } else {
            transactionDao.deleteByLinkedGroupExpenseId(expenseId)
        }
        return expenseId
    }

    suspend fun deleteExpense(expenseId: Long) {
        transactionDao.deleteByLinkedGroupExpenseId(expenseId)
        dao.deleteExpenseById(expenseId)
    }

    suspend fun getExpenseById(expenseId: Long): GroupExpenseEntity? = dao.getExpenseById(expenseId)

    suspend fun getSplitsForExpenseOnce(expenseId: Long): List<GroupExpenseSplitEntity> =
        dao.getSplitsForExpenseOnce(expenseId)

    /** Imports Splitwise/CSV rows into a group, creating missing members automatically. */
    suspend fun importCsvRowsIntoGroup(
        groupId: Long,
        rows: List<CsvExporter.ImportedExpenseRow>,
        currencyCode: String
    ): Int {
        if (rows.isEmpty()) return 0
        val existingMembers = dao.getMembersOnce(groupId).toMutableList()
        if (existingMembers.isEmpty()) {
            val meId = dao.upsertMember(GroupMemberEntity(groupId = groupId, name = "Me", isMe = true))
            existingMembers += GroupMemberEntity(id = meId, groupId = groupId, name = "Me", isMe = true)
        }

        var imported = 0
        rows.forEach { row ->
            val payer = if (!row.payerName.isNullOrBlank()) {
                existingMembers.firstOrNull { it.name.equals(row.payerName, ignoreCase = true) }
                    ?: run {
                        val id = dao.upsertMember(GroupMemberEntity(groupId = groupId, name = row.payerName, isMe = false))
                        val created = GroupMemberEntity(id = id, groupId = groupId, name = row.payerName, isMe = false)
                        existingMembers += created
                        created
                    }
            } else {
                existingMembers.first()
            }
            val splitMap = com.expensu.app.util.GroupSettlementCalc.splitEqually(
                row.amount,
                existingMembers.map { it.id }
            )
            val exp = GroupExpenseEntity(
                groupId = groupId,
                title = row.title,
                amountOriginal = row.amount,
                currencyCode = currencyCode,
                amountPrimary = row.amount,
                paidByMemberId = payer.id,
                category = row.category,
                date = row.dateMillis,
                splitMode = "equal"
            )
            val splits = splitMap.map { (memberId, share) ->
                GroupExpenseSplitEntity(expenseId = 0L, memberId = memberId, shareAmount = share)
            }
            dao.saveExpenseWithSplits(exp, splits)
            imported++
        }
        return imported
    }
}
