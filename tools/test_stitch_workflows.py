"""Check additive Room migration SQL independently of the Android toolchain."""
from pathlib import Path
import re
import sqlite3
import unittest

ROOT = Path(__file__).resolve().parents[1]
BUSINESS = ROOT / 'app/src/main/java/com/example/arioonefactor/business'

class WorkflowSqlTests(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(':memory:')
        self.db.execute('CREATE TABLE Buyer(id INTEGER PRIMARY KEY, buyerDebt INTEGER NOT NULL)')
        self.db.execute('INSERT INTO Buyer VALUES(1,350000)')
        text = (BUSINESS / 'BusinessWork.kt').read_text()
        for sql in re.findall(r'db.execSQL\("((?:CREATE TABLE|ALTER TABLE)[^"\n]+)"\)', text):
            self.db.execute(sql)

    def tearDown(self):
        self.db.close()

    def test_migration_is_additive_and_idempotent(self):
        text = (BUSINESS / 'BusinessWork.kt').read_text()
        for sql in re.findall(r'db.execSQL\("(CREATE TABLE[^"\n]+)"\)', text):
            self.db.execute(sql)
        self.assertEqual(350000, self.db.execute('SELECT buyerDebt FROM Buyer WHERE id=1').fetchone()[0])
        self.assertEqual(0, self.db.execute('SELECT COUNT(*) FROM BusinessPurchase').fetchone()[0])
        self.assertEqual(0, self.db.execute('SELECT COUNT(*) FROM ShoppingReminder').fetchone()[0])

    def test_reminder_claim_prevents_duplicate_or_stale_notification(self):
        self.db.execute("INSERT INTO ShoppingReminder VALUES('r','title','customer','items','',1000,'',9,0,0,0)")
        query = 'UPDATE ShoppingReminder SET notifiedAt = ? WHERE id = ? AND dueAt = ? AND done = 0 AND notifiedAt != ?'
        self.assertEqual(0, self.db.execute(query,(999,'r',999,999)).rowcount)
        self.assertEqual(1, self.db.execute(query,(1000,'r',1000,1000)).rowcount)
        self.assertEqual(0, self.db.execute(query,(1000,'r',1000,1000)).rowcount)

    def test_recurring_advance_cannot_overwrite_completed_reminder(self):
        self.db.execute("INSERT INTO ShoppingReminder VALUES('r','title','customer','items','',1000,'',9,0,1,1000)")
        query = 'UPDATE ShoppingReminder SET dueAt = ? WHERE id = ? AND dueAt = ? AND done = 0 AND notifiedAt = ?'
        self.assertEqual(0, self.db.execute(query, (2000,'r',1000,1000)).rowcount)
        self.db.execute("UPDATE ShoppingReminder SET done=0 WHERE id='r'")
        self.assertEqual(1, self.db.execute(query, (2000,'r',1000,1000)).rowcount)
        self.assertEqual(0, self.db.execute(query, (3000,'r',1000,1000)).rowcount)

    def test_receipt_and_cash_link_migration_defaults(self):
        self.db.execute("INSERT INTO BusinessPurchase(id,title,supplier,customer,date,items,total,paid,note,createdAt) VALUES('old','tools','','','1405/08/22','[]',100,0,'',1)")
        self.assertEqual(('', 0), self.db.execute('SELECT receiptImage,cashEntryId FROM BusinessPurchase').fetchone())

    def test_purchase_does_not_touch_customer_balance(self):
        self.db.execute("INSERT INTO BusinessPurchase(id,title,supplier,customer,date,items,total,paid,note,createdAt) VALUES('p','tools','store','customer','1405/08/22','[]',1140000,1000000,'',1)")
        self.assertEqual((1140000,1000000), self.db.execute('SELECT total,paid FROM BusinessPurchase').fetchone())
        self.assertEqual(350000, self.db.execute('SELECT buyerDebt FROM Buyer').fetchone()[0])

if __name__ == '__main__': unittest.main(verbosity=2)
