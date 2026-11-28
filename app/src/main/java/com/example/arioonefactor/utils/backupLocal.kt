package com.example.arioonefactor.utils

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.os.Environment
import android.util.AtomicFile
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.arioonefactor.accounting.BackupCipher
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.MIGRATION_2_3
import com.example.arioonefactor.data.local.db.MIGRATION_1_2
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.io.File

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BackupDatabaseAccess {
    fun database(): DataBase
}

object BackupManager {
    private val lock = Any()
    private fun pending(context: Context) = File(context.noBackupFilesDir, "pending_restore.db")

    fun createBackup(context: Context, password: String): File? = synchronized(lock) {
        val output = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Sowda_Backup_${System.currentTimeMillis()}.sowda")
        try {
            val db = EntryPointAccessors.fromApplication(context.applicationContext, BackupDatabaseAccess::class.java).database()
            // DatabaseModule deliberately uses TRUNCATE, not WAL. Holding the Room transaction
            // prevents concurrent writes while the committed database file is streamed.
            db.runInTransaction {
                BackupCipher.encrypt(context.getDatabasePath("business_db"), output, password)
            }
            output
        } catch (_: Exception) { output.delete(); null }
    }

    /** Verify in isolation, then stage for next launch. Never overwrite an open Room database. */
    fun restoreBackup(context: Context, backupFile: File, password: String): Int = synchronized(lock) {
        val candidate = File(context.noBackupFilesDir, "restore_candidate.db")
        try {
            BackupCipher.decrypt(backupFile, candidate, password)
            SQLiteDatabase.openDatabase(candidate.path, null, SQLiteDatabase.OPEN_READWRITE).use { sqlite ->
                require(sqlite.version in 1..5)
                sqlite.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    check(cursor.moveToFirst() && cursor.getString(0) == "ok")
                }
                // Do not trust an imported room_master_table identity hash: force full validation.
                sqlite.execSQL("DROP TABLE IF EXISTS room_master_table")
            }
            // Room validates every table/column/index and migrates old files before staging.
            val verification = Room.databaseBuilder(context.applicationContext, DataBase::class.java, candidate.path)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, com.example.arioonefactor.business.MIGRATION_3_4, com.example.arioonefactor.business.MIGRATION_4_5)
                .setJournalMode(RoomDatabase.JournalMode.TRUNCATE).build()
            try { verification.openHelper.writableDatabase } finally { verification.close() }
            val staged = pending(context)
            val atomic = AtomicFile(staged)
            val output = atomic.startWrite()
            try {
                candidate.inputStream().use { it.copyTo(output) }
                atomic.finishWrite(output)
            } catch (error: Exception) { atomic.failWrite(output); throw error }
            1
        } catch (_: Exception) { 0 } // Wrong password, tampering and invalid schema all leave live data untouched.
        finally { SQLiteDatabase.deleteDatabase(candidate) }
    }

    /** Called by DatabaseModule BEFORE constructing the application's singleton Room instance. */
    fun applyPendingRestore(context: Context) = synchronized(lock) {
        val target = context.getDatabasePath("business_db")
        val atomic = AtomicFile(target)
        if (File(target.path + ".bak").exists()) atomic.openRead().close() // Recover an interrupted atomic replacement.
        val staged = pending(context)
        if (!staged.exists() && !File(staged.path + ".bak").exists()) return@synchronized
        target.parentFile?.mkdirs()
        val output = atomic.startWrite()
        try {
            AtomicFile(staged).openRead().use { it.copyTo(output) }
            atomic.finishWrite(output)
            listOf("-wal", "-shm", "-journal").forEach { File(target.path + it).delete() }
            AtomicFile(staged).delete()
        } catch (error: Exception) { atomic.failWrite(output); throw error }
    }

    fun shareBackupFile(context: Context, file: File) {
        try {
            // ساخت آدرس امن (URI) برای فایل
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            // ساخت اینتنت اشتراک‌گذاری
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "*/*" // همه اپلیکیشن‌هایی که فایل می‌گیرند را لیست کن
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) // اجازه خواندن فایل به تلگرام و...
            }

            // باز کردن منوی شیرینگ گوشی
            context.startActivity(Intent.createChooser(intent, "ارسال فایل پشتیبان به..."))

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "خطا در باز کردن منوی اشتراک‌گذاری", Toast.LENGTH_SHORT).show()
        }
    }
}

