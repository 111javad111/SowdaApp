package com.example.arioonefactor.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * ═══════════════════════════════════════════════════════════════
 *  مایگریشن ۳ → ۴
 *
 *  تغییرات نسبت به نسخهٔ ۳:
 *
 *  ۱) ReceiptItem  →  افزودن ستون  returned
 *     (ستون date از قبل در نسخهٔ ۳ وجود دارد)
 *
 *  ۲) Receipt      →  افزودن ستون‌های  tax  و  wage
 *     (ستون disCount از قبل در نسخهٔ ۳ وجود دارد)
 *
 *  ۳) جدول جدید Amount — سوابق پرداختی مشتریان
 *
 *  ⭐ هیچ داده‌ای حذف یا بازنویسی نمی‌شود.
 * ═══════════════════════════════════════════════════════════════
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {

        // ─────────── ۱. ReceiptItem: فقط returned ───────────
        // Boolean در Room به INTEGER نگاشت می‌شود (0 = false)
        db.execSQL(
            "ALTER TABLE `ReceiptItem` ADD COLUMN `returned` INTEGER NOT NULL DEFAULT 0"
        )

        // ─────────── ۲. Receipt: tax و wage ───────────
        db.execSQL(
            "ALTER TABLE `Receipt` ADD COLUMN `tax` INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL(
            "ALTER TABLE `Receipt` ADD COLUMN `wage` INTEGER NOT NULL DEFAULT 0"
        )

        // ─────────── ۳. جدول جدید Amount ───────────
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `Amount` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `userId` INTEGER NOT NULL,
                `name` TEXT NOT NULL,
                `pasDebt` INTEGER NOT NULL,
                `amount` INTEGER NOT NULL,
                `newDebt` INTEGER NOT NULL,
                `typePayment` TEXT NOT NULL,
                `date` TEXT NOT NULL
            )
            """.trimIndent()
        )
    }
}
