package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A money account the user tracks (bank, cash, card, UPI, wallet).
 * Balance is derived from [openingBalance] plus linked transactions.
 */
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String = "Cash",
    val openingBalance: Double = 0.0,
    val colorIndex: Int = 0,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        val TYPES = listOf("Cash", "Bank", "Card", "UPI", "Wallet")
    }
}
