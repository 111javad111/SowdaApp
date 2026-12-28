# SOWDA 2.0 — Phase 3 Architecture & Migration Strategy

## 1. Principles (priority order from the brief)

1. Financial correctness → 2. Existing data preservation → 3. Functional
completeness → 4. Visual fidelity to Stitch → 5. Maintainability.
Existing DB file name (`business_db`), applicationId, signing identity,
Myket SKUs and credit rules are **never** changed.

## 2. Module / package layout (inside existing `:app`, no new Gradle modules)

```
com.example.arioonefactor
├─ domain/                     ← PURE Kotlin, zero Android imports (unit-testable)
│  ├─ money/AccountingEngine.kt      InvoiceCalculator, totals, balance effects
│  ├─ jalali/JalaliCalendar.kt       epoch ⇄ Jalali, padded format, fa names
│  └─ model/InvoiceModels.kt         drafts, lines, PaymentMethod, DebtState
├─ data/local/db/              Room v5 (legacy 6 tables preserved + 3 new)
│  ├─ entities/ …existing + CashbookEntry, PurchaseRecord, PurchaseReminder
│  ├─ dao/ …existing (extended) + CashbookDao, PurchaseDao, ReminderDao
│  └─ SowdaMigrations.kt       defensive 1|2|3|4 → 5 convergence migrations
├─ repository/                 …existing (kept) + InvoiceRepository (@Transaction),
│                              LedgerRepository, CashbookRepository,
│                              PurchaseRepository, ReportRepository
├─ backup/                     BackupManagerV2 (AES-256-GCM/PBKDF2) + legacy reader
├─ pdf/                        InvoicePdfWriter (A5 document) + ReportPdfWriter
├─ ui/theme/sowda/             SowdaColors, SowdaTypography, SowdaNeu modifiers
├─ ui/components/sowda/        reusable Sculpted-Ledger components
├─ ui/screans/                 existing screens reskinned + new screens
└─ viewModel/                  existing VMs kept; new: CashbookVM, PurchaseVM,
                               ReminderVM, ReportVM, DashboardVM (aggregates)
```
Hilt stays (already integrated and working); WorkManager for reminders +
existing daily-motivation worker (preserved, its settings-toggle bug fixed).

## 3. Accounting engine (`domain/money/AccountingEngine.kt`)

- Money storage stays `Long` Toman (legacy compatibility). **No Float/Double
  ever touches money.** Quantities/percents are `BigDecimal` parsed from the
  user's text; line total = `roundHalfUp(unitPrice × qty)` to Long Toman.
  (Legacy truncated Float products; HALF_UP is the documented correction —
  differences are ≤1 Toman per fractional-quantity line. Percent amounts use
  `RoundingMode.HALF_UP` on `base × pct / 100`.)
- Rules frozen from existing app (Phase 1 §13): base = sales − returns;
  discount/tax % on pre-discount base + flat each; wage flat;
  `final = base − discount + tax + wage`; balance effect = `final − paid`.
- Optional rounding reconciliation: if `final < 0` (returns exceed sales +
  charges) the UI blocks recording until paid/discount adjusted — engine
  returns a typed `InvoiceError` instead of persisting nonsense.
- Customer balance is **derived, not trusted**: `balance =
  buyerFixedDebt + Σ(final − paid over ACTIVE receipts) − Σ(unlinked Amount
  payments)`… implemented as: receipts carry their paid part; standalone
  payments are `Amount` rows. `Buyer.buyerDebt` remains a cache updated inside
  the same transaction; `ReportRepository.customerBalance()` recomputes from
  source rows and the cache is asserted equal in tests. (Legacy receipts have
  no status column values other than the new default `ACTIVE`.)
- Cancellation (new): `Receipt.status = CANCELLED` + `cancelledAt`; excluded
  from all totals/reports; buyer balance reversed in the same transaction;
  credit is **not** refunded (consumed at recording — documented in UI copy
  only if cancellation UI surfaces it; default UI keeps invoices immutable
  per existing legal warning, cancellation available in invoice menu).

Centralised, deterministic, and covered by JUnit tests for the 10 mandated
scenarios (cash, credit, partial, settlement, purchase-on-credit semantics via
cashbook/purchase, customer/supplier debt, stock effect when tracked, cancel,
backup round-trip at format level).

## 4. Database v5 & migration assessment

**Assessment (Phase 1 §4):** production DB version on devices is unknown
(source says v1, a 3→4 migration exists but is disabled and itself broken,
release APK dex shows no migration registration). Exact v1–v3 schemas are
unrecoverable. Therefore: **defensive convergence migration**.

- Target `version = 5`, `exportSchema = true` (schema JSONs committed from
  the first local build; identity hash verifiable thereafter).
- Registered paths: `1→5, 2→5, 3→5, 4→5` — all execute the same idempotent
  `convergeToV5(db)`:
  1. `CREATE TABLE IF NOT EXISTS` for the 6 legacy tables (full current
     schema) and the 3 new tables — no-ops when tables already exist.
  2. For every expected legacy column: read `PRAGMA table_info(<table>)`;
     `ALTER TABLE … ADD COLUMN` with the exact type/NOT NULL/DEFAULT the
     entity declares (`@ColumnInfo(defaultValue=…)` kept in lock-step with
     the SQL) when missing. Covers: `Amount.createdAt`, `Receipt.tax/wage`,
     `ReceiptItem.returned/date`, plus new v5 columns `Receipt.status`,
     `Receipt.cancelledAt`, `Receipt.cancelReason`, `Receipt.dueDateJalali`,
     `Receipt.dueEpochDay`, `ReceiptItem.productId`, `Product.stockQuantity`.
  3. **Nothing is dropped, renamed, or rewritten.** Legacy rows keep their
     snapshot values; new columns are nullable/defaulted.
