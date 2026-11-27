"""Generate fictional, internally consistent data in the shipped preview's .sowda format.

Dependencies: pip install cryptography jdatetime
Usage: python tools/generate_demo_backup.py --date 2026-11-13
The public password is for DEMO DATA ONLY. Never use it for private accounting data.
"""
from __future__ import annotations

import argparse
import datetime as dt
import hashlib
import json
import os
from pathlib import Path
import re
import sqlite3
import tempfile
import zipfile
from decimal import Decimal

from cryptography.hazmat.primitives.ciphers.aead import AESGCM
import jdatetime

ROOT = Path(__file__).resolve().parents[1]
PASSWORD = "sowda1234"  # Intentionally public; every record is fictional.
TABLES = ("Seller", "Buyer", "Product", "Receipt", "ReceiptItem", "Amount", "CashEntry")
INDEXES = ("index_CashEntry_date", "index_ReceiptItem_receiptId", "index_ReceiptItem_productName")


def shipped_schema(apk: Path) -> list[str]:
    """Use Room's generated SQL in the actual delivered APK, not an approximate schema."""
    found = {}
    with zipfile.ZipFile(apk) as archive:
        for name in archive.namelist():
            if not re.fullmatch(r"classes\d*\.dex", name):
                continue
            data = archive.read(name)
            for match in re.finditer(rb"CREATE (TABLE|INDEX) IF NOT EXISTS `([^`]+)` ([^\x00\n]+)", data):
                kind, name, _ = match.groups()
                name = name.decode("ascii")
                if (kind == b"TABLE" and name in TABLES) or (kind == b"INDEX" and name in INDEXES):
                    statement = match.group().decode("utf-8")
                    if not statement.rstrip().endswith(")"):
                        continue  # Ignore the first line of historical multiline migration strings.
                    if name in found and found[name] != statement:
                        raise ValueError(f"Ambiguous schema for {name}")
                    found[name] = statement
    assert set(found) == set(TABLES + INDEXES), f"Missing schema: {set(TABLES + INDEXES) - set(found)}"
    return [found[name] for name in TABLES + INDEXES]


def insert(db: sqlite3.Connection, table: str, **values):
    columns = ",".join(f'"{key}"' for key in values)
    placeholders = ",".join("?" for _ in values)
    db.execute(f'INSERT INTO "{table}" ({columns}) VALUES ({placeholders})', tuple(values.values()))


def shamsi(day: dt.date) -> str:
    return jdatetime.date.fromgregorian(date=day).strftime("%Y/%m/%d")


def milliseconds(day: dt.date, minutes: int = 0) -> int:
    time = dt.datetime.combine(day, dt.time(10), tzinfo=dt.timezone(dt.timedelta(hours=3, minutes=30)))
    return int((time + dt.timedelta(minutes=minutes)).timestamp() * 1000)


