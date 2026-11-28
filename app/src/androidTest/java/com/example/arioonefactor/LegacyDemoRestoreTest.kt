package com.example.arioonefactor

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.arioonefactor.accounting.BackupCipher
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.MIGRATION_1_2
import com.example.arioonefactor.data.local.db.MIGRATION_2_3
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class LegacyDemoRestoreTest {
    @Test fun previousDemoDecryptsAndMigratesWithoutLosingInvoices() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val encrypted = File(context.cacheDir, "legacy-test.sowda")
        val database = File(context.cacheDir, "legacy-test.db")
        try {
            instrumentation.context.assets.open("legacy-demo.sowda").use { input -> encrypted.outputStream().use { input.copyTo(it) } }
            BackupCipher.decrypt(encrypted, database, "sowda1234")
            val db = Room.databaseBuilder(context, DataBase::class.java, database.path)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, com.example.arioonefactor.business.MIGRATION_3_4, com.example.arioonefactor.business.MIGRATION_4_5).build()
            try {
                assertEquals(40, db.receiptDao().getReceipts().first().size)
                assertEquals(106, db.receiptItemDao().getReceiptItems().first().size)
                assertEquals(12, db.productDao().getProducts().first().size)
                assertTrue(db.productDao().getProducts().first().all { it.consumerPrice == null })
                assertEquals(5, db.openHelper.writableDatabase.version)
            } finally { db.close() }
        } finally { encrypted.delete(); android.database.sqlite.SQLiteDatabase.deleteDatabase(database) }
    }
}
