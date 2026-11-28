package com.example.arioonefactor

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.arioonefactor.business.*
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.store.AppThemeType
import com.example.arioonefactor.ui.screans.InvoicePriceEditor
import com.example.arioonefactor.ui.theme.AriooneFactorTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.Calendar

class StitchWorkflowTest {
    @get:Rule val compose = createComposeRule()

    @Test fun invoicePriceCanBeAppliedAndResetWithoutChangingDefault() {
        val original = 125_000L
        var override by mutableStateOf<Long?>(null)
        var expanded by mutableStateOf(true)
        compose.setContent {
            AriooneFactorTheme(themeType = AppThemeType.BLUE) {
                InvoicePriceEditor(original, override, false, expanded,
                    onExpand = { expanded = true }, onCancel = { expanded = false },
                    onApply = { override = it; expanded = false }, onReset = { override = null })
            }
        }
        compose.onNode(hasSetTextAction()).performTextReplacement("۱۲۰۰۰۰")
        compose.onNodeWithText("اعمال").performClick()
        compose.runOnIdle { assertEquals(120_000L, override); assertEquals(125_000L, original) }
        compose.onNodeWithText("قیمت مخصوص این فاکتور").assertIsDisplayed()
        compose.onNodeWithText("بازگشت به قیمت اصلی").performClick()
        compose.runOnIdle { assertNull(override) }
    }

    @Test fun purchasesAndRemindersPersistWithoutAffectingAccounting() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, DataBase::class.java).build()
        try {
            val dao = db.businessWorkDao()
            val lines = listOf(PurchaseLine("دستگیره", "12", "عدد", "85000"), PurchaseLine("پیچ", "2", "بسته", "60000"))
            assertEquals(1_140_000L, lines.sumOf { it.total()!! })
            dao.save(BusinessPurchase(id = "purchase", title = "خرید سفارش", supplier = "ابزار مرکزی", customer = "مریم رضایی", date = "1405/08/22",
                items = encodeLines(lines), total = 1_140_000, paid = 1_140_000, note = ""))
            assertEquals(lines, decodeLines(dao.purchases().first().single().items))
            val due = System.currentTimeMillis() + 600_000
            dao.save(ShoppingReminder(id = "reminder", title = "خرید", customer = "مریم", items = "پیچ", note = "", dueAt = due, hour = 9, minute = 0))
            assertEquals(1, dao.claim("reminder", due))
            assertEquals(0, dao.claim("reminder", due))
            assertEquals(0, dao.claim("reminder", due + 1))
            assertEquals(1, dao.advance("reminder", due, due + 60_000))
            assertEquals(0, dao.advance("reminder", due, due + 120_000))
            dao.save(dao.reminder("reminder")!!.copy(done = true))
            assertEquals(0, dao.advance("reminder", due + 60_000, due + 120_000))
            assertTrue(db.buyerDao().getBuyers().first().isEmpty())
            assertTrue(db.receiptDao().getReceipts().first().isEmpty())
            assertEquals(0L, db.cashEntryDao().summary("0001/01/01", "9999/12/30", -1, "%").first().count)
        } finally { db.close() }
    }

    @Test fun checklistPreservesQuantityNotesAndLegacyReminders() {
        val lines = listOf(ShoppingLine("دستگیره", "۱۲", "عدد", "نقره‌ای مات", true), ShoppingLine("پیچ", "2", "بسته"))
        assertEquals(lines, decodeChecklist(encodeChecklist(lines)))
        assertTrue(reminderChecklistText(encodeChecklist(lines)).contains("نقره‌ای مات"))
        val purchase = checklistToPurchase(encodeChecklist(lines))
        assertEquals("۱۲", purchase.first().quantity)
        assertEquals("عدد", purchase.first().unit)
        assertEquals(listOf("قدیمی", "متنی"), decodeChecklist("قدیمی\nمتنی").map { it.name })
    }

    @Test fun purchaseEditAndDeleteKeepExactlyOneLinkedCashExpense() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, DataBase::class.java).build()
        try {
            val vm = BusinessWorkViewModel(db, context)
            val saved = CompletableDeferred<Unit>()
            vm.savePurchase("ابزار", "فروشگاه", "مریم", "1405/08/22", listOf(PurchaseLine("پیچ", "2", "بسته", "100")), "150", "یادداشت", receiptImage = "sample-image") { saved.complete(Unit) }
            withTimeout(10_000) { saved.await() }
            val original = db.businessWorkDao().purchases().first().single()
            assertTrue(original.cashEntryId > 0)
            assertEquals("sample-image", original.receiptImage)
            assertEquals(150L, db.cashEntryDao().summary("0001/01/01", "9999/12/30", -1, "%").first().expense)
            // action callback may run just before the busy flag clears; allow the main queue to finish.
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            val edited = CompletableDeferred<Unit>()
            vm.savePurchase("ابزار اصلاح‌شده", "فروشگاه", "مریم", "1405/08/22", listOf(PurchaseLine("پیچ", "2", "بسته", "100")), "200", "", existing = original, receiptImage = original.receiptImage) { edited.complete(Unit) }
            withTimeout(10_000) { edited.await() }
            val updated = db.businessWorkDao().purchases().first().single()
            assertEquals(original.cashEntryId, updated.cashEntryId)
            val summary = db.cashEntryDao().summary("0001/01/01", "9999/12/30", -1, "%").first()
            assertEquals(1L, summary.count); assertEquals(200L, summary.expense)
            assertTrue(db.buyerDao().getBuyers().first().isEmpty())
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            val deleted = CompletableDeferred<Unit>()
            vm.deletePurchase(updated) { deleted.complete(Unit) }
            withTimeout(10_000) { deleted.await() }
            assertTrue(db.businessWorkDao().purchases().first().isEmpty())
            assertEquals(0L, db.cashEntryDao().summary("0001/01/01", "9999/12/30", -1, "%").first().count)
        } finally { db.close() }
    }

    @Test fun jalaliReminderDateAndWeeklyScheduleAreValid() {
        val timestamp = jalaliTimestamp("۱۴۰۵/۰۸/۲۵", 9, 0)
        assertNotNull(timestamp)
        assertTrue(jalaliDisplay(timestamp!!).contains("۱۴۰۵"))
        assertNull(jalaliTimestamp("1405/13/10", 9, 0))
        assertNull(jalaliTimestamp("1405/08/25", 24, 0))
        val next = nextShoppingDay(timestamp, setOf(Calendar.MONDAY, Calendar.THURSDAY), 9, 0)
        assertNotNull(next)
        assertTrue(next!! > timestamp)
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        assertTrue(cal.get(Calendar.DAY_OF_WEEK) in setOf(Calendar.MONDAY, Calendar.THURSDAY))
        assertEquals(9, cal.get(Calendar.HOUR_OF_DAY))
        assertNull(nextShoppingDay(timestamp, emptySet(), 9, 0))
    }
}
