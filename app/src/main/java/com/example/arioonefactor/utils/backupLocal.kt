package com.example.arioonefactor.utils

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.arioonefactor.buyManagment.PreferenceManager
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

object BackupManager {

    private const val ALGORITHM = "AES"

    private fun generateKey(password: String): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = password.toByteArray(Charsets.UTF_8)
        digest.update(bytes, 0, bytes.size)
        val key = digest.digest()
        return SecretKeySpec(key, 0, 16, ALGORITHM)
    }

    fun createBackup(context: Context, password: String): File? {
        try {
            val dbFile = context.getDatabasePath("business_db")
            if (!dbFile.exists()) return null

            // ۱. دریافت مقدار اعتبار فعلی از PreferenceManager
            val prefManager = PreferenceManager(context)
            val currentCredits = prefManager.getInvoiceCredits()

            // ۲. خواندن بایت‌های دیتابیس
            val dbBytes = dbFile.readBytes()

            // ۳. ترکیب اعتبار و دیتابیس در یک پکیج واحد
            // ۴ بایت برای عدد Int اعتبار + طول دیتابیس
            val combinedBuffer = ByteBuffer.allocate(4 + dbBytes.size)
            combinedBuffer.putInt(currentCredits) // ۴ بایت اول برای شارژ
            combinedBuffer.put(dbBytes) // بقیه برای دیتابیس
            val combinedBytes = combinedBuffer.array()

            // ۴. رمزگذاری پکیج ترکیبی
            val keySpec = generateKey(password)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec)
            val encryptedBytes = cipher.doFinal(combinedBytes)

            val backupDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            val backupFile = File(backupDir, "Sowda_Backup_${System.currentTimeMillis()}.sowda")

            FileOutputStream(backupFile).use { it.write(encryptedBytes) }
            return backupFile
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    fun restoreBackup(context: Context, backupFile: File, password: String): Int {
        try {
            if (!backupFile.exists()) return -1

            val encryptedBytes = backupFile.readBytes()

            val keySpec = generateKey(password)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, keySpec)

            // ۱. رمزگشایی کل پکیج
            val decryptedBytes = cipher.doFinal(encryptedBytes)
            val buffer = ByteBuffer.wrap(decryptedBytes)

            // ۲. جدا کردن ۴ بایت اول (مقدار اعتبار)
            val restoredCredits = buffer.int

            // ۳. جدا کردن بقیه بایت‌ها (فایل دیتابیس)
            val dbOnlyBytes = ByteArray(decryptedBytes.size - 4)
            buffer.get(dbOnlyBytes)

            // ۴. ذخیره اعتبار بازیابی شده در PreferenceManager گوشی
            val prefManager = PreferenceManager(context)
            prefManager.addCredits(restoredCredits - prefManager.getInvoiceCredits())
            // توضیح: متد بالا رو طوری نوشتم که عدد جدید رو جایگزین قبلی کنه
            // یا می‌تونی یک متد setCredits در PreferenceManager بسازی.

            // ۵. جایگزینی فایل دیتابیس
            val dbFile = context.getDatabasePath("business_db")
            val walFile = File(dbFile.path + "-wal")
            val shmFile = File(dbFile.path + "-shm")
            if (walFile.exists()) walFile.delete()
            if (shmFile.exists()) shmFile.delete()

            FileOutputStream(dbFile).use { it.write(dbOnlyBytes) }

            return 1 // موفق
        } catch (e: javax.crypto.BadPaddingException) {
            return 0 // رمز اشتباه
        } catch (e: Exception) {
            e.printStackTrace()
            return -1
        }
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

