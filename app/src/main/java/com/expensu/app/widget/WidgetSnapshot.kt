package com.expensu.app.widget

import android.content.Context

/**
 * Small slice of dashboard state mirrored into SharedPreferences so home-screen widgets can
 * render without opening the database (and without risking a destructive schema mismatch).
 */
data class WidgetSnapshot(
    val currencyCode: String = "INR",
    val todaySpent: Double = 0.0,
    val periodSpent: Double = 0.0,
    val remainingBudget: Double = 0.0,
    val totalBudget: Double = 0.0,
    val periodName: String = "Monthly Budget",
    val netGroupBalance: Double = 0.0,
    val activeGroupCount: Int = 0,
    val recentTransactions: List<String> = emptyList(),
    val nextBill: String = "",
    val goalName: String = "",
    val goalSaved: Double = 0.0,
    val goalTarget: Double = 0.0
)

object WidgetSnapshotStore {
    private const val PREFS = "expensu_widget_snapshot"

    fun save(context: Context, snapshot: WidgetSnapshot): Boolean {
        if (read(context) == snapshot) return false
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("currencyCode", snapshot.currencyCode)
            .putLong("todaySpent", snapshot.todaySpent.toRawBits())
            .putLong("periodSpent", snapshot.periodSpent.toRawBits())
            .putLong("remainingBudget", snapshot.remainingBudget.toRawBits())
            .putLong("totalBudget", snapshot.totalBudget.toRawBits())
            .putString("periodName", snapshot.periodName)
            .putLong("netGroupBalance", snapshot.netGroupBalance.toRawBits())
            .putInt("activeGroupCount", snapshot.activeGroupCount)
            .putString("recentTransactions", snapshot.recentTransactions.joinToString("\n"))
            .putString("nextBill", snapshot.nextBill)
            .putString("goalName", snapshot.goalName)
            .putLong("goalSaved", snapshot.goalSaved.toRawBits())
            .putLong("goalTarget", snapshot.goalTarget.toRawBits())
            .apply()
        return true
    }

    fun read(context: Context): WidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        fun double(key: String, fallback: Double): Double {
            val raw = prefs.getLong(key, Long.MIN_VALUE)
            return if (raw == Long.MIN_VALUE) fallback else Double.fromBits(raw)
        }
        return WidgetSnapshot(
            currencyCode = prefs.getString("currencyCode", "INR") ?: "INR",
            todaySpent = double("todaySpent", 0.0),
            periodSpent = double("periodSpent", 0.0),
            remainingBudget = double("remainingBudget", 0.0),
            totalBudget = double("totalBudget", 0.0),
            periodName = prefs.getString("periodName", "Monthly Budget") ?: "Monthly Budget",
            netGroupBalance = double("netGroupBalance", 0.0),
            activeGroupCount = prefs.getInt("activeGroupCount", 0),
            recentTransactions = prefs.getString("recentTransactions", "")
                ?.split("\n")?.filter { it.isNotBlank() } ?: emptyList(),
            nextBill = prefs.getString("nextBill", "") ?: "",
            goalName = prefs.getString("goalName", "") ?: "",
            goalSaved = double("goalSaved", 0.0),
            goalTarget = double("goalTarget", 0.0)
        )
    }
}
