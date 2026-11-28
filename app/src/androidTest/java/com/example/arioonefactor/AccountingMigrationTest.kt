package com.example.arioonefactor

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.MIGRATION_2_3
import com.example.arioonefactor.data.local.db.MIGRATION_1_2
import com.example.arioonefactor.data.local.db.entities.CashEntry
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountingMigrationTest {
    @Test fun publishedDatabaseUpgradesWithoutDataLoss() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "migration-test-${System.nanoTime()}.db"
        try {
            context.openOrCreateDatabase(name, 0, null).use { old ->
                old.execSQL("""CREATE TABLE `Seller` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sellerName` TEXT NOT NULL, `businessName` TEXT NOT NULL, `sellerNIN` TEXT NOT NULL, `sellerPhone` TEXT NOT NULL, `sellerCN` TEXT NOT NULL, `sellerIBAN` TEXT NOT NULL, `address` TEXT NOT NULL, `type` INTEGER NOT NULL, `date` TEXT NOT NULL)""")
                old.execSQL("""CREATE TABLE `Buyer` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `buyerName` TEXT NOT NULL, `buyerPhone` TEXT NOT NULL, `buyerDebt` INTEGER NOT NULL, `buyerFixedDebt` INTEGER NOT NULL, `buyerAddress` TEXT NOT NULL, `type` INTEGER NOT NULL, `date` TEXT NOT NULL)""")
                old.execSQL("""CREATE TABLE `Product` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `price` INTEGER, `sellePrice` INTEGER, `profit` INTEGER NOT NULL, `sellWeight` INTEGER NOT NULL, `type` TEXT NOT NULL, `img` TEXT, `details` TEXT NOT NULL, `date` TEXT NOT NULL)""")
                old.execSQL("""CREATE TABLE `Receipt` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `receiptNumber` INTEGER NOT NULL, `recNum` TEXT NOT NULL, `sellerName` TEXT NOT NULL, `sellerNIN` TEXT NOT NULL, `sellerPhon` TEXT NOT NULL, `sellerCN` TEXT NOT NULL, `sellerIBAN` TEXT NOT NULL, `sellerAddress` TEXT NOT NULL, `sellerBusiness` TEXT NOT NULL, `buyerId` INTEGER NOT NULL, `buyerName` TEXT NOT NULL, `buyerPhon` TEXT NOT NULL, `buyerDebt` INTEGER NOT NULL, `totalAmount` INTEGER NOT NULL, `paymentAmount` INTEGER NOT NULL, `finalAmount` INTEGER NOT NULL, `disCount` INTEGER NOT NULL, `tax` INTEGER NOT NULL, `wage` INTEGER NOT NULL, `paymentMethod` TEXT NOT NULL, `date` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `signatureBytes` BLOB)""")
                old.execSQL("""CREATE TABLE `ReceiptItem` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `receiptId` INTEGER, `productName` TEXT NOT NULL, `type` TEXT NOT NULL, `quantity` REAL NOT NULL, `unitPrice` INTEGER NOT NULL, `totalPrice` INTEGER NOT NULL, `profit` INTEGER NOT NULL, `returned` INTEGER NOT NULL, `date` TEXT NOT NULL, FOREIGN KEY(`receiptId`) REFERENCES `Receipt`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)""")
                old.execSQL("""CREATE TABLE `Amount` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `name` TEXT NOT NULL, `pasDebt` INTEGER NOT NULL, `amount` INTEGER NOT NULL, `newDebt` INTEGER NOT NULL, `typePayment` TEXT NOT NULL, `date` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)""")
                old.execSQL("INSERT INTO Buyer VALUES(1,'old customer','09120000000',1200,1200,'address',0,'1405/2/5')")
                old.version = 1
            }
            val upgraded = Room.databaseBuilder(context, DataBase::class.java, name)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, com.example.arioonefactor.business.MIGRATION_3_4, com.example.arioonefactor.business.MIGRATION_4_5).build()
            try {
                assertEquals(1200L, upgraded.buyerDao().getBuyer(1)?.buyerDebt)
                val dao = upgraded.cashEntryDao()
                dao.insert(CashEntry(title = "اجاره", category = "عملیاتی", amount = 500, income = false, date = "1405/02/05"))
                val summary = dao.summary("1405/01/01", "1405/12/30", -1, "%").first()
                assertEquals(500L, summary.expense)
                assertEquals(1L, summary.count)
            } finally { upgraded.close() }
        } finally { context.deleteDatabase(name) }
    }
}
