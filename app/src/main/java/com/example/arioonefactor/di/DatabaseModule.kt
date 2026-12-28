package com.example.arioonefactor.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.SowdaMigrations
import com.example.arioonefactor.data.local.db.dao.AmountDao
import com.example.arioonefactor.data.local.db.dao.BuyerDao
import com.example.arioonefactor.data.local.db.dao.CashbookDao
import com.example.arioonefactor.data.local.db.dao.ProductDao
import com.example.arioonefactor.data.local.db.dao.PurchaseDao
import com.example.arioonefactor.data.local.db.dao.ReceiptDao
import com.example.arioonefactor.data.local.db.dao.ReceiptItemDao
import com.example.arioonefactor.data.local.db.dao.ReminderDao
import com.example.arioonefactor.data.local.db.dao.SellerDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideMyDatabase(@ApplicationContext context: Context): DataBase {
        return Room.databaseBuilder(
             context,
            DataBase::class.java,
            "business_db"
        )
            // v1|v2|v3|v4 → v5 defensive convergence (never destructive).
            .addMigrations(*SowdaMigrations.ALL)
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .build()
    }

    @Provides
    fun provideSellerDao(db: DataBase): SellerDao{
        return db.sellerDao()
    }

    @Provides
    fun provideBuyerDao(db: DataBase): BuyerDao{
        return db.buyerDao()
    }

    @Provides
    fun provideProductDao(db: DataBase): ProductDao{
        return db.productDao()
    }

    @Provides
    fun provideReceiptDao(db: DataBase): ReceiptDao{
        return db.receiptDao()
    }

    @Provides
    fun provideReceiptItemDao(db: DataBase): ReceiptItemDao{
        return db.receiptItemDao()
    }

    @Provides
    fun provideAmountDao(db: DataBase): AmountDao {
        return db.amountDao()
    }

    @Provides
    fun provideCashbookDao(db: DataBase): CashbookDao = db.cashbookDao()

    @Provides
    fun providePurchaseDao(db: DataBase): PurchaseDao = db.purchaseDao()

    @Provides
    fun provideReminderDao(db: DataBase): ReminderDao = db.reminderDao()

}
