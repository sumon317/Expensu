package com.expensu.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.expensu.app.data.local.entity.GroupExpenseEntity
import com.expensu.app.data.local.entity.GroupExpenseSplitEntity
import com.expensu.app.data.local.entity.GroupMemberEntity
import com.expensu.app.data.local.entity.SplitGroupEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SplitGroupDao {
    @Query("SELECT * FROM split_groups ORDER BY isArchived ASC, createdAt DESC")
    fun observeAllGroups(): Flow<List<SplitGroupEntity>>

    @Query("SELECT * FROM split_groups WHERE id = :groupId")
    fun observeGroup(groupId: Long): Flow<SplitGroupEntity?>

    @Query("SELECT * FROM group_members WHERE groupId = :groupId ORDER BY isMe DESC, id ASC")
    fun observeMembers(groupId: Long): Flow<List<GroupMemberEntity>>

    @Query("SELECT * FROM group_members")
    fun observeAllMembers(): Flow<List<GroupMemberEntity>>

    @Query("SELECT * FROM group_expenses WHERE groupId = :groupId ORDER BY date DESC, id DESC")
    fun observeExpenses(groupId: Long): Flow<List<GroupExpenseEntity>>

    @Query("SELECT * FROM group_expenses ORDER BY date DESC, id DESC")
    fun observeAllExpenses(): Flow<List<GroupExpenseEntity>>

    @Query("SELECT * FROM group_expense_splits WHERE expenseId IN (SELECT id FROM group_expenses WHERE groupId = :groupId)")
    fun observeSplitsForGroup(groupId: Long): Flow<List<GroupExpenseSplitEntity>>

    @Query("SELECT * FROM group_expense_splits")
    fun observeAllSplits(): Flow<List<GroupExpenseSplitEntity>>

    @Query("SELECT * FROM split_groups WHERE id = :groupId")
    suspend fun getGroupOnce(groupId: Long): SplitGroupEntity?

    @Query("SELECT * FROM split_groups")
    suspend fun getAllGroupsOnce(): List<SplitGroupEntity>

    @Query("SELECT * FROM group_members WHERE groupId = :groupId")
    suspend fun getMembersOnce(groupId: Long): List<GroupMemberEntity>

    @Query("SELECT * FROM group_members")
    suspend fun getAllMembersOnce(): List<GroupMemberEntity>

    @Query("SELECT * FROM group_expenses WHERE groupId = :groupId ORDER BY date DESC")
    suspend fun getExpensesOnce(groupId: Long): List<GroupExpenseEntity>

    @Query("SELECT * FROM group_expenses")
    suspend fun getAllExpensesOnce(): List<GroupExpenseEntity>

    @Query("SELECT * FROM group_expense_splits WHERE expenseId = :expenseId")
    suspend fun getSplitsForExpenseOnce(expenseId: Long): List<GroupExpenseSplitEntity>

    @Query("SELECT * FROM group_expense_splits")
    suspend fun getAllSplitsOnce(): List<GroupExpenseSplitEntity>

    @Query("SELECT * FROM group_expenses WHERE id = :expenseId")
    suspend fun getExpenseById(expenseId: Long): GroupExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: SplitGroupEntity): Long

    @Update
    suspend fun updateGroup(group: SplitGroupEntity)

    @Query("DELETE FROM split_groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: GroupMemberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<GroupMemberEntity>): List<Long>

    @Query("DELETE FROM group_members WHERE id = :memberId")
    suspend fun deleteMemberById(memberId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: GroupExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSplits(splits: List<GroupExpenseSplitEntity>)

    @Query("DELETE FROM group_expense_splits WHERE expenseId = :expenseId")
    suspend fun deleteSplitsForExpense(expenseId: Long)

    @Query("DELETE FROM group_expenses WHERE id = :expenseId")
    suspend fun deleteExpenseById(expenseId: Long)

    @Transaction
    suspend fun saveExpenseWithSplits(
        expense: GroupExpenseEntity,
        splits: List<GroupExpenseSplitEntity>
    ): Long {
        val id = upsertExpense(expense)
        deleteSplitsForExpense(id)
        insertSplits(splits.map { it.copy(expenseId = id) })
        return id
    }

    @Query("DELETE FROM split_groups")
    suspend fun deleteAllGroups()
}
