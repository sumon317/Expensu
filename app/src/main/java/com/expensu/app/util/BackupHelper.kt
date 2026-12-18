package com.expensu.app.util

import androidx.room.withTransaction
import com.expensu.app.data.local.AppDatabase
import com.expensu.app.data.local.entity.BudgetPeriodEntity
import com.expensu.app.data.local.entity.GroupExpenseEntity
import com.expensu.app.data.local.entity.GroupExpenseSplitEntity
import com.expensu.app.data.local.entity.GroupMemberEntity
import com.expensu.app.data.local.entity.RecurringBillEntity
import com.expensu.app.data.local.entity.SplitGroupEntity
import com.expensu.app.data.local.entity.TransactionEntity
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Full offline JSON backup & restore covering personal ledger, budget periods,
 * recurring bills / credit cards, and split groups.
 */
@Singleton
class BackupHelper @Inject constructor(
    private val db: AppDatabase
) {
    suspend fun exportToJson(): String {
        val txs = db.transactionDao().getAllOnce()
        val budgets = db.budgetPeriodDao().getAllOnce()
        val bills = db.recurringBillDao().getAllOnce()
        val groups = db.splitGroupDao().getAllGroupsOnce()
        val members = db.splitGroupDao().getAllMembersOnce()
        val groupExpenses = db.splitGroupDao().getAllExpensesOnce()
        val splits = db.splitGroupDao().getAllSplitsOnce()
        val accounts = db.accountDao().getAllOnce()

        val root = JSONObject().apply {
            put("schemaVersion", 5)
            put("exportedAt", System.currentTimeMillis())

            put("transactions", JSONArray().apply {
                txs.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("type", t.type)
                        put("amount", t.amount)
                        put("date", t.date)
                        put("category", t.category)
                        put("note", t.note)
                        put("place", t.place)
                        put("paymentMethod", t.paymentMethod)
                        put("attachmentUri", t.attachmentUri)
                        put("accountId", t.accountId ?: JSONObject.NULL)
                        put("creditCardId", t.creditCardId ?: JSONObject.NULL)
                        put("recurringId", t.recurringId ?: JSONObject.NULL)
                        put("linkedGroupExpenseId", t.linkedGroupExpenseId ?: JSONObject.NULL)
                    })
                }
            })

            put("budgetPeriods", JSONArray().apply {
                budgets.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("name", b.name)
                        put("periodType", b.periodType)
                        put("budgetAmount", b.budgetAmount)
                        put("startDate", b.startDate)
                        put("endDate", b.endDate)
                        put("isActive", b.isActive)
                        put("rolloverAmount", b.rolloverAmount)
                    })
                }
            })

            put("recurringBills", JSONArray().apply {
                bills.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("kind", r.kind)
                        put("amount", r.amount)
                        put("category", r.category)
                        put("frequency", r.frequency)
                        put("anchorDate", r.anchorDate)
                        put("lastRunDate", r.lastRunDate ?: JSONObject.NULL)
                        put("notifyDaysBefore", r.notifyDaysBefore)
                        put("autoPost", r.autoPost)
                        put("isActive", r.isActive)
                        put("creditLimit", r.creditLimit ?: JSONObject.NULL)
                        put("statementDay", r.statementDay ?: JSONObject.NULL)
                        put("dueDay", r.dueDay ?: JSONObject.NULL)
                    })
                }
            })

            put("splitGroups", JSONArray().apply {
                groups.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("emoji", g.emoji)
                        put("tintIndex", g.tintIndex)
                        put("primaryCurrency", g.primaryCurrency)
                        put("secondaryCurrency", g.secondaryCurrency ?: JSONObject.NULL)
                        put("exchangeRate", g.exchangeRate)
                        put("budgetAmount", g.budgetAmount ?: JSONObject.NULL)
                        put("budgetPeriodType", g.budgetPeriodType)
                        put("createdAt", g.createdAt)
                        put("isArchived", g.isArchived)
                    })
                }
            })

            put("groupMembers", JSONArray().apply {
                members.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("groupId", m.groupId)
                        put("name", m.name)
                        put("isMe", m.isMe)
                    })
                }
            })

            put("groupExpenses", JSONArray().apply {
                groupExpenses.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("groupId", e.groupId)
                        put("title", e.title)
                        put("amountOriginal", e.amountOriginal)
                        put("currencyCode", e.currencyCode)
                        put("amountPrimary", e.amountPrimary)
                        put("paidByMemberId", e.paidByMemberId)
                        put("category", e.category)
                        put("date", e.date)
                        put("place", e.place)
                        put("note", e.note)
                        put("attachmentUri", e.attachmentUri)
                        put("isSettlement", e.isSettlement)
                        put("splitMode", e.splitMode)
                        put("mirrorToPersonal", e.mirrorToPersonal)
                    })
                }
            })

            put("groupExpenseSplits", JSONArray().apply {
                splits.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("expenseId", s.expenseId)
                        put("memberId", s.memberId)
                        put("shareAmount", s.shareAmount)
                        put("weight", s.weight)
                    })
                }
            })

            put("accounts", JSONArray().apply {
                accounts.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("type", a.type)
                        put("openingBalance", a.openingBalance)
                        put("colorIndex", a.colorIndex)
                        put("isArchived", a.isArchived)
                        put("createdAt", a.createdAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun importFromJson(jsonText: String): Int {
        val root = JSONObject(jsonText)
        var count = 0
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.budgetPeriodDao().deleteAll()
            db.recurringBillDao().deleteAll()
            db.splitGroupDao().deleteAllGroups()
            db.accountDao().deleteAll()

            root.optJSONArray("accounts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.accountDao().upsert(
                        com.expensu.app.data.local.entity.AccountEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            type = o.optString("type", "Cash"),
                            openingBalance = o.optDouble("openingBalance", 0.0),
                            colorIndex = o.optInt("colorIndex", 0),
                            isArchived = o.optBoolean("isArchived", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("budgetPeriods")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.budgetPeriodDao().upsert(
                        BudgetPeriodEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            periodType = o.getString("periodType"),
                            budgetAmount = o.getDouble("budgetAmount"),
                            startDate = o.getLong("startDate"),
                            endDate = o.getLong("endDate"),
                            isActive = o.optBoolean("isActive", false),
                            rolloverAmount = o.optDouble("rolloverAmount", 0.0)
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("recurringBills")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.recurringBillDao().upsert(
                        RecurringBillEntity(
                            id = o.optLong("id", 0),
                            title = o.getString("title"),
                            kind = o.optString("kind", "subscription"),
                            amount = o.getDouble("amount"),
                            category = o.optString("category", "Bills"),
                            frequency = o.optString("frequency", "monthly"),
                            anchorDate = o.getLong("anchorDate"),
                            lastRunDate = if (o.isNull("lastRunDate")) null else o.getLong("lastRunDate"),
                            notifyDaysBefore = o.optInt("notifyDaysBefore", 2),
                            autoPost = o.optBoolean("autoPost", false),
                            isActive = o.optBoolean("isActive", true),
                            creditLimit = if (o.isNull("creditLimit")) null else o.getDouble("creditLimit"),
                            statementDay = if (o.isNull("statementDay")) null else o.getInt("statementDay"),
                            dueDay = if (o.isNull("dueDay")) null else o.getInt("dueDay")
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("splitGroups")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.splitGroupDao().upsertGroup(
                        SplitGroupEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            emoji = o.optString("emoji", "✈️"),
                            tintIndex = o.optInt("tintIndex", 0),
                            primaryCurrency = o.optString("primaryCurrency", "INR"),
                            secondaryCurrency = if (o.isNull("secondaryCurrency")) null else o.optString("secondaryCurrency"),
                            exchangeRate = o.optDouble("exchangeRate", 1.0),
                            budgetAmount = if (o.isNull("budgetAmount")) null else o.getDouble("budgetAmount"),
                            budgetPeriodType = o.optString("budgetPeriodType", "total"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            isArchived = o.optBoolean("isArchived", false)
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("groupMembers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.splitGroupDao().upsertMember(
                        GroupMemberEntity(
                            id = o.optLong("id", 0),
                            groupId = o.getLong("groupId"),
                            name = o.getString("name"),
                            isMe = o.optBoolean("isMe", false)
                        )
                    )
                }
            }

            root.optJSONArray("groupExpenses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.splitGroupDao().upsertExpense(
                        GroupExpenseEntity(
                            id = o.optLong("id", 0),
                            groupId = o.getLong("groupId"),
                            title = o.getString("title"),
                            amountOriginal = o.getDouble("amountOriginal"),
                            currencyCode = o.getString("currencyCode"),
                            amountPrimary = o.getDouble("amountPrimary"),
                            paidByMemberId = o.getLong("paidByMemberId"),
                            category = o.optString("category", "Food"),
                            date = o.getLong("date"),
                            place = o.optString("place", ""),
                            note = o.optString("note", ""),
                            attachmentUri = o.optString("attachmentUri", ""),
                            isSettlement = o.optBoolean("isSettlement", false),
                            splitMode = o.optString("splitMode", "equal"),
                            mirrorToPersonal = o.optBoolean("mirrorToPersonal", false)
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("groupExpenseSplits")?.let { arr ->
                val list = mutableListOf<GroupExpenseSplitEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list += GroupExpenseSplitEntity(
                        id = o.optLong("id", 0),
                        expenseId = o.getLong("expenseId"),
                        memberId = o.getLong("memberId"),
                        shareAmount = o.getDouble("shareAmount"),
                        weight = o.optDouble("weight", 1.0)
                    )
                }
                if (list.isNotEmpty()) db.splitGroupDao().insertSplits(list)
            }

            root.optJSONArray("transactions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.transactionDao().upsert(
                        TransactionEntity(
                            id = o.optLong("id", 0),
                            type = o.getString("type"),
                            amount = o.getDouble("amount"),
                            date = o.getLong("date"),
                            category = o.optString("category", "General"),
                            note = o.optString("note", ""),
                            place = o.optString("place", ""),
                            paymentMethod = o.optString("paymentMethod", "UPI"),
                            attachmentUri = o.optString("attachmentUri", ""),
                            accountId = if (o.isNull("accountId")) null else o.optLong("accountId").takeIf { it > 0 },
                            creditCardId = if (o.isNull("creditCardId")) null else o.getLong("creditCardId"),
                            recurringId = if (o.isNull("recurringId")) null else o.getLong("recurringId"),
                            linkedGroupExpenseId = if (o.isNull("linkedGroupExpenseId")) null else o.getLong("linkedGroupExpenseId")
                        )
                    )
                    count++
                }
            }
        }
        return count
    }
}
