package com.example.arioonefactor.accounting

import java.io.*
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Versioned, streaming authenticated backups. Passwords and keys are never persisted. */
object BackupCipher {
    private val magic = "SOWDA02\n".toByteArray(Charsets.US_ASCII)
    private const val iterations = 210_000
    private const val maxDatabaseBytes = 128L * 1024 * 1024

    private fun key(password: String, salt: ByteArray): SecretKeySpec {
        // HmacSHA1 PBKDF2 is available on API 24/25 as well as modern Android.
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        return try { SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded, "AES") }
        finally { spec.clearPassword() }
    }

    fun encrypt(database: File, destination: File, password: String) {
        require(password.isNotEmpty()) { "Password cannot be empty" }
        require(database.length() in 1..maxDatabaseBytes)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val nonce = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val header = magic + salt + nonce
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(password, salt), GCMParameterSpec(128, nonce))
        cipher.updateAAD(header)
        destination.outputStream().buffered().use { output ->
            output.write(header)
            CipherOutputStream(output, cipher).use { encrypted -> database.inputStream().use { it.copyTo(encrypted, 32 * 1024) } }
        }
    }

    /** The destination is staging only: never install it unless authentication and schema checks succeed. */
    fun decrypt(source: File, database: File, password: String) {
        require(source.length() in 16..(maxDatabaseBytes + 128))
        try {
            source.inputStream().buffered().use { input ->
                input.mark(magic.size)
                val prefix = ByteArray(magic.size)
                DataInputStream(input).readFully(prefix)
                val modern = prefix.contentEquals(magic)
                val cipher = if (modern) {
                    val salt = ByteArray(16)
                    val nonce = ByteArray(12)
                    DataInputStream(input).apply { readFully(salt); readFully(nonce) }
                    Cipher.getInstance("AES/GCM/NoPadding").apply {
                        init(Cipher.DECRYPT_MODE, key(password, salt), GCMParameterSpec(128, nonce))
                        updateAAD(magic + salt + nonce)
                    }
                } else {
                    // Read-only compatibility with v1 ECB files; never create another one.
                    input.reset()
                    val legacyKey = MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8)).copyOf(16)
                    Cipher.getInstance("AES/ECB/PKCS5Padding").apply { init(Cipher.DECRYPT_MODE, SecretKeySpec(legacyKey, "AES")) }
                }
                CipherInputStream(input, cipher).use { decrypted ->
                    if (!modern) DataInputStream(decrypted).readInt() // Discard legacy credits. Never import purchase entitlements.
                    database.outputStream().buffered().use { output ->
                        val buffer = ByteArray(32 * 1024)
                        var total = 0L
                        while (true) {
                            val count = decrypted.read(buffer)
                            if (count == -1) break
                            total += count
                            require(total <= maxDatabaseBytes)
                            output.write(buffer, 0, count)
                        }
                    }
                }
            }
        } catch (error: Exception) {
            database.delete()
            throw error
        }
    }
}
