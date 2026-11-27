package com.example.arioonefactor.data.local.db

import com.example.arioonefactor.data.local.db.dao.CashEntryDao
import com.example.arioonefactor.data.local.db.entities.CashEntry
import androidx.annotation.Keep
import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.arioonefactor.data.local.db.dao.AmountDao
import com.example.arioonefactor.data.local.db.dao.BuyerDao
import com.example.arioonefactor.data.local.db.dao.ProductDao
import com.example.arioonefactor.data.local.db.dao.ReceiptDao
import com.example.arioonefactor.data.local.db.dao.ReceiptItemDao
import com.example.arioonefactor.data.local.db.dao.SellerDao
import com.example.arioonefactor.data.local.db.entities.Buyer
import com.example.arioonefactor.data.local.db.entities.Product
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.data.local.db.entities.Seller
import com.example.arioonefactor.data.local.db.entities.Amount

@Keep
@Database(
    entities = [
        Seller::class,
        Buyer::class,
        Product::class,
        Receipt::class,
        ReceiptItem::class,
        CashEntry::class,
        Amount::class
    ],
    version = 2,
    exportSchema = true
)

abstract class DataBase : RoomDatabase() {

    abstract fun cashEntryDao(): CashEntryDao

    abstract fun sellerDao(): SellerDao
    abstract fun buyerDao(): BuyerDao
    abstract fun productDao(): ProductDao
    abstract fun receiptDao(): ReceiptDao
    abstract fun receiptItemDao(): ReceiptItemDao
    abstract fun amountDao(): AmountDao
}


