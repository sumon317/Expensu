package com.expensu.app.util

import androidx.room.withTransaction
import com.expensu.app.data.local.AppDatabase
import com.expensu.app.data.local.entity.AccountEntity
import com.expensu.app.data.local.entity.BudgetPeriodEntity
import com.expensu.app.data.local.entity.CategoryBudgetEntity
import com.expensu.app.data.local.entity.DebtLoanEntity
import com.expensu.app.data.local.entity.DebtPaymentEntity
import com.expensu.app.data.local.entity.GroupExpenseEntity
import com.expensu.app.data.local.entity.GroupExpenseSplitEntity
import com.expensu.app.data.local.entity.GroupMemberEntity
import com.expensu.app.data.local.entity.InsurancePolicyEntity
import com.expensu.app.data.local.entity.InvestmentEntity
import com.expensu.app.data.local.entity.ProfileEntity
import com.expensu.app.data.local.entity.RecurringBillEntity
import com.expensu.app.data.local.entity.SavingsGoalEntity
import com.expensu.app.data.local.entity.SplitGroupEntity
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.local.entity.TransactionTemplateEntity
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Full offline JSON backup & restore covering all Expensu v6 modules.
 * Backward-compatible with v5 JSON backups.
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
        val profiles = db.profileDao().getAllOnce()
        val categoryBudgets = db.categoryBudgetDao().getAllOnce()
        val goals = db.savingsGoalDao().getAllOnce()
        val loans = db.debtLoanDao().getAllLoansOnce()
        val loanPayments = db.debtLoanDao().getAllPaymentsOnce()
        val templates = db.transactionTemplateDao().getAllOnce()
        val investments = db.investmentDao().getAllOnce()
        val policies = db.insurancePolicyDao().getAllOnce()

        val root = JSONObject().apply {
            put("schemaVersion", 6)
            put("exportedAt", System.currentTimeMillis())

            put("profiles", JSONArray().apply {
                profiles.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("emoji", p.emoji)
                        put("currencyCode", p.currencyCode)
                        put("isDefault", p.isDefault)
                        put("createdAt", p.createdAt)
                    })
                }
            })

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
                        put("toAccountId", t.toAccountId ?: JSONObject.NULL)
                        put("subCategory", t.subCategory)
                        put("tagsCsv", t.tagsCsv)
                        put("personName", t.personName)
                        put("assetName", t.assetName)
                        put("profileId", t.profileId)
                        put("isRefundable", t.isRefundable)
                        put("refundedAmount", t.refundedAmount)
                        put("refundOfTransactionId", t.refundOfTransactionId ?: JSONObject.NULL)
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

            put("categoryBudgets", JSONArray().apply {
                categoryBudgets.forEach { cb ->
                    put(JSONObject().apply {
                        put("id", cb.id)
                        put("category", cb.category)
                        put("limitAmount", cb.limitAmount)
                        put("periodType", cb.periodType)
                        put("rolloverEnabled", cb.rolloverEnabled)
                        put("rolloverCarry", cb.rolloverCarry)
                        put("alertThresholdPct", cb.alertThresholdPct)
                        put("profileId", cb.profileId)
                        put("isActive", cb.isActive)
                    })
                }
            })

            put("savingsGoals", JSONArray().apply {
                goals.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("emoji", g.emoji)
                        put("targetAmount", g.targetAmount)
                        put("savedAmount", g.savedAmount)
                        put("deadlineDate", g.deadlineDate ?: JSONObject.NULL)
                        put("linkedAccountId", g.linkedAccountId ?: JSONObject.NULL)
                        put("colorIndex", g.colorIndex)
                        put("profileId", g.profileId)
                        put("isCompleted", g.isCompleted)
                        put("createdAt", g.createdAt)
                    })
                }
            })

            put("debtLoans", JSONArray().apply {
                loans.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("title", l.title)
                        put("kind", l.kind)
                        put("counterparty", l.counterparty)
                        put("principalAmount", l.principalAmount)
                        put("annualInterestRate", l.annualInterestRate)
                        put("tenureMonths", l.tenureMonths)
                        put("emiAmount", l.emiAmount)
                        put("paidAmount", l.paidAmount)
                        put("startDate", l.startDate)
                        put("dueDay", l.dueDay ?: JSONObject.NULL)
                        put("note", l.note)
                        put("profileId", l.profileId)
                        put("isClosed", l.isClosed)
                    })
                }
            })

            put("debtPayments", JSONArray().apply {
                loanPayments.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("debtLoanId", p.debtLoanId)
                        put("amount", p.amount)
                        put("date", p.date)
                        put("note", p.note)
                    })
                }
            })

            put("transactionTemplates", JSONArray().apply {
                templates.forEach { tm ->
                    put(JSONObject().apply {
                        put("id", tm.id)
                        put("name", tm.name)
                        put("type", tm.type)
                        put("amount", tm.amount)
                        put("category", tm.category)
                        put("subCategory", tm.subCategory)
                        put("paymentMethod", tm.paymentMethod)
                        put("accountId", tm.accountId ?: JSONObject.NULL)
                        put("toAccountId", tm.toAccountId ?: JSONObject.NULL)
                        put("note", tm.note)
                        put("place", tm.place)
                        put("tagsCsv", tm.tagsCsv)
                        put("profileId", tm.profileId)
                    })
                }
            })

            put("investments", JSONArray().apply {
                investments.forEach { inv ->
                    put(JSONObject().apply {
                        put("id", inv.id)
                        put("name", inv.name)
                        put("assetType", inv.assetType)
                        put("institution", inv.institution)
                        put("investedAmount", inv.investedAmount)
                        put("currentValue", inv.currentValue)
                        put("units", inv.units)
                        put("interestRate", inv.interestRate ?: JSONObject.NULL)
                        put("maturityDate", inv.maturityDate ?: JSONObject.NULL)
                        put("note", inv.note)
                        put("profileId", inv.profileId)
                        put("updatedAt", inv.updatedAt)
                    })
                }
            })

            put("insurancePolicies", JSONArray().apply {
                policies.forEach { pol ->
                    put(JSONObject().apply {
                        put("id", pol.id)
                        put("title", pol.title)
                        put("policyType", pol.policyType)
                        put("insurer", pol.insurer)
                        put("policyNumber", pol.policyNumber)
                        put("sumAssured", pol.sumAssured)
                        put("premiumAmount", pol.premiumAmount)
                        put("frequency", pol.frequency)
                        put("renewalDate", pol.renewalDate)
                        put("note", pol.note)
                        put("profileId", pol.profileId)
                        put("isActive", pol.isActive)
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
        validateBackup(jsonText)?.let { throw IllegalArgumentException(it) }
        val root = JSONObject(jsonText)
        var count = 0
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.budgetPeriodDao().deleteAll()
            db.recurringBillDao().deleteAll()
            db.splitGroupDao().deleteAllGroups()
            db.accountDao().deleteAll()
            db.profileDao().deleteAll()
            db.categoryBudgetDao().deleteAll()
            db.savingsGoalDao().deleteAll()
            db.debtLoanDao().deleteAllPayments()
            db.debtLoanDao().deleteAllLoans()
            db.transactionTemplateDao().deleteAll()
            db.investmentDao().deleteAll()
            db.insurancePolicyDao().deleteAll()

            root.optJSONArray("profiles")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.profileDao().upsert(
                        ProfileEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            emoji = o.optString("emoji", "🏠"),
                            currencyCode = o.optString("currencyCode", "INR"),
                            isDefault = o.optBoolean("isDefault", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("accounts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.accountDao().upsert(
                        AccountEntity(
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

            root.optJSONArray("categoryBudgets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.categoryBudgetDao().upsert(
                        CategoryBudgetEntity(
                            id = o.optLong("id", 0),
                            category = o.getString("category"),
                            limitAmount = o.getDouble("limitAmount"),
                            periodType = o.optString("periodType", "monthly"),
                            rolloverEnabled = o.optBoolean("rolloverEnabled", true),
                            rolloverCarry = o.optDouble("rolloverCarry", 0.0),
                            alertThresholdPct = o.optInt("alertThresholdPct", 80),
                            profileId = o.optLong("profileId", 1L),
                            isActive = o.optBoolean("isActive", true)
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("savingsGoals")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.savingsGoalDao().upsert(
                        SavingsGoalEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            emoji = o.optString("emoji", "🎯"),
                            targetAmount = o.getDouble("targetAmount"),
                            savedAmount = o.optDouble("savedAmount", 0.0),
                            deadlineDate = if (o.isNull("deadlineDate")) null else o.optLong("deadlineDate"),
                            linkedAccountId = if (o.isNull("linkedAccountId")) null else o.optLong("linkedAccountId"),
                            colorIndex = o.optInt("colorIndex", 0),
                            profileId = o.optLong("profileId", 1L),
                            isCompleted = o.optBoolean("isCompleted", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("debtLoans")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.debtLoanDao().upsertLoan(
                        DebtLoanEntity(
                            id = o.optLong("id", 0),
                            title = o.getString("title"),
                            kind = o.optString("kind", DebtLoanEntity.KIND_BANK_LOAN),
                            counterparty = o.optString("counterparty", ""),
                            principalAmount = o.getDouble("principalAmount"),
                            annualInterestRate = o.optDouble("annualInterestRate", 0.0),
                            tenureMonths = o.optInt("tenureMonths", 0),
                            emiAmount = o.optDouble("emiAmount", 0.0),
                            paidAmount = o.optDouble("paidAmount", 0.0),
                            startDate = o.optLong("startDate", System.currentTimeMillis()),
                            dueDay = if (o.isNull("dueDay")) null else o.optInt("dueDay"),
                            note = o.optString("note", ""),
                            profileId = o.optLong("profileId", 1L),
                            isClosed = o.optBoolean("isClosed", false)
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("debtPayments")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.debtLoanDao().upsertPayment(
                        DebtPaymentEntity(
                            id = o.optLong("id", 0),
                            debtLoanId = o.getLong("debtLoanId"),
                            amount = o.getDouble("amount"),
                            date = o.optLong("date", System.currentTimeMillis()),
                            note = o.optString("note", "")
                        )
                    )
                }
            }

            root.optJSONArray("transactionTemplates")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.transactionTemplateDao().upsert(
                        TransactionTemplateEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            type = o.optString("type", "expense"),
                            amount = o.getDouble("amount"),
                            category = o.optString("category", "General"),
                            subCategory = o.optString("subCategory", ""),
                            paymentMethod = o.optString("paymentMethod", "UPI"),
                            accountId = if (o.isNull("accountId")) null else o.optLong("accountId"),
                            toAccountId = if (o.isNull("toAccountId")) null else o.optLong("toAccountId"),
                            note = o.optString("note", ""),
                            place = o.optString("place", ""),
                            tagsCsv = o.optString("tagsCsv", ""),
                            profileId = o.optLong("profileId", 1L)
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("investments")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.investmentDao().upsert(
                        InvestmentEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            assetType = o.optString("assetType", "Mutual Fund"),
                            institution = o.optString("institution", ""),
                            investedAmount = o.getDouble("investedAmount"),
                            currentValue = o.getDouble("currentValue"),
                            units = o.optDouble("units", 0.0),
                            interestRate = if (o.isNull("interestRate")) null else o.optDouble("interestRate"),
                            maturityDate = if (o.isNull("maturityDate")) null else o.optLong("maturityDate"),
                            note = o.optString("note", ""),
                            profileId = o.optLong("profileId", 1L),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                    count++
                }
            }

            root.optJSONArray("insurancePolicies")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.insurancePolicyDao().upsert(
                        InsurancePolicyEntity(
                            id = o.optLong("id", 0),
                            title = o.getString("title"),
                            policyType = o.optString("policyType", "Health"),
                            insurer = o.optString("insurer", ""),
                            policyNumber = o.optString("policyNumber", ""),
                            sumAssured = o.getDouble("sumAssured"),
                            premiumAmount = o.getDouble("premiumAmount"),
                            frequency = o.optString("frequency", "yearly"),
                            renewalDate = o.getLong("renewalDate"),
                            note = o.optString("note", ""),
                            profileId = o.optLong("profileId", 1L),
                            isActive = o.optBoolean("isActive", true)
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
                            linkedGroupExpenseId = if (o.isNull("linkedGroupExpenseId")) null else o.getLong("linkedGroupExpenseId"),
                            toAccountId = if (o.isNull("toAccountId")) null else o.optLong("toAccountId").takeIf { it > 0 },
                            subCategory = o.optString("subCategory", ""),
                            tagsCsv = o.optString("tagsCsv", ""),
                            personName = o.optString("personName", ""),
                            assetName = o.optString("assetName", ""),
                            profileId = o.optLong("profileId", 1L),
                            isRefundable = o.optBoolean("isRefundable", false),
                            refundedAmount = o.optDouble("refundedAmount", 0.0),
                            refundOfTransactionId = if (o.isNull("refundOfTransactionId")) null else o.optLong("refundOfTransactionId")
                        )
                    )
                    count++
                }
            }
        }
        return count
    }

    companion object {
        const val SCHEMA_VERSION = 6

        private val KNOWN_SECTIONS = listOf(
            "transactions", "profiles", "accounts", "budgetPeriods", "recurringBills",
            "splitGroups", "groupMembers", "groupExpenses", "groupExpenseSplits",
            "categoryBudgets", "savingsGoals", "debtLoans", "debtPayments",
            "transactionTemplates", "investments", "insurancePolicies"
        )

        /** Returns a human-readable error when the file is not a restorable Expensu backup. */
        fun validateBackup(jsonText: String): String? {
            val root = runCatching { JSONObject(jsonText) }.getOrNull()
                ?: return "Not a valid JSON file"
            val version = root.optInt("schemaVersion", -1)
            if (version < 1 || version > SCHEMA_VERSION) {
                return "Unsupported backup version ($version)"
            }
            if (KNOWN_SECTIONS.none { root.has(it) }) {
                return "No Expensu data found in this file"
            }
            return null
        }
    }
}
