package com.expensu.app.util

import kotlin.math.abs
import kotlin.math.min

/**
 * Pure group expense splitting & minimum-cash-flow debt settlement calculator.
 */
object GroupSettlementCalc {

    data class MemberBalance(
        val memberId: Long,
        val name: String,
        val totalPaid: Double,
        val totalOwed: Double,
        /** Positive = owed money by the group; negative = owes money to the group. */
        val netBalance: Double
    )

    data class SettlementSuggestion(
        val fromMemberId: Long,
        val fromName: String,
        val toMemberId: Long,
        val toName: String,
        val amount: Double
    )

    data class ExpenseInput(
        val paidByMemberId: Long,
        val amountPrimary: Double,
        val isSettlement: Boolean,
        val splits: List<SplitShare>
    )

    data class SplitShare(
        val memberId: Long,
        val shareAmount: Double
    )

    /** Splits an amount equally across selected member IDs, rounding cents onto the first member cleanly. */
    fun splitEqually(totalAmount: Double, memberIds: List<Long>): Map<Long, Double> {
        if (memberIds.isEmpty() || totalAmount <= 0.0) return emptyMap()
        val totalCents = kotlin.math.round(totalAmount * 100.0).toLong()
        val count = memberIds.size.toLong()
        val baseCents = totalCents / count
        val remainder = (totalCents % count).toInt()
        return memberIds.mapIndexed { idx, id ->
            val cents = baseCents + if (idx < remainder) 1L else 0L
            id to (cents / 100.0)
        }.toMap()
    }

    /** Splits an amount proportionally by positive weights (shares). */
    fun splitByShares(totalAmount: Double, weights: Map<Long, Double>): Map<Long, Double> {
        val positive = weights.filterValues { it > 0.0 }
        val weightSum = positive.values.sum()
        if (positive.isEmpty() || weightSum <= 0.0 || totalAmount <= 0.0) return emptyMap()
        val totalCents = kotlin.math.round(totalAmount * 100.0).toLong()
        val entries = positive.entries.toList()
        var allocated = 0L
        val result = linkedMapOf<Long, Double>()
        entries.forEachIndexed { index, (memberId, weight) ->
            val cents = if (index == entries.lastIndex) {
                (totalCents - allocated).coerceAtLeast(0L)
            } else {
                kotlin.math.round(totalCents * (weight / weightSum)).toLong()
            }
            allocated += cents
            result[memberId] = cents / 100.0
        }
        return result
    }

    fun calculateBalances(
        members: List<Pair<Long, String>>,
        expenses: List<ExpenseInput>
    ): List<MemberBalance> {
        val paidMap = mutableMapOf<Long, Double>()
        val owedMap = mutableMapOf<Long, Double>()
        val netMap = mutableMapOf<Long, Double>()

        members.forEach { (id, _) ->
            paidMap[id] = 0.0
            owedMap[id] = 0.0
            netMap[id] = 0.0
        }

        expenses.forEach { exp ->
            if (!exp.isSettlement) {
                paidMap[exp.paidByMemberId] = (paidMap[exp.paidByMemberId] ?: 0.0) + exp.amountPrimary
            }
            netMap[exp.paidByMemberId] = (netMap[exp.paidByMemberId] ?: 0.0) + exp.amountPrimary
            exp.splits.forEach { split ->
                if (!exp.isSettlement) {
                    owedMap[split.memberId] = (owedMap[split.memberId] ?: 0.0) + split.shareAmount
                }
                netMap[split.memberId] = (netMap[split.memberId] ?: 0.0) - split.shareAmount
            }
        }

        return members.map { (id, name) ->
            MemberBalance(
                memberId = id,
                name = name,
                totalPaid = paidMap[id] ?: 0.0,
                totalOwed = owedMap[id] ?: 0.0,
                netBalance = roundCents(netMap[id] ?: 0.0)
            )
        }
    }

    /** Greedy min-cash-flow simplification minimizing total settlement transfers. */
    fun simplifyDebts(balances: List<MemberBalance>): List<SettlementSuggestion> {
        val epsilon = 0.01
        val debtors = balances
            .filter { it.netBalance < -epsilon }
            .map { it.memberId to it.name to abs(it.netBalance) }
            .sortedByDescending { it.second }
            .toMutableList()
        val creditors = balances
            .filter { it.netBalance > epsilon }
            .map { it.memberId to it.name to it.netBalance }
            .sortedByDescending { it.second }
            .toMutableList()

        val suggestions = mutableListOf<SettlementSuggestion>()
        var dIdx = 0
        var cIdx = 0
        while (dIdx < debtors.size && cIdx < creditors.size) {
            val (debtorInfo, debtAmt) = debtors[dIdx]
            val (creditorInfo, creditAmt) = creditors[cIdx]
            val settle = roundCents(min(debtAmt, creditAmt))
            if (settle >= epsilon) {
                suggestions += SettlementSuggestion(
                    fromMemberId = debtorInfo.first,
                    fromName = debtorInfo.second,
                    toMemberId = creditorInfo.first,
                    toName = creditorInfo.second,
                    amount = settle
                )
            }
            val newDebt = roundCents(debtAmt - settle)
            val newCredit = roundCents(creditAmt - settle)
            if (newDebt < epsilon) dIdx++ else debtors[dIdx] = debtorInfo to newDebt
            if (newCredit < epsilon) cIdx++ else creditors[cIdx] = creditorInfo to newCredit
        }
        return suggestions
    }

    private fun roundCents(value: Double): Double =
        kotlin.math.round(value * 100.0) / 100.0
}
