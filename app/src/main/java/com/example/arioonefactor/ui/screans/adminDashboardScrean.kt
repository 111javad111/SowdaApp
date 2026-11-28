package com.example.arioonefactor.ui.screans

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.*
import com.example.arioonefactor.ui.components.*
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.viewModel.ReceiptViewModel
import androidx.compose.foundation.layout.widthIn
import com.example.arioonefactor.ui.components.sowdaRelief

import androidx.compose.foundation.layout.heightIn

import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaOutlinedTextField
import com.example.arioonefactor.ui.components.SowdaSurface
import com.example.arioonefactor.ui.components.SowdaTextButton

import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.canopas.lib.showcase.IntroShowcase
import com.canopas.lib.showcase.component.ShowcaseStyle
import com.example.arioonefactor.MainActivity
import com.example.arioonefactor.buyManagment.PreferenceManager
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.utils.DaySalesProfitChart
import com.example.arioonefactor.utils.GoogleWavyLoading
import com.example.arioonefactor.utils.GuideDataStore
import com.example.arioonefactor.utils.HomeCart
import com.example.arioonefactor.utils.ModernBottomAppBar
import com.example.arioonefactor.utils.PurchasePackage
import com.example.arioonefactor.utils.dashboardMenoGuide
import com.example.arioonefactor.utils.guide.AppGuide
import com.example.arioonefactor.utils.guide.GuideDialog
import com.example.arioonefactor.viewModel.BuyerViewModel
import com.example.arioonefactor.viewModel.ReceiptItemViewModel
import com.example.arioonefactor.viewModel.SellerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboard(
    navController: NavHostController,
    viewModel: SellerViewModel = hiltViewModel(),
    receiptItemVM: ReceiptItemViewModel = hiltViewModel(),
    buyerVM: BuyerViewModel = hiltViewModel(),
) {
    val seller by viewModel.seller.collectAsState()
    val items by receiptItemVM.allReceiptItems.collectAsState()
    val buyers by buyerVM.buyers.collectAsState(initial = emptyList())
    val receiptsVM: ReceiptViewModel = hiltViewModel()
    val receipts by receiptsVM.receipts.collectAsState()
    val context = LocalContext.current
    val prefs = remember { PreferenceManager(context) }
    val credits by prefs.creditsFlow.collectAsState(initial = prefs.getInvoiceCredits())
    var showPurchase by remember { mutableStateOf(false) }
    var ledger by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    val today = shamsiToday()
    val todayItems = remember(items, today) { items.filter { normalizeShamsi(it.date).take(10) == today } }
    val sales = remember(todayItems) { todayItems.sumOf { if (it.returned) -it.totalPrice else it.totalPrice } }
    val profit = remember(todayItems) { todayItems.sumOf { it.profit } }
    val packages = listOf(50, 150, 500, 1000).map { PurchasePackage("بسته $it عددی", "Receipt$it", "$it فاکتور جدید") }
    fun open(route: String) {
        if (seller == null && route != Screens.Setting.rout && route != Screens.Guide.rout) {
            Toast.makeText(context, "ابتدا اطلاعات کسب‌وکار را تکمیل کنید", Toast.LENGTH_SHORT).show()
            navController.navigate(Screens.Setting.rout)
        } else navController.navigate(route)
    }
    Scaffold(bottomBar = { Box(Modifier.padding(horizontal = 16.dp)) { ModernBottomAppBar(navController, seller != null) } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StitchIcon(Icons.Default.Inventory)
                Column(Modifier.weight(1f)) {
                    Text(seller?.businessName ?: "به سودا خوش آمدید", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(seller?.sellerName ?: "کسب‌وکار خود را معرفی کنید", style = MaterialTheme.typography.bodySmall)
                }
                SowdaIconButton({ open(Screens.Guide.rout) }) { Icon(Icons.AutoMirrored.Filled.HelpOutline, "راهنمای سودا") }
            } }
            item { SowdaCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("اعتبار صدور: $credits فاکتور", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("بدون انقضای زمانی • پایگاه داده محلی", style = MaterialTheme.typography.bodySmall)
                    }
                    SowdaOutlinedButton({ showPurchase = true }) { Text("شارژ") }
                }
            } }
            item { SowdaButton({ open(Screens.CreateInvoice.rout) }, Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, null); Spacer(Modifier.width(10.dp))
                Column { Text("صدور فاکتور جدید", fontWeight = FontWeight.Bold); Text("ثبت فروش، نسیه و مرجوعی", style = MaterialTheme.typography.bodySmall) }
            } }
            item { SowdaOutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(),
                placeholder = { Text("جستجوی سریع مشتری یا شماره تماس…") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true) }
            if (search.isNotBlank()) {
                items(buyers.filter { it.buyerName.contains(search, true) || it.buyerPhone.contains(search) }.take(8), key = { "buyer-${it.id}" }) { b ->
                    CustomerCard(navController, b.buyerName, b.type, b.buyerAddress, b.buyerDebt, b.id, phone = b.buyerPhone)
                }
            }
            item { StitchSection("عملکرد امروز", today) {
                StitchMetric("فروش خالص کالا پس از مرجوعی", "${sales.toString().toPriceFormat()} تومان", Modifier.fillMaxWidth())
                StitchMetric("سود اقلام", "${profit.toString().toPriceFormat()} تومان", Modifier.fillMaxWidth())
            } }
            item { DaySalesProfitChart(items) }
            item { StitchSectionTitle("دسترسی سریع", "دفتر کار روزانه شما") }
            item {
                val shortcuts = listOf(
                    Triple(Icons.Default.Group, "مشتریان", Screens.CustomerList.rout),
                    Triple(Icons.Default.Inventory, "کالا و خدمات", Screens.ProductList.rout),
                    Triple(Icons.AutoMirrored.Filled.ReceiptLong, "سوابق فاکتورها", Screens.Receipts.rout),
                    Triple(Icons.Default.BarChart, "تحلیل فروش و سود", Screens.SellChart.rout),
                    Triple(Icons.Default.AccountBalanceWallet, "دخل و خرج", Screens.CashBook.rout),
                    Triple(Icons.Default.Assessment, "صورت‌حساب مشتری", Screens.AccountDetails.rout)
                )
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    shortcuts.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            pair.forEach { (icon, title, route) ->
                                SowdaCard(Modifier.weight(1f), onClick = { if (route == Screens.AccountDetails.rout) ledger = true else open(route) }) {
                                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        StitchIcon(icon); Text(title, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (receipts.isNotEmpty()) item {
                val last = receipts.maxBy { it.createdAt }
                StitchSection("آخرین فاکتور ثبت‌شده") {
                    Text(last.buyerName, fontWeight = FontWeight.Bold)
                    Text(last.date, style = MaterialTheme.typography.bodySmall)
                    SowdaTextButton({ navController.navigate("${Screens.ReceiptPreview.rout}/${last.id}") }) { Text("مشاهده فاکتور") }
                }
            }
            item { StitchWell(Modifier.fillMaxWidth()) {
                Text("داده‌های شما، روی دستگاه شما", fontWeight = FontWeight.Bold)
                Text("برای نگهداری امن اطلاعات، نسخهٔ پشتیبان تهیه کنید.", style = MaterialTheme.typography.bodySmall)
                SowdaTextButton({ open(Screens.Setting.rout) }) { Text("پشتیبان‌گیری و تنظیمات") }
            } }
        }
        if (showPurchase) PurchaseDialog(packages) { showPurchase = false }
        if (ledger) ModalBottomSheet(onDismissRequest = { ledger = false }, containerColor = MaterialTheme.colorScheme.background) {
            LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item { StitchSectionTitle("انتخاب مشتری", "مشاهده گزارش معین و مانده حساب") }
                items(buyers, key = { it.id }) { b ->
                    CustomerCard(navController, b.buyerName, b.type, b.buyerAddress, b.buyerDebt, b.id,
                        route = Screens.AccountDetails.rout, phone = b.buyerPhone)
                }
            }
        }
        if ((context as? MainActivity)?.isBillingLoading == true) {
            Dialog(onDismissRequest = {}) { StitchSection("در حال اتصال به فروشگاه…") { CircularProgressIndicator() } }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  برچسب سکشن
 * ══════════════════════════════════════════════════════════════ */

@Composable
private fun SectionLabelDash(
    modifier: Modifier
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "دسترسی سریع",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            modifier = Modifier
                .padding(start = 6.dp, top = 4.dp)
        )
        Icon(
            Icons.AutoMirrored.Filled.HelpOutline,
            "راهنما",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.then(modifier)
        )
    }
}

/* ══════════════════════════════════════════════════════════════
 *  کارت دسترسی سریع
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun ShopInfo(
    modifier: Modifier,
    isProfile: Boolean,
    context: Context,
    icon: ImageVector,
    des: String,
    rout: String,
    navHostController: NavHostController,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.then(modifier),
        contentAlignment = Alignment.Center
    ) {
        SowdaCard(
            onClick = {
                if (rout == "accountDetails") {
                    onClick()
                } else {
                    if (isProfile) navHostController.navigate(rout)
                    else {
                        Toast.makeText(
                            context,
                            "لطفاً ابتدا پروفایل خود را تکمیل کنید",
                            Toast.LENGTH_SHORT
                        ).show()
                        navHostController.navigate(Screens.Setting.rout)
                    }
                }
            },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.elevatedCardElevation(2.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .sowdaRelief(RoundedCornerShape(14.dp), inset = true)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        rout,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    des,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3
                )
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  کارت نمایه و شارژ
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun ProfileHeaderCard(
    viewModel: SellerViewModel,
    credits: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val seller by viewModel.seller.collectAsState()

    SowdaCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // اطلاعات فروشنده
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = "سلام ${seller?.sellerName?.substringBefore(" ") ?: "همکار گرامی"} 👋",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = seller?.businessName ?: "بدون نام تجاری",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // خط جداکننده
            Box(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .width(1.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.9f))
            )

            // شارژ حساب
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "شارژ حساب",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "$credits فاکتور",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (credits < 3) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .background(
                                if (credits < 3)
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .then(modifier),
                    contentAlignment = Alignment.Center
                ) {
                    SowdaIconButton(
                        { onClick() }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = "Wallet",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  دیالوگ خرید اعتبار
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun PurchaseDialog(
    receiptPackages: List<PurchasePackage>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SowdaCard(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // هدر دیالوگ
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "افزایش اعتبار فاکتور",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "با خرید اعتبار، فاکتورهای بیشتری صادر کنید",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // لیست بسته‌ها
                receiptPackages.forEachIndexed { index, pack ->
                    val isPopular = index == 2 // فرض می‌کنیم بسته سوم پرطرفدار است

                    SowdaSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                (context as? MainActivity)?.buyProduct(pack.sku)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isPopular)
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        else Color.Transparent,
                        border = BorderStroke(
                            width = if (isPopular) 1.5.dp else 1.dp,
                            color = if (isPopular)
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Inventory,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = pack.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = pack.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(
                                            alpha = 0.55f
                                        )
                                    )
                                }
                            }

                            // تگ پیشنهادی
                            if (isPopular) {
                                Text(
                                    text = "پیشنهادی",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            Icon(
                                Icons.Default.Add,
                                "Add",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // دکمه انصراف
                SowdaTextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    Text(
                        "فعلاً نه، ممنون",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
