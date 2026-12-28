package com.example.arioonefactor.data.local.db

import androidx.annotation.Keep
import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.arioonefactor.data.local.db.dao.AmountDao
import com.example.arioonefactor.data.local.db.dao.BuyerDao
import com.example.arioonefactor.data.local.db.dao.CashbookDao
import com.example.arioonefactor.data.local.db.dao.ProductDao
import com.example.arioonefactor.data.local.db.dao.PurchaseDao
import com.example.arioonefactor.data.local.db.dao.ReceiptDao
import com.example.arioonefactor.data.local.db.dao.ReceiptItemDao
import com.example.arioonefactor.data.local.db.dao.ReminderDao
import com.example.arioonefactor.data.local.db.dao.SellerDao
import com.example.arioonefactor.data.local.db.entities.Amount
import com.example.arioonefactor.data.local.db.entities.Buyer
import com.example.arioonefactor.data.local.db.entities.CashbookEntry
import com.example.arioonefactor.data.local.db.entities.Product
import com.example.arioonefactor.data.local.db.entities.PurchaseRecord
import com.example.arioonefactor.data.local.db.entities.PurchaseReminder
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.data.local.db.entities.Seller

/**
 * Sowda database — v5.
 *
 * v1–v4 → v5 is handled by defensive convergence migrations
 * ([SowdaMigrations]): legacy tables/rows are preserved, missing columns are
 * added, three new tables appear. `exportSchema=true` is now ON so every
 * future schema is committed under app/schemas and migrations become exact.
 * The database file name stays `business_db` for upgrade compatibility.
 */
@Keep
@Database(
    entities = [
        Seller::class,
        Buyer::class,
        Product::class,
        Receipt::class,
        ReceiptItem::class,
        Amount::class,
        CashbookEntry::class,
        PurchaseRecord::class,
        PurchaseReminder::class
    ],
    version = 5,
    exportSchema = true
)

abstract class DataBase : RoomDatabase() {

    abstract fun sellerDao(): SellerDao
    abstract fun buyerDao(): BuyerDao
    abstract fun productDao(): ProductDao
    abstract fun receiptDao(): ReceiptDao
    abstract fun receiptItemDao(): ReceiptItemDao
    abstract fun amountDao(): AmountDao
    abstract fun cashbookDao(): CashbookDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun reminderDao(): ReminderDao
}
