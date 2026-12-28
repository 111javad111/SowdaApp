# SOWDA — Phase 1 Audit Report (existing application)

Date: 2026-12-28 · Branch: `arena/6c6530ed-sowdaapp` · Base commit: `686b457`
Method: direct inspection of the full source tree, both APKs in the repo
(`app/debug/app-debug.apk`, `app/release/app-release.apk`), and the Stitch ZIP.
Everything below is marked **[V]** verified in code/artefacts or **[I]** inferred.

---

## 1. What was actually provided

| Artefact | Reality |
|---|---|
| Source code | ✅ Full Android project (Kotlin + Compose), ~28k lines in `app/src/main/java/com/example/arioonefactor/` |
| Existing APK | ✅ Two APKs committed in repo: debug (50 MB) and release (33 MB) |
| Stitch package | ✅ `stitch_sowda_neumorphic_accounting_app.zip` → 37 folders: 36 HTML screens (+ `screen.png` each) + `sculpted_ledger/DESIGN.md` |
| Production keystore | ❌ **NOT in repo** (no `.jks`/`.keystore` anywhere). Release APK is signed with a cert that is not the debug cert (see §7) |
| DESIGN.md | ✅ Inside `sculpted_ledger/` (not at ZIP root) |
| Existing user database file | ❌ Not available. Legacy schemas v1–v4 must be converged defensively (see Phase 3) |

## 2. Identity & build (verified)

- `applicationId` / `namespace`: `com.example.arioonefactor` **[V]** (`app/build.gradle.kts`)
- `versionCode 1`, `versionName "1.0.1"`, `minSdk 24`, `targetSdk/compileSdk 36` **[V]**
- App name: `سودا` (`res/values/strings.xml`) **[V]**
- AGP 8.13.2, Kotlin 2.1.21, Compose BOM 2024.12.01, Room 2.8.4, Hilt/Dagger 2.56.2,
  Navigation Compose 2.9.8, WorkManager 2.11.2, Coil 2.6, security-crypto 1.1.0-alpha06 **[V]**
- Repositories already include Iranian mirrors (Myket maven, Aliyun google/public) **[V]**
- Release build: `isMinifyEnabled=true`, `isShrinkResources=true`, **no `signingConfig`** **[V]**
- Myket IAB: `ir.mservices.market` billing, SKUs `Receipt50/150/500/1000`, public key in BuildConfig **[V]**
- Gradle wrapper points to `maven.myket.ir` distribution mirror **[V]**

> ⚠️ The `com.example.*` applicationId is the published identity of the current
> Myket listing (per the committed production APK metadata). **It must not be
> changed** without a Myket migration strategy — existing installs update by
> applicationId + signing certificate.

## 3. Architecture (verified)

- Hilt DI (`@HiltAndroidApp MyApp`, `DatabaseModule`), Repository pattern,
  ViewModels per entity, Compose Navigation, single-activity, forced RTL
  (`LocalLayoutDirection.Rtl` in `MainActivity`) **[V]**
- **No `@Transaction` anywhere in the codebase** **[V]** — see §6.
- Layers are `ui/screans` (sic, misspelled package kept for compatibility),
  `viewModel`, `repository`, `data/local/db`, `data/local/store` (DataStore),
  `utils`, `notification`, `worker` **[V]**

## 4. Database (verified)

Room DB named **`business_db`**, `exportSchema=false`, current code declares
`version = 1` with entities: `Seller, Buyer, Product, Receipt, ReceiptItem, Amount` **[V]**

