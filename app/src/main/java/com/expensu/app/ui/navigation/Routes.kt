package com.expensu.app.ui.navigation

object Routes {
    const val TODAY = "today"
    const val GROUPS = "groups"
    const val INSIGHTS = "insights"
    const val VAULT = "vault"

    const val ADD = "add"
    const val EDIT = "edit?transactionId={transactionId}"
    const val GROUP_DETAIL = "group/{groupId}"
    const val RECURRING = "recurring"

    fun edit(id: Long) = "edit?transactionId=$id"
    fun groupDetail(groupId: Long) = "group/$groupId"
}
