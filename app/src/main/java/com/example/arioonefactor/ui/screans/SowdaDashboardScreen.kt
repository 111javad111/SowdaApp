package com.example.arioonefactor.ui.screans

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PriceCheck
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.example.arioonefactor.buyManagment.PreferenceManager
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.repository.LedgerRepository
import com.example.arioonefactor.ui.components.sowda.SowdaBottomDock
import com.example.arioonefactor.ui.components.sowda.SowdaCard
import com.example.arioonefactor.ui.components.sowda.SowdaDividerGroove
import com.example.arioonefactor.ui.components.sowda.SowdaMoneyText
import com.example.arioonefactor.ui.components.sowda.SowdaSectionHeader
import com.example.arioonefactor.ui.components.sowda.SowdaStatusBadge
import com.example.arioonefactor.ui.components.sowda.toFaDigits
import com.example.arioonefactor.ui.components.sowda.toFaPrice
import com.example.arioonefactor.ui.theme.sowda.LocalSowdaSurfaces
import com.example.arioonefactor.ui.theme.sowda.SowdaShapes
import com.example.arioonefactor.ui.theme.sowda.neuPressed
import com.example.arioonefactor.ui.theme.sowda.neuRaised
import com.example.arioonefactor.ui.theme.sowda.sowdaPrimaryBrush
import com.example.arioonefactor.viewModel.DashboardViewModel
import com.example.arioonefactor.viewModel.SellerViewModel

private fun faClock(millis: Long): String {
    val shifted = millis + LedgerRepository.TEHRAN_OFFSET_MILLIS
    val totalMinutes = (shifted / 60_000L).toInt()
    val h = ((totalMinutes / 60) % 24 + 24) % 24
    val m = ((totalMinutes % 60) + 60) % 60
    return "%02d:%02d".format(h, m).toFaDigits()
}

/**
 * Sowda 2.0 home — Stitch `sowda_dashboard_1` layout with the greeting/credit
 * header of `sowda_dashboard_2` merged in. All figures are live SQL aggregates
 * (DashboardViewModel); nothing here is demo data.
 */
