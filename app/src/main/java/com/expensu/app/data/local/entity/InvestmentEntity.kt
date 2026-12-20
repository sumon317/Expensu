package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Offline investment / asset holding for Fold-inspired Net Worth & Portfolio tracking.
 * Covers Mutual Funds, Stocks/ETF, EPF, NPS, FD, PPF, RD, Gold, Property, Vehicle, Crypto, Other.
 */
@Entity(
    tableName = "investments",
    indices = [Index("assetType"), Index("profileId")]
)
data class InvestmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val assetType: String = "Mutual Fund",
    val institution: String = "",
    val investedAmount: Double,
    val currentValue: Double,
    val units: Double = 0.0,
    val interestRate: Double? = null,
    val maturityDate: Long? = null,
    val note: String = "",
    val ticker: String = "",
    val dayPnl: Double? = null,
    val dayChangePct: Double? = null,
    val profileId: Long = 1L,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val profitLoss: Double get() = currentValue - investedAmount
    val returnPct: Double get() = if (investedAmount > 0.0) ((currentValue - investedAmount) / investedAmount) * 100.0 else 0.0

    companion object {
        val ASSET_TYPES = listOf(
            "Mutual Fund", "Stocks/ETF", "EPF", "NPS",
            "FD", "PPF", "RD", "Gold",
            "Property", "Vehicle", "Crypto", "Other"
        )
    }
}
