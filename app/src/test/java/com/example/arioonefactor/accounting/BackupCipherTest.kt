package com.example.arioonefactor.accounting

import org.junit.Test
import com.example.arioonefactor.accounting.BackupCipher
import java.nio.file.Files
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

class BackupCipherTest {
@Test fun authenticatedBackupsAndLegacyCompatibility() {
    val dir = Files.createTempDirectory("sowda-backup-test").toFile()
    try {
        val database = dir.resolve("source.db").apply { writeBytes(ByteArray(100_000) { (it % 251).toByte() }) }
        val encrypted = dir.resolve("backup.sowda")
        val restored = dir.resolve("restored.db")
        BackupCipher.encrypt(database, encrypted, "رمز تست بسیار قوی 123")
        BackupCipher.decrypt(encrypted, restored, "رمز تست بسیار قوی 123")
        check(database.readBytes().contentEquals(restored.readBytes()))
        val second = dir.resolve("second.sowda")
        BackupCipher.encrypt(database, second, "رمز تست بسیار قوی 123")
        check(!encrypted.readBytes().contentEquals(second.readBytes()))
        check(runCatching { BackupCipher.decrypt(encrypted, restored, "wrong") }.isFailure)
        check(!restored.exists())
        val altered = encrypted.readBytes().also { it[it.size / 2] = (it[it.size / 2].toInt() xor 1).toByte() }
        second.writeBytes(altered)
        check(runCatching { BackupCipher.decrypt(second, restored, "رمز تست بسیار قوی 123") }.isFailure)
        check(!restored.exists())
        val truncated = encrypted.readBytes().copyOf(encrypted.length().toInt() - 1)
        second.writeBytes(truncated)
        check(runCatching { BackupCipher.decrypt(second, restored, "رمز تست بسیار قوی 123") }.isFailure)
        check(!restored.exists())
        val legacy = Cipher.getInstance("AES/ECB/PKCS5Padding").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(MessageDigest.getInstance("SHA-256").digest("old-password".toByteArray()).copyOf(16), "AES"))
        }
        val withCredits = java.nio.ByteBuffer.allocate(4 + database.length().toInt()).putInt(999999).put(database.readBytes()).array()
        second.writeBytes(legacy.doFinal(withCredits))
        BackupCipher.decrypt(second, restored, "old-password")
        check(database.readBytes().contentEquals(restored.readBytes())) // Credit bytes were discarded.
        println("PASS: backup round trip, randomization, wrong password, tampering, truncation, legacy compatibility and credit exclusion")
    } finally { dir.deleteRecursively() }
}

}
