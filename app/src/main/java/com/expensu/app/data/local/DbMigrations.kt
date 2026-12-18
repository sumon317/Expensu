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
}
