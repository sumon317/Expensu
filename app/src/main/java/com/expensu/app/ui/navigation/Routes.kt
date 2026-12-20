package com.expensu.app.ui.navigation

object Routes {
    const val TODAY = "today"
    const val WEALTH = "wealth"
    const val GROUPS = "groups"
    const val INSIGHTS = "insights"
    const val VAULT = "vault"

    const val ADD = "add"
    const val EDIT = "edit?transactionId={transactionId}"
    const val GROUP_DETAIL = "group/{groupId}"
    const val RECURRING = "recurring"
    const val GOALS_BUDGETS = "goals_budgets"
    const val LOANS = "loans"
    const val REFUNDS = "refunds"
    const val INVESTMENT_DETAIL = "investment/{investmentId}"

    fun edit(id: Long) = "edit?transactionId=$id"
    fun groupDetail(groupId: Long) = "group/$groupId"
    fun investmentDetail(id: Long) = "investment/$id"
}
