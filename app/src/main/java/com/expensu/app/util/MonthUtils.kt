package com.expensu.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Month / day helpers. All millis are device-local epoch millis. */
object MonthUtils {
    /** [startInclusive, endExclusive) for the month containing [timeMillis]. */
    fun monthBounds(timeMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        return start to cal.timeInMillis
    }

    fun monthBounds(year: Int, month0Based: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month0Based)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        return start to cal.timeInMillis
    }

    fun shiftMonth(timeMillis: Long, delta: Int): Long {
        val cal = Calendar.getInstance().apply { this.timeInMillis = timeMillis }
        cal.add(Calendar.MONTH, delta)
        return cal.timeInMillis
    }

    fun formatMonthTitle(timeMillis: Long): String =
        SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(timeMillis))

    fun formatDay(dateMillis: Long): String =
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(Date(dateMillis))

    fun dayKey(dateMillis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(dateMillis))

    fun startOfDay(dateMillis: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** Day of month (1..31) for a timestamp, used for chart bucketing. */
    fun dayOfMonth(dateMillis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = dateMillis }.get(Calendar.DAY_OF_MONTH)

    fun daysInMonth(timeMillis: Long): Int =
        Calendar.getInstance().apply { this.timeInMillis = timeMillis }
            .getActualMaximum(Calendar.DAY_OF_MONTH)

    // ---- YYYY-MM month keys (P2 budgets; kept additive) ----

    private val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    private val monthKeyRegex = Regex("""\d{4}-(0[1-9]|1[0-2])""")

    /** YYYY-MM key for a timestamp. */
    fun monthKey(timeMillis: Long = System.currentTimeMillis()): String =
        monthKeyFormat.format(Date(timeMillis))

    fun currentMonthKey(): String = monthKey(System.currentTimeMillis())

    fun isValidMonthKey(month: String): Boolean = monthKeyRegex.matches(month)

    /** [startInclusive, endExclusive) for a YYYY-MM key. Falls back to current month if invalid. */
    fun monthRange(month: String): Pair<Long, Long> {
        if (!isValidMonthKey(month)) return monthBounds(System.currentTimeMillis())
        val year = month.substring(0, 4).toInt()
        val month1Based = month.substring(5, 7).toInt()
        return monthBounds(year, month1Based - 1)
    }

    fun prevMonth(month: String): String {
        val (start, _) = monthRange(month)
        return monthKey(shiftMonth(start, -1))
    }

    fun nextMonth(month: String): String {
        val (start, _) = monthRange(month)
        return monthKey(shiftMonth(start, 1))
    }
}
