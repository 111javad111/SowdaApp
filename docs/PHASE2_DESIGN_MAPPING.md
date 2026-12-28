# SOWDA — Phase 2: Stitch → Application Design Mapping

Source of truth: `stitch_sowda_neumorphic_accounting_app.zip`
(36 HTML screens + `sculpted_ledger/DESIGN.md`, "Sculpted Ledger").
Every screen below was inspected (HTML source + `screen.png` name/content).
Existing-app counterparts were verified in code (see `PHASE1_AUDIT.md`).

## 1. Design tokens extracted from DESIGN.md (single source of truth)

### Colours

| Token | Value | Token | Value |
|---|---|---|---|
| Canvas (light slab) | `#E6ECF5` | Dark canvas | `#0F141C` |
| Dark card base | `#1A212C` | Primary (Sowda Blue) | `#1976D2` (gradient → `#1565C0`) |
| `primary` (M3) | `#005DAC` | `on-primary` | `#FFFFFF` |
| `primary-container` | `#1976D2` | `secondary` | `#006B5F` (doc accent `#00897B`) |
| `secondary-container` | `#8DF5E4` | `tertiary` | `#B7181F` (doc accent `#D32F2F`) |
| `error` / `error-container` | `#BA1A1A` / `#FFDAD6` | `on-surface` | `#001F2A` |
| `surface` | `#F4FAFF` | `surface-variant` | `#C9E7F7` |
| `outline` | `#717783` | Text on canvas | `#1A2533` (11.2:1) |
| Helper text | `#475E6C` (>4.8:1) | Slate neutral | `#607D8B` |

Full M3 token set (`surface-container*`, `*-fixed*`, inverse…) is reproduced
verbatim in `ui/theme/sowda/SowdaColors.kt` from the DESIGN.md frontmatter.

### Typography (Vazirmatn — already bundled in `res/font/`)

display-lg 32/800 · display-lg-mobile 26/800 · headline-lg 22/700 ·
headline-md 18/700 · headline-sm 16/600 · body-lg 15/500 · body-md 13/400 ·
body-sm 11/400 · label-lg 13/600 · label-md 11/600 · label-sm 10/500.
Persian digits mandatory; `تومان` unit at ~0.85em lighter weight next to values.

### Spacing, radii, elevation

- Spacing: xs 4 · sm 8 · md 12 · lg 20 · xl 28 · margin 16 (12 ≤360dp)
- Radii: fields 8 · cards 16 · structural/bottom-dock 24 · pill full
- **Raised (extruded)**: shadow `-6,-6,14 rgba(255,255,255,.85)` +
  `6,6,14 rgba(184,196,217,.65)` on `#E6ECF5` (light from top-right, RTL paradigm)
- **Pressed (inset well)**: `inset -4,-4,8 rgba(255,255,255,.85)` +
  `inset 4,4,8 rgba(184,196,217,.65)`
- Dark equivalents: highlight `rgba(255,255,255,.05–.08)`, shadow `rgba(0,0,0,.70–.85)`
- **No solid borders.** Separation = carved grooves (1px white-top/slate-bottom shadow pair)
- Primary button: `#1976D2→#1565C0` gradient, blue ambient shadow
  `rgba(21,101,192,.4)` lower-left + white rim upper-right; press → inset

## 2. Navigation structure (from dashboard_1/2, invoices, settings)

Bottom dock — 5 destinations, RTL order (right→left):
**محصولات · مشتریان · خانه (centre, active = inset well) · فاکتورها · تنظیمات**
Icons (Material Symbols): inventory_2 · group · store · receipt_long · settings.
Cashbook/analytics/help are reached from dashboard quick actions & settings
(existing app has no bottom bar route for them either — mapped as secondary).

Invoice creation is a **3-step wizard**:
1. انتخاب مشتری (customer grid, search, barcode/qr, balance shown)
2. اقلام و خدمات (sale items; returns mode toggle subtracts from current invoice)
3. تسویه و صدور (sums, previous debt, discount/tax/wage, paid amount, method,
   due date, signature → ثبت قطعی)

## 3. Screen-by-screen mapping (36 screens)

Status key: **RESKIN** = existing working screen re-skinned · **NEW** = new
functionality · **EXTRACT** = existing dialog/logic becomes its own screen ·
**MERGE** = two Stitch variants of one screen.

