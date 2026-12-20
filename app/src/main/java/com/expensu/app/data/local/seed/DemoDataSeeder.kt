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
import com.expensu.app.data.local.entity.CategoryBudgetEntity
import com.expensu.app.data.local.entity.DebtLoanEntity
import com.expensu.app.data.local.entity.GroupExpenseEntity
import com.expensu.app.data.local.entity.GroupExpenseSplitEntity
import com.expensu.app.data.local.entity.InsurancePolicyEntity
import com.expensu.app.data.local.entity.InvestmentEntity
import com.expensu.app.data.local.entity.ProfileEntity
import com.expensu.app.data.local.entity.RecurringBillEntity
import com.expensu.app.data.local.entity.SavingsGoalEntity
import com.expensu.app.data.local.entity.SplitGroupEntity
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.local.entity.TransactionTemplateEntity
import com.expensu.app.data.repository.AccountRepository
import com.expensu.app.data.repository.BudgetRepository
import com.expensu.app.data.repository.DebtLoanRepository
import com.expensu.app.data.repository.DemoIds
import com.expensu.app.data.repository.PlanningRepository
import com.expensu.app.data.repository.RecurringRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.SplitGroupRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.data.repository.WealthRepository
import com.expensu.app.util.BudgetPeriodCalc
import com.expensu.app.util.GroupSettlementCalc
import com.expensu.app.util.LoanEmiCalc
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Seeds realistic sample data showcasing every Expensu module:
 * - Personal budgets, accounts, transfers, tags, sub-categories, templates & receipts
 * - Multi-currency split groups & shared expenses
 * - Category budgets with rollover & savings goals
 * - Bank loans (with EMI schedule) & Lend/Borrow records with partial repayments
 * - Fold-style Net Worth, Investments (MF/Stocks/EPF/FD/PPF/Gold), Insurance & Refund Center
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
    private val planningRepo: PlanningRepository,
    private val debtLoanRepo: DebtLoanRepository,
    private val wealthRepo: WealthRepository,
    private val settingsRepo: SettingsRepository
) {
    suspend fun seedAll() {
        removeDemoData()

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        fun ts(daysAgo: Long, hour: Int, min: Int): Long =
            today.minusDays(daysAgo).atTime(LocalTime.of(hour, min)).atZone(zone).toInstant().toEpochMilli()

        fun futureDay(daysAhead: Long): Long =
            today.plusDays(daysAhead).atStartOfDay(zone).toInstant().toEpochMilli()

        val txIds = mutableListOf<Long>()
        val billIds = mutableListOf<Long>()
        val groupIds = mutableListOf<Long>()
        val budgetIds = mutableListOf<Long>()
        val accountIds = mutableListOf<Long>()
        val profileIds = mutableListOf<Long>()
        val categoryBudgetIds = mutableListOf<Long>()
        val goalIds = mutableListOf<Long>()
        val loanIds = mutableListOf<Long>()
        val templateIds = mutableListOf<Long>()
        val investmentIds = mutableListOf<Long>()
        val policyIds = mutableListOf<Long>()

        // 0. Profiles / Separate Books
        planningRepo.ensureDefaultProfile()
        profileIds += planningRepo.upsertProfile(
            ProfileEntity(name = "Freelance / Business", emoji = "💼", currencyCode = "INR", isDefault = false)
        )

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

        // 4. Personal Transactions (with sub-categories, tags, people, assets, transfers, refunds & prior-period history)
        val coffeeReceipt = receipt("blue_tokai", "Blue Tokai Coffee", listOf("Iced Pour Over  x1", "Subtotal        240.00", "GST (5%)         12.00", "TOTAL           252.00"))
        val groceryReceipt = receipt("freshmart", "FreshMart Groceries", listOf("Milk 1L          68.00", "Produce        540.00", "Snacks         430.00", "TOTAL         1,038.00"))
        val shoesReceipt = receipt("decathlon", "Decathlon", listOf("Running Shoes  2890.00", "TOTAL          2890.00"))
        val cabReceipt = receipt("cab", "City Cabs", listOf("Ride           390.00", "TOTAL          390.00"))

        val personalEntries = listOf(
            TransactionEntity(type = "income", amount = 58000.0, date = ts(9, 10, 15), category = "Salary", subCategory = "Monthly Pay", note = "Monthly Salary", paymentMethod = "Bank", accountId = bankId, tagsCsv = "salary"),
            TransactionEntity(type = "transfer", amount = 4000.0, date = ts(6, 11, 0), category = "Transfer", subCategory = "Self Transfer", note = "Top up UPI & Cash", paymentMethod = "Bank", accountId = bankId, toAccountId = upiId, tagsCsv = "self-transfer"),
            TransactionEntity(type = "expense", amount = 240.0, date = ts(0, 9, 10), category = "Coffee", subCategory = "Cafe", note = "Iced Pour Over", place = "Blue Tokai", paymentMethod = "UPI", accountId = upiId, attachmentUri = coffeeReceipt, tagsCsv = "coffee,daily"),
            TransactionEntity(type = "expense", amount = 620.0, date = ts(0, 13, 30), category = "Food", subCategory = "Lunch", note = "Lunch Bowl", place = "Greenhouse Cafe", paymentMethod = "UPI", accountId = upiId, personName = "Aarav", tagsCsv = "team,lunch"),
            TransactionEntity(type = "expense", amount = 1480.0, date = ts(1, 18, 45), category = "Groceries", subCategory = "Supermarket", note = "Weekly produce & milk", place = "FreshMart", paymentMethod = "Card", accountId = cardAccountId, creditCardId = cardId, attachmentUri = groceryReceipt, tagsCsv = "home"),
            TransactionEntity(type = "expense", amount = 390.0, date = ts(2, 21, 15), category = "Transport", subCategory = "Cab/Auto", note = "Late cab home", place = "Downtown", paymentMethod = "Cash", accountId = cashId, attachmentUri = cabReceipt, tagsCsv = "commute"),
            TransactionEntity(type = "expense", amount = 2890.0, date = ts(3, 16, 20), category = "Shopping", subCategory = "Clothing", note = "Running Shoes", place = "Decathlon", paymentMethod = "Card", accountId = cardAccountId, creditCardId = cardId, attachmentUri = shoesReceipt, tagsCsv = "fitness"),
            TransactionEntity(type = "expense", amount = 1850.0, date = ts(3, 10, 30), category = "Transport", subCategory = "Fuel", note = "Full tank petrol", place = "IndianOil", paymentMethod = "Card", accountId = cardAccountId, creditCardId = cardId, assetName = "Honda City", tagsCsv = "car,fuel"),
            TransactionEntity(type = "expense", amount = 450.0, date = ts(4, 11, 0), category = "Health", subCategory = "Pharmacy", note = "Vitamins & pharmacy", paymentMethod = "Cash", accountId = cashId, tagsCsv = "health"),
            TransactionEntity(type = "expense", amount = 780.0, date = ts(5, 20, 0), category = "Entertainment", subCategory = "Movies", note = "IMAX Movie Tickets", place = "PVR", paymentMethod = "UPI", accountId = upiId, personName = "Maya", tagsCsv = "weekend"),
            TransactionEntity(type = "expense", amount = 180.0, date = ts(0, 8, 20), category = "Transport", subCategory = "Cab/Auto", note = "Auto to metro", place = "Andheri", paymentMethod = "Cash", accountId = cashId, tagsCsv = "commute"),
            TransactionEntity(type = "income", amount = 8500.0, date = ts(3, 19, 0), category = "Freelance", subCategory = "Client Work", note = "Logo design invoice", paymentMethod = "Bank", accountId = bankId, personName = "Client Studio", tagsCsv = "freelance"),
            TransactionEntity(type = "expense", amount = 320.0, date = ts(2, 12, 40), category = "Health", subCategory = "Pharmacy", note = "Pharmacist refill", place = "Apollo", paymentMethod = "Wallet", accountId = walletId),
            TransactionEntity(type = "expense", amount = 760.0, date = ts(1, 9, 5), category = "Groceries", subCategory = "Vegetables", note = "Farmers market", place = "Sunday Bazaar", paymentMethod = "Cash", accountId = cashId, tagsCsv = "home"),
            TransactionEntity(type = "expense", amount = 999.0, date = ts(2, 10, 0), category = "Bills", subCategory = "Internet", note = "Fiber Internet", paymentMethod = "UPI", accountId = upiId, tagsCsv = "bills"),
            // Refund Center demo entries
            TransactionEntity(type = "expense", amount = 3600.0, date = ts(4, 14, 0), category = "Travel", subCategory = "Flights", note = "Client site flight (reimbursable)", place = "IndiGo", paymentMethod = "Card", accountId = cardAccountId, creditCardId = cardId, tagsCsv = "work,reimbursable", isRefundable = true, refundedAmount = 0.0),
            TransactionEntity(type = "expense", amount = 2400.0, date = ts(5, 19, 30), category = "Food", subCategory = "Dining Out", note = "Team dinner (split refund)", place = "Social", paymentMethod = "UPI", accountId = upiId, personName = "Rohan", tagsCsv = "work,shared", isRefundable = true, refundedAmount = 1200.0),
            // Prior-period transactions so Period-over-Period comparison in Insights shows real delta %
            TransactionEntity(type = "expense", amount = 4200.0, date = ts(36, 13, 0), category = "Food", subCategory = "Dining Out", note = "Last month dining", place = "Bistro", paymentMethod = "UPI", accountId = upiId),
            TransactionEntity(type = "expense", amount = 6500.0, date = ts(38, 17, 0), category = "Shopping", subCategory = "Electronics", note = "USB-C Dock", place = "Amazon", paymentMethod = "Card", accountId = cardAccountId, assetName = "MacBook Pro")
        )
        personalEntries.forEach { txIds += transactionRepo.upsert(it) }

        // 5. Transaction Templates (Paisa quick templates)
        listOf(
            TransactionTemplateEntity(name = "Morning Coffee", type = "expense", amount = 240.0, category = "Coffee", subCategory = "Cafe", paymentMethod = "UPI", accountId = upiId, note = "Pour over", place = "Blue Tokai", tagsCsv = "coffee"),
            TransactionTemplateEntity(name = "Metro Commute", type = "expense", amount = 60.0, category = "Transport", subCategory = "Metro/Bus", paymentMethod = "UPI", accountId = upiId, note = "Daily metro"),
            TransactionTemplateEntity(name = "Card Bill Transfer", type = "transfer", amount = 5000.0, category = "Transfer", subCategory = "Card Bill", paymentMethod = "Bank", accountId = bankId, toAccountId = cardAccountId, note = "Monthly card payment")
        ).forEach { templateIds += planningRepo.upsertTemplate(it) }

        // 6. Category Budgets with Rollover
        listOf(
            CategoryBudgetEntity(category = "Food", limitAmount = 6000.0, periodType = "monthly", rolloverEnabled = true, rolloverCarry = 650.0, alertThresholdPct = 80),
            CategoryBudgetEntity(category = "Shopping", limitAmount = 3500.0, periodType = "monthly", rolloverEnabled = true, rolloverCarry = 0.0, alertThresholdPct = 80),
            CategoryBudgetEntity(category = "Transport", limitAmount = 3000.0, periodType = "monthly", rolloverEnabled = true, rolloverCarry = 400.0, alertThresholdPct = 80),
            CategoryBudgetEntity(category = "Groceries", limitAmount = 4500.0, periodType = "monthly", rolloverEnabled = false, rolloverCarry = 0.0, alertThresholdPct = 85)
        ).forEach { categoryBudgetIds += planningRepo.upsertCategoryBudget(it) }

        // 7. Savings Goals
        listOf(
            SavingsGoalEntity(name = "Emergency Fund", emoji = "🛡️", targetAmount = 300000.0, savedAmount = 185000.0, linkedAccountId = bankId, colorIndex = 0),
            SavingsGoalEntity(name = "Bhubaneswar & Puri Trip", emoji = "🏖️", targetAmount = 45000.0, savedAmount = 31000.0, linkedAccountId = bankId, colorIndex = 1),
            SavingsGoalEntity(name = "Laptop Upgrade", emoji = "💻", targetAmount = 110000.0, savedAmount = 48000.0, colorIndex = 2)
        ).forEach { goalIds += planningRepo.upsertGoal(it) }

        // 8. Bank Loans & Lend / Borrow
        val carEmi = LoanEmiCalc.calculate(500000.0, 9.25, 60).monthlyEmi
        val carLoanId = debtLoanRepo.upsertLoan(
            DebtLoanEntity(
                title = "Car Loan",
                kind = DebtLoanEntity.KIND_BANK_LOAN,
                counterparty = "HDFC Bank",
                principalAmount = 500000.0,
                annualInterestRate = 9.25,
                tenureMonths = 60,
                emiAmount = carEmi,
                paidAmount = 115000.0,
                startDate = ts(365, 10, 0),
                dueDay = 5,
                note = "Honda City 5-year loan"
            )
        )
        loanIds += carLoanId
        val lentId = debtLoanRepo.upsertLoan(
            DebtLoanEntity(
                title = "Concert Tickets Advance",
                kind = DebtLoanEntity.KIND_LENT,
                counterparty = "Rahul",
                principalAmount = 8000.0,
                paidAmount = 2500.0,
                startDate = ts(14, 18, 0),
                note = "Settling in 2 parts"
            )
        )
        loanIds += lentId
        val borrowedId = debtLoanRepo.upsertLoan(
            DebtLoanEntity(
                title = "Shared Camera Lens",
                kind = DebtLoanEntity.KIND_BORROWED,
                counterparty = "Ananya",
                principalAmount = 4500.0,
                paidAmount = 1500.0,
                startDate = ts(10, 15, 0)
            )
        )
        loanIds += borrowedId

        // 9. Investments & Assets Portfolio (Fold-style)
        listOf(
            InvestmentEntity(name = "Nifty 50 Index Fund", assetType = "Mutual Fund", institution = "Zerodha Coin", investedAmount = 150000.0, currentValue = 184500.0, units = 812.4, note = "Monthly SIP ₹10,000"),
            InvestmentEntity(name = "Parag Parikh Flexi Cap", assetType = "Mutual Fund", institution = "Groww", investedAmount = 90000.0, currentValue = 108200.0, units = 1320.0, note = "Direct Growth"),
            InvestmentEntity(name = "TCS & HDFC Bank", assetType = "Stocks/ETF", institution = "Zerodha", investedAmount = 75000.0, currentValue = 82400.0, note = "Long-term equity"),
            InvestmentEntity(name = "EPF Balance", assetType = "EPF", institution = "EPFO", investedAmount = 210000.0, currentValue = 238000.0, interestRate = 8.25),
            InvestmentEntity(name = "SBI Fixed Deposit", assetType = "FD", institution = "SBI", investedAmount = 100000.0, currentValue = 107200.0, interestRate = 7.1, maturityDate = futureDay(210)),
            InvestmentEntity(name = "PPF Account", assetType = "PPF", institution = "Post Office", investedAmount = 85000.0, currentValue = 94600.0, interestRate = 7.1),
            InvestmentEntity(name = "Sovereign Gold Bonds", assetType = "Gold", institution = "RBI", investedAmount = 60000.0, currentValue = 78500.0, units = 10.0, interestRate = 2.5)
        ).forEach { investmentIds += wealthRepo.upsertInvestment(it) }

        // 10. Insurance Policies (Fold-style)
        listOf(
            InsurancePolicyEntity(title = "Family Floater Health", policyType = "Health", insurer = "HDFC Ergo", policyNumber = "HE-8841209", sumAssured = 1000000.0, premiumAmount = 18500.0, frequency = "yearly", renewalDate = futureDay(24), note = "Covers parents + self"),
            InsurancePolicyEntity(title = "Term Life Shield", policyType = "Term Life", insurer = "Max Life", policyNumber = "ML-5529014", sumAssured = 10000000.0, premiumAmount = 14200.0, frequency = "yearly", renewalDate = futureDay(140)),
            InsurancePolicyEntity(title = "Honda City Comprehensive", policyType = "Vehicle", insurer = "ICICI Lombard", policyNumber = "IL-3309182", sumAssured = 650000.0, premiumAmount = 11800.0, frequency = "yearly", renewalDate = futureDay(85))
        ).forEach { policyIds += wealthRepo.upsertPolicy(it) }

        // 11. Split Group 1: Dual-currency Trip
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

        // 12. Split Group 2: Shared Apartment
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
                accountIds = accountIds,
                profileIds = profileIds,
                categoryBudgetIds = categoryBudgetIds,
                goalIds = goalIds,
                loanIds = loanIds,
                templateIds = templateIds,
                investmentIds = investmentIds,
                policyIds = policyIds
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
        ids.profileIds.forEach { planningRepo.deleteProfile(it) }
        ids.categoryBudgetIds.forEach { planningRepo.deleteCategoryBudget(it) }
        ids.goalIds.forEach { planningRepo.deleteGoal(it) }
        ids.loanIds.forEach { debtLoanRepo.deleteLoan(it) }
        ids.templateIds.forEach { planningRepo.deleteTemplate(it) }
        ids.investmentIds.forEach { wealthRepo.deleteInvestment(it) }
        ids.policyIds.forEach { wealthRepo.deletePolicy(it) }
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
