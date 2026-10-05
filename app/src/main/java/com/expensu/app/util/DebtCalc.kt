package com.expensu.app.util

import com.expensu.app.data.local.entity.DebtEntity
import com.expensu.app.data.local.entity.DebtPaymentEntity
import kotlin.math.max

/**
 * Pure interest/owed math for the debts ledger.
 *
 * Field mapping onto [DebtEntity]:
 * - personName  -> [DebtEntity.name]
 * - type        -> [DebtEntity.type]: "lent" (receivable) | "borrowed" (payable).
 *   Legacy/alternate spellings "lend"/"borrow" are accepted wherever a type is read.
 * - hasInterest -> interestRate != null && interestRate > 0
 * - ratePercent -> interestRate
 * - rateMode    -> interestType: "one-time" | "per-month-simple"
 *
 * Formula:
 *   owed = principal + interest - sum(payments)
 *   interest = 0 when no rate, else principal * ratePercent / 100 * multiplier
 *   multiplier = monthsElapsed (per-month-simple) else 1 (one-time)
 *
 * monthsElapsed = whole 30-day periods between startDate and now, min 0.
 */
object DebtCalc {

    const val RATE_MODE_ONE_TIME = "one-time"
    const val RATE_MODE_PER_MONTH = "per-month-simple"

    /** 30-day month in millis; simple-interest elapsed periods. */
    const val MONTH_MILLIS = 30L * 24 * 60 * 60 * 1000

    fun normalizeType(type: String): String = when (type.trim().lowercase()) {
        "lend", "lent", "lent-out", "receivable" -> "lent"
        "borrow", "borrowed", "payable" -> "borrowed"
        else -> type
    }

    fun hasInterest(debt: DebtEntity): Boolean =
        (debt.interestRate ?: 0.0) > 0.0

    fun ratePercent(debt: DebtEntity): Double = debt.interestRate ?: 0.0

    fun rateMode(debt: DebtEntity): String =
        debt.interestType?.takeIf { it.isNotBlank() } ?: RATE_MODE_ONE_TIME

    fun monthsElapsed(startDate: Long, now: Long = System.currentTimeMillis()): Int {
        if (now <= startDate) return 0
        return max(0, ((now - startDate) / MONTH_MILLIS).toInt())
    }

    fun interest(debt: DebtEntity, now: Long = System.currentTimeMillis()): Double {
        val rate = ratePercent(debt)
        if (rate <= 0.0) return 0.0
        val multiplier = if (rateMode(debt) == RATE_MODE_PER_MONTH) {
            monthsElapsed(debt.startDate, now).toDouble()
        } else {
            1.0
        }
        return debt.principal * rate / 100.0 * multiplier
    }

    fun paidTotal(payments: List<DebtPaymentEntity>): Double =
        payments.sumOf { it.amount }

    /** Total still owed (principal + interest - payments). May be <= 0 when overpaid. */
    fun owed(
        debt: DebtEntity,
        payments: List<DebtPaymentEntity>,
        now: Long = System.currentTimeMillis()
    ): Double = debt.principal + interest(debt, now) - paidTotal(payments)

    /** Remaining clamped at zero for display. */
    fun remaining(
        debt: DebtEntity,
        payments: List<DebtPaymentEntity>,
        now: Long = System.currentTimeMillis()
    ): Double = max(0.0, owed(debt, payments, now))

    fun isSettled(
        debt: DebtEntity,
        payments: List<DebtPaymentEntity>,
        now: Long = System.currentTimeMillis()
    ): Boolean = debt.isSettled || owed(debt, payments, now) <= 0.009
}
