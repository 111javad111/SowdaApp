package com.example.arioonefactor.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.MIGRATION_2_3
import com.example.arioonefactor.data.local.db.MIGRATION_1_2
import com.example.arioonefactor.data.local.db.dao.AmountDao
import com.example.arioonefactor.data.local.db.dao.BuyerDao
import com.example.arioonefactor.data.local.db.dao.ProductDao
import com.example.arioonefactor.data.local.db.dao.ReceiptDao
import com.example.arioonefactor.data.local.db.dao.ReceiptItemDao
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
        com.example.arioonefactor.utils.BackupManager.applyPendingRestore(context)
        return Room.databaseBuilder(
             context,
            DataBase::class.java,
            "business_db"
        )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, com.example.arioonefactor.business.MIGRATION_3_4, com.example.arioonefactor.business.MIGRATION_4_5)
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

}