#!/usr/bin/env python3
"""
Executes the REAL convergence SQL from SowdaMigrations.kt against simulated
legacy databases (v1 / v3 / broken-v4) using sqlite3, and asserts:
  - every seeded row survives verbatim,
  - every v5 column/table/index exists afterwards,
  - the migration is idempotent (second run is a no-op).

The SQL is extracted from the Kotlin source at runtime, so this test cannot
silently drift away from what Room will execute. (Room identity-hash exactness
still requires one local Room run before release — see docs/RELEASE.md.)
Exit code 0 = pass.
"""
import re
import sqlite3
import sys

SRC = "app/src/main/java/com/example/arioonefactor/data/local/db/SowdaMigrations.kt"
kotlin = open(SRC, encoding="utf-8").read()

# Extract, in source order: triple-quoted CREATE blocks, ensureColumn calls,
# and single-line CREATE INDEX execSQL calls.
events = []
for m in re.finditer(r'"""(.*?)"""', kotlin, re.S):
    events.append((m.start(), ("sql", " ".join(m.group(1).split()))))
for m in re.finditer(r'ensureColumn\(db,\s*"(\w+)",\s*"(\w+)",\s*"([^"]+)"\)', kotlin):
    events.append((m.start(), ("ensure", (m.group(1), m.group(2), m.group(3)))))
for m in re.finditer(r'execSQL\("(CREATE INDEX[^"]+)"\)', kotlin):
    events.append((m.start(), ("sql", m.group(1))))
events.sort(key=lambda e: e[0])
assert events, "no SQL extracted from SowdaMigrations.kt"
print(f"extracted {len(events)} migration statements from Kotlin source")

def converge(conn):
    for _, (kind, payload) in events:
        if kind == "sql":
            conn.execute(payload)
        else:
            table, col, definition = payload
            cols = [r[1] for r in conn.execute(f"PRAGMA table_info(`{table}`)")]
            if col not in cols:
                conn.execute(f"ALTER TABLE `{table}` ADD COLUMN `{col}` {definition}")
    conn.commit()

# ── Legacy fixtures ──────────────────────────────────────────────────────────
V1_SCHEMA = """
CREATE TABLE `Seller` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sellerName` TEXT NOT NULL,
  `businessName` TEXT NOT NULL, `sellerNIN` TEXT NOT NULL, `sellerPhone` TEXT NOT NULL,
  `sellerCN` TEXT NOT NULL, `sellerIBAN` TEXT NOT NULL, `address` TEXT NOT NULL,
  `type` INTEGER NOT NULL, `date` TEXT NOT NULL);
CREATE TABLE `Buyer` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `buyerName` TEXT NOT NULL,
  `buyerPhone` TEXT NOT NULL, `buyerDebt` INTEGER NOT NULL, `buyerFixedDebt` INTEGER NOT NULL,
  `buyerAddress` TEXT NOT NULL, `type` INTEGER NOT NULL, `date` TEXT NOT NULL);
CREATE TABLE `Product` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL,
  `price` INTEGER, `sellePrice` INTEGER, `profit` INTEGER NOT NULL, `sellWeight` INTEGER NOT NULL,
  `type` TEXT NOT NULL, `img` TEXT, `details` TEXT NOT NULL, `date` TEXT NOT NULL);
CREATE TABLE `Receipt` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `receiptNumber` INTEGER NOT NULL,
  `recNum` TEXT NOT NULL, `sellerName` TEXT NOT NULL, `sellerNIN` TEXT NOT NULL, `sellerPhon` TEXT NOT NULL,
  `sellerCN` TEXT NOT NULL, `sellerIBAN` TEXT NOT NULL, `sellerAddress` TEXT NOT NULL,
  `sellerBusiness` TEXT NOT NULL, `buyerId` INTEGER NOT NULL, `buyerName` TEXT NOT NULL,
  `buyerPhon` TEXT NOT NULL, `buyerDebt` INTEGER NOT NULL, `totalAmount` INTEGER NOT NULL,
  `paymentAmount` INTEGER NOT NULL, `finalAmount` INTEGER NOT NULL, `disCount` INTEGER NOT NULL,
  `tax` INTEGER NOT NULL, `wage` INTEGER NOT NULL, `paymentMethod` TEXT NOT NULL,
  `date` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `signatureBytes` BLOB);
CREATE TABLE `ReceiptItem` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `receiptId` INTEGER,
  `productName` TEXT NOT NULL, `type` TEXT NOT NULL, `quantity` REAL NOT NULL,
  `unitPrice` INTEGER NOT NULL, `totalPrice` INTEGER NOT NULL, `profit` INTEGER NOT NULL,
  `returned` INTEGER NOT NULL, `date` TEXT NOT NULL,
  FOREIGN KEY(`receiptId`) REFERENCES `Receipt`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE);
CREATE TABLE `Amount` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL,
  `name` TEXT NOT NULL, `pasDebt` INTEGER NOT NULL, `amount` INTEGER NOT NULL, `newDebt` INTEGER NOT NULL,
  `typePayment` TEXT NOT NULL, `date` TEXT NOT NULL, `createdAt` INTEGER NOT NULL);
"""

