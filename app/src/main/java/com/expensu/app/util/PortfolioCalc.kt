package com.expensu.app.util

import com.expensu.app.data.local.entity.InvestmentEntity

data class AssetAllocationSlice(
    val assetType: String,
    val currentValue: Double,
    val investedAmount: Double,
    val sharePct: Double
)

data class PortfolioSummary(
    val totalInvested: Double,
    val totalCurrentValue: Double,
    val totalProfitLoss: Double,
    val returnPct: Double,
    val allocations: List<AssetAllocationSlice>
)

/**
 * Pure portfolio aggregation & asset-class allocation calculator.
 */
object PortfolioCalc {

    fun summarize(investments: List<InvestmentEntity>): PortfolioSummary {
        val totalInvested = investments.sumOf { it.investedAmount }
        val totalCurrent = investments.sumOf { it.currentValue }
        val pnl = totalCurrent - totalInvested
        val pct = if (totalInvested > 0.0) (pnl / totalInvested) * 100.0 else 0.0

        val allocations = investments
            .groupBy { it.assetType }
            .map { (type, list) ->
                val cur = list.sumOf { it.currentValue }
                val inv = list.sumOf { it.investedAmount }
                AssetAllocationSlice(
                    assetType = type,
                    currentValue = cur,
                    investedAmount = inv,
                    sharePct = if (totalCurrent > 0.0) (cur / totalCurrent) * 100.0 else 0.0
                )
            }
            .sortedByDescending { it.currentValue }

        return PortfolioSummary(
            totalInvested = totalInvested,
            totalCurrentValue = totalCurrent,
            totalProfitLoss = pnl,
            returnPct = pct,
            allocations = allocations
        )
    }
}
