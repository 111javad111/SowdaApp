package com.example.arioonefactor.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Additive upgrade from the published version. Never use destructive fallback for accounting data. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS `CashEntry` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `title` TEXT NOT NULL, `category` TEXT NOT NULL, `amount` INTEGER NOT NULL,
            `income` INTEGER NOT NULL, `date` TEXT NOT NULL, `note` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL)""")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_CashEntry_date` ON `CashEntry` (`date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ReceiptItem_receiptId` ON `ReceiptItem` (`receiptId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ReceiptItem_productName` ON `ReceiptItem` (`productName`)")
    }
}
