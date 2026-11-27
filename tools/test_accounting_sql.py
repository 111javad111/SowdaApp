"""Execute production migration and DAO SQL against SQLite, without an Android SDK."""
from pathlib import Path
import re
import sqlite3
import unittest

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "app/src/main/java/com/example/arioonefactor/data/local/db"


class AccountingSqlTests(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.db.execute("CREATE TABLE ReceiptItem(id INTEGER PRIMARY KEY, receiptId INTEGER, productName TEXT)")
        self.db.execute("INSERT INTO ReceiptItem VALUES(1,7,'original product')")
        migration = (SOURCE / "AccountingMigration.kt").read_text()
        for statement in re.findall(r'db\.execSQL\("""(.*?)"""\)|db\.execSQL\("([^"\n]*)"\)', migration, re.S):
            self.db.execute(next(part for part in statement if part))
        self.queries = re.findall(r'@Query\("""(.*?)"""\)', (SOURCE / "dao/CashEntryDao.kt").read_text(), re.S)
        for number in range(1, 206):
            self.db.execute("INSERT INTO CashEntry VALUES(?,?,?,?,?,?,?,?)", (
                number, "rent 100%" if number == 1 else f"document {number}", "operations", number,
                number % 2, "1405/02/05" if number <= 200 else "1405/03/01", "note", number,
            ))

    def tearDown(self):
        self.db.close()

    def base(self, **changes):
        params = {"from": "0001/01/01", "to": "9999/12/30", "kind": -1, "search": "%", "limit": 100, "offset": 0, "after": 0, "last": 205}
        params.update(changes)
        return params

    def test_migration_preserves_existing_items(self):
        self.assertEqual([(1, 7, "original product")], self.db.execute("SELECT * FROM ReceiptItem").fetchall())
        plan = self.db.execute("EXPLAIN QUERY PLAN SELECT * FROM ReceiptItem WHERE receiptId=7").fetchall()
        self.assertTrue(any("index_ReceiptItem_receiptId" in row[3] for row in plan))

    def test_optional_consumer_price_upgrade_preserves_existing_prices(self):
        self.db.execute("CREATE TABLE Product(id INTEGER PRIMARY KEY, price INTEGER, sellePrice INTEGER)")
        self.db.execute("INSERT INTO Product VALUES(1,125000,90000)")
        migration = (SOURCE / "ConsumerPriceMigration.kt").read_text()
        for statement in re.findall(r'db\.execSQL\("([^"\n]*)"\)', migration):
            self.db.execute(statement)
        self.assertEqual((125000, 90000, None), self.db.execute("SELECT price,sellePrice,consumerPrice FROM Product").fetchone())
        self.assertIsNone(self.db.execute("SELECT consumerPrice FROM ReceiptItem").fetchone()[0])

    def test_pages_are_bounded_and_do_not_overlap(self):
        first = self.db.execute(self.queries[0], self.base()).fetchall()
        second = self.db.execute(self.queries[0], self.base(offset=100)).fetchall()
        final = self.db.execute(self.queries[0], self.base(offset=200)).fetchall()
        self.assertEqual([100, 100, 5], [len(first), len(second), len(final)])
        self.assertEqual(205, len({row[0] for row in first + second + final}))

    def test_summary_covers_all_pages(self):
        income, expense, count = self.db.execute(self.queries[1], self.base()).fetchone()
        self.assertEqual(205, count)
        self.assertEqual(sum(range(1, 206, 2)), income)
        self.assertEqual(sum(range(2, 206, 2)), expense)

    def test_date_and_type_filter(self):
        rows = self.db.execute(self.queries[0], self.base(**{"from": "1405/03/01", "to": "1405/03/01", "kind": 0})).fetchall()
        self.assertEqual({202, 204}, {row[0] for row in rows})
        summary = self.db.execute(self.queries[1], self.base(kind=1)).fetchone()
        self.assertEqual(0, summary[1])

    def test_literal_wildcard_search(self):
        rows = self.db.execute(self.queries[0], self.base(search="%100\\%%")).fetchall()
        self.assertEqual([1], [row[0] for row in rows])

    def test_export_is_stable_and_uses_same_filter(self):
        rows = self.db.execute(self.queries[2], self.base(after=200)).fetchall()
        self.assertEqual([201, 202, 203, 204, 205], [row[0] for row in rows])
        rows = self.db.execute(self.queries[2], self.base(kind=0, after=200, last=203)).fetchall()
        self.assertEqual([202], [row[0] for row in rows])


if __name__ == "__main__":
    unittest.main(verbosity=2)