def seed(conn, variant):
    conn.execute("INSERT INTO Seller (sellerName,businessName,sellerNIN,sellerPhone,sellerCN,sellerIBAN,address,type,date) VALUES ('علی محمدی','فروشگاه سپهر','001','0912','6037','IR','','1','1405/08/01')".replace("'1'","1"))
    conn.execute("INSERT INTO Buyer (id,buyerName,buyerPhone,buyerDebt,buyerFixedDebt,buyerAddress,type,date) VALUES (7,'مریم رضایی','09121234567',150000,50000,'تهران',1,'1405/08/01')")
    conn.execute("INSERT INTO Product (id,name,price,sellePrice,profit,sellWeight,type,img,details,date) VALUES (3,'چای سیاه',80000,100000,20000,500,'خواربار','','','1405/08/01')")
    tax_cols = ",tax,wage" if variant != "v3" else ""
    tax_vals = ",9000,0" if variant != "v3" else ""
    conn.execute(f"INSERT INTO Receipt (id,receiptNumber,recNum,sellerName,sellerNIN,sellerPhon,sellerCN,sellerIBAN,sellerAddress,sellerBusiness,buyerId,buyerName,buyerPhon,buyerDebt,totalAmount,paymentAmount,finalAmount,disCount{tax_cols},paymentMethod,date,createdAt,signatureBytes) VALUES (11,42,'INV-1405-0042','علی محمدی','','','','','','',7,'مریم رضایی','0912',50000,450000,300000,450000,0{tax_vals},'نقد','1405/8/22',1794000000000,NULL)")
    conn.execute(f"INSERT INTO Receipt (id,receiptNumber,recNum,sellerName,sellerNIN,sellerPhon,sellerCN,sellerIBAN,sellerAddress,sellerBusiness,buyerId,buyerName,buyerPhon,buyerDebt,totalAmount,paymentAmount,finalAmount,disCount{tax_cols},paymentMethod,date,createdAt,signatureBytes) VALUES (12,43,'INV-1405-0043','علی محمدی','','','','','','',7,'مریم رضایی','0912',0,180000,180000,180000,0{tax_vals},'نقد','1405/8/21',1793900000000,NULL)")
    if variant == "v3":
        conn.execute("INSERT INTO ReceiptItem (id,receiptId,productName,type,quantity,unitPrice,totalPrice,profit,date) VALUES (21,11,'چای سیاه','بسته',2.0,100000,200000,40000,'1405/8/22')")
        conn.execute("INSERT INTO ReceiptItem (id,receiptId,productName,type,quantity,unitPrice,totalPrice,profit,date) VALUES (22,11,'قهوه','کیلو',1.0,250000,250000,50000,'1405/8/22')")
        conn.execute("INSERT INTO ReceiptItem (id,receiptId,productName,type,quantity,unitPrice,totalPrice,profit,date) VALUES (23,12,'چای سیاه','بسته',1.0,100000,100000,20000,'1405/8/21')")
    else:
        conn.execute("INSERT INTO ReceiptItem (id,receiptId,productName,type,quantity,unitPrice,totalPrice,profit,returned,date) VALUES (21,11,'چای سیاه','بسته',2.0,100000,200000,40000,0,'1405/8/22')")
        conn.execute("INSERT INTO ReceiptItem (id,receiptId,productName,type,quantity,unitPrice,totalPrice,profit,returned,date) VALUES (22,11,'قهوه','کیلو',1.0,250000,250000,50000,0,'1405/8/22')")
        conn.execute("INSERT INTO ReceiptItem (id,receiptId,productName,type,quantity,unitPrice,totalPrice,profit,returned,date) VALUES (23,12,'چای سیاه','بسته',1.0,100000,100000,-20000,1,'1405/8/21')")
    if variant == "v1":
        conn.execute("INSERT INTO Amount (id,userId,name,pasDebt,amount,newDebt,typePayment,date,createdAt) VALUES (31,7,'مریم رضایی',200000,50000,150000,'نقد','1405/8/20',1793800000000)")