- New tables: `CashbookEntry` (kind INCOME/EXPENSE, amount Long, category,
  title, note, jalali date, epochDay, epochMillis, source link ids),
  `PurchaseRecord` (supplier, title, amountPaid, totalAmount, jalali/epoch,
  buyerId?, note), `PurchaseReminder` (title, buyerId?, jalali/epoch due,
  checklistJson, done). Indexes on epochDay/buyerId.
- Stock: `Product.stockQuantity` stored as TEXT decimal (null = untracked,
  the legacy semantic). Invoice recording decrements tracked stock inside
  the transaction; returns increment. Validated `≥ 0` after sale unless
  untracked.
- Journal mode: keep `TRUNCATE` (backup tooling relies on a single DB file;
  WAL complicates raw-file backup/restore). DB builder explicitly registers
  all migrations; **no destructive fallback anywhere**.
- The migration SQL is executed in this sandbox with Python `sqlite3`
  against simulated v1/v3/v4 schemas with seeded rows; assertions: all rows
  preserved, all columns converge. Residual risk: Room identity-hash
  exactness can only be finally proven by running Room once locally — the
  pre-release checklist requires installing over a real v1/v4 database copy
  (docs/RELEASE.md).

## 5. Backup format v2 (`.sowda` v2)

Header (plaintext): magic `SOWDA2\n`, version byte, PBKDF2 salt (16B, random),
GCM IV (12B, random), PBKDF2 iterations (600_000, stored), payload length.
Payload (AES-256-GCM, key = PBKDF2-HmacSHA256(password, salt, 600k)):
`manifest.json` (format/app/db versions, createdAt, credits, settings JSON)
+ `business_db` bytes. Writer uses SAF `CreateDocument` (user-chosen
location) and Share via FileProvider. Reader validates magic/version and
SQLite header `SQLite format 3\0` before touching anything; legacy v1 files
are decrypted with the old ECB scheme by a clearly-isolated reader and
migrated in-memory. Restore: decrypt to temp → validate (open read-only,
check tables + `user_version` in 1..5) → take a safety backup of current DB
→ close Room (process restart via restart-task intent + `exitProcess`) →
replace file → Room reopens and migrates to v5. Wrong password = GCM tag
failure → typed error, zero writes.

## 6. PDF / printing / sharing

- Existing thermal ESC/POS path (`ThermalReceipt`, Bluetooth printers,
  58/80mm via paper-width dots) is preserved untouched.
- New `InvoicePdfWriter`: A5 portrait `PdfDocument` matching
  `sowda_invoice_document` layout (header, buyer block, items table,
  totals incl. discount/tax/wage, paid/remaining, Jalali date, invoice
  number, optional signature bitmap). Shared via FileProvider; printed via
  `PrintManager` + `PdfPrintDocumentAdapter`.
- `ProductReportPdfWriter`: portfolio table (item, sold qty/amount, returns,
  profit) for `_3` screen export.
- Statement image share reuses existing bitmap capture/share utils.

## 7. Navigation v2 (routes added to existing `Screens`)

Existing routes kept verbatim (deep links/back-stack compatibility).
Added: `cashbook`, `cashbookEntry` (+`/{id}` edit), `recordPurchase`,
`purchaseReminders`, `productReport`, `invoiceCredits`, `businessProfile`,
`databaseBackup`, `databaseRestore`, `helpCenter` (= Guide route reused),
`analytics` (replaces SellChart route target). Wizard steps stay inside
`CreateInvoice` (existing step state) reskinned to Stitch stepper.
Splash gate: seller missing → BusinessSetup (Login) with explicit skip;
seller present → dashboard. (Existing users without seller keep working —
skip path, dashboard unchanged.)

## 8. Persian / localisation

Fa is primary and complete. Presentation layer converts digits to Persian
(`۰-۹` + `٬` grouping already in `toPriceFormat`), dates via
`JalaliCalendar` (padded `yyyy/MM/dd`, fa month/weekday names). The app
currently forces RTL and hardcodes Persian strings; v2.0 keeps that
(reshaping the whole legacy UI to EN would be a separate programme) but all
**new** screens/components take strings via `strings.xml` (fa values now,
en placeholders) and layout is locale-direction aware (no forced RTL wrapper
in new screens), so an EN LTR pass becomes mechanical later. Honest scope
statement included in the final report.

## 9. Testing strategy

- `domain` JUnit4 unit tests (pure JVM): engine scenarios 1–10, Jalali
  conversions (leap years, epoch round-trips, month lengths), validator edges.
- Python-executed specification model: identical scenarios/numbers in a
  `Decimal` reference implementation, run in this sandbox (labelled, not a
  substitute for the Kotlin run).
- Migration test: Python `sqlite3` executes the exact SQL convergence
  functions against v1/v3/v4 fixtures with data-preservation assertions;
  plus Room migration test skeleton for Android Studio (needs schema JSONs).
- Instrumented/UI tests cannot run here (no SDK/emulator); Compose UI test
  sources for bottom-dock navigation, wizard completion, cashbook entry are
  added for CI. Nothing is marked "passed" without an execution log.

## 10. Release (summary; detail in RELEASE.md)

versionCode 1 → **2**, versionName 1.0.1 → **2.0.0**; applicationId unchanged;
signing via git-ignored `keystore.properties` pointing at the **original**
keystore (cert SHA-256 `13e27376…3007`); R8 + resource shrinking stay on;
`exportSchema=true`; pre-release gate: upgrade-install over v1 and v4 DB
copies, backup/restore round-trip, thermal print smoke test, Myket billing
smoke test, visual pass vs Stitch PNGs.
