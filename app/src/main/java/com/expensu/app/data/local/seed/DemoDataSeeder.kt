package com.expensu.app.data.local.seed

import com.expensu.app.data.local.entity.GroupExpenseEntity
import com.expensu.app.data.local.entity.GroupExpenseSplitEntity
import com.expensu.app.data.local.entity.RecurringBillEntity
import com.expensu.app.data.local.entity.SplitGroupEntity
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.repository.BudgetRepository
import com.expensu.app.data.repository.RecurringRepository
import com.expensu.app.data.repository.SplitGroupRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.data.local.dao.SplitGroupDao
import com.expensu.app.util.BudgetPeriodCalc
import com.expensu.app.util.GroupSettlementCalc
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Seeds realistic sample data showcasing Minus-style personal budgets + recurring bills + cards
 * alongside Caravella-style multi-currency trip groups and shared expenses.
 */
@Singleton
class DemoDataSeeder @Inject constructor(
    private val transactionRepo: TransactionRepository,
    private val budgetRepo: BudgetRepository,
    private val recurringRepo: RecurringRepository,
    private val groupRepo: SplitGroupRepository,
    private val groupDao: SplitGroupDao
) {
    suspend fun seedAll() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        fun ts(daysAgo: Long, hour: Int, min: Int): Long =
            today.minusDays(daysAgo).atTime(LocalTime.of(hour, min)).atZone(zone).toInstant().toEpochMilli()

        // 1. Active Monthly Budget
        budgetRepo.startPeriod(
            periodType = BudgetPeriodCalc.MONTHLY,
            budgetAmount = 32000.0,
            customName = "Monthly Allowance"
        )

        // 2. Credit Card & Recurring Bills
        val cardId = recurringRepo.upsert(
            RecurringBillEntity(
                title = "Sapphire Credit Card",
                kind = "credit_card",
                amount = 4850.0,
                category = "Bills",
                frequency = BudgetPeriodCalc.FREQ_MONTHLY,
                anchorDate = BudgetPeriodCalc.nextCreditCardDueMillis(18),
                creditLimit = 120000.0,
                statementDay = 3,
                dueDay = 18
            )
        )
        recurringRepo.upsert(
            RecurringBillEntity(
                title = "Cloud & Music Bundle",
                kind = "subscription",
                amount = 349.0,
                category = "Entertainment",
                frequency = BudgetPeriodCalc.FREQ_MONTHLY,
                anchorDate = ts(-5, 9, 0),
                autoPost = true
            )
        )
        recurringRepo.upsert(
            RecurringBillEntity(
                title = "Fiber Internet",
                kind = "bill",
                amount = 999.0,
                category = "Bills",
                frequency = BudgetPeriodCalc.FREQ_MONTHLY,
                anchorDate = ts(-2, 10, 0)
            )
        )

        // 3. Personal Transactions across recent days
        val personalEntries = listOf(
            TransactionEntity(type = "income", amount = 58000.0, date = ts(9, 10, 15), category = "Salary", note = "Monthly Salary", paymentMethod = "Bank"),
            TransactionEntity(type = "expense", amount = 240.0, date = ts(0, 9, 10), category = "Coffee", note = "Iced Pour Over", place = "Blue Tokai", paymentMethod = "UPI"),
            TransactionEntity(type = "expense", amount = 620.0, date = ts(0, 13, 30), category = "Food", note = "Lunch Bowl", place = "Greenhouse Cafe", paymentMethod = "UPI"),
            TransactionEntity(type = "expense", amount = 1480.0, date = ts(1, 18, 45), category = "Groceries", note = "Weekly produce & milk", place = "FreshMart", paymentMethod = "Card", creditCardId = cardId),
            TransactionEntity(type = "expense", amount = 390.0, date = ts(2, 21, 15), category = "Transport", note = "Late cab home", place = "Downtown", paymentMethod = "UPI"),
            TransactionEntity(type = "expense", amount = 2890.0, date = ts(3, 16, 20), category = "Shopping", note = "Running Shoes", place = "Decathlon", paymentMethod = "Card", creditCardId = cardId),
            TransactionEntity(type = "expense", amount = 450.0, date = ts(4, 11, 0), category = "Health", note = "Vitamins & pharmacy", paymentMethod = "Cash"),
            TransactionEntity(type = "expense", amount = 780.0, date = ts(5, 20, 0), category = "Entertainment", note = "IMAX Movie Tickets", place = "PVR", paymentMethod = "UPI")
        )
        personalEntries.forEach { transactionRepo.upsert(it) }

        // 4. Split Group 1: Dual-currency Trip
        val tripId = groupRepo.createGroupWithMembers(
            group = SplitGroupEntity(
                name = "Goa Coastal Trip",
                emoji = "🌴",
                tintIndex = 0,
                primaryCurrency = "INR",
                secondaryCurrency = "USD",
                exchangeRate = 84.5,
                budgetAmount = 24000.0,
                budgetPeriodType = "total"
            ),
            memberNames = listOf("Me", "Aarav", "Maya", "Rohan"),
            meName = "Me"
        )
        val tripMembers = groupDao.getMembersOnce(tripId)
        val me = tripMembers.first { it.isMe }
        val aarav = tripMembers.firstOrNull { it.name == "Aarav" } ?: tripMembers.last()
        val maya = tripMembers.firstOrNull { it.name == "Maya" } ?: tripMembers.last()

        val staySplits = GroupSettlementCalc.splitEqually(8400.0, tripMembers.map { it.id })
        groupRepo.saveExpenseWithSplits(
            expense = GroupExpenseEntity(
                groupId = tripId,
                title = "Beachfront Villa (2 nights)",
                amountOriginal = 8400.0,
                currencyCode = "INR",
                amountPrimary = 8400.0,
                paidByMemberId = me.id,
                category = "Stay",
                date = ts(2, 14, 0),
                place = "Anjuna Beach",
                mirrorToPersonal = true
            ),
            splits = staySplits.map { (mId, share) -> GroupExpenseSplitEntity(expenseId = 0L, memberId = mId, shareAmount = share) },
            groupName = "Goa Coastal Trip",
            myMemberId = me.id
        )

        val dinnerSplits = GroupSettlementCalc.splitEqually(3200.0, tripMembers.map { it.id })
        groupRepo.saveExpenseWithSplits(
            expense = GroupExpenseEntity(
                groupId = tripId,
                title = "Seafood Shack Dinner",
                amountOriginal = 3200.0,
                currencyCode = "INR",
                amountPrimary = 3200.0,
                paidByMemberId = aarav.id,
                category = "Food",
                date = ts(1, 20, 45),
                place = "Thalassa",
                mirrorToPersonal = true
            ),
            splits = dinnerSplits.map { (mId, share) -> GroupExpenseSplitEntity(expenseId = 0L, memberId = mId, shareAmount = share) },
            groupName = "Goa Coastal Trip",
            myMemberId = me.id
        )

        val scooterSplits = GroupSettlementCalc.splitEqually(1200.0, listOf(me.id, maya.id))
        groupRepo.saveExpenseWithSplits(
            expense = GroupExpenseEntity(
                groupId = tripId,
                title = "Scooter Rental (Subset: Me & Maya)",
                amountOriginal = 1200.0,
                currencyCode = "INR",
                amountPrimary = 1200.0,
                paidByMemberId = maya.id,
                category = "Transport",
                date = ts(1, 10, 0),
                place = "Calangute",
                splitMode = "subset",
                mirrorToPersonal = false
            ),
            splits = scooterSplits.map { (mId, share) -> GroupExpenseSplitEntity(expenseId = 0L, memberId = mId, shareAmount = share) },
            groupName = "Goa Coastal Trip",
            myMemberId = me.id
        )

        // 5. Split Group 2: Shared Apartment
        val flatId = groupRepo.createGroupWithMembers(
            group = SplitGroupEntity(
                name = "Apartment 4B",
                emoji = "🏠",
                tintIndex = 4,
                primaryCurrency = "INR",
                budgetAmount = 15000.0,
                budgetPeriodType = "monthly"
            ),
            memberNames = listOf("Me", "Kabir"),
            meName = "Me"
        )
        val flatMembers = groupDao.getMembersOnce(flatId)
        val flatMe = flatMembers.first { it.isMe }
        val kabir = flatMembers.first { !it.isMe }
        val utilsSplits = GroupSettlementCalc.splitEqually(2450.0, listOf(flatMe.id, kabir.id))
        groupRepo.saveExpenseWithSplits(
            expense = GroupExpenseEntity(
                groupId = flatId,
                title = "Electricity & Water",
                amountOriginal = 2450.0,
                currencyCode = "INR",
                amountPrimary = 2450.0,
                paidByMemberId = kabir.id,
                category = "Bills",
                date = ts(3, 12, 0),
                mirrorToPersonal = false
            ),
            splits = utilsSplits.map { (mId, share) -> GroupExpenseSplitEntity(expenseId = 0L, memberId = mId, shareAmount = share) },
            groupName = "Apartment 4B",
            myMemberId = flatMe.id
        )
    }
}
