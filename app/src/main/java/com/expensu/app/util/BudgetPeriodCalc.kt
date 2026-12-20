package com.expensu.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.max

/**
 * Pure date, budget pacing, and anchored recurrence schedule calculations.
 */
object BudgetPeriodCalc {

    const val DAILY = "daily"
    const val WEEKLY = "weekly"
    const val BIWEEKLY = "biweekly"
    const val MONTHLY = "monthly"
    const val CUSTOM = "custom"

    const val FREQ_WEEKLY = "weekly"
    const val FREQ_BIWEEKLY = "biweekly"
    const val FREQ_MONTHLY = "monthly"
    const val FREQ_YEARLY = "yearly"

    enum class PaceHealth(val label: String) {
        THRIVING("Thriving"),
        ON_TRACK("On Track"),
        TIGHT("Watch Pace"),
        OVER_BUDGET("Over Budget"),
        NO_BUDGET("No Budget Set")
    }

    data class PeriodSummary(
        val totalBudget: Double,
        val totalSpent: Double,
        val totalIncome: Double,
        val spentToday: Double,
        val remainingBudget: Double,
        val dailySafeToSpend: Double,
        val todayRemaining: Double,
        val dailyAverage: Double,
        val daysTotal: Int,
        val daysElapsed: Int,
        val daysRemaining: Int,
        val usedFraction: Float,
        val projectedRunOutDays: Int?,
        val paceHealth: PaceHealth
    )

