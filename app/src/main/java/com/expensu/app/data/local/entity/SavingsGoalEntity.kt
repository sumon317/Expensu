package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Savings goal with target amount, saved progress, optional deadline, and linked account.
 */
@Entity(
    tableName = "savings_goals",
    indices = [Index("profileId")]
)
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "🎯",
    val targetAmount: Double,
    val savedAmount: Double = 0.0,
    val deadlineDate: Long? = null,
    val linkedAccountId: Long? = null,
    val colorIndex: Int = 0,
    val profileId: Long = 1L,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