| # | Stitch folder | Screen purpose (verified from HTML) | Existing counterpart | Route / implementation |
|---|---|---|---|---|
| 1 | `sowda_launch_screen` | Splash: neu emblem, سودا, tagline, offline badge, version pill | `SplashScreen.kt` ✅ | **RESKIN** splash + route gate (seller==null → setup) |
| 2 | `sowda_onboarding_overlay` | Dashboard + coach-mark overlay (tour) | Guide showcase (`introshowcaseview`) ✅ | **RESKIN** `GuideScreen`/showcase on dashboard |
| 3 | `sowda_business_setup` | First-run wizard 2 steps: business intro → invoice settings | `Login.kt` 7-question seller wizard (unreachable today) | **RESKIN** Login as setup, wired as first-run gate with skip |
| 4 | `sowda_business_profile` | Edit shop name/manager/logo/address/IBAN in invoice header | Settings "ویرایش نمایه" dialog ✅ | **EXTRACT** → `BusinessProfileScreen` (Seller VM) |
| 5 | `sowda_dashboard_1` | Home: active register, cash amount, 3 quick actions, today's balance slab, latest invoices, backup card, credit quota | `adminDashboardScrean.kt` ✅ maps ~1:1 | **RESKIN** dashboard (primary variant) |
| 6 | `sowda_dashboard_2` | Alternate home: greeting header, credit card, big actions, today summary | Same dashboard | **MERGE** into dashboard_1 layout (greeting header adopted) |
| 7 | `_2` | Wizard step 1: active-customer grid (search, QR scan, +new, selected balance) | `creatInvoice.kt` step 1 ✅ | **RESKIN** wizard step 1 |
| 8 | `_4` | Wizard step 2: items grid (all/selected tabs, search, barcode) | `creatInvoice.kt` step 2 ✅ | **RESKIN** wizard step 2 |
| 9 | `_5` | Wizard step 2 returns mode ("برگشت از فروش ـ کسر از سرجمع") | Returns section ✅ | **RESKIN** returns toggle |
| 10 | `_6` | Wizard step 2 variant (selected-items focus) | Same step 2 | **MERGE** into step 2 |
| 11 | `sowda_invoice_checkout` | Wizard step 3: prev debt, discount/tax/wage, paid, method, due date | `BottomSummaryBar` ✅ (no due date) | **RESKIN** + due-date picker (new field) |
| 12 | `sowda_invoice_signature` | Signature pad step with invoice summary | Signature dialog ✅ | **EXTRACT** signature step (same `SignaturePad`) |
| 13 | `sowda_invoices` | List + filter chips (همه/تسویه‌نشده/تسویه کامل/دارای مرجوعی) + month summary + FAB | `Receipts.kt` ✅ | **RESKIN** + filters & summary header |
| 14 | `sowda_invoice_preview` | Preview: thermal 80mm / A5 choices, printer status, share | `ReceiptPreview.kt` ✅ thermal+share | **RESKIN** + PDF/A5 print options |
| 15 | `sowda_invoice_document` | Printable A5 invoice document layout | `ThermalReceipt.kt` (thermal only) | **NEW** PDF document renderer matching layout |
| 16 | `sowda_invoice_credits` | Buy credit packs (Myket prices), balance, "1 credit per invoice" | Purchase dialog + Settings packs ✅ | **EXTRACT** → `InvoiceCreditsScreen` |
| 17 | `sowda_customers` | Ledger overview (total due/credit), filter chips, search | `customerList.kt` ✅ | **RESKIN** + summary + chips |
| 18 | `sowda_add_customer` | Add: title/gender, contact picker import, identity fields (2 steps) | `addCustomer.kt` ✅ (+no contact import) | **RESKIN** + contacts picker (`ACTION_PICK`) |
| 19 | `sowda_edit_customer` | Edit customer | `updateCustomer.kt` ✅ | **RESKIN** |
| 20 | `sowda_customer_detail` | Profile: balance, call/SMS/WhatsApp, edit/delete, payment action | `customerDetails.kt` ✅ | **RESKIN** + tel/sms/wa intents |
| 21 | `sowda_account_statement` | Statement: period filters, share image, thermal print | `CustomerAccountDetails.kt` ✅ | **RESKIN** + share-image action |
| 22 | `sowda_products` | Catalogue: category chips w/ counts, unit, active list | `productListScrean.kt` ✅ | **RESKIN** + category chips |
| 23 | `sowda_add_product` | Add: photo, name, unit (kg/pack/…), buy/sell, barcode scan | `addProduct.kt` ✅ | **RESKIN** |
| 24 | `sowda_edit_product` | Edit product | `updateProduct.kt` ✅ | **RESKIN** |
| 25 | `_1` | Product details: confidential buy price & margin (only owner sees) | `productDetailsScrean.kt` ✅ | **RESKIN** confidential-margin treatment |
| 26 | `sowda_sales_analytics` | Analytics: daily/weekly/monthly/yearly, Jalali month, sales-only totals | `sellChart.kt` + charts ✅ (buggy month filter) | **RESKIN→REWRITE data**: new SQL aggregates; old charts replaced by Sowda canvas charts |
| 27 | `_3` | Product sales report: per-item sales/returns/profit, PDF export, presets | None as a report table | **NEW** `ProductReportScreen` (+PDF) |
| 28 | `sowda_cashbook` | Independent cash ledger: period filters, net balance, entries list | ❌ absent | **NEW** table + screens + VM |
| 29 | `sowda_cashbook_entry` | Add/edit cash entry: income/expense, category chips, Jalali date | ❌ absent | **NEW** |
| 30 | `sowda_record_purchase` | Purchase record: title, supplier (optional), Jalali date, linked customer/order | ❌ absent | **NEW** (creates linked cashbook expense) |
| 31 | `sowda_purchase_reminder` | Buy reminder: linked customer, checklist items, due date | ❌ absent (motivation worker exists) | **NEW** + WorkManager reminder |
| 32 | `sowda_settings` | Settings hub: profile header, appearance, invoice fields, display, backup… | `setting.kt` ✅ | **RESKIN** + entries to new screens |
| 33 | `sowda_help_center` | Help: search docs, 11 topics, interactive tour CTA | `GuideScreen` + FAQ ✅ | **RESKIN** searchable help list + tour |
| 34 | `sowda_database_backup` | Backup: AES-256-GCM, contents list, exclusions, password | `backupLocal.kt` (ECB flaw) ✅ flow | **REWRITE** Backup V2 (Phase 3) + screen |
| 35 | `sowda_database_restore` | Restore: full-replace warning, validate file, password, backup-first advice | Settings restore ✅ flow | **REWRITE** restore V2 + screen |
| 36 | `sowda_date_picker` | Jalali due-date picker sheet over wizard | `selectCalendar.kt` ✅ | **RESKIN** as `SowdaDatePickerSheet` |

