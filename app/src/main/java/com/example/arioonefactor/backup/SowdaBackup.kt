package com.example.arioonefactor.backup

import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import com.example.arioonefactor.data.local.db.DataBase
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Sowda backup format v2 (`.sowda`):
 *
 * ```
 *  "SOWDA2\n" | version: byte(2) | iterations: int32BE | saltLen: byte | salt
 *  | ivLen: byte | iv | AES-256-GCM ciphertext(payload)
 *  payload = manifestLen:int32BE | manifestJson | business_db bytes
 * ```
 * Key = PBKDF2-HmacSHA256(password, random salt, iterations from header).
 * A fresh random salt+IV per backup; the GCM tag authenticates everything,
 * so a wrong password fails cleanly before a single byte is written.
 *
 * Legacy v1 files (AES/ECB, see utils/backupLocal.kt) remain readable via
 * [decryptLegacy] so old backups stay restorable.
 */
object SowdaBackup {

    private const val MAGIC = "SOWDA2\n"
    private const val VERSION: Byte = 2
    private const val DEFAULT_ITERATIONS = 600_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val DB_NAME = "business_db"
    private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    data class Manifest(
        val format: Int,
        val appVersionName: String,
        val dbUserVersion: Int,
        val createdAtMillis: Long,
        val invoiceCredits: Int,
        val settingsJson: String
    )

    sealed interface CreateResult {
        data class Success(val bytesWritten: Long) : CreateResult
        data class Failed(val message: String) : CreateResult
    }

    sealed interface RestoreResult {
        /** DB file replaced; caller must restart the process now. */
        data class ReadyToRestart(val invoiceCredits: Int) : RestoreResult
        data object WrongPassword : RestoreResult
        data object InvalidFile : RestoreResult
        data class Failed(val message: String) : RestoreResult
    }

    // ───────────────────────────── CREATE ─────────────────────────────