| Entity | Key fields | Notes |
|---|---|---|
| `Seller` | name, businessName, NIN, phone, card (CN), IBAN, address, type, date(String) | Singleton business profile (`LIMIT 1`) |
| `Buyer` | name, phone, `buyerDebt: Long`, `buyerFixedDebt: Long` (opening balance), address, type, date | `buyerDebt` is a **denormalized mutable balance** |
| `Product` | name, `price` (buy), `sellePrice` (sell), `profit`, `sellWeight: Long`, `type`, `img`, `details`, date | **No stock quantity field exists** **[V]** |
| `Receipt` | `receiptNumber:Int`, `recNum` (e.g. `INV-1405-0042`), seller/buyer snapshots, `totalAmount`, `paymentAmount`, `finalAmount`, `disCount`, `tax`, `wage`, `paymentMethod`, `date`, `createdAt:Long`, `signatureBytes: ByteArray?` | Snapshot-based: prints correctly even if buyer/seller edited later |
| `ReceiptItem` | FK→Receipt CASCADE, productName snapshot, type, **`quantity: Float`**, unitPrice, totalPrice, profit, returned, date | No `productId` link (lookup is by name) **[V]** |
| `Amount` | userId, name, `pasDebt`, `amount`, `newDebt`, `typePayment`, date, `createdAt` | Customer payment ledger rows |

Money is `Long` (Toman) everywhere **[V]**. Quantities are `Float` (weight-based
goods, e.g. grams/kg) — acceptable for quantity, **not** for money (§5).

### Migration state — CRITICAL FINDING

- `Migrations.kt` defines `MIGRATION_3_4` (adds `ReceiptItem.returned`,
  `Receipt.tax/wage`, creates `Amount`) but it is **commented out** in
  `DatabaseModule` (`.addMigrations(MIGRATION_3_4)` disabled) **[V]**
- That migration creates `Amount` **without the `createdAt` column** that the
  current entity declares → would fail Room schema validation if ever run **[V]**
- Dex string analysis: the **release APK contains no `MIGRATION`/`addMigrations`
  strings**; the debug APK does. Release was therefore built from a different
  source state than the debug APK and than this repo snapshot **[V]** (R8
  obfuscation cannot rename the Room library method name `addMigrations`)
- The production DB version on user devices is therefore **unknown (v1 or v4)**
  **[I]**. `exportSchema=false` + no schema JSONs in repo ⇒ exact v1–v3 schemas
  are not recoverable from artefacts.
- `JournalMode.TRUNCATE` is set **[V]**.

**Consequence:** Phase 3 uses version **5** with defensive, runtime-inspecting
migrations from 1/2/3/4 → 5 that converge any legacy schema without dropping
data, and `exportSchema=true` from now on. No destructive fallback, ever.

## 5. Accounting behaviour (verified from code)

Invoice creation (`creatInvoice.kt`, `BottomSummaryBar`):

```
lineTotal   = (unitPrice × quantity:Float).toLong()          // truncation!
lineProfit  = lineTotal − (buyPrice × quantity).toLong()     // returns: −profit
baseTotal   = Σ sale lines − Σ return lines
discount    = baseTotal × pct% (Float) truncated + flat
tax         = baseTotal × pct% (Float) truncated + flat      // on PRE-discount base
wage        = flat amount                                    // gated by settings toggles
finalTotal  = baseTotal − discount + tax + wage
amountLeft  = buyerDebt + finalTotal − paidAmount            // → saved back to Buyer.buyerDebt
receipt.totalAmount = finalTotal, receipt.paymentAmount = paidAmount
```

- Payment methods UI: `نقد / چک / مانده (نسیه)` (+ free text stored) **[V]**
- Invoice number: `MAX(receiptNumber)+1`, formatted `INV-{jalaliYear}-{n:04d}`,
  computed **outside any transaction** (race-prone) **[V]**
- **Invoice is credit-gated**: creating an invoice requires
  `PreferenceManager` credits > 0 and consumes 1 credit per invoice.
  Default 10 free credits; Myket packs 50/150/500/1000 **[V]**. This is a core
  monetisation rule and is preserved exactly.
- Customer payment (`customerDetails.kt`): updates `Buyer.buyerDebt` and inserts
  an `Amount` row (pasDebt/amount/newDebt snapshots) — **two separate writes,
  no transaction** **[V]**
- Statement (`AccountDetailsViewModel`): ledger = `buyerFixedDebt` opening +
  Σ(`receipt.finalAmount − receipt.paymentAmount`) sorted by receipt id.
  It **ignores the `Amount` table entirely**, while `CustomerAccountDetails`
  screen reads `Amount` **[V]** — two competing ledger sources; both derive from
  the same events today, but divergence is possible after partial failures.
