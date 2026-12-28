package com.example.arioonefactor.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Sowda database migrations.
 *
 * ## Why defensive "convergence" migrations (1|2|3|4 → 5)?
 * The production database version on user devices is UNKNOWN:
 *  - the shipped source declares version 1 with `exportSchema=false`;
 *  - a `MIGRATION_3_4` existed in-repo but was commented out, and its SQL
 *    created `Amount` without the entity's `createdAt` column (broken);
 *  - the committed release APK's dex contains no `addMigrations` call, so it
 *    was built from yet another source state.
 * Exact v2/v3 schemas are unrecoverable from the artefacts. The only safe
 * upgrade path is therefore an idempotent convergence: create any missing
 * table with the current schema, add any missing *converged* column with the
 * exact type/default the entity declares, and NEVER drop or rewrite data.
 * See docs/PHASE1_AUDIT.md §4 and docs/PHASE3_ARCHITECTURE.md §4.
 *
 * New v5 tables (CashbookEntry, PurchaseRecord, PurchaseReminder) are created
 * wholesale; legacy tables only gain columns. After the first local build,
 * `exportSchema=true` schema JSONs in app/schemas make future migrations
 * exact — this file then becomes historical.
 */
object SowdaMigrations {

    val MIGRATION_1_5 = object : Migration(1, 5) {
        override fun migrate(db: SupportSQLiteDatabase) = convergeToV5(db)
    }
    val MIGRATION_2_5 = object : Migration(2, 5) {
        override fun migrate(db: SupportSQLiteDatabase) = convergeToV5(db)
    }
    val MIGRATION_3_5 = object : Migration(3, 5) {
        override fun migrate(db: SupportSQLiteDatabase) = convergeToV5(db)
    }
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) = convergeToV5(db)
    }

    /** All migrations to register on the Room builder. */
    val ALL: Array<Migration> = arrayOf(MIGRATION_1_5, MIGRATION_2_5, MIGRATION_3_5, MIGRATION_4_5)

    fun convergeToV5(db: SupportSQLiteDatabase) {
        // ── 1. Legacy tables: create only if entirely absent (fresh/partial
        //       databases). Existing tables are left byte-for-byte intact. ──
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `Seller` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `sellerName` TEXT NOT NULL,
                `businessName` TEXT NOT NULL,
                `sellerNIN` TEXT NOT NULL,
                `sellerPhone` TEXT NOT NULL,
                `sellerCN` TEXT NOT NULL,
                `sellerIBAN` TEXT NOT NULL,
                `address` TEXT NOT NULL,
                `type` INTEGER NOT NULL,
                `date` TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `Buyer` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `buyerName` TEXT NOT NULL,
                `buyerPhone` TEXT NOT NULL,
                `buyerDebt` INTEGER NOT NULL,
                `buyerFixedDebt` INTEGER NOT NULL,
                `buyerAddress` TEXT NOT NULL,
                `type` INTEGER NOT NULL,
                `date` TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `Product` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `price` INTEGER,
                `sellePrice` INTEGER,
                `profit` INTEGER NOT NULL,
                `sellWeight` INTEGER NOT NULL,
                `type` TEXT NOT NULL,
                `img` TEXT,
                `details` TEXT NOT NULL,
                `date` TEXT NOT NULL,
                `stockQuantity` TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `Receipt` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `receiptNumber` INTEGER NOT NULL,
                `recNum` TEXT NOT NULL,
                `sellerName` TEXT NOT NULL,
                `sellerNIN` TEXT NOT NULL,
                `sellerPhon` TEXT NOT NULL,
                `sellerCN` TEXT NOT NULL,
                `sellerIBAN` TEXT NOT NULL,
                `sellerAddress` TEXT NOT NULL,
                `sellerBusiness` TEXT NOT NULL,
                `buyerId` INTEGER NOT NULL,
                `buyerName` TEXT NOT NULL,
                `buyerPhon` TEXT NOT NULL,
                `buyerDebt` INTEGER NOT NULL,
                `totalAmount` INTEGER NOT NULL,
                `paymentAmount` INTEGER NOT NULL,
                `finalAmount` INTEGER NOT NULL,
                `disCount` INTEGER NOT NULL,
                `tax` INTEGER NOT NULL DEFAULT 0,
                `wage` INTEGER NOT NULL DEFAULT 0,
                `paymentMethod` TEXT NOT NULL,
                `date` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `signatureBytes` BLOB,
                `status` TEXT NOT NULL DEFAULT 'ACTIVE',
                `cancelledAt` INTEGER NOT NULL DEFAULT 0,
                `cancelReason` TEXT,
                `dueDateJalali` TEXT,
                `dueEpochDay` INTEGER
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ReceiptItem` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `receiptId` INTEGER,
                `productName` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `quantity` REAL NOT NULL,
                `unitPrice` INTEGER NOT NULL,
                `totalPrice` INTEGER NOT NULL,
                `profit` INTEGER NOT NULL,
                `returned` INTEGER NOT NULL DEFAULT 0,
                `date` TEXT NOT NULL DEFAULT '',
                `productId` INTEGER,
                FOREIGN KEY(`receiptId`) REFERENCES `Receipt`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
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
                `date` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        // ── 2. Converged columns on legacy tables (only columns whose entity
        //       declares the matching defaultValue; added iff missing). ──
        ensureColumn(db, "Amount", "createdAt", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn(db, "Receipt", "tax", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn(db, "Receipt", "wage", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn(db, "Receipt", "status", "TEXT NOT NULL DEFAULT 'ACTIVE'")
        ensureColumn(db, "Receipt", "cancelledAt", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn(db, "Receipt", "cancelReason", "TEXT")
        ensureColumn(db, "Receipt", "dueDateJalali", "TEXT")
        ensureColumn(db, "Receipt", "dueEpochDay", "INTEGER")
        ensureColumn(db, "ReceiptItem", "returned", "INTEGER NOT NULL DEFAULT 0")
        ensureColumn(db, "ReceiptItem", "date", "TEXT NOT NULL DEFAULT ''")
        ensureColumn(db, "ReceiptItem", "productId", "INTEGER")
        ensureColumn(db, "Product", "stockQuantity", "TEXT")

        // ── 3. New v5 tables + their indexes (Room naming). ──
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `CashbookEntry` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `kind` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `amountToman` INTEGER NOT NULL,
                `paymentMethod` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `dateJalali` TEXT NOT NULL,
                `epochDay` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `sourcePurchaseId` INTEGER,
                `buyerId` INTEGER
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `PurchaseRecord` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `supplierName` TEXT NOT NULL,
                `amountToman` INTEGER NOT NULL,
                `paidToman` INTEGER NOT NULL,
                `paymentMethod` TEXT NOT NULL,
                `dateJalali` TEXT NOT NULL,
                `epochDay` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `buyerId` INTEGER,
                `note` TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `PurchaseReminder` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `buyerId` INTEGER,
                `buyerName` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `checklistJson` TEXT NOT NULL,
                `dateJalali` TEXT NOT NULL,
                `epochDay` INTEGER NOT NULL,
                `timeHour` INTEGER NOT NULL,
                `done` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_CashbookEntry_epochDay` ON `CashbookEntry` (`epochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_CashbookEntry_sourcePurchaseId` ON `CashbookEntry` (`sourcePurchaseId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_CashbookEntry_buyerId` ON `CashbookEntry` (`buyerId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_PurchaseRecord_epochDay` ON `PurchaseRecord` (`epochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_PurchaseRecord_buyerId` ON `PurchaseRecord` (`buyerId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_PurchaseReminder_epochDay` ON `PurchaseReminder` (`epochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_PurchaseReminder_done` ON `PurchaseReminder` (`done`)")
    }

    private fun ensureColumn(db: SupportSQLiteDatabase, table: String, column: String, definition: String) {
        val existing = mutableSetOf<String>()
        db.query("PRAGMA table_info(`$table`)").use { cursor ->
            while (cursor.moveToNext()) {
                cursor.getString(1)?.let { existing.add(it) }
            }
        }
        if (column !in existing) {
            db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $definition")
        }
    }
}