    fun createBackup(
        context: Context,
        db: DataBase,
        destUri: Uri,
        password: String,
        invoiceCredits: Int,
        settingsJson: String,
        appVersionName: String
    ): CreateResult {
        require(password.length >= 4) { "password too short" }
        return try {
            // 1) Consistent single-file snapshot (never copy a live DB raw).
            val snapshot = File(context.cacheDir, "sowda_snapshot.db")
            if (snapshot.exists()) snapshot.delete()
            val dbBytes = snapshotViaVacuum(db, snapshot)

            // 2) Manifest + payload.
            val manifest = Manifest(
                format = 2,
                appVersionName = appVersionName,
                dbUserVersion = CURRENT_DB_VERSION,
                createdAtMillis = System.currentTimeMillis(),
                invoiceCredits = invoiceCredits,
                settingsJson = settingsJson
            )
            val manifestBytes = manifestToJson(manifest).toByteArray(Charsets.UTF_8)
            val payload = ByteBuffer.allocate(4 + manifestBytes.size + dbBytes.size)
                .putInt(manifestBytes.size)
                .put(manifestBytes)
                .put(dbBytes)
                .array()

            // 3) Encrypt.
            val random = SecureRandom()
            val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
            val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
            val key = deriveKey(password, salt, DEFAULT_ITERATIONS)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val ciphertext = cipher.doFinal(payload)

            // 4) Header + ciphertext → destination (SAF uri or file share).
            val header = ByteArrayOutputStream().apply {
                write(MAGIC.toByteArray(Charsets.US_ASCII))
                write(VERSION.toInt())
                write(ByteBuffer.allocate(4).putInt(DEFAULT_ITERATIONS).array())
                write(salt.size)
                write(salt)
                write(iv.size)
                write(iv)
            }.toByteArray()

            val out = context.contentResolver.openOutputStream(destUri, "wt")
                ?: return CreateResult.Failed("OPEN_OUTPUT_FAILED")
            out.use {
                it.write(header)
                it.write(ciphertext)
                it.flush()
                if (it is FileOutputStream) it.fd.sync()
            }
            snapshot.delete()
            CreateResult.Success(header.size + ciphertext.size.toLong())
        } catch (e: Exception) {
            CreateResult.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    private fun snapshotViaVacuum(db: DataBase, snapshot: File): ByteArray {
        val sqlite = db.openHelper.writableDatabase
        sqlite.execSQL("VACUUM INTO ?", arrayOf(snapshot.absolutePath))
        return snapshot.readBytes()
    }

    // ───────────────────────────── RESTORE ─────────────────────────────

    fun restoreBackup(
        context: Context,
        db: DataBase,
        sourceUri: Uri,
        password: String
    ): RestoreResult {
        return try {
            val bytes = context.contentResolver.openInputStream(sourceUri)?.readBytes()
                ?: return RestoreResult.InvalidFile
            if (bytes.isEmpty()) return RestoreResult.InvalidFile

            val (manifest, dbBytes) = if (isV2(bytes)) {
                decryptV2(bytes, password) ?: return RestoreResult.WrongPassword
            } else {
                decryptLegacy(bytes, password) ?: return RestoreResult.WrongPassword
            }

            // Validate the embedded SQLite file BEFORE touching live data.
            if (!looksLikeSqlite(dbBytes)) return RestoreResult.InvalidFile
            val userVersion = readUserVersion(context, dbBytes)
            if (userVersion !in 1..CURRENT_DB_VERSION) return RestoreResult.InvalidFile

            // Safety copy of the current database (emergency rollback).
            val liveDb = context.getDatabasePath(DB_NAME)
            val safety = File(context.cacheDir, "pre_restore_safety.db")
            if (liveDb.exists()) liveDb.copyTo(safety, overwrite = true)

            // Close Room, swap the file, hand back for process restart.
            db.close()
            listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
                File(liveDb.path + suffix).takeIf { it.exists() }?.delete()
            }
            FileOutputStream(liveDb).use {
                it.write(dbBytes)
                it.flush()
                it.fd.sync()
            }
            RestoreResult.ReadyToRestart(manifest.invoiceCredits)
        } catch (e: javax.crypto.AEADBadTagException) {
            RestoreResult.WrongPassword
        } catch (e: javax.crypto.BadPaddingException) {
            RestoreResult.WrongPassword
        } catch (e: Exception) {
            RestoreResult.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    /** Reads (without decrypting) nothing — v2 header sanity only. */
    fun isV2(bytes: ByteArray): Boolean =
        bytes.size > MAGIC.length && String(bytes, 0, MAGIC.length, Charsets.US_ASCII) == MAGIC

    private fun decryptV2(bytes: ByteArray, password: String): Pair<Manifest, ByteArray>? {
        val magicLen = MAGIC.length
        var off = magicLen
        if (bytes.size < off + 1 + 4 + 1) return null
        val version = bytes[off++]
        if (version != VERSION) return null
        val iterations = ByteBuffer.wrap(bytes, off, 4).int; off += 4
        if (iterations !in 1..5_000_000) return null
        val saltLen = bytes[off++].toInt() and 0xFF; off += 1
        if (saltLen !in 8..64 || off + saltLen >= bytes.size) return null
        val salt = bytes.copyOfRange(off, off + saltLen); off += saltLen
        val ivLen = bytes[off++].toInt() and 0xFF; off += 1
        if (ivLen !in 8..32 || off + ivLen > bytes.size) return null
        val iv = bytes.copyOfRange(off, off + ivLen); off += ivLen

        val key = deriveKey(password, salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val payload = cipher.doFinal(bytes, off, bytes.size - off) // AEAD tag checked here

        val buf = ByteBuffer.wrap(payload)
        if (buf.remaining() < 4) return null
        val manifestLen = buf.int
        if (manifestLen < 0 || manifestLen > buf.remaining()) return null
        val manifestBytes = ByteArray(manifestLen).also { buf.get(it) }
        val dbBytes = ByteArray(buf.remaining()).also { buf.get(it) }
        val manifest = parseManifest(String(manifestBytes, Charsets.UTF_8)) ?: return null
        return manifest to dbBytes
    }

    /**
     * Legacy v1 compatibility: AES/ECB with SHA-256(password) truncated to
     * 16 bytes; payload = credits:int32BE + raw DB. Decrypt-only — new
     * backups are always v2. (The scheme is weak by design of history; it is
     * kept solely so existing user backups remain restorable.)
     */
    private fun decryptLegacy(bytes: ByteArray, password: String): Pair<Manifest, ByteArray>? {
        val digest = MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8))
        val key = SecretKeySpec(digest.copyOf(16), "AES")
        val cipher = Cipher.getInstance("AES")
        cipher.init(Cipher.DECRYPT_MODE, key)
        val plain = cipher.doFinal(bytes) // BadPaddingException → wrong password
        if (plain.size < 4) return null
        val credits = ByteBuffer.wrap(plain, 0, 4).int
        val dbBytes = plain.copyOfRange(4, plain.size)
        val manifest = Manifest(
            format = 1,
            appVersionName = "legacy",
            dbUserVersion = 1,
            createdAtMillis = 0L,
            invoiceCredits = credits,
            settingsJson = "{}"
        )
        return manifest to dbBytes
    }

    private fun looksLikeSqlite(bytes: ByteArray): Boolean {
        if (bytes.size < SQLITE_HEADER.size) return false
        for (i in SQLITE_HEADER.indices) if (bytes[i] != SQLITE_HEADER[i]) return false
        return true
    }

    private fun readUserVersion(context: Context, dbBytes: ByteArray): Int {
        val tmp = File(context.cacheDir, "restore_probe.db")
        tmp.writeBytes(dbBytes)
        return try {
            val sqlite = SQLiteDatabase.openDatabase(tmp.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            val v = sqlite.rawQuery("PRAGMA user_version", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else -1
            }
            sqlite.close()
            v
        } catch (e: Exception) {
            -1
        } finally {
            tmp.delete()
        }
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    private fun manifestToJson(m: Manifest): String =
        buildString {
            append('{')
            append("\"format\":").append(m.format)
            append(",\"appVersionName\":").append(jsonString(m.appVersionName))
            append(",\"dbUserVersion\":").append(m.dbUserVersion)
            append(",\"createdAt\":").append(m.createdAtMillis)
            append(",\"invoiceCredits\":").append(m.invoiceCredits)
            append(",\"settings\":").append(m.settingsJson.ifBlank { "{}" })
            append('}')
        }

    private fun parseManifest(json: String): Manifest? = runCatching {
        fun intField(name: String, def: Int): Int =
            Regex("\"$name\"\\s*:\\s*(-?\\d+)").find(json)?.groupValues?.get(1)?.toIntOrNull() ?: def
        fun strField(name: String): String =
            Regex("\"$name\"\\s*:\\s*\"([^\"]*)\"").find(json)?.groupValues?.get(1) ?: ""
        val settings = Regex("\"settings\"\\s*:\\s*(\\{.*\\})\\s*}?\\s*$").find(json)?.groupValues?.get(1) ?: "{}"
        Manifest(
            format = intField("format", 2),
            appVersionName = strField("appVersionName"),
            dbUserVersion = intField("dbUserVersion", CURRENT_DB_VERSION),
            createdAtMillis = Regex("\"createdAt\"\\s*:\\s*(-?\\d+)").find(json)?.groupValues?.get(1)?.toLongOrNull() ?: 0L,
            invoiceCredits = intField("invoiceCredits", 0),
            settingsJson = settings
        )
    }.getOrNull()

    private fun jsonString(s: String): String = buildString {
        append('"')
        for (ch in s) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                else -> append(ch)
            }
        }
        append('"')
    }

    // Room schema version of this build — keep in sync with @Database(version).
    private const val CURRENT_DB_VERSION = 5
}
