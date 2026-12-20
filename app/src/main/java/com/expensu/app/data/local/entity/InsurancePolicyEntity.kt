package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Insurance policy record (Health, Term Life, Vehicle, Home) with renewal tracking.
 * Inspired by Fold's insurance hub.
 */
@Entity(
    tableName = "insurance_policies",
    indices = [Index("renewalDate"), Index("profileId")]
)
data class InsurancePolicyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val policyType: String = "Health",
    val insurer: String = "",
    val policyNumber: String = "",
    val sumAssured: Double,
    val premiumAmount: Double,
    val frequency: String = "yearly",
    val renewalDate: Long,
    val note: String = "",
    val profileId: Long = 1L,
    val isActive: Boolean = true
) {
    companion object {
        val POLICY_TYPES = listOf("Health", "Term Life", "Vehicle", "Home", "Other")
        val FREQUENCIES = listOf("monthly", "quarterly", "half_yearly", "yearly")
    }
}