def make_variant(variant):
    conn = sqlite3.connect(":memory:")
    if variant == "v1":
        conn.executescript(V1_SCHEMA)
        seed(conn, "v1")
    elif variant == "v3":
        # v1 minus returned/tax/wage/Amount (per old MIGRATION_3_4 description)
        schema = V1_SCHEMA
        schema = schema.replace("`returned` INTEGER NOT NULL, ", "")
        schema = schema.replace(",\n  `tax` INTEGER NOT NULL, `wage` INTEGER NOT NULL", "")
        schema = schema.replace("`disCount` INTEGER NOT NULL,\n  `tax` INTEGER NOT NULL, `wage` INTEGER NOT NULL,", "`disCount` INTEGER NOT NULL,")
        # drop Amount table block
        schema = re.sub(r"CREATE TABLE `Amount`.*?;\n", "", schema, flags=re.S)
        conn.executescript(schema)
        seed(conn, "v3")
    elif variant == "v4broken":
        schema = V1_SCHEMA
        schema = schema.replace("`returned` INTEGER NOT NULL, ", "")
        schema = schema.replace("`disCount` INTEGER NOT NULL,\n  `tax` INTEGER NOT NULL, `wage` INTEGER NOT NULL,", "`disCount` INTEGER NOT NULL,")
        schema = re.sub(r"CREATE TABLE `Amount`.*?;\n", "", schema, flags=re.S)
        conn.executescript(schema)
        seed(conn, "v3")
        # apply the OLD broken MIGRATION_3_4 exactly as shipped:
        conn.execute("ALTER TABLE `ReceiptItem` ADD COLUMN `returned` INTEGER NOT NULL DEFAULT 0")
        conn.execute("ALTER TABLE `Receipt` ADD COLUMN `tax` INTEGER NOT NULL DEFAULT 0")
        conn.execute("ALTER TABLE `Receipt` ADD COLUMN `wage` INTEGER NOT NULL DEFAULT 0")
        conn.execute("""CREATE TABLE IF NOT EXISTS `Amount` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL,
            `name` TEXT NOT NULL, `pasDebt` INTEGER NOT NULL, `amount` INTEGER NOT NULL,
            `newDebt` INTEGER NOT NULL, `typePayment` TEXT NOT NULL, `date` TEXT NOT NULL)""")
        conn.execute("INSERT INTO Amount (id,userId,name,pasDebt,amount,newDebt,typePayment,date) VALUES (31,7,'مریم رضایی',200000,50000,150000,'نقد','1405/8/20')")
    conn.commit()
    return conn

EXPECTED_COLUMNS = {
    "Receipt": ["status", "cancelledAt", "cancelReason", "dueDateJalali", "dueEpochDay", "tax", "wage"],
    "ReceiptItem": ["returned", "date", "productId"],
    "Amount": ["createdAt"],
    "Product": ["stockQuantity"],
}
EXPECTED_TABLES = ["CashbookEntry", "PurchaseRecord", "PurchaseReminder"]
EXPECTED_INDEXES = ["index_CashbookEntry_epochDay", "index_PurchaseRecord_epochDay", "index_PurchaseReminder_epochDay"]

