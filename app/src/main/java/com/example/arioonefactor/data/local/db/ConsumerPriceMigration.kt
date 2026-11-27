package com.example.arioonefactor.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Optional suggested consumer price. Existing sale/cost fields keep their original meaning. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `Product` ADD COLUMN `consumerPrice` INTEGER")
        db.execSQL("ALTER TABLE `ReceiptItem` ADD COLUMN `consumerPrice` INTEGER")
    }
}
