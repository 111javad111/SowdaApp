package com.example.arioonefactor.ui.screans

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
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
    var isScreenReady by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(100)
        isScreenReady = true
    }

    val receiptItems by receiptItemVM.allReceiptItems.collectAsState()

    val buyers by buyerVM.buyers.collectAsState(initial = emptyList())

    var search by remember { mutableStateOf("") }


    val displayedBuyers = remember(buyers, search) {
        buyers.filter { it.buyerName.contains(search, ignoreCase = true) }
    }

    val isProfileCompleted by viewModel.isProfileCompleted.collectAsState(initial = false)
    val context = LocalContext.current

    val activity = context as? MainActivity // دسترسی به اکتیویتی اصلی
    val isLoading = activity?.isBillingLoading ?: false // خواندن وضعیت لودینگ از MainActivity

    var showDialog by remember { mutableStateOf(false) }

    val receiptPackages = listOf(
        PurchasePackage("بسته ۵۰ عددی", "Receipt50", "مناسب برای شروع"),
        PurchasePackage("بسته ۱۵۰ عددی", "Receipt150", "اقتصادی و پرطرفدار"),
        PurchasePackage("بسته ۵۰۰ عددی", "Receipt500", "مناسب فروش های‌ بالا"),
        PurchasePackage("بسته ۱۰۰۰ عددی", "Receipt1000", "حرفه‌ای و نامحدود")
    )

    val cards = listOf(
        HomeCart(Icons.Default.Add, "مشتری", rout = Screens.AddCustomer.rout),
        HomeCart(Icons.Default.Add, "محصول", rout = Screens.AddProduct.rout),
        HomeCart(Icons.Default.Add, "فاکتور", rout = Screens.CreateInvoice.rout),
        HomeCart(Icons.Default.Group, "مشتریان", rout = Screens.CustomerList.rout),
        HomeCart(Icons.Default.Inventory, "محصولات", rout = Screens.ProductList.rout),
        HomeCart(Icons.AutoMirrored.Default.ReceiptLong, "فاکتورها", rout = Screens.Receipts.rout),
        HomeCart(Icons.Default.BarChart, "آمار فروش", rout = Screens.SellChart.rout),
        HomeCart(Icons.Default.Settings, "تنظیمات", rout = Screens.Setting.rout),
        HomeCart(Icons.Default.Assessment, "ریزحساب", rout = Screens.AccountDetails.rout),
        HomeCart(Icons.Default.AccountBalanceWallet, "درآمد و هزینه", rout = Screens.CashBook.rout)
    )

    val prefManager = remember { PreferenceManager(context) }

    val credits by prefManager.creditsFlow.collectAsState(initial = prefManager.getInvoiceCredits())

    // ۱. ساخت نمونه از کلاس دیتواستور و کوروتین اسکوپ برای ذخیره‌سازی
    val guideDataStore = remember { GuideDataStore(context) }
    val coroutineScope = rememberCoroutineScope()

    // ۲. خوندن متغیر به صورت زنده از DataStore
    // مقدار اولیه رو true میذاریم تا زمانی که از حافظه لود بشه
    val showAppGuide by guideDataStore.getGuideState(GuideDataStore.GUIDE_DASHBOARD)
        .collectAsState(initial = true)

    var bottomSheet by remember { mutableStateOf(false) }

    var showGuide by remember { mutableStateOf(false) }

    // 🌟 تمام صفحه رو داخل IntroShowcase می‌پیچیم
    IntroShowcase(
        showIntroShowCase = showAppGuide,
        onShowCaseCompleted = {
            // وقتی تور راهنما تموم شد
            coroutineScope.launch {
                guideDataStore.setGuideShown(GuideDataStore.GUIDE_DASHBOARD)
            }
        }
    ) {
        if (showGuide) {
            AppGuide.topicOf(AppGuide.DASHBOARD)?.let {
                GuideDialog(topic = it, onDismiss = { showGuide = false })
            }
        }
        Scaffold { padding ->

            if (bottomSheet) {
                ModalBottomSheet(
                    onDismissRequest = { bottomSheet = false },
                    dragHandle = {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 15.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "انتخاب مشتری",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    },
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        Modifier.fillMaxSize(),
                    ) {
                        SowdaOutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = {
                                Text(
                                    "جستجوی مشتری...",
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            shape = RoundedCornerShape(16.dp),
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    "Search",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                if (search.isNotEmpty()) { // فقط وقتی متنی هست دکمه ضربدر رو نشون بده
                                    SowdaIconButton(onClick = { search = "" }) {
                                        Icon(
                                            Icons.Default.Clear,
                                            "Clear",
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            ),
                            singleLine = true
                        )

                        Spacer(Modifier.height(15.dp))
                        if (!isScreenReady) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        } else if (displayedBuyers.isEmpty()) {
                            EmptyCustomersState(
                                isFiltered = search.isNotBlank()
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                // 🔥 پدینگ پایین برای اینکه آیتم‌های آخر زیر باتم‌بار و دکمه افزودن نروند!
                                contentPadding = PaddingValues(bottom = 112.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(items = displayedBuyers, key = { it.id }) { buyer ->
                                    CustomerCard(
                                        navController = navController,
                                        route = Screens.AccountDetails.rout,
                                        name = buyer.buyerName,
                                        type = buyer.type,
                                        address = buyer.buyerAddress,
                                        debit = buyer.buyerDebt,
                                        id = buyer.id
                                    )
                                }
                            }
                        }
                    }
                }
            }


            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // ================= 1. محتوای اسکرول دار داشبورد =================
                if (!isScreenReady) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        CircularProgressIndicator(modifier = Modifier.padding(top = 50.dp))
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (showDialog) {
                            PurchaseDialog(receiptPackages, onDismiss = { showDialog = false })
                        }

                        Spacer(Modifier.height(2.dp))

                        ProfileHeaderCard(
                            viewModel = viewModel,
                            credits = credits,
                            modifier = Modifier.introShowCaseTarget(
                                index = 0,
                                style = ShowcaseStyle.Default.copy(
                                    backgroundColor = Color.Black.copy(alpha = 0.85f),
                                    targetCircleColor = Color.White
                                ),
                                content = {
                                    Column {
                                        Text(
                                            "موجودی شما اینجاست!",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            "با کلیک روی آیکون کیف پول می‌تونی حسابت رو شارژ کنی.",
                                            color = Color.LightGray
                                        )
                                    }
                                }
                            )
                        ) {
                            showDialog = !showDialog
                        }

                        DaySalesProfitChart(receiptItems)

                        SectionLabelDash(
                            modifier = Modifier.clickable { showGuide = true }.introShowCaseTarget(
                                index = 1,
                                style = ShowcaseStyle.Default.copy(
                                    backgroundColor = Color.Black.copy(alpha = 0.85f),
                                    targetCircleColor = Color.White
                                ),
                                content = {
                                    Column {
                                        Text(
                                            "راهنما!",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            "با کلیک روی این آیکون در هر صفحه از اپ میتونی راهنمایی از اون صفحه داشته باشی.",
                                            color = Color.LightGray
                                        )
                                    }
                                }
                            )
                        )

                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth < 380.dp || LocalDensity.current.fontScale > 1.1f) 2 else 3
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 112.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = columns
                        ) {
                            cards.forEachIndexed { index, card ->
                                val guide = dashboardMenoGuide.getOrNull(index)

                                Box(
                                    modifier = Modifier.fillMaxWidth(if (columns == 2) .48f else .31f)
                                ) {
                                    ShopInfo(
                                        Modifier.introShowCaseTarget(
                                            index = (guide?.id?.plus(1)) ?: 2,
                                            style = ShowcaseStyle.Default.copy(
                                                backgroundColor = Color.Black.copy(alpha = 0.85f),
                                                targetCircleColor = Color.White
                                            ),
                                            content = {
                                                Column {
                                                    Text(
                                                        guide?.title ?: "",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        guide?.description ?: "",
                                                        color = Color.LightGray
                                                    )
                                                }
                                            }
                                        ),
                                        isProfileCompleted,
                                        context,
                                        card.icon,
                                        card.description,
                                        card.rout,
                                        navController
                                    ) {
                                        bottomSheet = true
                                    }
                                }
                            }
                        }
                        }
                    }
                }

                // ================= 2. نوار پایین (ثابت) =================
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 15.dp)
                ) {
                    Box(
                        modifier = Modifier.introShowCaseTarget(
                            index = 12,
                            content = {
                                Text(
                                    text = "از اینجا می‌تونی بین صفحات مهم جابه‌جا بشی.",
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        )
                    ) {
                        ModernBottomAppBar(
                            navController = navController,
                            isProfileCompleted = isProfileCompleted
                        )
                    }
                }

                if (isLoading) {
                    // این باکس کل صفحه را می‌پوشاند و جلوی کلیک کاربر را می‌گیرد
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.4f)) // پس‌زمینه نیمه‌شفاف
                            .clickable(
                                enabled = true,
                                onClick = {}
                            ), // برای جلوگیری از کلیک روی آیتم‌های زیرین
                        contentAlignment = Alignment.Center
                    ) {
                        SowdaCard(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                GoogleWavyLoading()
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "در حال تایید خرید...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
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
