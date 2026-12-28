# SOWDA 2.0 — Release & Install Guide

Production rebuild of the published app **سودا** (`com.example.arioonefactor`).
Version **2.0.0 (versionCode 2)**, minSdk 24, target/compileSdk 36.

> Phase 1 audit: `docs/PHASE1_AUDIT.md` · Design mapping: `docs/PHASE2_DESIGN_MAPPING.md` ·
> Architecture: `docs/PHASE3_ARCHITECTURE.md` · Validation evidence: `docs/VALIDATION.md`

---

## ⚠️ Signing — read before building a release

The production keystore is **not in this repository** and cannot be recreated.
The published release APK was signed with a certificate whose SHA-256 is:

```
13e27376c302345e994c0c0c3869758b4e38af139cf10548ed87044478d13007
```

- Sign the 2.0.0 release with the **original production key** or Myket will
  reject the update for existing users.
- The debug keystore (SHA-256 `00fbb6f3…`) is a *different* identity — never
  ship a debug-signed build as an update.
- Keep the keystore + passwords in the team's password manager, backed up in
  two places. Losing it means existing users can never receive updates again.
- `applicationId` (`com.example.arioonefactor`) is frozen — do not change.

## Build (Android Studio)

1. Open the project root (`AriooneFactor`) in Android Studio (AGP 8.13.2,
   Kotlin 2.1.21). Maven/Gradle mirrors for Iran (Myket) are preconfigured in
   `settings.gradle.kts` — sync should work in IR networks.
2. Run unit tests first: `./gradlew :app:testDebugUnitTest`
   (`AccountingEngineTest`, `JalaliCalendarTest`).
3. Build the signed release bundle/AAB with the production key:
   **Build → Generate Signed App Bundle / APK**.
4. Commit the generated Room schemas under `app/schemas/` after the first
   successful build — they are the migration contract for future versions.

> The sandbox used for development had no JVM/Android SDK and no access to
> Google/Maven, so **no APK was produced there**. First successful local build
> is a release-gate step (see checklist below).

## Mandatory first-build checks (do not skip)

1. **Room upgrade dry-run** — install the current production 1.0.1, create a
   few customers/products/invoices, then upgrade to 2.0.0 over it:
   customers, invoices, products, amounts and invoice-credit balance must be
   intact (DB migrates v1/v3/v4 → v5 defensively; SQL was execution-verified
   offline, but the Room identity hash needs this one real run).
2. **Backup round-trip** — create a `.sowda` backup (Settings → پشتیبان‌گیری),
   restore it on a clean install, verify data + credit balance. Also restore
   one **legacy v1 backup file** created by the old app: it must decrypt with
   the same password and migrate identically.
3. **Invoice flow** — create cash/credit/partial invoices, a return, discount
   + tax + wage; reopen the invoice, share/print the PDF (A5) and the product
   report PDF (A4).
4. **Reminders** — create a reminder due today; the daily 08:00 worker posts
   a notification on the `purchase_reminders` channel.
5. **Purchases ↔ cashbook** — record a purchase with a paid part; an EXPENSE
   cashbook entry «خرید کالا» must appear in the same transaction.

## What changed for users (data safety)

- **No data is ever deleted on upgrade.** Migrations only add tables/columns;
  there is no destructive fallback anywhere.
- Invoice totals now use exact decimal arithmetic with HALF_UP rounding to
  whole Toman. The legacy Float path truncated — a line whose exact value
  ends in `.5` may differ by **≤ 1 Toman** from the old stored total. Stored
  historical invoices are never rewritten.
- Backups are now AES-256-GCM/PBKDF2 (`.sowda` v2). Old v1 backup files
  remain restorable. After a restore the app restarts itself to reopen the
  restored database.

## Myket release checklist

- [ ] Signed AAB/APK with production key (fingerprint above).
- [ ] versionCode 2 / versionName 2.0.0 (already set in `app/build.gradle.kts`).
- [ ] What's-new (FA): «نسخه ۲٫۰ سودا منتشر شد؛ داشبورد جدید، دفتر دخل‌وخرج، مدیریت خرید و یادآور، و فایل پشتیبان امن‌تر.»
- [ ] Screenshots: dashboard, cashbook, invoice wizard, product report.
- [ ] Rollout: staged release recommended (first-run migration runs on every
      existing install; staged rollout limits blast radius while monitoring).

## Rollback plan

If a severe migration defect appears after rollout: halt the rollout on
Myket, ship a 2.0.1 hotfix. Because migrations are additive-only and never
rewrite existing rows, a fixed build can safely re-run on a v5 database.
Users who restored a backup keep the pre-restore safety copy in the app
cache (`SowdaBackup` keeps one before swapping files).
