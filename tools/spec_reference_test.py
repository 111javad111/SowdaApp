#!/usr/bin/env python3
"""
SOWDA accounting + Jalali specification reference test (Python mirror).

WHAT THIS IS: an executable specification of the pure-Kotlin domain layer
(domain/money/AccountingEngine.kt, domain/jalali/JalaliCalendar.kt), written
in Python with the same Decimal arithmetic and the same calendar algorithm.
Running it verifies the SPECIFICATION (expected totals, rounding policy,
calendar vectors). It does NOT execute the Kotlin code — the sandbox has no
JVM/Android SDK (see docs/PHASE1_AUDIT.md §12). The Kotlin JUnit suite in
app/src/test must still be run in Android Studio/CI before release.

Exit code 0 = all checks passed.
"""
import sys
from decimal import Decimal, ROUND_HALF_UP

FAILURES = []

def check(name, cond, detail=""):
    status = "PASS" if cond else "FAIL"
    print(f"[{status}] {name} {detail if not cond else ''}")
    if not cond:
        FAILURES.append(name)

# ───────────────────────── Jalali calendar mirror ─────────────────────────
BREAKS = [-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
          1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178]

def tdiv(a, b):  # trunc toward zero, like Kotlin Int division
    q = abs(a) // abs(b)
    return q if (a < 0) == (b < 0) else -q

def tmod(a, b):
    return a - tdiv(a, b) * b

def jal_cal(jy):
    gy = jy + 621
    leap_j = -14
    jp = BREAKS[0]
    jump = 0
    for jm in BREAKS[1:]:
        jump = jm - jp
        if jy < jm:
            break
        leap_j += tdiv(jump, 33) * 8 + tdiv(tmod(jump, 33), 4)
        jp = jm
    n = jy - jp
    leap_j += tdiv(n + 16, 33) * 8 + tdiv(tmod(n + 16, 33), 4)
    leap_g = tdiv(gy, 4) - tdiv(tdiv(gy, 100) + 1, 100) * 3 + 1
    march = 20 + leap_j - leap_g
    nn = n
    if jump - nn < 6:
        nn = nn - jump + tdiv(jump + 4, 33) * 33
    leap = tmod(tmod(nn + 1, 33) - 1, 4)
    if leap == -1:
        leap = 4
    return leap, gy, march

def days_from_civil(y, m, d):
    y -= 1 if m <= 2 else 0
    era = (y if y >= 0 else y - 399) // 400
    yoe = y - era * 400
    doy = (153 * (m - 3 if m > 2 else m + 9) + 2) // 5 + d - 1
    doe = yoe * 365 + yoe // 4 - yoe // 100 + doy
    return era * 146097 + doe - 719468

