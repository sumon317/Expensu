package com.expensu.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupSettlementCalcTest {

    @Test
    fun `equal split preserves cent total`() {
        val split = GroupSettlementCalc.splitEqually(100.0, listOf(1L, 2L, 3L))
        assertEquals(100.0, split.values.sum(), 1e-6)
        assertEquals(33.34, split[1L]!!, 1e-6)
        assertEquals(33.33, split[2L]!!, 1e-6)
        assertEquals(33.33, split[3L]!!, 1e-6)
    }

    @Test
    fun `simplifies multi-member debts and handles settlements`() {
        val members = listOf(1L to "Alice", 2L to "Bob", 3L to "Cara")
        val expenses = listOf(
            GroupSettlementCalc.ExpenseInput(
                paidByMemberId = 1L,
                amountPrimary = 900.0,
                isSettlement = false,
                splits = listOf(
                    GroupSettlementCalc.SplitShare(1L, 300.0),
                    GroupSettlementCalc.SplitShare(2L, 300.0),
                    GroupSettlementCalc.SplitShare(3L, 300.0)
                )
            )
        )

        val balances = GroupSettlementCalc.calculateBalances(members, expenses)
        assertEquals(600.0, balances.first { it.memberId == 1L }.netBalance, 1e-6)
        assertEquals(-300.0, balances.first { it.memberId == 2L }.netBalance, 1e-6)
        assertEquals(-300.0, balances.first { it.memberId == 3L }.netBalance, 1e-6)

        val suggestions = GroupSettlementCalc.simplifyDebts(balances)
        assertEquals(2, suggestions.size)

        // Now Bob pays Alice 300
        val withSettlement = expenses + GroupSettlementCalc.ExpenseInput(
            paidByMemberId = 2L,
            amountPrimary = 300.0,
            isSettlement = true,
            splits = listOf(GroupSettlementCalc.SplitShare(1L, 300.0))
        )
        val after = GroupSettlementCalc.calculateBalances(members, withSettlement)
        assertEquals(0.0, after.first { it.memberId == 2L }.netBalance, 1e-6)
        val remaining = GroupSettlementCalc.simplifyDebts(after)
        assertTrue(remaining.size == 1 && remaining[0].fromMemberId == 3L && remaining[0].amount == 300.0)
    }
}
