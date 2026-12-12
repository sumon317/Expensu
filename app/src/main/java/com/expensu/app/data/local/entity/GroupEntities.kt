package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "split_groups",
    indices = [Index("isArchived"), Index("createdAt")]
)
data class SplitGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "✈️",
    val tintIndex: Int = 0,
    val primaryCurrency: String = "INR",
    val secondaryCurrency: String? = null,
    val exchangeRate: Double = 1.0,
    val budgetAmount: Double? = null,
    val budgetPeriodType: String = "total",
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
)

@Entity(
    tableName = "group_members",
    foreignKeys = [
        ForeignKey(
            entity = SplitGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupId")]
)
data class GroupMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val name: String,
    val isMe: Boolean = false
)

@Entity(
    tableName = "group_expenses",
    foreignKeys = [
        ForeignKey(
            entity = SplitGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupId"), Index("date"), Index("paidByMemberId")]
)
data class GroupExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val title: String,
    val amountOriginal: Double,
    val currencyCode: String,
    val amountPrimary: Double,
    val paidByMemberId: Long,
    val category: String = "Food",
    val date: Long,
    val place: String = "",
    val note: String = "",
    val attachmentUri: String = "",
    val isSettlement: Boolean = false,
    val splitMode: String = "equal",
    val mirrorToPersonal: Boolean = false
)

@Entity(
    tableName = "group_expense_splits",
    foreignKeys = [
        ForeignKey(
            entity = GroupExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = GroupMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("expenseId"), Index("memberId")]
)
data class GroupExpenseSplitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expenseId: Long,
    val memberId: Long,
    val shareAmount: Double,
    val weight: Double = 1.0
)
