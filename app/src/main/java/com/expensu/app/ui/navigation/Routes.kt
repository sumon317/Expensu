package com.expensu.app.ui.navigation

object Routes {
    const val DASHBOARD = "dashboard"
    const val ADD = "add"
    /** Edit route: add?transactionId=<id>. Absent/null => create mode. */
    const val ADD_WITH_ID = "add?transactionId={transactionId}"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    // ---- P3 routes (additive; existing routes untouched) ----
    const val DEBTS = "debts"
    const val REPORTS = "reports"
    // ---- P2 routes (additive; existing routes untouched) ----
    const val BUDGETS = "budgets"
    const val RECURRINGS = "recurrings"

    fun addEdit(transactionId: Long): String = "add?transactionId=$transactionId"
}
