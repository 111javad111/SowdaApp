package com.example.arioonefactor.repository

import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.entities.PurchaseReminder
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Purchase reminders (یادآور خرید) with a plain checklist.
 * Due-date notifications are delivered by ReminderWorker (WorkManager),
 * which reads [dueBetween] — no exact alarms, fully compliant with modern
 * background-execution limits.
 */
@Singleton
class ReminderRepository @Inject constructor(
    private val db: DataBase
) {

    fun observeAll(): Flow<List<PurchaseReminder>> = db.reminderDao().getAll()

    suspend fun dueBetween(fromDay: Long, toDay: Long): List<PurchaseReminder> =
        db.reminderDao().getPendingBetween(fromDay, toDay)

    suspend fun addReminder(
        title: String,
        buyerId: Int?,
        buyerName: String,
        note: String,
        checklist: List<String>,
        due: JalaliCalendar.JalaliDate?,
        hour: Int = 8
    ): Long = db.reminderDao().insert(
        PurchaseReminder(
            title = title.trim(),
            buyerId = buyerId,
            buyerName = buyerName.trim(),
            note = note.trim(),
            checklistJson = encodeChecklist(checklist),
            dateJalali = due?.let { JalaliCalendar.format(it) } ?: "",
            epochDay = due?.let { JalaliCalendar.toEpochDay(it) } ?: 0L,
            timeHour = hour.coerceIn(0, 23)
        )
    )

    suspend fun setDone(id: Int, done: Boolean) = db.reminderDao().setDone(id, done)

    suspend fun delete(id: Int) = db.reminderDao().deleteById(id)

    suspend fun update(reminder: PurchaseReminder, checklist: List<String>) =
        db.reminderDao().update(reminder.copy(checklistJson = encodeChecklist(checklist)))

    companion object {
        /** Minimal JSON-array-of-strings codec (no external dependency). */
        fun encodeChecklist(items: List<String>): String {
            val sb = StringBuilder("[")
            items.forEachIndexed { i, raw ->
                if (i > 0) sb.append(',')
                sb.append('"')
                for (ch in raw) {
                    when (ch) {
                        '"' -> sb.append("\\\"")
                        '\\' -> sb.append("\\\\")
                        '\n' -> sb.append("\\n")
                        '\r' -> sb.append("\\r")
                        '\t' -> sb.append("\\t")
                        else -> if (ch.code < 0x20) sb.append("\\u%04x".format(ch.code)) else sb.append(ch)
                    }
                }
                sb.append('"')
            }
            return sb.append(']').toString()
        }

        fun decodeChecklist(json: String): List<String> {
            val out = mutableListOf<String>()
            var i = 0
            val s = json
            while (i < s.length) {
                if (s[i] == '"') {
                    i++
                    val sb = StringBuilder()
                    while (i < s.length && s[i] != '"') {
                        if (s[i] == '\\' && i + 1 < s.length) {
                            i++
                            when (s[i]) {
                                'n' -> sb.append('\n')
                                'r' -> sb.append('\r')
                                't' -> sb.append('\t')
                                'u' -> {
                                    if (i + 4 < s.length) {
                                        sb.append(s.substring(i + 1, i + 5).toIntOrNull(16)?.toChar() ?: '?')
                                        i += 4
                                    }
                                }
                                else -> sb.append(s[i])
                            }
                            i++
                        } else {
                            sb.append(s[i]); i++
                        }
                    }
                    out.add(sb.toString())
                }
                i++
            }
            return out
        }
    }
}