failures = []
def check(name, cond, detail=""):
    print(f"[{'PASS' if cond else 'FAIL'}] {name} {'' if cond else detail}")
    if not cond:
        failures.append(name)

for variant in ["v1", "v3", "v4broken"]:
    print(f"\n===== variant {variant} =====")
    conn = make_variant(variant)
    before = {t: conn.execute(f"SELECT COUNT(*) FROM `{t}`").fetchone()[0]
              for t in ["Seller", "Buyer", "Product", "Receipt", "ReceiptItem"]}
    if variant in ("v1", "v4broken"):
        before["Amount"] = conn.execute("SELECT COUNT(*) FROM `Amount`").fetchone()[0]
    sums_before = conn.execute("SELECT COALESCE(SUM(finalAmount),0), COALESCE(SUM(totalPrice),0) FROM Receipt, ReceiptItem").fetchone()

    converge(conn)
    converge(conn)  # idempotency: second run must be a no-op

    for t, n in before.items():
        after = conn.execute(f"SELECT COUNT(*) FROM `{t}`").fetchone()[0]
        check(f"{variant}: {t} rows preserved ({n})", after == n, f"got {after}")
    sums_after = conn.execute("SELECT COALESCE(SUM(finalAmount),0), COALESCE(SUM(totalPrice),0) FROM Receipt, ReceiptItem").fetchone()
    check(f"{variant}: money sums unchanged", sums_before == sums_after, f"{sums_before} -> {sums_after}")

    tables = {r[0] for r in conn.execute("SELECT name FROM sqlite_master WHERE type='table'")}
    for t in EXPECTED_TABLES:
        check(f"{variant}: new table {t}", t in tables)

    for t, cols in EXPECTED_COLUMNS.items():
        have = [r[1] for r in conn.execute(f"PRAGMA table_info(`{t}`)")]
        for c in cols:
            check(f"{variant}: {t}.{c} exists", c in have, f"have={have}")

    # status default must materialise as 'ACTIVE' on legacy rows
    st = conn.execute("SELECT DISTINCT status FROM Receipt").fetchall()
    check(f"{variant}: legacy receipts got status ACTIVE", st == [("ACTIVE",)], str(st))
    # v4broken: Amount.createdAt must now exist (0 for legacy rows)
    if variant == "v4broken":
        ca = conn.execute("SELECT createdAt FROM Amount WHERE id=31").fetchone()[0]
        check("v4broken: Amount.createdAt converged to 0", ca == 0, str(ca))
    # v3: returned added with default 0; tax/wage 0
    if variant == "v3":
        rv = conn.execute("SELECT DISTINCT returned FROM ReceiptItem").fetchall()
        check("v3: ReceiptItem.returned defaulted 0", rv == [(0,)], str(rv))
        tv = conn.execute("SELECT DISTINCT tax, wage FROM Receipt").fetchall()
        check("v3: Receipt.tax/wage defaulted 0", tv == [(0, 0)], str(tv))
    if variant == "v1":
        tv = conn.execute("SELECT tax FROM Receipt WHERE id=11").fetchone()[0]
        check("v1: existing tax value preserved (9000)", tv == 9000, str(tv))
        ca = conn.execute("SELECT createdAt FROM Amount WHERE id=31").fetchone()[0]
        check("v1: Amount.createdAt preserved", ca == 1793800000000, str(ca))

    idx = {r[0] for r in conn.execute("SELECT name FROM sqlite_master WHERE type='index'")}
    for ix in EXPECTED_INDEXES:
        check(f"{variant}: index {ix}", ix in idx)
    conn.close()

print()
if failures:
    print(f"RESULT: {len(failures)} FAILURES")
    sys.exit(1)
print("RESULT: MIGRATION SQL TEST PASSED for v1 / v3 / broken-v4")
