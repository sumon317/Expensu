package com.expensu.app.data.local.seed

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import com.expensu.app.data.local.dao.SplitGroupDao
import com.expensu.app.data.local.entity.AccountEntity
import com.expensu.app.data.local.entity.GroupExpenseEntity
import com.expensu.app.data.local.entity.GroupExpenseSplitEntity
import com.expensu.app.data.local.entity.RecurringBillEntity
import com.expensu.app.data.local.entity.SplitGroupEntity
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.repository.AccountRepository
import com.expensu.app.data.repository.BudgetRepository
import com.expensu.app.data.repository.DemoIds
import com.expensu.app.data.repository.RecurringRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.SplitGroupRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.util.BudgetPeriodCalc
import com.expensu.app.util.GroupSettlementCalc
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Seeds realistic sample data showcasing Minus-style personal budgets + recurring bills + cards
 * alongside Caravella-style multi-currency trip groups and shared expenses.
 *
 * Every inserted row is tracked in [SettingsRepository] so the whole showcase can be removed
 * again from the Vault without touching the user's real data.
 */
@Singleton
class DemoDataSeeder @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val transactionRepo: TransactionRepository,
    private val budgetRepo: BudgetRepository,
    private val recurringRepo: RecurringRepository,
    private val groupRepo: SplitGroupRepository,
    private val groupDao: SplitGroupDao,
    private val accountRepo: AccountRepository,
    private val settingsRepo: SettingsRepository
) {
    suspend fun seedAll() {
        removeDemoData()

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        fun ts(daysAgo: Long, hour: Int, min: Int): Long =
            today.minusDays(daysAgo).atTime(LocalTime.of(hour, min)).atZone(zone).toInstant().toEpochMilli()

        val txIds = mutableListOf<Long>()
        val billIds = mutableListOf<Long>()
        val groupIds = mutableListOf<Long>()
        val budgetIds = mutableListOf<Long>()
        val accountIds = mutableListOf<Long>()

        // 1. Active Monthly Budget
        budgetIds += budgetRepo.startPeriod(
            periodType = BudgetPeriodCalc.MONTHLY,
            budgetAmount = 32000.0,
            customName = "Monthly Allowance"
        )

        // 2. Accounts
        val bankAccount = AccountEntity(name = "HDFC Bank", type = "Bank", openingBalance = 42000.0, colorIndex = 1)
        val cashAccount = AccountEntity(name = "Cash Wallet", type = "Cash", openingBalance = 2500.0, colorIndex = 2)
        val cardAccount = AccountEntity(name = "Sapphire Card", type = "Card", openingBalance = 0.0, colorIndex = 0)
        val upiAccount = AccountEntity(name = "UPI · Paytm", type = "UPI", openingBalance = 1200.0, colorIndex = 3)
        val walletAccount = AccountEntity(name = "Wallet", type = "Wallet", openingBalance = 800.0, colorIndex = 4)
        listOf(bankAccount, cashAccount, cardAccount, upiAccount, walletAccount).forEach {
            accountIds += accountRepo.upsert(it)
        }
        val bankId = accountIds[0]
        val cashId = accountIds[1]
        val cardAccountId = accountIds[2]
        val upiId = accountIds[3]
        val walletId = accountIds[4]

        // 3. Credit Card & Recurring Bills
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
        billIds += cardId
        billIds += recurringRepo.upsert(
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
        billIds += recurringRepo.upsert(
            RecurringBillEntity(
                title = "Fiber Internet",
                kind = "bill",
                amount = 999.0,
                category = "Bills",
                frequency = BudgetPeriodCalc.FREQ_MONTHLY,
                anchorDate = ts(-2, 10, 0)
            )
        )

        // 4. Personal Transactions across recent days
        val coffeeReceipt = receipt("blue_tokai", "Blue Tokai Coffee", listOf("Iced Pour Over  x1", "Subtotal        240.00", "GST (5%)         12.00", "TOTAL           252.00"))
        val groceryReceipt = receipt("freshmart", "FreshMart Groceries", listOf("Milk 1L          68.00", "Produce        540.00", "Snacks         430.00", "TOTAL         1,038.00"))
        val shoesReceipt = receipt("decathlon", "Decathlon", listOf("Running Shoes  2890.00", "TOTAL          2890.00"))
        val cabReceipt = receipt("cab", "City Cabs", listOf("Ride           390.00", "TOTAL          390.00"))

        val personalEntries = listOf(
            TransactionEntity(type = "income", amount = 58000.0, date = ts(9, 10, 15), category = "Salary", note = "Monthly Salary", paymentMethod = "Bank", accountId = bankId),
            TransactionEntity(type = "expense", amount = 240.0, date = ts(0, 9, 10), category = "Coffee", note = "Iced Pour Over", place = "Blue Tokai", paymentMethod = "UPI", accountId = upiId, attachmentUri = coffeeReceipt),
            TransactionEntity(type = "expense", amount = 620.0, date = ts(0, 13, 30), category = "Food", note = "Lunch Bowl", place = "Greenhouse Cafe", paymentMethod = "UPI", accountId = upiId),
            TransactionEntity(type = "expense", amount = 1480.0, date = ts(1, 18, 45), category = "Groceries", note = "Weekly produce & milk", place = "FreshMart", paymentMethod = "Card", accountId = cardAccountId, creditCardId = cardId, attachmentUri = groceryReceipt),
            TransactionEntity(type = "expense", amount = 390.0, date = ts(2, 21, 15), category = "Transport", note = "Late cab home", place = "Downtown", paymentMethod = "Cash", accountId = cashId, attachmentUri = cabReceipt),
            TransactionEntity(type = "expense", amount = 2890.0, date = ts(3, 16, 20), category = "Shopping", note = "Running Shoes", place = "Decathlon", paymentMethod = "Card", accountId = cardAccountId, creditCardId = cardId, attachmentUri = shoesReceipt),
            TransactionEntity(type = "expense", amount = 450.0, date = ts(4, 11, 0), category = "Health", note = "Vitamins & pharmacy", paymentMethod = "Cash", accountId = cashId),
            TransactionEntity(type = "expense", amount = 780.0, date = ts(5, 20, 0), category = "Entertainment", note = "IMAX Movie Tickets", place = "PVR", paymentMethod = "UPI", accountId = upiId),
            TransactionEntity(type = "expense", amount = 180.0, date = ts(0, 8, 20), category = "Transport", note = "Auto to metro", place = "Andheri", paymentMethod = "Cash", accountId = cashId),
            TransactionEntity(type = "income", amount = 8500.0, date = ts(3, 19, 0), category = "Freelance", note = "Logo design invoice", paymentMethod = "Bank", accountId = bankId),
            TransactionEntity(type = "expense", amount = 320.0, date = ts(2, 12, 40), category = "Health", note = "Pharmacist refill", place = "Apollo", paymentMethod = "Wallet", accountId = walletId),
            TransactionEntity(type = "expense", amount = 760.0, date = ts(1, 9, 5), category = "Groceries", note = "Farmers market", place = "Sunday Bazaar", paymentMethod = "Cash", accountId = cashId),
            TransactionEntity(type = "expense", amount = 999.0, date = ts(2, 10, 0), category = "Bills", note = "Fiber Internet", paymentMethod = "UPI", accountId = upiId)
        )
        personalEntries.forEach { txIds += transactionRepo.upsert(it) }

        // 5. Split Group 1: Dual-currency Trip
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
        groupIds += tripId
        val tripMembers = groupDao.getMembersOnce(tripId)
        val me = tripMembers.first { it.isMe }
        val aarav = tripMembers.firstOrNull { it.name == "Aarav" } ?: tripMembers.last()
        val maya = tripMembers.firstOrNull { it.name == "Maya" } ?: tripMembers.last()

        val villaReceipt = receipt("villa", "Beachfront Villa", listOf("2 nights @ 4200  8400.00", "TOTAL           8400.00"))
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
                attachmentUri = villaReceipt,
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

        // 6. Split Group 2: Shared Apartment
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
        groupIds += flatId
        val flatMembers = groupDao.getMembersOnce(flatId)
        val flatMe = flatMembers.first { it.isMe }
        val kabir = flatMembers.first { !it.isMe }
        val utilitiesReceipt = receipt("utilities", "BESCOM + Water", listOf("Electricity    1980.00", "Water           470.00", "TOTAL          2450.00"))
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
                attachmentUri = utilitiesReceipt,
                mirrorToPersonal = false
            ),
            splits = utilsSplits.map { (mId, share) -> GroupExpenseSplitEntity(expenseId = 0L, memberId = mId, shareAmount = share) },
            groupName = "Apartment 4B",
            myMemberId = flatMe.id
        )

        settingsRepo.setDemoIds(
            DemoIds(
                transactionIds = txIds,
                billIds = billIds,
                groupIds = groupIds,
                budgetIds = budgetIds,
                accountIds = accountIds
            )
        )
    }

    /** Removes every row created by [seedAll]. Returns true when something was removed. */
    suspend fun removeDemoData(): Boolean {
        val ids = settingsRepo.getDemoIds()
        if (ids.isEmpty) return false
        ids.groupIds.forEach { groupRepo.deleteGroup(it) }
        ids.billIds.forEach { billId ->
            transactionRepo.deleteByRecurringId(billId)
            recurringRepo.deleteById(billId)
        }
        ids.transactionIds.forEach { transactionRepo.deleteById(it) }
        ids.accountIds.forEach { accountRepo.deleteById(it) }
        ids.budgetIds.forEach { budgetRepo.deleteById(it) }
        if (ids.budgetIds.isNotEmpty()) budgetRepo.reactivateLatest()
        File(context.filesDir, "demo_receipts").deleteRecursively()
        settingsRepo.clearDemoIds()
        return true
    }

    /**
     * Draws a simple paper-receipt bitmap into app storage and returns its file URI so the
     * demo ledger can showcase attached receipts without bundling binary assets.
     */
    private fun receipt(slug: String, title: String, lines: List<String>): String {
        return runCatching {
            val dir = File(context.filesDir, "demo_receipts").apply { mkdirs() }
            val file = File(dir, "$slug.png")

            val width = 720
            val height = 1040
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.rgb(250, 248, 242))

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(28, 28, 28)
                textSize = 46f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(52, 52, 52)
                textSize = 32f
                typeface = Typeface.MONOSPACE
            }
            val faintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(180, 176, 166)
                strokeWidth = 2f
            }

            canvas.drawText("EXPENSU MART", width / 2f, 110f, titlePaint)
            canvas.drawText(title, width / 2f, 165f, titlePaint)
            canvas.drawLine(50f, 205f, width - 50f, 205f, faintPaint)

            var y = 280f
            lines.forEach { line ->
                canvas.drawText(line, 60f, y, bodyPaint)
                y += 54f
            }

            canvas.drawLine(50f, y + 10f, width - 50f, y + 10f, faintPaint)
            canvas.drawText("Thank you!", width / 2f, y + 80f, titlePaint)
            canvas.drawText("demo receipt · expensu", width / 2f, height - 60f, bodyPaint.apply { textAlign = Paint.Align.CENTER })

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            bitmap.recycle()
            Uri.fromFile(file).toString()
        }.getOrDefault("")
    }
}
