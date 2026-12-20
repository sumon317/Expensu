package com.expensu.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Hand-written migrations shared by the app graph and the standalone WorkManager DB. */
object DbMigrations {

    /** v5 adds the accounts table and links transactions to an account. */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `accounts` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`type` TEXT NOT NULL, " +
                    "`openingBalance` REAL NOT NULL, " +
                    "`colorIndex` INTEGER NOT NULL, " +
                    "`isArchived` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL)"
            )
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `accountId` INTEGER")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")
        }
    }

    /** v6 adds Paisa + Fold offline modules: profiles, category budgets, goals, loans, templates, investments, insurance, transfers & refunds. */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Extend transactions
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `toAccountId` INTEGER")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `subCategory` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `tagsCsv` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `personName` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `assetName` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `profileId` INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `isRefundable` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `refundedAmount` REAL NOT NULL DEFAULT 0.0")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `refundOfTransactionId` INTEGER")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_toAccountId` ON `transactions` (`toAccountId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_profileId` ON `transactions` (`profileId`)")

            // Profiles (books)
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `profiles` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`emoji` TEXT NOT NULL, " +
                    "`currencyCode` TEXT NOT NULL, " +
                    "`isDefault` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL)"
            )

            // Category budgets
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `category_budgets` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`category` TEXT NOT NULL, " +
                    "`limitAmount` REAL NOT NULL, " +
                    "`periodType` TEXT NOT NULL, " +
                    "`rolloverEnabled` INTEGER NOT NULL, " +
                    "`rolloverCarry` REAL NOT NULL, " +
                    "`alertThresholdPct` INTEGER NOT NULL, " +
                    "`profileId` INTEGER NOT NULL, " +
                    "`isActive` INTEGER NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_category_budgets_category` ON `category_budgets` (`category`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_category_budgets_profileId` ON `category_budgets` (`profileId`)")

            // Savings goals
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `savings_goals` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`emoji` TEXT NOT NULL, " +
                    "`targetAmount` REAL NOT NULL, " +
                    "`savedAmount` REAL NOT NULL, " +
                    "`deadlineDate` INTEGER, " +
                    "`linkedAccountId` INTEGER, " +
                    "`colorIndex` INTEGER NOT NULL, " +
                    "`profileId` INTEGER NOT NULL, " +
                    "`isCompleted` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_goals_profileId` ON `savings_goals` (`profileId`)")

            // Debt / Loans & Payments
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `debt_loans` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`kind` TEXT NOT NULL, " +
                    "`counterparty` TEXT NOT NULL, " +
                    "`principalAmount` REAL NOT NULL, " +
                    "`annualInterestRate` REAL NOT NULL, " +
                    "`tenureMonths` INTEGER NOT NULL, " +
                    "`emiAmount` REAL NOT NULL, " +
                    "`paidAmount` REAL NOT NULL, " +
                    "`startDate` INTEGER NOT NULL, " +
                    "`dueDay` INTEGER, " +
                    "`note` TEXT NOT NULL, " +
                    "`profileId` INTEGER NOT NULL, " +
                    "`isClosed` INTEGER NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_loans_kind` ON `debt_loans` (`kind`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_loans_profileId` ON `debt_loans` (`profileId`)")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `debt_payments` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`debtLoanId` INTEGER NOT NULL, " +
                    "`amount` REAL NOT NULL, " +
                    "`date` INTEGER NOT NULL, " +
                    "`note` TEXT NOT NULL, " +
                    "FOREIGN KEY(`debtLoanId`) REFERENCES `debt_loans`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_payments_debtLoanId` ON `debt_payments` (`debtLoanId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_payments_date` ON `debt_payments` (`date`)")

            // Transaction templates
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `transaction_templates` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`type` TEXT NOT NULL, " +
                    "`amount` REAL NOT NULL, " +
                    "`category` TEXT NOT NULL, " +
                    "`subCategory` TEXT NOT NULL, " +
                    "`paymentMethod` TEXT NOT NULL, " +
                    "`accountId` INTEGER, " +
                    "`toAccountId` INTEGER, " +
                    "`note` TEXT NOT NULL, " +
                    "`place` TEXT NOT NULL, " +
                    "`tagsCsv` TEXT NOT NULL, " +
                    "`profileId` INTEGER NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_templates_profileId` ON `transaction_templates` (`profileId`)")

            // Investments & custom net worth assets
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `investments` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`assetType` TEXT NOT NULL, " +
                    "`institution` TEXT NOT NULL, " +
                    "`investedAmount` REAL NOT NULL, " +
                    "`currentValue` REAL NOT NULL, " +
                    "`units` REAL NOT NULL, " +
                    "`interestRate` REAL, " +
                    "`maturityDate` INTEGER, " +
                    "`note` TEXT NOT NULL, " +
                    "`profileId` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_investments_assetType` ON `investments` (`assetType`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_investments_profileId` ON `investments` (`profileId`)")

            // Insurance policies
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `insurance_policies` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`policyType` TEXT NOT NULL, " +
                    "`insurer` TEXT NOT NULL, " +
                    "`policyNumber` TEXT NOT NULL, " +
                    "`sumAssured` REAL NOT NULL, " +
                    "`premiumAmount` REAL NOT NULL, " +
                    "`frequency` TEXT NOT NULL, " +
                    "`renewalDate` INTEGER NOT NULL, " +
                    "`note` TEXT NOT NULL, " +
                    "`profileId` INTEGER NOT NULL, " +
                    "`isActive` INTEGER NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_insurance_policies_renewalDate` ON `insurance_policies` (`renewalDate`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_insurance_policies_profileId` ON `insurance_policies` (`profileId`)")
        }
    }

    /** v7 adds an optional market ticker to investments for live price refresh. */
    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `investments` ADD COLUMN `ticker` TEXT NOT NULL DEFAULT ''")
        }
    }

    /** v8 stores the day's price move so the portfolio can show today's gain/loss. */
    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `investments` ADD COLUMN `dayPnl` REAL")
            db.execSQL("ALTER TABLE `investments` ADD COLUMN `dayChangePct` REAL")
        }
    }

    /** v9 adds credit-card / EMI installment tracking to recurring bills. */
    val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `recurring_bills` ADD COLUMN `installmentMonths` INTEGER")
            db.execSQL("ALTER TABLE `recurring_bills` ADD COLUMN `installmentPaid` INTEGER NOT NULL DEFAULT 0")
        }
    }

    val ALL = arrayOf(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
}
