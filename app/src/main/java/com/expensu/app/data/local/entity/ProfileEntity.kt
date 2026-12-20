package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Separate ledger book / profile (e.g., Personal, Business, Freelance).
 * Inspired by Paisa's multi-profile books.
 */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "📒",
    val currencyCode: String = "INR",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