- UI warns invoices cannot be edited/deleted "for legal reasons"; Receipts
  screen exposes **no delete action** **[V]** (`deleteReceiptById` exists in
  repo/VM but is unreachable from UI grids checked).
- Returns are lines with `returned=true` inside the same invoice; they reduce
  `baseTotal` and carry negative profit **[V]**.
- Dates stored as **unpadded** Jalali strings (`"1405/2/13"`) via ICU Persian
  calendar (`PersianDate.kt`) **[V]**.

### Verified defects in existing calculations/queries

1. **Month-filter bug**: `ReceiptItemViewModel` filters by
   `date.startsWith(todayStr.take(7))`. With unpadded dates, on e.g. 20 Aban
   (`1405/8/20`) the prefix becomes `1405/8/2`, matching only days 2 and 20–29 —
   monthly sales/profit sums are wrong most of the month **[V]** (logic proof).
2. **Float money math**: percent and line totals use `Float` + truncation
   (`(x * percent).toLong()`) — deterministic today but lossy and
   platform-sensitive for large amounts **[V]**.
3. **Non-atomic invoice save**: receipt insert → credit consumption → per-item
   inserts (each in its own `viewModelScope.launch`) → buyer balance update.
   Process death mid-save leaves partial invoices / consumed credits **[V]**.
4. **Settings toggle copy-paste bug**: discount/tax/wage toggles in
   `SettingsViewModel` schedule/cancel the *daily motivation notification*
   instead of doing nothing harmful — they have side effects on notifications **[V]**.
5. **Theme bug**: `AriooneFactorTheme` always uses `lightColorScheme(...)`
   even for `AppThemeType.DARK` **[V]**.
6. **Statistics computed in memory**: `ReceiptItemViewModel` loads the entire
   items table into flows and filters in Kotlin **[V]** (does not scale).

## 6. Features present (verified)

Splash (2.5 s → dashboard; **Login seller-setup wizard is routed but never
reached — splash always goes to dashboard**) · Dashboard with greeting, quick
actions, today sales/profit, credits pill, purchase dialog · Products CRUD with
image, buy/sell price, weight/unit, profit auto-calc · Customers CRUD +
receivable payment dialog (receipt print after payment) · Customer statement
(ledger) · Invoice wizard (customer → items/returns → totals/discount/tax/wage/
paid → **digital signature pad**) · Receipts list · Receipt preview with
**thermal ESC/POS Bluetooth printing** (58/80 mm, paper-width setting),
bitmap share, signature rendering · Sales charts (day/month/year) **[V]** ·
Settings: seller profile edit, theme (blue/gray/dark), font scale,
invoice-field toggles (discount/tax/wage, tax & wage default **off**,
discount default on), paper width, notifications toggle · **Daily motivational
notification at 08:00 via WorkManager** **[V]** · Encrypted backup/restore
(`.sowda`, see §8) · In-app guide tour + FAQ · Jalali date picker component ·
Myket billing for invoice credits **[V]**

**Absent in existing app** **[V]**: cashbook (income/expense ledger), purchase
records, suppliers, purchase reminders, stock/inventory quantities, PDF
generation, account statement image sharing, customer filters/search beyond
basic name search, any English UI (Persian hardcoded, RTL forced).

## 7. Signing & release artefacts (verified)

APK Signature Scheme v2 signer certificates (parsed from the signing block):

| APK | Cert SHA-256 |
|---|---|
| `app/release/app-release.apk` | `13e27376c302345e994c0c0c3869758b4e38af139cf10548ed87044478d13007` |
| `app/debug/app-debug.apk` | `00fbb6f355f73af2d71ea7cb6cd6a99d144d572de8b76fedcadc52888c526a51` |

The release cert ≠ debug cert ⇒ production keystore exists outside this repo.
**Any new production APK must be signed with that original key** (SHA-256 above)
or Myket will reject it as an update. The keystore itself must be recovered
from the developer's backup; it is never committed.

