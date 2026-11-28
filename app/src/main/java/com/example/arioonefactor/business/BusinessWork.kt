package com.example.arioonefactor.business

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID
import com.example.arioonefactor.accounting.AccountingRules

@Entity
data class BusinessPurchase(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String, val supplier: String, val customer: String,
    val date: String, val items: String, val total: Long, val paid: Long, val note: String,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val receiptImage: String = "",
    @ColumnInfo(defaultValue = "0") val cashEntryId: Long = 0
)

@Entity
data class ShoppingReminder(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String, val customer: String, val items: String, val note: String,
    val dueAt: Long, val weekdays: String = "", val hour: Int, val minute: Int,
    val done: Boolean = false, val notifiedAt: Long = 0
)

@Dao
interface BusinessWorkDao {
    @Query("SELECT * FROM BusinessPurchase ORDER BY createdAt DESC") fun purchases(): Flow<List<BusinessPurchase>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(purchase: BusinessPurchase)
    @Query("DELETE FROM BusinessPurchase WHERE id = :id") suspend fun deletePurchase(id: String)
    @Query("SELECT * FROM ShoppingReminder ORDER BY done ASC, dueAt ASC") fun reminders(): Flow<List<ShoppingReminder>>
    @Query("SELECT * FROM ShoppingReminder WHERE id = :id") suspend fun reminder(id: String): ShoppingReminder?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(reminder: ShoppingReminder)
    @Query("UPDATE ShoppingReminder SET items = :items WHERE id = :id")
    suspend fun updateItems(id: String, items: String): Int
    @Query("DELETE FROM ShoppingReminder WHERE id = :id") suspend fun deleteReminder(id: String)
    @Query("UPDATE ShoppingReminder SET notifiedAt = :due WHERE id = :id AND dueAt = :due AND done = 0 AND notifiedAt != :due")
    suspend fun claim(id: String, due: Long): Int
    @Query("UPDATE ShoppingReminder SET notifiedAt = 0 WHERE id = :id AND dueAt = :due AND notifiedAt = :due")
    suspend fun releaseClaim(id: String, due: Long): Int
    @Query("UPDATE ShoppingReminder SET dueAt = :next WHERE id = :id AND dueAt = :expected AND done = 0 AND notifiedAt = :expected")
    suspend fun advance(id: String, expected: Long, next: Long): Int
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `BusinessPurchase` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `supplier` TEXT NOT NULL, `customer` TEXT NOT NULL, `date` TEXT NOT NULL, `items` TEXT NOT NULL, `total` INTEGER NOT NULL, `paid` INTEGER NOT NULL, `note` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `ShoppingReminder` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `customer` TEXT NOT NULL, `items` TEXT NOT NULL, `note` TEXT NOT NULL, `dueAt` INTEGER NOT NULL, `weekdays` TEXT NOT NULL, `hour` INTEGER NOT NULL, `minute` INTEGER NOT NULL, `done` INTEGER NOT NULL, `notifiedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
    }
}

data class PurchaseLine(val name: String = "", val quantity: String = "1", val unit: String = "عدد", val price: String = "") {
    fun total(): Long? = runCatching {
        val qty = AccountingRules.latinDigits(quantity).replace('٫', '.').toBigDecimal()
        val money = AccountingRules.latinDigits(price).toLong()
        require(qty.signum() > 0 && money >= 0 && money <= 1_000_000_000_000L)
        qty.multiply(java.math.BigDecimal.valueOf(money)).setScale(0, java.math.RoundingMode.DOWN).longValueExact()
    }.getOrNull()
}

fun encodeLines(lines: List<PurchaseLine>): String = JSONArray().apply {
    lines.forEach { put(JSONObject().put("name", it.name).put("quantity", it.quantity).put("unit", it.unit).put("price", it.price)) }
}.toString()

fun decodeLines(json: String): List<PurchaseLine> = runCatching {
    val array = JSONArray(json)
    (0 until array.length()).map { index -> array.getJSONObject(index).let {
        PurchaseLine(it.getString("name"), it.getString("quantity"), it.getString("unit"), it.getString("price"))
    } }
}.getOrDefault(emptyList())

/** Calendar uses the device time zone; weekday numbers are java.util.Calendar constants. */
fun nextShoppingDay(after: Long, days: Set<Int>, hour: Int, minute: Int): Long? {
    if (days.isEmpty() || hour !in 0..23 || minute !in 0..59) return null
    for (offset in 0..7) {
        val date = Calendar.getInstance().apply {
            timeInMillis = after; add(Calendar.DATE, offset)
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        if (date.get(Calendar.DAY_OF_WEEK) in days && date.timeInMillis > after) return date.timeInMillis
    }
    return null
}

fun jalaliTimestamp(date: String, hour: Int, minute: Int): Long? = runCatching {
    val parts = AccountingRules.latinDigits(date).split('/').map { it.toInt() }
    require(parts.size == 3 && hour in 0..23 && minute in 0..59)
    android.icu.util.Calendar.getInstance(android.icu.util.ULocale("fa_IR@calendar=persian")).apply {
        isLenient = false; clear()
        set(parts[0], parts[1] - 1, parts[2], hour, minute, 0)
    }.timeInMillis
}.getOrNull()

fun jalaliDisplay(time: Long): String = android.icu.text.SimpleDateFormat("yyyy/MM/dd • HH:mm", android.icu.util.ULocale("fa_IR@calendar=persian")).format(java.util.Date(time))

/** Versioned checklist in the existing TEXT column; legacy one-line-per-item reminders still open. */
data class ShoppingLine(val name: String = "", val quantity: String = "1", val unit: String = "عدد", val note: String = "", val checked: Boolean = false)
fun encodeChecklist(lines: List<ShoppingLine>): String = JSONObject().put("version", 1).put("lines", JSONArray().apply {
    lines.forEach { put(JSONObject().put("name", it.name).put("quantity", it.quantity).put("unit", it.unit).put("note", it.note).put("checked", it.checked)) }
}).toString()
fun decodeChecklist(text: String): List<ShoppingLine> = runCatching {
    val array = JSONObject(text).getJSONArray("lines")
    (0 until array.length()).map { array.getJSONObject(it).let { o ->
        ShoppingLine(o.getString("name"), o.optString("quantity", "1"), o.optString("unit", "عدد"), o.optString("note"), o.optBoolean("checked"))
    } }
}.getOrElse { text.lines().filter(String::isNotBlank).map { ShoppingLine(name = it) } }
fun reminderChecklistText(text: String): String = decodeChecklist(text).joinToString("\n") {
    "${if (it.checked) "✓" else "☐"} ${it.name} — ${it.quantity} ${it.unit}${if (it.note.isBlank()) "" else " • ${it.note}"}"
}
fun checklistToPurchase(text: String): List<PurchaseLine> = decodeChecklist(text).map {
    PurchaseLine(name = it.name, quantity = it.quantity, unit = it.unit)
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE BusinessPurchase ADD COLUMN receiptImage TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE BusinessPurchase ADD COLUMN cashEntryId INTEGER NOT NULL DEFAULT 0")
    }
}
