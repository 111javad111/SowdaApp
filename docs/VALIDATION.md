# SOWDA 2.0 — Validation Report (Phases 5–6)

Honest status: what was **executed**, what is **implemented in source but not
yet compiled**, and what remains a **first-local-run gate**. The development
sandbox had no JVM/Android SDK and outbound access to Google/Maven/GitHub
asset CDNs was blocked, so no Kotlin compile, JUnit run, or APK build could
be executed there. Nothing below claims otherwise.

## Executed evidence (sandbox)

| Check | Command | Result |
|---|---|---|
| Accounting + Jalali specification mirror (Python `Decimal`, HALF_UP) | `python3 tools/spec_reference_test.py` | **26/26 PASS** — cash/credit/partial/overpay, discount+tax pre-discount base, returns negate profit, 0.5×150001=75001 HALF_UP case, validation rejects, large-amount exactness; Jalali anchor vectors (1403 leap, 1404 not), every-day round-trip 1402–1406, weekdays |
| Migration SQL execution (real statements extracted from `SowdaMigrations.kt`, run on sqlite3) | `python3 tools/migration_sql_test.py` | **PASS** for simulated v1, v3 and broken-v4 databases: all rows and money preserved, v5 columns/tables/indexes present, defaults correct, converge is idempotent (run twice = same schema) |
| Static sweeps | grep over new sources | No stale route/component references; brace-balanced files; `R.drawable.sevda_combo` (worker icon) exists; `file_paths.xml` includes `cache/pdf/` for FileProvider PDF sharing |

The Python mirrors verify the *specification* and the *migration SQL*; they
do **not** execute Kotlin. Kotlin correctness is gated on the first local run.

## Implemented in source (pending first compile)

### Accounting core
- `domain/money/AccountingEngine.kt` — single BigDecimal calculator;
  `base = sales − returns`, discount/tax % on pre-discount base + flat, wage
  flat, `final = base − discount + tax + wage`, returns negate line profit.
  The legacy wizard passes `knownProfitToman`, so existing profit semantics
  are preserved verbatim (Phase 1 frozen rules).
- `domain/jalali/JalaliCalendar.kt` — anchor-based (1403/01/01 = 2024-03-20)
  Jalali calendar; padded formatting; fa month/weekday names.
- Unit tests written: `AccountingEngineTest`, `JalaliCalendarTest`
  (run with `./gradlew :app:testDebugUnitTest`).

### Data layer — DB v5, zero data loss
- Defensive runtime-inspecting migrations (`SowdaMigrations`): work from
  v1, v2, v3 and the broken v4; `CREATE TABLE IF NOT EXISTS` + column adds
  only; **no destructive fallback anywhere**.
- `InvoiceRepository.recordInvoice` — one Room transaction
  (number → receipt → items → buyer balance → tracked stock); credit is
  consumed by the caller only after DB success; insufficient tracked stock
  fails fast before any write. `cancelInvoice` atomically reverses.
- `LedgerRepository` — customer payments write Amount row + balance in one
  transaction; balance identity recomputes from source rows.
- `PurchaseRepository` — paid part of a purchase atomically creates the
  linked «خرید کالا» cashbook expense.
- `CashbookRepository`, `ReminderRepository`, `ReportRepository`
  (epoch-day ranges fix the legacy unpadded-string month filter bug).

### Backup V2 (`.sowda`)
- AES-256-GCM + PBKDF2-HmacSHA256 (600k iterations, per-file salt/IV),
  manifest + `VACUUM INTO` snapshot; legacy v1 ECB files still decrypt
  (decrypt-only). Restore validates SQLite header + `user_version`,
  keeps a safety copy, syncs the invoice-credit balance before restart.
- Settings UI rewired to SAF create/open documents via `SettingsViewModel`.

### PDF / print / share
- `InvoicePdfWriter`: A5 invoice PDF (snapshots, RTL item table, totals,
  signature) and multi-page A4 product-report PDF; FileProvider share and
  print adapter included (`cache/pdf/` added to `file_paths.xml`).

### Notifications
- `PurchaseReminderWorker` (WorkManager, daily 08:00 unique work
  `purchase_reminders_daily`) notifies reminders due today on channel
  `purchase_reminders`; scheduled from `MyApp.onCreate`.

### UI — Stitch “Sculpted Ledger” (source of truth: `docs/PHASE2_DESIGN_MAPPING.md`)
- Theme rebuilt from DESIGN.md tokens for BLUE (light) and DARK; the legacy
  “always light” theme bug is fixed. Neumorphic components
  (`SowdaComponents`, `SowdaBars` incl. RTL 5-tab `SowdaBottomDock`,
  `SowdaStepIndicator`, `SowdaDatePickerSheet`).
- New/reskinned screens fully wired to ViewModels (no demo data, no dead
  buttons): Splash (first-run gate → Login only on truly empty installs),
  Dashboard slab + latest invoices, Cashbook (presets + custom Jalali range),
  Cash entry, Purchases (+pay sheet), Reminders (+checklist), Product Report
  (period tabs + PDF share/print), invoice wizard (stepper, due-date picker,
  atomic save), customer payment (atomic), settings backup section.
- Navigation: 5 new destinations registered; dashboard is now the
  `AdminDashboard` start destination. Legacy screens (lists, details,
  preview, charts, guide) keep working with the new theme.

## First-local-run gate (must pass before release)

1. `./gradlew :app:testDebugUnitTest` — JUnit suites green.
2. First Room compile generates `app/schemas/` — **commit them**; verify the
   v5 identity hash matches `SowdaMigrations` output on a v1 database
   (install 1.0.1 → upgrade → open every screen).
3. Backup V2 create → wipe → restore round-trip; legacy v1 file restore.
4. PDF share/print + reminder notification on a real device/emulator.
5. Visual QA pass against the Stitch PNGs (spacing/shadow tuning only —
   layout and data are already wired).

## Known limitations (documented, not hidden)

- **UI strings are Persian literals** in new screens (legacy screens too).
  Layout is direction-safe, so an English localization pass later is a
  string-extraction job, not a redesign. No English UI ships in 2.0.0.
- The legacy `AdminDashboard` composable is superseded by
  `SowdaDashboardScreen` at the same route; the old file remains compiled
  but unrouted (safe to delete after first green build).
- Rounding: HALF_UP vs legacy Float truncation can differ by ≤1 Toman on
  exact-.5 lines for *new* invoices; stored history is never rewritten.
