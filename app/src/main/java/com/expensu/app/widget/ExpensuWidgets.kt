package com.expensu.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.expensu.app.MainActivity
import com.expensu.app.R
import com.expensu.app.util.CurrencyFormatter
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

class TodayWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { WidgetRenderer.renderToday(context, appWidgetManager, it) }
    }
}

class BudgetWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { WidgetRenderer.renderBudget(context, appWidgetManager, it) }
    }
}

class QuickAddWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { WidgetRenderer.renderQuickAdd(context, appWidgetManager, it) }
    }
}

class RecentWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { WidgetRenderer.renderRecent(context, appWidgetManager, it) }
    }
}

class BillsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { WidgetRenderer.renderBills(context, appWidgetManager, it) }
    }
}

class GoalWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { WidgetRenderer.renderGoal(context, appWidgetManager, it) }
    }
}

object WidgetRenderer {

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        listOf(
            TodayWidgetProvider::class.java,
            BudgetWidgetProvider::class.java,
            QuickAddWidgetProvider::class.java,
            RecentWidgetProvider::class.java,
            BillsWidgetProvider::class.java,
            GoalWidgetProvider::class.java
        ).forEach { provider ->
            val ids = manager.getAppWidgetIds(ComponentName(context, provider))
            ids.forEach { id ->
                when (provider) {
                    TodayWidgetProvider::class.java -> renderToday(context, manager, id)
                    BudgetWidgetProvider::class.java -> renderBudget(context, manager, id)
                    RecentWidgetProvider::class.java -> renderRecent(context, manager, id)
                    BillsWidgetProvider::class.java -> renderBills(context, manager, id)
                    GoalWidgetProvider::class.java -> renderGoal(context, manager, id)
                    else -> renderQuickAdd(context, manager, id)
                }
            }
        }
    }

    internal fun renderToday(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val snapshot = WidgetSnapshotStore.read(context)
        val views = RemoteViews(context.packageName, R.layout.widget_today)
        views.setTextViewText(
            R.id.widget_today_amount,
            CurrencyFormatter.format(snapshot.todaySpent, snapshot.currencyCode)
        )
        views.setTextViewText(
            R.id.widget_today_safe,
            if (snapshot.totalBudget > 0.0) {
                "${CurrencyFormatter.formatCompact(snapshot.remainingBudget, snapshot.currencyCode)} safe to spend"
            } else {
                "Spent this period · tap to set a budget"
            }
        )
        views.setTextViewText(
            R.id.widget_today_groups,
            when {
                snapshot.activeGroupCount == 0 -> "No active split groups"
                snapshot.netGroupBalance > 0.01 ->
                    "Owed ${CurrencyFormatter.formatCompact(snapshot.netGroupBalance, snapshot.currencyCode)} across ${snapshot.activeGroupCount} groups"
                snapshot.netGroupBalance < -0.01 ->
                    "You owe ${CurrencyFormatter.formatCompact(snapshot.netGroupBalance.absoluteValue, snapshot.currencyCode)} across ${snapshot.activeGroupCount} groups"
                else -> "${snapshot.activeGroupCount} groups · all settled"
            }
        )
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context, 10))
        manager.updateAppWidget(widgetId, views)
    }

    internal fun renderBudget(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val snapshot = WidgetSnapshotStore.read(context)
        val views = RemoteViews(context.packageName, R.layout.widget_budget)
        views.setTextViewText(R.id.widget_budget_title, snapshot.periodName)
        views.setTextViewText(
            R.id.widget_budget_remaining,
            if (snapshot.totalBudget > 0.0) {
                "${CurrencyFormatter.formatCompact(snapshot.remainingBudget, snapshot.currencyCode)} left"
            } else {
                CurrencyFormatter.formatCompact(snapshot.periodSpent, snapshot.currencyCode)
            }
        )
        val progress = if (snapshot.totalBudget > 0.0) {
            ((snapshot.periodSpent / snapshot.totalBudget) * 100).coerceIn(0.0, 100.0).roundToInt()
        } else 0
        views.setProgressBar(R.id.widget_budget_progress, 100, progress, false)
        views.setTextViewText(
            R.id.widget_budget_spent,
            if (snapshot.totalBudget > 0.0) {
                "Spent ${CurrencyFormatter.formatCompact(snapshot.periodSpent, snapshot.currencyCode)} of ${CurrencyFormatter.formatCompact(snapshot.totalBudget, snapshot.currencyCode)}"
            } else {
                "Tap to open Expensu"
            }
        )
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context, 20))
        manager.updateAppWidget(widgetId, views)
    }

    internal fun renderQuickAdd(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_quick_add)
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context, 30, route = "add"))
        manager.updateAppWidget(widgetId, views)
    }

    internal fun renderRecent(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val snapshot = WidgetSnapshotStore.read(context)
        val views = RemoteViews(context.packageName, R.layout.widget_recent)
        val slots = listOf(R.id.widget_recent_1, R.id.widget_recent_2, R.id.widget_recent_3)
        slots.forEachIndexed { index, id ->
            val line = snapshot.recentTransactions.getOrNull(index)
            views.setTextViewText(id, line.orEmpty())
            views.setViewVisibility(id, if (line != null) View.VISIBLE else View.GONE)
        }
        views.setViewVisibility(
            R.id.widget_recent_empty,
            if (snapshot.recentTransactions.isEmpty()) View.VISIBLE else View.GONE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context, 40))
        manager.updateAppWidget(widgetId, views)
    }

    internal fun renderBills(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val snapshot = WidgetSnapshotStore.read(context)
        val views = RemoteViews(context.packageName, R.layout.widget_bills)
        views.setTextViewText(
            R.id.widget_bills_line,
            snapshot.nextBill.ifBlank { "No upcoming bills" }
        )
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context, 50, route = "recurring"))
        manager.updateAppWidget(widgetId, views)
    }

    internal fun renderGoal(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val snapshot = WidgetSnapshotStore.read(context)
        val views = RemoteViews(context.packageName, R.layout.widget_goal)
        val hasGoal = snapshot.goalName.isNotBlank() && snapshot.goalTarget > 0.0
        views.setTextViewText(
            R.id.widget_goal_name,
            if (hasGoal) snapshot.goalName else "No active goal"
        )
        val pct = if (hasGoal) {
            ((snapshot.goalSaved / snapshot.goalTarget) * 100).coerceIn(0.0, 100.0).roundToInt()
        } else 0
        views.setProgressBar(R.id.widget_goal_progress, 100, pct, false)
        views.setTextViewText(
            R.id.widget_goal_amounts,
            if (hasGoal) {
                "$pct% · ${CurrencyFormatter.formatCompact(snapshot.goalSaved, snapshot.currencyCode)} of ${CurrencyFormatter.formatCompact(snapshot.goalTarget, snapshot.currencyCode)}"
            } else {
                "Set a goal in Wealth"
            }
        )
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context, 60, route = "goals_budgets"))
        manager.updateAppWidget(widgetId, views)
    }

    private fun openApp(context: Context, requestCode: Int, route: String? = null): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (route != null) putExtra(MainActivity.EXTRA_OPEN_ROUTE, route)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