    fun boundsFor(
        periodType: String,
        referenceMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        val today = Instant.ofEpochMilli(referenceMillis).atZone(zone).toLocalDate()
        val start: LocalDate
        val end: LocalDate
        when (periodType) {
            DAILY -> {
                start = today
                end = today.plusDays(1)
            }
            WEEKLY -> {
                // Monday-start week
                val offset = today.dayOfWeek.value - 1L
                start = today.minusDays(offset)
                end = start.plusWeeks(1)
            }
            BIWEEKLY -> {
                val offset = today.dayOfWeek.value - 1L
                start = today.minusDays(offset)
                end = start.plusWeeks(2)
            }
            else -> {
                val ym = YearMonth.from(today)
                start = ym.atDay(1)
                end = ym.plusMonths(1).atDay(1)
            }
        }
        return start.atStartOfDay(zone).toInstant().toEpochMilli() to
            end.atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun summarizePeriod(
        budgetAmount: Double,
        startMillis: Long,
        endMillis: Long,
        spentInPeriod: Double,
        incomeInPeriod: Double,
        spentToday: Double,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): PeriodSummary {
        val startDate = Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate()
        val endDate = Instant.ofEpochMilli(endMillis).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()

        val daysTotal = max(1, ChronoUnit.DAYS.between(startDate, endDate).toInt())
        val rawElapsed = ChronoUnit.DAYS.between(startDate, today).toInt() + 1
        val daysElapsed = rawElapsed.coerceIn(1, daysTotal)
        val daysRemaining = max(1, ChronoUnit.DAYS.between(today, endDate).toInt())

        val remaining = budgetAmount - spentInPeriod
        val dailyAvg = spentInPeriod / daysElapsed.toDouble()

        if (budgetAmount <= 0.0) {
            return PeriodSummary(
                totalBudget = 0.0,
                totalSpent = spentInPeriod,
                totalIncome = incomeInPeriod,
                spentToday = spentToday,
                remainingBudget = 0.0,
                dailySafeToSpend = 0.0,
                todayRemaining = 0.0,
                dailyAverage = dailyAvg,
                daysTotal = daysTotal,
                daysElapsed = daysElapsed,
                daysRemaining = daysRemaining,
                usedFraction = 0f,
                projectedRunOutDays = null,
                paceHealth = PaceHealth.NO_BUDGET
            )
        }

        // Daily safe-to-spend spread evenly over remaining days from remaining + spentToday
        // so overspending today doesn't make yesterday vanish, while keeping remaining / daysRemaining clear:
        val baselinePerDay = max(0.0, (remaining + spentToday) / daysRemaining.toDouble())
        val todayRemaining = baselinePerDay - spentToday
        val dailySafe = max(0.0, remaining / daysRemaining.toDouble())
        val usedFraction = (spentInPeriod / budgetAmount).toFloat().coerceAtLeast(0f)

        val expectedFraction = daysElapsed.toFloat() / daysTotal.toFloat()
        val paceHealth = when {
            remaining < 0.0 -> PaceHealth.OVER_BUDGET
            usedFraction > expectedFraction + 0.15f || usedFraction > 0.88f -> PaceHealth.TIGHT
            usedFraction <= expectedFraction * 0.85f -> PaceHealth.THRIVING
            else -> PaceHealth.ON_TRACK
        }

        val projectedRunOutDays = if (dailyAvg > 0.0 && remaining > 0.0) {
            (remaining / dailyAvg).toInt().coerceAtLeast(1)
        } else null

        return PeriodSummary(
            totalBudget = budgetAmount,
            totalSpent = spentInPeriod,
            totalIncome = incomeInPeriod,
            spentToday = spentToday,
            remainingBudget = remaining,
            dailySafeToSpend = dailySafe,
            todayRemaining = todayRemaining,
            dailyAverage = dailyAvg,
            daysTotal = daysTotal,
            daysElapsed = daysElapsed,
            daysRemaining = daysRemaining,
            usedFraction = usedFraction,
            projectedRunOutDays = projectedRunOutDays,
            paceHealth = paceHealth
        )
    }

    /**
     * Anchored recurrence progression so a 31st-of-month bill advances
     * Jan 31 -> Feb 28 -> Mar 31 -> Apr 30 without ever permanently drifting.
     */
    fun nextDueFrom(
        anchorMillis: Long,
        lastRunMillis: Long?,
        frequency: String,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        if (lastRunMillis == null) return anchorMillis
        // A run date in the future is corrupt (bad import): clamp it instead of chasing it.
        val effectiveLastRun = lastRunMillis.coerceAtMost(System.currentTimeMillis())
        if (effectiveLastRun < anchorMillis) return anchorMillis
        val anchorZdt = Instant.ofEpochMilli(anchorMillis).atZone(zone)
        val lastZdt = Instant.ofEpochMilli(effectiveLastRun).atZone(zone)
        // Compute the step directly instead of iterating: a corrupt lastRunDate
        // must never spin the main thread.
        var step = when (frequency) {
            FREQ_WEEKLY -> ChronoUnit.WEEKS.between(anchorZdt, lastZdt) + 1
            FREQ_BIWEEKLY -> ChronoUnit.WEEKS.between(anchorZdt, lastZdt) / 2 + 1
            FREQ_YEARLY -> ChronoUnit.YEARS.between(anchorZdt, lastZdt) + 1
            else -> ChronoUnit.MONTHS.between(anchorZdt, lastZdt) + 1
        }.coerceAtLeast(1L)
        // Month-end clamping can make `between` undercount by one; correct at most twice.
        repeat(3) {
            val candidateZdt = when (frequency) {
                FREQ_WEEKLY -> anchorZdt.plusWeeks(step)
                FREQ_BIWEEKLY -> anchorZdt.plusWeeks(step * 2)
                FREQ_YEARLY -> anchorZdt.plusYears(step)
                else -> anchorZdt.plusMonths(step)
            }
            val candidate = runCatching { candidateZdt.toInstant().toEpochMilli() }.getOrNull()
            if (candidate != null && candidate > effectiveLastRun) return candidate
            step++
        }
        return anchorMillis
    }

    /** Computes the next upcoming due date for a credit card given its billing due day (1..31). */
    fun nextCreditCardDueMillis(
        dueDay: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val currentMonthYm = YearMonth.from(today)
        val clampedCurrent = dueDay.coerceIn(1, currentMonthYm.lengthOfMonth())
        val candidate = currentMonthYm.atDay(clampedCurrent)
        val target = if (!candidate.isBefore(today)) {
            candidate
        } else {
            val nextYm = currentMonthYm.plusMonths(1)
            nextYm.atDay(dueDay.coerceIn(1, nextYm.lengthOfMonth()))
        }
        return target.atStartOfDay(zone).toInstant().toEpochMilli()
    }
}