@Composable
fun SowdaDashboardScreen(
    navController: NavHostController,
    viewModel: DashboardViewModel = hiltViewModel(),
    sellerViewModel: SellerViewModel = hiltViewModel()
) {
    val surfaces = LocalSowdaSurfaces.current
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val seller by sellerViewModel.seller.collectAsState()
    val profileCompleted by sellerViewModel.isProfileCompleted.collectAsState(initial = false)
    val credits = remember { PreferenceManager(context).getInvoiceCredits() }

    val today = JalaliCalendar.fromEpochMillis(
        System.currentTimeMillis(), LedgerRepository.TEHRAN_OFFSET_MILLIS
    )

    Scaffold(
        containerColor = surfaces.canvas,
        bottomBar = { SowdaBottomDock(navController, isProfileCompleted = profileCompleted) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Header: shop identity + credit pill + avatar ────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(sowdaPrimaryBrush(surfaces), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        seller?.businessName?.ifBlank { "فروشگاه" } ?: "بدون نام تجاری",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = surfaces.textPrimary
                    )
                    Text(
                        seller?.sellerName?.ifBlank { "خانه" } ?: "خانه",
                        style = MaterialTheme.typography.bodySmall,
                        color = surfaces.textHelper
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(SowdaShapes.Pill)
                        .neuPressed(surfaces, SowdaShapes.Pill)
                        .clickable { navController.navigate(Screens.Setting.rout) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "اعتبار: ${credits.toString().toFaDigits()} فاکتور",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(SowdaShapes.Pill)
                        .background(MaterialTheme.colorScheme.primaryContainer, SowdaShapes.Pill)
                        .clickable { navController.navigate(Screens.Login.rout) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Person, contentDescription = "پروفایل", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }

            if (seller == null) {
                SowdaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("اطلاعات فروشگاه تکمیل نشده است", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                            Text("برای درج مشخصات شما روی فاکتورها، پروفایل کسب‌وکار را تکمیل کنید.", style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "تکمیل پروفایل",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { navController.navigate(Screens.Login.rout) }
                        )
                    }
                }
            }

            // ── Active register strip ────────────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(SowdaShapes.Pill)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text("صندوق فعال فروشگاه", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                    }
                    Text(
                        "${JalaliCalendar.weekdayNameFa(today)}، ${JalaliCalendar.formatLong(today)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = surfaces.textHelper
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(SowdaShapes.Card)
                        .neuPressed(surfaces, SowdaShapes.Card)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text("دخل نقدی امروز", style = MaterialTheme.typography.labelSmall, color = surfaces.textHelper)
                            SowdaMoneyText(state.todayCollected, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // ── Quick actions ────────────────────────────────────────────
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Primary: new invoice
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SowdaShapes.Card)
                        .background(sowdaPrimaryBrush(surfaces), SowdaShapes.Card)
                        .clickable { navController.navigate(Screens.CreateInvoice.rout) }
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.size(36.dp).clip(SowdaShapes.Pill).background(Color.White.copy(alpha = 0.22f), SowdaShapes.Pill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.AddShoppingCart, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("فاکتور جدید", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                }
                QuickAction(
                    icon = Icons.Filled.AccountBalanceWallet,
                    label = "دریافت / پرداخت",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    onClick = { navController.navigate("${Screens.CashbookEntry.rout}/INCOME") }
                )
                QuickAction(
                    icon = Icons.Filled.MenuBook,
                    label = "دفتر دخل و خرج",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { navController.navigate(Screens.Cashbook.rout) }
                )
            }

            // ── Today's financial slab ───────────────────────────────────
            SowdaCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.QueryStats, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("تراز مالی امروز", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = surfaces.textPrimary, modifier = Modifier.weight(1f))
                    Box(
                        Modifier.clip(SowdaShapes.Pill).neuPressed(surfaces, SowdaShapes.Pill).padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text("به‌روزرسانی: لحظه‌ای", style = MaterialTheme.typography.labelSmall, color = surfaces.textHelper)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SowdaShapes.Card)
                        .neuPressed(surfaces, SowdaShapes.Card)
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("مجموع فروش امروز", style = MaterialTheme.typography.labelMedium, color = surfaces.textHelper)
                            SowdaMoneyText(state.todaySales, big = true)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Box(
                                Modifier.clip(RoundedCornerShape(10.dp)).neuRaised(surfaces, RoundedCornerShape(10.dp), elevation = 3f).padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "${state.todayInvoiceCount.toString().toFaDigits()} فاکتور",
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "سود امروز: ${state.todayProfit.toFaPrice()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier.weight(1f).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card)
                            .clickable { navController.navigate(Screens.Receipts.rout) }.padding(14.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.PriceCheck, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("وصولی نقدی و بانکی", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                            Spacer(Modifier.height(6.dp))
                            SowdaMoneyText(state.todayCollected)
                            Text(
                                if (state.todayReturns > 0) "مرجوعی امروز: ${state.todayReturns.toFaPrice()}" else "از ${state.todayInvoiceCount.toString().toFaDigits()} فاکتور امروز",
                                style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1f).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card)
                            .clickable { navController.navigate(Screens.CustomerList.rout) }.padding(14.dp)
                    ) {
                        Column {
                            Text(
                                "مطالبات جاری نسیه",
                                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(Modifier.height(6.dp))
                            SowdaMoneyText(state.outstandingToday, color = MaterialTheme.colorScheme.tertiary)
                            Text(
                                "${state.debtorCount.toString().toFaDigits()} بدهکار در نوبت پیگیری",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            // ── Latest invoices ──────────────────────────────────────────
            SowdaSectionHeader(
                title = "آخرین فاکتورهای امروز",
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                actionText = "مشاهده همه",
                onAction = { navController.navigate(Screens.Receipts.rout) }
            )
            SowdaCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp)) {
                if (state.latestReceipts.isEmpty()) {
                    Text(
                        "هنوز فاکتوری ثبت نشده است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = surfaces.textHelper,
                        modifier = Modifier.padding(14.dp)
                    )
                } else {
                    state.latestReceipts.forEachIndexed { index, receipt ->
                        InvoiceRow(receipt) {
                            navController.navigate("${Screens.ReceiptPreview.rout}/${receipt.id}")
                        }
                        if (index < state.latestReceipts.lastIndex) {
                            SowdaDividerGroove(modifier = Modifier.padding(horizontal = 10.dp))
                        }
                    }
                }
            }

            // ── Analytics entry (existing feature, kept reachable) ───────
            SowdaCard(
                modifier = Modifier.fillMaxWidth().clickable { navController.navigate(Screens.SellChart.rout) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("آمار فروش و گزارش کالا", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                        Text("نمودارهای روزانه، ماهانه و گزارش سود هر کالا", style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                    }
                }
            }

            // ── Purchases / reminders / product report ───────────────────
            SowdaCard(
                modifier = Modifier.fillMaxWidth().clickable { navController.navigate(Screens.Purchases.rout) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("خریدهای فروشگاه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                        Text("خرید از تأمین‌کنندگان و پرداخت‌های باقی‌مانده", style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                    }
                }
            }

            SowdaCard(
                modifier = Modifier.fillMaxWidth().clickable { navController.navigate(Screens.Reminders.rout) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("یادآورها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                        Text("یادآوری خرید و کارهای روزانه با اعلان صبحگاهی", style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                    }
                }
            }

            SowdaCard(
                modifier = Modifier.fillMaxWidth().clickable { navController.navigate(Screens.ProductReport.rout) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("گزارش فروش کالا", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                        Text("فروش و سود هر کالا به‌همراه خروجی PDF", style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                    }
                }
            }

            // ── Backup + credits widgets ─────────────────────────────────
            SowdaCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("نسخه آفلاین امن", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                            Spacer(Modifier.width(7.dp))
                            Box(Modifier.size(8.dp).clip(SowdaShapes.Pill).background(MaterialTheme.colorScheme.secondary))
                        }
                        Text("رمزنگاری AES-256 · فایل پشتیبان آفلاین", style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                    }
                    Box(
                        Modifier.clip(SowdaShapes.Card).neuRaised(surfaces, SowdaShapes.Card, elevation = 4f)
                            .clickable { navController.navigate(Screens.Setting.rout) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text("پشتیبان‌گیری", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            SowdaCard(
                modifier = Modifier.fillMaxWidth().clickable { navController.navigate(Screens.Setting.rout) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Token, contentDescription = null, tint = surfaces.textHelper, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("اعتبار صدور فاکتور بازار", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                        Text("بدون نیاز به شارژ ماهیانه اینترنتی", style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(credits.toString().toFaDigits(), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(4.dp))
                        Text("فاکتور آزاد", style = MaterialTheme.typography.labelMedium, color = surfaces.textHelper)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun QuickAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val surfaces = LocalSowdaSurfaces.current
    Column(
        modifier = modifier
            .clip(SowdaShapes.Card)
            .neuRaised(surfaces, SowdaShapes.Card)
            .clickable { onClick() }
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(36.dp).clip(SowdaShapes.Pill).neuPressed(surfaces, SowdaShapes.Pill),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = surfaces.textPrimary)
    }
}

@Composable
private fun InvoiceRow(receipt: Receipt, onClick: () -> Unit) {
    val surfaces = LocalSowdaSurfaces.current
    val remaining = receipt.finalAmount - receipt.paymentAmount
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SowdaShapes.Card)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card),
            contentAlignment = Alignment.Center
        ) {
            if (remaining <= 0L) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
            } else {
                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    receipt.buyerName.ifBlank { "—" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = surfaces.textPrimary
                )
                Spacer(Modifier.width(8.dp))
                SowdaStatusBadge(remaining)
            }
            Text(
                "${receipt.recNum} · ساعت ${faClock(receipt.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = surfaces.textHelper
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            SowdaMoneyText(receipt.finalAmount)
            Text(
                if (remaining > 0L) "مانده: ${remaining.toFaPrice()}"
                else receipt.paymentMethod.ifBlank { "تسویه‌شده" },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (remaining > 0L) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
            )
        }
    }
}