## 8. Backup format v1 (verified flaws)

`utils/backupLocal.kt`: payload = 4-byte credits + raw `business_db` file,
encrypted with `Cipher.getInstance("AES")` (= AES/ECB, deterministic),
SHA-256(password) truncated to 16 bytes as key, no IV/salt/header/version,
DB file copied while Room is open, restore overwrites the live DB file
**without closing Room** and deletes `-wal/-shm` blindly. Wrong-password
detection relies on padding. **V2 format defined in Phase 3 keeps a
read-compatible legacy decryptor.**

## 9. Permissions (verified, `AndroidManifest.xml`)

POST_NOTIFICATIONS; READ_EXTERNAL_STORAGE (≤API32); WRITE_EXTERNAL_STORAGE
(≤API28); READ_MEDIA_VISUAL_USER_SELECTED; BLUETOOTH/ADMIN + LOCATION (≤API30);
BLUETOOTH_CONNECT/SCAN (API31+, `neverForLocation`); Myket BILLING permission
via manifest placeholder. FileProvider for sharing. No contacts/camera/purchase
permissions today.

## 10. Tests today (verified)

Only template stubs: `ExampleUnitTest` (2+2) and `ExampleInstrumentedTest`
(package name). **Zero accounting/database/UI coverage.**

## 11. Stitch package inventory (verified)

37 folders = **36 HTML screens** (30 `sowda_*` named + `_1`…`_6`) +
`sculpted_ledger/DESIGN.md` (the "Sculpted Ledger" design system).
Every screen is RTL `lang="fa"`, Vazirmatn + Material Symbols, Tailwind CDN.
Dominant tokens: canvas `#E6ECF5`, primary `#1976D2`/`#005DAC`, secondary
`#006B5F`/`#8DF5E4`, error `#BA1A1A`/`#FFDAD6`, on-surface `#001F2A`.
Full per-screen extraction and mapping: `PHASE2_DESIGN_MAPPING.md`.

## 12. Environment constraint for this rebuild (verified)

This sandbox has **no JVM, no Android SDK**, and outbound network is limited
to `github.com`/`api.github.com` (release-asset host
`objects.githubusercontent.com` is blocked; `dl.google.com` and Maven Central
return connection failures). Therefore an APK **cannot be compiled here** and
no build is claimed. Consequences, honestly:

- Pure-Kotlin domain logic is written dependency-free and covered by JUnit
  tests that run in Android Studio/CI; the accounting *specification* is
  additionally executed here against a Python `Decimal` reference model
  (labelled as such — it is not a substitute for running the Kotlin tests).
- Migration SQL is executed here with Python `sqlite3` against simulated
  v1/v3/v4 schemas (real executed test of the migration logic).
- Final APK build + on-device visual comparison must be done by the release
  engineer with the original keystore (exact commands in `RELEASE.md`).

## 13. Business rules frozen for the rebuild (do not change silently)

1. Money unit = Toman, `Long` storage. Percent discount/tax computed on the
   pre-discount base. Wage is a flat add-on. All three gated by settings
   toggles (discount ON by default; tax/wage OFF by default) **[V]**.
2. Returns net against the same invoice base; profit of a return line is negative **[V]**.
3. Customer balance effect of an invoice = `finalTotal − paidAmount`;
   `Buyer.buyerDebt` remains the denormalized cache; ledger recomputes from
   receipts + opening `buyerFixedDebt` **[V]**.
4. One Myket credit consumed per recorded invoice; 10 free credits on first
   run; packs 50/150/500/1000; no subscription/expiry **[V]**.
5. Invoices are immutable once recorded (correction = new compensating
   document; cancellation introduced in v2.0 is a status + reversal, never a
   hard delete) **[V + Phase 3 decision]**.
6. Jalali dates; invoice numbers `INV-{year}-{seq:04d}` sequential per database **[V]**.
7. Offline-first: no network required for any accounting operation **[V]**.