`sculpted_ledger/` contains only `DESIGN.md` (no screen) — it is the token
source above, not a 37th screen.

### Mapping summary

- RESKIN (existing functionality preserved): 22 screens
- NEW functionality: cashbook ×2, record purchase, purchase reminder,
  product report, invoice document (PDF): 6 screens
- EXTRACT/MERGE variants: profile, credits, signature step, dashboard_2,
  step-2 variant: 5 decisions folded into parents
- REWRITE engine under existing UX: backup/restore, analytics data

## 4. Component inventory to build in Compose (`ui/components/sowda`)

SowdaTopBar · SowdaBottomDock · SowdaCard (raised slab) · SowdaButtonPrimary
(blue gradient) · SowdaButtonNeu · SowdaTextField (inset well) · SowdaChip ·
SowdaStatusBadge (بدهکار/تسویه‌شده/بستانکار) · SowdaMoneyText ·
SowdaAvatar · SowdaSectionTitle · SowdaDividerGroove · SowdaEmptyState ·
SowdaStepIndicator · SowdaSearchBar (inset) · SowdaBottomSheet (date picker,
filters) · SowdaConfirmDialog.
Neumorphic modifiers (`Modifier.neuRaised()`, `.neuPressed()`, `.neuInset()`)
implement DESIGN.md shadow pairs in Compose (dual `shadow` layers + inset via
border/highlight drawing — Compose has no inset shadow API, so inset wells are
drawn with layered background + inner border strokes approximating the CSS).
