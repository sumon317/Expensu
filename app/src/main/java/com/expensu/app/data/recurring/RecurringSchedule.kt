package com.expensu.app.data.recurring

import com.expensu.app.data.local.entity.RecurringEntity
import java.time.Instant
import java.time.ZoneId

/**
 * Pure date math for recurring templates.
 *
 * A template has no stored nextDue column: the next due is derived as
 * [RecurringEntity.startDate] when it never ran, otherwise advance(lastRun)
 * by one [RecurringEntity.frequency] step. The worker posts every due
 * occurrence <= today and persists the newest posted date in lastRun.
 */
object RecurringSchedule {
    const val DAILY = "daily"
    const val WEEKLY = "weekly"
    const val MONTHLY = "monthly"
    const val YEARLY = "yearly"

    val FREQUENCIES = listOf(DAILY, WEEKLY, MONTHLY, YEARLY)

    fun advance(millis: Long, frequency: String): Long {
        val zone = ZoneId.systemDefault()
        val zdt = Instant.ofEpochMilli(millis).atZone(zone)
        val next = when (frequency.lowercase()) {
            DAILY -> zdt.plusDays(1)
            WEEKLY -> zdt.plusWeeks(1)
            YEARLY -> zdt.plusYears(1)
            else -> zdt.plusMonths(1) // monthly (default)
        }
        return next.toInstant().toEpochMilli()
    }

    /** Earliest unpaid due date for a template (may be in the past = overdue). */
    fun nextDue(entity: RecurringEntity): Long {
        val last = entity.lastRun
        return if (last == null) entity.startDate else advance(last, entity.frequency)
    }

    /** Inverse of [advance]: the anchor whose next due is exactly [millis]. */
    fun rewind(millis: Long, frequency: String): Long {
        val zone = ZoneId.systemDefault()
        val zdt = Instant.ofEpochMilli(millis).atZone(zone)
        val prev = when (frequency.lowercase()) {
            DAILY -> zdt.minusDays(1)
            WEEKLY -> zdt.minusWeeks(1)
            YEARLY -> zdt.minusYears(1)
            else -> zdt.minusMonths(1) // monthly (default)
        }
        return prev.toInstant().toEpochMilli()
    }

    /** Start of tomorrow (exclusive upper bound for "due <= today"). */
    fun startOfTomorrow(now: Long = System.currentTimeMillis()): Long {
        val zone = ZoneId.systemDefault()
        return Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            .plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }
}