def seed(db: sqlite3.Connection, today: dt.date) -> None:
    opening_day = today - dt.timedelta(days=60)
    seller = dict(sellerName="فروشندهٔ نمونه", businessName="فروشگاه نمونه سودا", sellerNIN="",
                  sellerPhone="", sellerCN="", sellerIBAN="", address="شهر نمونه، خیابان نمونه — اطلاعات غیرواقعی")
    insert(db, "Seller", id=1, **seller, type=1, date=shamsi(opening_day))
    names = ["آرمان", "بهار", "پارسا", "ترانه", "رامین", "سارا", "کیان", "مینا", "مشتری تسویه‌شده", "مشتری بستانکار"]
    openings = [0, 250_000, 0, 800_000, 0, -200_000, 450_000, 0, 0, -350_000]
    balances = dict(enumerate(openings, start=1))
    for number, name in enumerate(names, start=1):
        insert(db, "Buyer", id=number, buyerName=f"نمونه {number} — {name}", buyerPhone="",
               buyerDebt=balances[number], buyerFixedDebt=balances[number], buyerAddress="نشانی آزمایشی — فاقد اعتبار واقعی",
               type=0, date=shamsi(opening_day))

    products = [
        ("برنج ایرانی نمونه", "کیلوگرم", 210_000, 175_000),
        ("چای ایرانی نمونه", "بسته", 145_000, 110_000),
        ("روغن خوراکی نمونه", "عدد", 125_000, 108_000),
        ("عدس نمونه", "کیلوگرم", 135_000, 105_000),
        ("شکر نمونه", "کیلوگرم", 65_000, 52_000),
        ("قهوه نمونه", "بسته", 320_000, 245_000),
        ("ماکارونی نمونه", "بسته", 38_000, 30_000),
        ("رب گوجه نمونه", "عدد", 92_000, 73_000),
        ("نخود نمونه", "کیلوگرم", 125_000, 98_000),
        ("بیسکویت نمونه", "بسته", 28_000, 21_000),
        ("خرما نمونه", "بسته", 115_000, 88_000),
        ("زعفران نمونه", "بسته", 280_000, 215_000),
    ]
    for number, (name, unit, price, cost) in enumerate(products, start=1):
        insert(db, "Product", id=number, name=name, price=price, sellePrice=cost, profit=price-cost,
               sellWeight=0, type=unit, img=None, details="کالای نمایشی؛ قیمت‌ها صرفاً برای آزمایش هستند.", date=shamsi(opening_day))

    payment_id = 0
    # Chronological, includes today's invoices, previous weeks and previous month.
    offsets = [45 - i * 43 // 35 for i in range(36)] + [1, 0, 0, 0]
    for number, offset in enumerate(offsets, start=1):
        buyer_id = (number - 1) % 8 + 1
        day = today - dt.timedelta(days=offset)
        date = shamsi(day)
        timestamp = milliseconds(day, number * 5)
        lines = []
        for index in range(2 + number % 2):
            product_id = (number + index * 3 - 1) % len(products)
            name, unit, price, cost = products[product_id]
            quantity = Decimal("1.5") if unit == "کیلوگرم" and number % 3 == 0 else Decimal(1 + (number + index) % 3)
            lines.append(dict(productName=name, type=unit, quantity=float(quantity), unitPrice=price,
                              totalPrice=int(price * quantity), profit=int((price-cost) * quantity), returned=0))
        if number % 6 == 0:
            name, unit, price, cost = products[(number - 2) % len(products)]
            lines.append(dict(productName=name, type=unit, quantity=1.0, unitPrice=price,
                              totalPrice=price, profit=-(price-cost), returned=1))
        base = sum((-1 if line["returned"] else 1) * line["totalPrice"] for line in lines)
        discount = 10_000 if number % 5 == 0 else 0
        tax = base // 10 if number % 7 == 0 else 0  # Illustrative only, not a tax compliance claim.
        wage = 20_000 if number % 9 == 0 else 0
        total = base - discount + tax + wage
        assert total > 0
        paid = total if number % 4 == 0 else (total // 2 if number % 4 == 1 else 0)
        before = balances[buyer_id]
        balances[buyer_id] += total - paid
        insert(db, "Receipt", id=number, receiptNumber=number, recNum=f"INV-{date[:4]}-{number:04d}",
               sellerName=seller["sellerName"], sellerNIN="", sellerPhon="", sellerCN="", sellerIBAN="",
               sellerAddress=seller["address"], sellerBusiness=seller["businessName"], buyerId=buyer_id,
               buyerName=f"نمونه {buyer_id} — {names[buyer_id-1]}", buyerPhon="", buyerDebt=before,
               totalAmount=total, paymentAmount=paid, finalAmount=balances[buyer_id], disCount=discount,
               tax=tax, wage=wage, paymentMethod="نقد" if paid else "مانده (نسیه)", date=date,
               createdAt=timestamp, signatureBytes=None)
        for line in lines:
            insert(db, "ReceiptItem", receiptId=number, **line, date=date)
        if number % 5 == 0 and balances[buyer_id] > 0:
            payment_id += 1
            amount = min(balances[buyer_id], 300_000)
            previous = balances[buyer_id]
            balances[buyer_id] -= amount
            insert(db, "Amount", id=payment_id, userId=buyer_id, name=f"نمونه {buyer_id} — {names[buyer_id-1]}",
                   pasDebt=previous, amount=amount, newDebt=balances[buyer_id], typePayment="نقد" if payment_id % 2 else "چک",
                   date=date, createdAt=timestamp+60_000)
    for buyer_id, balance in balances.items():
        db.execute("UPDATE Buyer SET buyerDebt=? WHERE id=?", (balance, buyer_id))

    categories = [("اجارهٔ نمونه", "اجاره", 1_500_000), ("هزینهٔ ارسال نمونه", "حمل‌ونقل", 85_000),
                  ("قبض نمونه", "قبوض", 220_000), ("بسته‌بندی نمونه", "ملزومات", 120_000)]
    for number in range(1, 25):
        day = today - dt.timedelta(days=(24-number)*2)
        income = number % 4 == 0
        title, category, amount = ("درآمد خدمات نمونه", "خدمات مستقل", 450_000) if income else categories[(number-1) % 4]
        insert(db, "CashEntry", id=number, title=title, category=category, amount=amount + number*1_000,
               income=int(income), date=shamsi(day), note="فقط دادهٔ نمایشی؛ مستقل از پرداخت مشتری و فاقد اعتبار مالی واقعی.",
               createdAt=milliseconds(day, 300))


def validate(db: sqlite3.Connection) -> dict:
    assert db.execute("PRAGMA integrity_check").fetchone() == ("ok",)
    assert not db.execute("PRAGMA foreign_key_check").fetchall()
    for buyer_id, opening, actual in db.execute("SELECT id,buyerFixedDebt,buyerDebt FROM Buyer"):
        movement = db.execute("SELECT COALESCE(SUM(totalAmount-paymentAmount),0) FROM Receipt WHERE buyerId=?", (buyer_id,)).fetchone()[0]
        paid = db.execute("SELECT COALESCE(SUM(amount),0) FROM Amount WHERE userId=?", (buyer_id,)).fetchone()[0]
        assert actual == opening + movement - paid
    for receipt in db.execute("SELECT id,totalAmount,disCount,tax,wage,buyerDebt,paymentAmount,finalAmount FROM Receipt"):
        number, total, discount, tax, wage, debt, paid, final = receipt
        base = db.execute("SELECT SUM(CASE WHEN returned=1 THEN -totalPrice ELSE totalPrice END) FROM ReceiptItem WHERE receiptId=?", (number,)).fetchone()[0]
        assert total == base - discount + tax + wage
        assert final == debt + total - paid
    assert db.execute("SELECT COUNT(*) FROM ReceiptItem WHERE returned=1 AND profit>=0").fetchone()[0] == 0
    assert db.execute("PRAGMA user_version").fetchone()[0] in (2, 3)
    return {table: db.execute(f'SELECT COUNT(*) FROM "{table}"').fetchone()[0] for table in TABLES}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--date", default="2026-11-13", type=dt.date.fromisoformat)
    parser.add_argument("--apk", type=Path, default=ROOT / "app/debug/app-debug.apk")
    parser.add_argument("--output", type=Path, default=ROOT / "demo/Sowda-Demo.sowda")
    args = parser.parse_args()
    schema = shipped_schema(args.apk)
    with tempfile.TemporaryDirectory() as directory:
        database = Path(directory) / "demo.db"
        with sqlite3.connect(database) as db:
            db.execute("PRAGMA foreign_keys=ON")
            for statement in schema:
                db.execute(statement)
            modern = any(row[1] == "consumerPrice" for row in db.execute("PRAGMA table_info(Product)"))
            db.execute(f"PRAGMA user_version={3 if modern else 2}")
            seed(db, args.date)
            if modern:
                db.execute("UPDATE Product SET consumerPrice=price*12/10")
                db.execute("UPDATE ReceiptItem SET consumerPrice=(SELECT consumerPrice FROM Product WHERE Product.name=ReceiptItem.productName)")
            counts = validate(db)
        plaintext = database.read_bytes()
    salt, nonce = os.urandom(16), os.urandom(12)
    header = b"SOWDA02\n" + salt + nonce
    key = hashlib.pbkdf2_hmac("sha1", PASSWORD.encode(), salt, 210_000, dklen=32)
    encrypted = header + AESGCM(key).encrypt(nonce, plaintext, header)
    assert AESGCM(key).decrypt(nonce, encrypted[36:], encrypted[:36]) == plaintext
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_bytes(encrypted)
    info = dict(anchor_date=args.date.isoformat(), shamsi_date=shamsi(args.date), counts=counts,
                returned_lines=6, fictional=True, password=PASSWORD,
                apk_sha256=hashlib.sha256(args.apk.read_bytes()).hexdigest(),
                backup_sha256=hashlib.sha256(encrypted).hexdigest(), bytes=len(encrypted))
    args.output.with_suffix(".json").write_text(json.dumps(info, ensure_ascii=False, indent=2)+"\n")
    print(json.dumps(info, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