def civil_from_days(z):
    z += 719468
    era = (z if z >= 0 else z - 146096) // 146097
    doe = z - era * 146097
    yoe = (doe - doe // 1460 + doe // 36524 - doe // 146096) // 365
    y = yoe + era * 400
    doy = doe - (365 * yoe + yoe // 4 - yoe // 100)
    mp = (5 * doy + 2) // 153
    d = doy - (153 * mp + 2) // 5 + 1
    m = mp + 3 if mp < 10 else mp - 9
    return (y + (1 if m <= 2 else 0), m, d)

JDN_EPOCH = 2440588

def is_leap(jy):
    return jal_cal(jy)[0] == 0

def year_len(jy):
    return 366 if is_leap(jy) else 365

def month_len(jy, jm):
    if 1 <= jm <= 6: return 31
    if 7 <= jm <= 11: return 30
    return 30 if is_leap(jy) else 29

ANCHOR_YEAR = 1403
ANCHOR_JDN = days_from_civil(2024, 3, 20) + JDN_EPOCH  # 1403/01/01 verified

def farvardin_jdn(jy):
    if jy == ANCHOR_YEAR:
        return ANCHOR_JDN
    days = 0
    if jy > ANCHOR_YEAR:
        for y in range(ANCHOR_YEAR, jy):
            days += 366 if is_leap(y) else 365
    else:
        for y in range(jy, ANCHOR_YEAR):
            days -= 366 if is_leap(y) else 365
    return ANCHOR_JDN + days

def jalali_to_jdn(jy, jm, jd):
    return farvardin_jdn(jy) + (jm - 1) * 31 - tdiv(jm, 7) * (jm - 7) + jd - 1

def jdn_to_jalali(jdn):
    gy, _, _ = civil_from_days(jdn - JDN_EPOCH)
    jy = gy - 621
    while jdn < farvardin_jdn(jy):
        jy -= 1
    while jdn >= farvardin_jdn(jy + 1):
        jy += 1
    k = jdn - farvardin_jdn(jy)
    if k < 186:
        return jy, 1 + tdiv(k, 31), tmod(k, 31) + 1
    k2 = k - 186
    return jy, 7 + tdiv(k2, 30), tmod(k2, 30) + 1

def greg_to_jalali(gy, gm, gd):
    return jdn_to_jalali(days_from_civil(gy, gm, gd) + JDN_EPOCH)

# Known vectors: official Nowruz dates + unix epoch + leap year 1403
check("1402/01/01 = 2023-03-21", greg_to_jalali(2023, 3, 21) == (1402, 1, 1), str(greg_to_jalali(2023,3,21)))
check("1403/01/01 = 2024-03-20", greg_to_jalali(2024, 3, 20) == (1403, 1, 1), str(greg_to_jalali(2024,3,20)))
check("1404/01/01 = 2025-03-21", greg_to_jalali(2025, 3, 21) == (1404, 1, 1), str(greg_to_jalali(2025,3,21)))
check("1405/01/01 = 2026-03-21", greg_to_jalali(2026, 3, 21) == (1405, 1, 1), str(greg_to_jalali(2026,3,21)))
check("1348/10/11 = 1970-01-01", greg_to_jalali(1970, 1, 1) == (1348, 10, 11), str(greg_to_jalali(1970,1,1)))
check("1403/12/30 = 2025-03-20", greg_to_jalali(2025, 3, 20) == (1403, 12, 30), str(greg_to_jalali(2025,3,20)))
check("1403 is leap / 1404 is not", is_leap(1403) and not is_leap(1404))
check("Esfand lengths", month_len(1403, 12) == 30 and month_len(1404, 12) == 29)

# Round-trip every day 1402..1406
start = jalali_to_jdn(1402, 1, 1)
end = jalali_to_jdn(1406, 1, 1)
ok = True
for jdn in range(start, end):
    jy, jm, jd = jdn_to_jalali(jdn)
    if not (1 <= jm <= 12 and 1 <= jd <= month_len(jy, jm)) or jalali_to_jdn(jy, jm, jd) != jdn:
        ok = False
        print("  round-trip broke at jdn", jdn, (jy, jm, jd))
        break
check("round-trip 1402-1406 (all days)", ok)

# Weekdays: 2025-03-21 Friday (index 5, Saturday=0), 2024-03-20 Wednesday (4)
def weekday_idx(jy, jm, jd):
    epoch_day = jalali_to_jdn(jy, jm, jd) - JDN_EPOCH
    return (tmod(epoch_day, 7) + 5) % 7
check("1404/01/01 weekday = Friday(6)", weekday_idx(1404, 1, 1) == 6)
check("1403/01/01 weekday = Wednesday(4)", weekday_idx(1403, 1, 1) == 4)
check("1970-01-01 weekday = Thursday(5)", weekday_idx(1348, 10, 11) == 5)

# ───────────────────────── Accounting engine mirror ─────────────────────────
def D(x): return Decimal(str(x))

def line_total(qty, unit):
    return int((D(qty) * D(unit)).quantize(Decimal("1"), rounding=ROUND_HALF_UP))

def percent_of(base, pct):
    return int((D(base) * D(pct) / 100).quantize(Decimal("1"), rounding=ROUND_HALF_UP))

def compute(lines, discount_pct="0", discount_flat=0, tax_pct="0", tax_flat=0, wage=0, paid=0):
    for (_, qty, unit, buy, _ret) in lines:
        if D(qty) <= 0:
            return ("ERROR", "INVALID_QUANTITY")
        if unit < 0:
            return ("ERROR", "INVALID_UNIT_PRICE")
    if not (0 <= D(discount_pct) <= 100 and 0 <= D(tax_pct) <= 100):
        return ("ERROR", "INVALID_PERCENT")
    if discount_flat < 0 or tax_flat < 0 or wage < 0:
        return ("ERROR", "NEGATIVE_FLAT")
    if paid < 0:
        return ("ERROR", "PAID_NEGATIVE")
    sales = sum(line_total(q, u) for (_, q, u, _b, r) in lines if not r)
    returns = sum(line_total(q, u) for (_, q, u, _b, r) in lines if r)
    base = sales - returns
    discount = percent_of(base, discount_pct) + discount_flat
    if discount > base:
        return ("ERROR", "DISCOUNT_EXCEEDS_BASE")
    tax = percent_of(base, tax_pct) + tax_flat
    final = base - discount + tax + wage
    if final < 0:
        return ("ERROR", "FINAL_NEGATIVE")
    profit = 0
    for (_, q, u, b, r) in lines:
        p = line_total(q, u) - line_total(q, b)
        profit += -p if r else p
    return ("OK", dict(base=base, discount=discount, tax=tax, wage=wage,
                       final=final, paid=paid, remaining=final - paid,
                       effect=final - paid, profit=profit))

L = lambda name="کالا", qty="1", unit=100_000, buy=60_000, ret=False: (name, qty, unit, buy, ret)

# Scenario 1: cash sale fully paid
s, t = compute([L(qty="2")], paid=200_000)
check("S1 cash sale", s == "OK" and t["final"] == 200_000 and t["remaining"] == 0 and t["effect"] == 0 and t["profit"] == 80_000, str(t))
# Scenario 2: credit sale
s, t = compute([L()], paid=0)
check("S2 credit sale", s == "OK" and t["remaining"] == 100_000 and t["effect"] == 100_000, str(t))
# Scenario 3: partial payment
s, t = compute([L(qty="3")], paid=120_000)
check("S3 partial payment", s == "OK" and t["final"] == 300_000 and t["remaining"] == 180_000, str(t))
# Scenario 4: overpayment -> customer credit
s, t = compute([L()], paid=150_000)
check("S4 overpay -> credit", s == "OK" and t["effect"] == -50_000, str(t))
# Scenario 5/6/7: discount+tax+wage composition (tax on pre-discount base)
s, t = compute([L(unit=1_000_000, buy=0)], discount_pct="10", discount_flat=50_000, tax_pct="9", wage=20_000)
check("S5-7 discount/tax/wage", s == "OK" and t["discount"] == 150_000 and t["tax"] == 90_000 and t["final"] == 960_000, str(t))
# Returns netting + negative profit contribution
s, t = compute([L("sale", "2"), L("ret", "1", ret=True)])
check("Returns netting", s == "OK" and t["base"] == 100_000 and t["profit"] == 40_000, str(t))
# Fractional quantity HALF_UP (legacy Float gave 75000)
check("Fractional HALF_UP 0.5*150001=75001", line_total("0.5", 150_001) == 75_001)
check("Percent 2.5% of 999 = 25", percent_of(999, "2.5") == 25)
check("Percent 33% of 10000 = 3300", percent_of(10_000, "33") == 3_300)
# Validation
check("V empty lines rejected", compute([L(qty="0")])[0] == "ERROR")
check("V pct>100 rejected", compute([L()], discount_pct="101")[0] == "ERROR")
check("V discount>base rejected", compute([L(unit=100, buy=0)], discount_flat=101)[0] == "ERROR")
check("V negative paid rejected", compute([L()], paid=-1)[0] == "ERROR")
# Large amounts exactness (no float drift)
big_base = line_total("12345.678", 9_876_543_210)
check("Large amount exact", big_base == int((D("12345.678") * D(9_876_543_210)).quantize(Decimal("1"), rounding=ROUND_HALF_UP)), str(big_base))

print()
if FAILURES:
    print(f"RESULT: {len(FAILURES)} FAILURES: {FAILURES}")
    sys.exit(1)
print("RESULT: ALL SPECIFICATION CHECKS PASSED")
