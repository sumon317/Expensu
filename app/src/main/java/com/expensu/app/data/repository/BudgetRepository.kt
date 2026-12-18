package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.BudgetPeriodDao
import com.expensu.app.data.local.entity.BudgetPeriodEntity
import com.expensu.app.util.BudgetPeriodCalc
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BudgetRepository @Inject constructor(
    private val dao: BudgetPeriodDao
) {
    fun observeActive(): Flow<BudgetPeriodEntity?> = dao.observeActive()

    fun observeAll(): Flow<List<BudgetPeriodEntity>> = dao.observeAll()

    suspend fun getActiveOnce(): BudgetPeriodEntity? = dao.getActiveOnce()

    /**
     * Starts a new budget period (deactivating any previous active period so it moves to archive).
     */
    suspend fun startPeriod(
        periodType: String,
        budgetAmount: Double,
        customName: String? = null,
        customStartMillis: Long? = null,
        customEndMillis: Long? = null,
        rolloverAmount: Double = 0.0
    ): Long {
        val now = System.currentTimeMillis()
        val (start, end) = if (periodType == BudgetPeriodCalc.CUSTOM && customStartMillis != null && customEndMillis != null && customEndMillis > customStartMillis) {
            customStartMillis to customEndMillis
        } else {
            BudgetPeriodCalc.boundsFor(periodType, now)
        }
        val title = customName?.trim()?.takeIf { it.isNotEmpty() } ?: defaultPeriodLabel(periodType, start)
        dao.deactivateAll()
        return dao.upsert(
            BudgetPeriodEntity(
                name = title,
                periodType = periodType,
                budgetAmount = (budgetAmount + rolloverAmount).coerceAtLeast(0.0),
                startDate = start,
                endDate = end,
                isActive = true,
                rolloverAmount = rolloverAmount
            )
        )
    }

    /**
     * Checks whether the active period has elapsed past [endDate] and transitions automatically
     * into a fresh period of the same type & baseline amount.
     */
    suspend fun ensureCurrentPeriod(defaultAmount: Double = 25000.0): BudgetPeriodEntity {
        val now = System.currentTimeMillis()
        val active = dao.getActiveOnce()
        if (active == null) {
            val id = startPeriod(BudgetPeriodCalc.MONTHLY, defaultAmount)
            return dao.getActiveOnce() ?: BudgetPeriodEntity(
                id = id,
                name = defaultPeriodLabel(BudgetPeriodCalc.MONTHLY, now),
                periodType = BudgetPeriodCalc.MONTHLY,
                budgetAmount = defaultAmount,
                startDate = BudgetPeriodCalc.boundsFor(BudgetPeriodCalc.MONTHLY, now).first,
                endDate = BudgetPeriodCalc.boundsFor(BudgetPeriodCalc.MONTHLY, now).second,
                isActive = true
            )
        }
        if (now >= active.endDate && active.periodType != BudgetPeriodCalc.CUSTOM) {
            val baseBudget = (active.budgetAmount - active.rolloverAmount).coerceAtLeast(0.0)
            startPeriod(active.periodType, baseBudget)
            return dao.getActiveOnce() ?: active
        }
        return active
    }

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun reactivateLatest() = dao.reactivateLatest()

    private fun defaultPeriodLabel(periodType: String, startMillis: Long): String {
        val local = Instant.ofEpochMilli(startMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        return when (periodType) {
            BudgetPeriodCalc.DAILY -> local.format(DateTimeFormatter.ofPattern("MMM d", Locale.US)) + " Daily"
            BudgetPeriodCalc.WEEKLY -> "Week of " + local.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
            BudgetPeriodCalc.BIWEEKLY -> "2 Weeks from " + local.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
            BudgetPeriodCalc.CUSTOM -> "Custom " + local.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
            else -> local.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
        }
    }
}
