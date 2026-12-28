package com.example.arioonefactor.ui.screans

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.domain.model.InvoiceLineInput
import com.example.arioonefactor.domain.model.PaymentMethod
import com.example.arioonefactor.domain.model.PercentAndFlat
import com.example.arioonefactor.domain.model.fromUserText
import com.example.arioonefactor.domain.money.AccountingEngine
import com.example.arioonefactor.repository.InvoiceRepository
import com.example.arioonefactor.repository.LedgerRepository
import com.example.arioonefactor.ui.components.sowda.SowdaDatePickerSheet
import com.example.arioonefactor.ui.components.sowda.SowdaStepIndicator
import java.math.BigDecimal
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.example.arioonefactor.R
import com.example.arioonefactor.buyManagment.PreferenceManager
import com.example.arioonefactor.data.local.db.entities.Buyer
import com.example.arioonefactor.data.local.db.entities.Product
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.data.local.db.entities.Seller
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.utils.PriceVisualTransformation
import com.example.arioonefactor.utils.PurchasePackage
import com.example.arioonefactor.utils.SignaturePad
import com.example.arioonefactor.utils.convertPathToByteArray
import com.example.arioonefactor.utils.repeatableClick
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.viewModel.BuyerViewModel
import com.example.arioonefactor.viewModel.InvoiceViewModel
import com.example.arioonefactor.viewModel.ProductViewModel
import com.example.arioonefactor.viewModel.ReceiptItemViewModel
import com.example.arioonefactor.viewModel.ReceiptViewModel
import com.example.arioonefactor.viewModel.SellerViewModel
import com.example.arioonefactor.viewModel.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale


private const val STEP_BUYER = "buyer"
private const val STEP_PRODUCT = "product"
private const val STEP_RETURNED = "returned"
private const val STEP_INVOICE = "invoice"

private val ReturnAccent = Color(0xFFEF6C00)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceScreen(
    navController: NavHostController,
    buyerViewModel: BuyerViewModel = hiltViewModel(),
    productViewModel: ProductViewModel = hiltViewModel(),
    receiptViewModel: ReceiptViewModel = hiltViewModel(),
    receiptItemViewModel: ReceiptItemViewModel = hiltViewModel(),
    invoiceViewModel: InvoiceViewModel = hiltViewModel(),
    sellerViewModel: SellerViewModel = hiltViewModel(),
    settingVM: SettingsViewModel = hiltViewModel(),
    onBake: () -> Unit = { navController.popBackStack() }
) {
    val context = LocalContext.current
    var step by remember { mutableStateOf(STEP_BUYER) }

    val seller by sellerViewModel.seller.collectAsState()
    val buyers by buyerViewModel.buyers.collectAsState()
    val products by productViewModel.products.collectAsState()

    // فروش
    val selectProducts = invoiceViewModel.selectedProducts
    val ids = invoiceViewModel.selectedIds
    val quantities = invoiceViewModel.quantities

    // مرجوعی
    val returnedProducts = invoiceViewModel.selectedReturnedProducts
    val returnedIds = invoiceViewModel.selectedReturnedIds
    val returnedQuantities = invoiceViewModel.returnedQuantities

    var buyer by remember { mutableStateOf<Buyer?>(null) }

    val receiptItem = remember { mutableStateListOf<ReceiptItem>() }
    val returnedItem = remember { mutableStateListOf<ReceiptItem>() }

    val appBarTitle = when (step) {
        STEP_BUYER -> "انتخاب مشتری"
        STEP_PRODUCT -> "انتخاب محصولات"
        STEP_RETURNED -> "انتخاب مرجوعی"
        else -> "صدور فاکتور جدید"
    }

    val discountEnabled by settingVM.discountEnabled.collectAsState()
    val taxEnabled by settingVM.taxEnabled.collectAsState()
    val wageEnabled by settingVM.wageEnabled.collectAsState()

    val prefManager = remember { PreferenceManager(context) }
    var showPurchaseDialog by remember { mutableStateOf(false) }
    var currentCredits by remember { mutableIntStateOf(prefManager.getInvoiceCredits()) }

    val packages = listOf(
        PurchasePackage("بسته ۵۰ عددی", "Receipt50", "۵۰ عدد فاکتور جدید"),
        PurchasePackage("بسته ۱۵۰ عددی", "Receipt150", "۱۵۰ عدد فاکتور جدید"),
        PurchasePackage("بسته ۵۰۰ عددی", "Receipt500", "۵۰۰ عدد فاکتور جدید"),
        PurchasePackage("بسته ۱۰۰۰ عددی", "Receipt1000", "۱۰۰۰ عدد فاکتور جدید")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(appBarTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            when (step) {
                                STEP_BUYER -> onBake()
                                STEP_PRODUCT, STEP_RETURNED -> step = STEP_INVOICE
                                else -> onBake()
                            }
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "Back",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                actions = {
                    TextButton(onClick = {
                        invoiceViewModel.clearAll()
                        onBake()
                    }) {
                        Text(
                            "لغو",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->

        Crossfade(
            targetState = step,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            animationSpec = tween(400),
            label = "step_transition"
        ) { currentStep ->
            when (currentStep) {

                STEP_BUYER -> {
                    SelectBuyer(buyers) { nextStep, id ->
                        step = nextStep
                        buyerViewModel.getBuyer(id) { buyer = it }
                    }
                }

                STEP_PRODUCT -> {
                    SelectProduct(
                        products = products,
                        selectedIds = ids,
                        isReturnMode = false
                    ) { nextStep, chosenIds ->
                        step = nextStep
                        chosenIds.forEach { productId ->
                            productViewModel.getProduct(productId) { product ->
                                if (selectProducts.none { it.id == product.id }) {
                                    selectProducts.add(product)
                                }
                                quantities.putIfAbsent(product.id, "0")
                            }
                        }
                        // حذف اقلامی که تیکشان برداشته شده
                        val removed = selectProducts.filter { p -> chosenIds.none { it == p.id } }
                        removed.forEach { quantities.remove(it.id) }
                        selectProducts.removeAll(removed)
                        receiptItem.removeAll { r -> selectProducts.none { it.name == r.productName } }
                    }
                }

                STEP_RETURNED -> {
                    SelectProduct(
                        products = products,
                        selectedIds = returnedIds,
                        isReturnMode = true
                    ) { nextStep, chosenIds ->
                        step = nextStep
                        chosenIds.forEach { productId ->
                            productViewModel.getProduct(productId) { product ->
                                if (returnedProducts.none { it.id == product.id }) {
                                    returnedProducts.add(product)
                                }
                                returnedQuantities.putIfAbsent(product.id, "0")
                            }
                        }
                        val removed = returnedProducts.filter { p -> chosenIds.none { it == p.id } }
                        removed.forEach { returnedQuantities.remove(it.id) }
                        returnedProducts.removeAll(removed)
                        returnedItem.removeAll { r -> returnedProducts.none { it.name == r.productName } }
                    }
                }

                STEP_INVOICE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .imePadding()
                            .padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SowdaStepIndicator(
                            steps = listOf("مشتری", "اقلام و خدمات", "تسویه و صدور"),
                            currentIndex = 2,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "توجه: فاکتورهای ثبت شده بنابر دلایل قانونی قابل حذف یا ویرایش نیستند. لطفاً دقت فرمایید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        CustomerCard(
                            buyer?.buyerName ?: "بدون نام",
                            buyer?.buyerDebt ?: 0L
                        ) { step = it }

                        // ═══════════ اقلام فروش ═══════════
                        ProductsSection(
                            products = selectProducts.toList(),
                            receiptItem = receiptItem,
                            quantities = quantities,
                            deleteItem = { pid ->
                                selectProducts.removeAll { it.id == pid }
                                ids.removeAll { it == pid }
                                quantities.remove(pid)
                            },
                            onItemChange = { name, type, qty, unitPrice, totalPrice, profit ->
                                val item = ReceiptItem(
                                    productName = name,
                                    type = type,
                                    quantity = qty,
                                    unitPrice = unitPrice,
                                    totalPrice = totalPrice,
                                    profit = profit,
                                    returned = false,
                                    productId = products.firstOrNull { it.name == name }?.id
                                )
                                receiptItem.removeAll { it.productName == name }
                                receiptItem.add(item)
                            }
                        ) { step = it }

                        // ═══════════ اقلام مرجوعی ═══════════
                        ReturnedSection(
                            products = returnedProducts.toList(),
                            returnedItem = returnedItem,
                            quantities = returnedQuantities,
                            deleteItem = { pid ->
                                returnedProducts.removeAll { it.id == pid }
                                returnedIds.removeAll { it == pid }
                                returnedQuantities.remove(pid)
                            },
                            onItemChange = { name, type, qty, unitPrice, totalPrice, profit ->
                                val item = ReceiptItem(
                                    productName = name,
                                    type = type,
                                    quantity = qty,
                                    unitPrice = unitPrice,
                                    totalPrice = totalPrice,
                                    profit = profit,
                                    returned = true,
                                    productId = products.firstOrNull { it.name == name }?.id
                                )
                                returnedItem.removeAll { it.productName == name }
                                returnedItem.add(item)
                            }
                        ) { step = it }

                        BottomSummaryBar(
                            navController = navController,
                            buyer = buyer,
                            seller = seller,
                            buyerVM = buyerViewModel,
                            receiptItem = receiptItem,
                            returnedItem = returnedItem,
                            recVM = receiptViewModel,
                            recIVM = receiptItemViewModel,
                            invoiceVM = invoiceViewModel,
                            prefManager = prefManager,
                            currentCredits = currentCredits,
                            discountB = discountEnabled,
                            taxB = taxEnabled,
                            wageB = wageEnabled,
                            onFinish = { invoiceViewModel.clearAll() },
                            onNoCredit = { showPurchaseDialog = true }
                        )
                    }
                }
            }
        }

        if (showPurchaseDialog) {
            PurchaseDialog(
                receiptPackages = packages,
                onDismiss = {
                    showPurchaseDialog = false
                    currentCredits = prefManager.getInvoiceCredits()
                }
            )
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  انتخاب مشتری
 * ══════════════════════════════════════════════════════════════ */
@Composable
fun SelectBuyer(buyers: List<Buyer>, content: (String, Int) -> Unit) {
    var search by remember { mutableStateOf("") }

    val filteredBuyers = remember(buyers, search) {
        if (search.isBlank()) buyers
        else buyers.filter { it.buyerName.contains(search, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("جستجوی مشتری...", color = MaterialTheme.colorScheme.onSurface) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(50),
            leadingIcon = {
                Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurface)
            },
            trailingIcon = {
                if (search.isNotEmpty()) IconButton(onClick = { search = "" }) {
                    Icon(Icons.Default.Clear, null, tint = MaterialTheme.colorScheme.onSurface)
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f),
                unfocusedContainerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f),
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent
            )
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items = filteredBuyers, key = { it.id }) { buyer ->
                CustomerCardModal(buyer.buyerName, buyer.buyerDebt, buyer.id) { id ->
                    content(STEP_INVOICE, id)
                }
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  انتخاب محصول (فروش و مرجوعی)
 * ══════════════════════════════════════════════════════════════ */
@Composable
fun SelectProduct(
    products: List<Product>,
    selectedIds: SnapshotStateList<Int>,
    isReturnMode: Boolean = false,
    content: (String, List<Int>) -> Unit
) {
    var search by remember { mutableStateOf("") }

    val filteredProducts = remember(products, search) {
        if (search.isBlank()) products
        else products.filter { it.name.contains(search, ignoreCase = true) }
    }

    val accent = if (isReturnMode) ReturnAccent else MaterialTheme.colorScheme.primary

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {

            if (isReturnMode) {
                Surface(
                    color = accent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardReturn,
                            null,
                            tint = accent
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "کالاهایی که مشتری برگشت داده را انتخاب کنید. مبلغ آن‌ها از جمع فاکتور کسر می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = accent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = {
                    Text(
                        if (isReturnMode) "نام کالای مرجوعی را جستجو کنید..."
                        else "نام محصول را جستجو کنید...",
                        color = MaterialTheme.colorScheme.onSurface.copy(0.7f)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(50),
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(0.7f)
                    )
                },
                trailingIcon = {
                    if (search.isNotEmpty()) IconButton(onClick = { search = "" }) {
                        Icon(
                            Icons.Default.Clear,
                            null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(0.7f)
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f),
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                )
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {
                items(items = filteredProducts, key = { it.id }) { product ->
                    val isSelected = selectedIds.contains(product.id)
                    ProductCard(
                        name = product.name,
                        price = product.price,
                        img = product.img,
                        id = product.id,
                        isSelect = isSelected,
                        accentColor = accent
                    ) { id ->
                        if (selectedIds.contains(id)) selectedIds.remove(id)
                        else selectedIds.add(id)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            shadowElevation = 16.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Button(
                onClick = { content(STEP_INVOICE, selectedIds.toList()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent)
            ) {
                Text(
                    if (isReturnMode) "افزودن مرجوعی به فاکتور" else "افزودن به فاکتور",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (selectedIds.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(Color.White.copy(alpha = 0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            selectedIds.size.toString(),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  کارت مشتری داخل فاکتور
 * ══════════════════════════════════════════════════════════════ */
@Composable
private fun CustomerCard(name: String, debt: Long, content: (String) -> Unit) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Person,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "خریدار:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        "تغییر مشتری",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { content(STEP_BUYER) })
                }
                Text(name, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)

                val statusColor = when {
                    debt == 0L -> MaterialTheme.colorScheme.primary
                    debt > 0 -> MaterialTheme.colorScheme.error
                    else -> Color(0xFF2E7D32)
                }

                Text(
                    text = "${if (debt == 0L) "تسویه" else if (debt > 0) "بدهکار" else "بستانکار"}: ${
                        kotlin.math.abs(debt).toString().toPriceFormat()
                    } تومان",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .background(statusColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  سکشن محصولات فروش
 * ══════════════════════════════════════════════════════════════ */
@Composable
private fun ProductsSection(
    products: List<Product>,
    receiptItem: SnapshotStateList<ReceiptItem>,
    quantities: SnapshotStateMap<Int, String>,
    deleteItem: (Int) -> Unit,
    onItemChange: (String, String, Float, Long, Long, Long) -> Unit,
    content: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            title = "محصولات",
            actionText = "افزودن محصول",
            accent = MaterialTheme.colorScheme.primary,
            icon = Icons.Default.Add
        ) { content(STEP_PRODUCT) }

        if (products.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "کالایی ثبت نشده است.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                products.forEach { product ->
                    ProductItem(
                        title = product.name,
                        unitPrice = product.price,
                        buyPrice = product.sellePrice,
                        type = product.type,
                        id = product.id,
                        img = product.img,
                        receiptItem = receiptItem,
                        isReturnMode = false,
                        quantityText = quantities[product.id] ?: "0",
                        onQuantityChange = { quantities[product.id] = it },
                        item = onItemChange,
                        content = { deleteItem(it) }
                    )
                    Spacer(Modifier.height(15.dp))
                }
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  سکشن مرجوعی
 * ══════════════════════════════════════════════════════════════ */
@Composable
private fun ReturnedSection(
    products: List<Product>,
    returnedItem: SnapshotStateList<ReceiptItem>,
    quantities: SnapshotStateMap<Int, String>,
    deleteItem: (Int) -> Unit,
    onItemChange: (String, String, Float, Long, Long, Long) -> Unit,
    content: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeader(
            title = "مرجوعی",
            actionText = "افزودن مرجوعی",
            accent = ReturnAccent,
            icon = Icons.AutoMirrored.Filled.KeyboardReturn
        ) { content(STEP_RETURNED) }

        if (products.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ReturnAccent.copy(alpha = 0.07f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "کالای مرجوعی ثبت نشده است.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = ReturnAccent
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                products.forEach { product ->
                    ProductItem(
                        title = product.name,
                        unitPrice = product.price,
                        buyPrice = product.sellePrice,
                        type = product.type,
                        id = product.id,
                        img = product.img,
                        receiptItem = returnedItem,
                        isReturnMode = true,
                        quantityText = quantities[product.id] ?: "0",
                        onQuantityChange = { quantities[product.id] = it },
                        item = onItemChange,
                        content = { deleteItem(it) }
                    )
                    Spacer(Modifier.height(15.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionText: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Surface(
            color = accent.copy(alpha = 0.1f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.clickable { onClick() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    actionText,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 14.sp
                )
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  آیتم محصول — تعداد از بیرون می‌آید (state در ViewModel)
 * ══════════════════════════════════════════════════════════════ */
@Composable
private fun ProductItem(
    title: String,
    unitPrice: Long?,
    buyPrice: Long?,
    type: String,
    id: Int,
    img: String?,
    receiptItem: SnapshotStateList<ReceiptItem>,
    isReturnMode: Boolean,
    quantityText: String,
    onQuantityChange: (String) -> Unit,
    item: (String, String, Float, Long, Long, Long) -> Unit,
    content: (Int) -> Unit
) {
    val quantity = quantityText.toFloatOrNull() ?: 0f
    val accent = if (isReturnMode) ReturnAccent else MaterialTheme.colorScheme.primary

    // دیبانس ۴۰۰ms
    LaunchedEffect(quantityText) {
        delay(400)
        val totalPrice = ((unitPrice ?: 0L) * quantity).toLong()
        val grossProfit = totalPrice - ((buyPrice ?: 0L) * quantity).toLong()
        val profit = if (isReturnMode) -grossProfit else grossProfit
        item(title, type, quantity, unitPrice ?: 0L, totalPrice, profit)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
        shadowElevation = 2.dp,
        border = if (isReturnMode) BorderStroke(1.dp, accent.copy(alpha = 0.5f)) else null
    ) {
        Column {
            if (isReturnMode) {
                Surface(color = accent.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "مرجوعی",
                        modifier = Modifier.padding(vertical = 4.dp),
                        textAlign = TextAlign.Center,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (img != null) {
                        AsyncImage(
                            model = File(img),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.product),
                            contentDescription = "Default Product",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton({
                            content(id)
                            receiptItem.removeAll { it.productName == title }
                        }) {
                            Icon(
                                Icons.Default.Delete,
                                "Delete",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Text(
                        "قیمت واحد: ${(unitPrice ?: 0L).toString().toPriceFormat()} تومان",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                    Text(
                        "${if (isReturnMode) "کسر از فاکتور" else "جمع"}: ${
                            ((unitPrice ?: 0L) * quantity).toLong().toString().toPriceFormat()
                        } تومان",
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuantityBtn("۵+", 5f, true, accentColor = accent) {
                                onQuantityChange(formatQty(quantity + it))
                            }
                            QuantityBtn("۱+", 1f, false, textColor = accent, accentColor = accent) {
                                onQuantityChange(formatQty(quantity + it))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = quantityText,
                                onValueChange = { onQuantityChange(it) },
                                textStyle = TextStyle(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuantityBtn(
                                "-۱", -1f, false, Color.Gray,
                                MaterialTheme.colorScheme.background, accent
                            ) { onQuantityChange(formatQty(quantity + it)) }
                            QuantityBtn(
                                "-۵", -5f, false, Color.Gray,
                                MaterialTheme.colorScheme.background, accent
                            ) { onQuantityChange(formatQty(quantity + it)) }
                        }
                    }
                }
            }
        }
    }
}

/** نمایش تمیز تعداد: 3 به‌جای 3.0 ولی 2.5 دست‌نخورده */
private fun formatQty(value: Float): String {
    val v = value.coerceAtLeast(0f)
    return if (v == v.toInt().toFloat()) v.toInt().toString()
    else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
}

@Composable
private fun QuantityBtn(
    text: String,
    value: Float,
    isPrimary: Boolean,
    textColor: Color = MaterialTheme.colorScheme.primary,
    bgColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: (Float) -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isPrimary) accentColor else bgColor)
            .repeatableClick(
                onClick = { content(value) },
                onRepeat = { content(value) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isPrimary) Color.White else textColor,
            fontWeight = FontWeight.Bold
        )
    }
}

/* ══════════════════════════════════════════════════════════════
 *  خلاصه حساب + ثبت فاکتور
 * ══════════════════════════════════════════════════════════════ */
@Composable
private fun BottomSummaryBar(
    navController: NavHostController,
    buyer: Buyer?,
    seller: Seller?,
    buyerVM: BuyerViewModel,
    receiptItem: SnapshotStateList<ReceiptItem>,
    returnedItem: SnapshotStateList<ReceiptItem>,
    recVM: ReceiptViewModel,
    recIVM: ReceiptItemViewModel,
    invoiceVM: InvoiceViewModel,
    prefManager: PreferenceManager,
    currentCredits: Int,
    discountB: Boolean,
    taxB: Boolean,
    wageB: Boolean,
    onFinish: () -> Unit,
    onNoCredit: () -> Unit
) {
    var isSubmitting by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var flatDiscountText by remember { mutableStateOf("") }
    var percentDiscountText by remember { mutableStateOf("") }
    var flatTaxText by remember { mutableStateOf("") }
    var percentTaxText by remember { mutableStateOf("") }
    var wageText by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf("نقد") }
    var dueDate by remember { mutableStateOf<JalaliCalendar.JalaliDate?>(null) }
    var showDuePicker by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val paymentOptions = listOf("نقد", "چک", "مانده (نسیه)")

    var showSignatureDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var currentPath by remember { mutableStateOf<androidx.compose.ui.graphics.Path?>(null) }
    var clearTrigger by remember { mutableIntStateOf(0) }

    // ═══ محاسبات ═══
    val itemsTotalPrice by remember { derivedStateOf { receiptItem.sumOf { it.totalPrice } } }
    val returnedTotalPrice by remember { derivedStateOf { returnedItem.sumOf { it.totalPrice } } }

    val baseTotalPrice by remember(itemsTotalPrice, returnedTotalPrice) {
        derivedStateOf { itemsTotalPrice - returnedTotalPrice }
    }

    val totalDiscountAmount by remember(percentDiscountText, flatDiscountText, baseTotalPrice) {
        derivedStateOf {
            AccountingEngine.percentOf(baseTotalPrice, BigDecimal.fromUserText(percentDiscountText)) +
                (flatDiscountText.toLongOrNull() ?: 0L)
        }
    }
    val totalTaxAmount by remember(percentTaxText, flatTaxText, baseTotalPrice) {
        derivedStateOf {
            AccountingEngine.percentOf(baseTotalPrice, BigDecimal.fromUserText(percentTaxText)) +
                (flatTaxText.toLongOrNull() ?: 0L)
        }
    }
    val wageAmount by remember(wageText) { derivedStateOf { wageText.toLongOrNull() ?: 0L } }

    val finalTotalPrice by remember(
        baseTotalPrice, totalDiscountAmount, totalTaxAmount, wageAmount
    ) {
        derivedStateOf { baseTotalPrice - totalDiscountAmount + totalTaxAmount + wageAmount }
    }

    val paidAmount by remember(amountText) {
        derivedStateOf { amountText.take(18).toLongOrNull() ?: 0L }
    }
    val buyerDebt = buyer?.buyerDebt ?: 0L
    val amountLeft by remember(finalTotalPrice, paidAmount, buyerDebt) {
        derivedStateOf { buyerDebt + finalTotalPrice - paidAmount }
    }
    val upBuyer = buyer?.copy(buyerDebt = amountLeft)

    ElevatedCard(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.elevatedCardElevation(4.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(15.dp)) {

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { char -> char.isDigit() } },
                visualTransformation = PriceVisualTransformation(),
                label = {
                    Text(
                        "مبلغ پرداختی مشتری",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(0.7f)
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    Text(
                        "تومان",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                }
            )
            Spacer(Modifier.height(16.dp))

            // تاریخ سررسید (اختیاری) — Sowda 2.0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable { showDuePicker = true }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(
                    dueDate?.let { "تاریخ سررسید: ${JalaliCalendar.format(it)}" } ?: "تاریخ سررسید (اختیاری)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (dueDate != null) {
                    IconButton(onClick = { dueDate = null }) {
                        Icon(Icons.Filled.Clear, contentDescription = "حذف تاریخ سررسید")
                    }
                }
            }
            if (showDuePicker) {
                SowdaDatePickerSheet(
                    initial = dueDate ?: JalaliCalendar.fromEpochMillis(
                        System.currentTimeMillis(), LedgerRepository.TEHRAN_OFFSET_MILLIS
                    ),
                    onDateSelected = { dueDate = it; showDuePicker = false },
                    onDismissRequest = { showDuePicker = false }
                )
            }

            if (discountB) {
                Text("اعمال تخفیف روی فاکتور:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = percentDiscountText,
                        onValueChange = {
                            percentDiscountText = it.filter { c -> c.isDigit() }.take(2)
                        },
                        label = {
                            Text("درصدی", color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = {
                            Text(
                                "%",
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 16.dp)
                            )
                        }
                    )
                    OutlinedTextField(
                        value = flatDiscountText,
                        onValueChange = { flatDiscountText = it.filter { c -> c.isDigit() } },
                        visualTransformation = PriceVisualTransformation(),
                        label = {
                            Text(
                                "مبلغی (تومان)",
                                color = MaterialTheme.colorScheme.onSurface.copy(0.7f)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            if (taxB) {
                Text("اعمال مالیات روی فاکتور:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = percentTaxText,
                        onValueChange = { percentTaxText = it.filter { c -> c.isDigit() }.take(2) },
                        label = {
                            Text("درصدی", color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = {
                            Text(
                                "%",
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 16.dp)
                            )
                        }
                    )
                    OutlinedTextField(
                        value = flatTaxText,
                        onValueChange = { flatTaxText = it.filter { c -> c.isDigit() } },
                        visualTransformation = PriceVisualTransformation(),
                        label = {
                            Text(
                                "مبلغی (تومان)",
                                color = MaterialTheme.colorScheme.onSurface.copy(0.7f)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            if (wageB) {
                Text("اعمال کارمزد روی فاکتور:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(
                    value = wageText,
                    onValueChange = { wageText = it.filter { c -> c.isDigit() } },
                    visualTransformation = PriceVisualTransformation(),
                    label = {
                        Text("مبلغ(تومان)", color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(Modifier.height(16.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                paymentOptions.forEach { option ->
                    val isSelected = selectedPaymentMethod == option
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clickable { selectedPaymentMethod = option },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) Color.Transparent else Color.LightGray
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                option,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(Modifier.height(16.dp))

            SummaryRow(
                title = "جمع کل اقلام (${receiptItem.size})",
                amountText = itemsTotalPrice.toString().toPriceFormat()
            )

            // ⭐ ردیف مرجوعی
            if (returnedItem.isNotEmpty()) {
                SummaryRow(
                    title = "مرجوعی (${returnedItem.size})",
                    amountText = "- ${returnedTotalPrice.toPriceFormat()}",
                    valueColor = ReturnAccent
                )
                SummaryRow(
                    title = "جمع پس از کسر مرجوعی",
                    amountText = baseTotalPrice.toString().toPriceFormat(),
                    valueColor = if (baseTotalPrice < 0) ReturnAccent
                    else MaterialTheme.colorScheme.primary
                )
            }

            if (totalDiscountAmount > 0L || totalTaxAmount > 0 || wageAmount > 0) {
                if (discountB && totalDiscountAmount > 0L) SummaryRow(
                    title = "تخفیف فاکتور",
                    amountText = "- ${totalDiscountAmount.toString().toPriceFormat()}",
                    valueColor = MaterialTheme.colorScheme.error
                )
                if (taxB && totalTaxAmount > 0L) SummaryRow(
                    title = "مالیات فاکتور",
                    amountText = totalTaxAmount.toString().toPriceFormat(),
                    valueColor = MaterialTheme.colorScheme.error
                )
                if (wageB && wageAmount > 0L) SummaryRow(
                    title = "کارمزد(دستمزد)",
                    amountText = wageAmount.toString().toPriceFormat(),
                    valueColor = MaterialTheme.colorScheme.error
                )
            }

            SummaryRow(
                title = if (finalTotalPrice < 0) "مبلغ برگشتی به مشتری" else "مبلغ نهایی فاکتور",
                amountText = finalTotalPrice.toString().toPriceFormat(),
                valueColor = if (finalTotalPrice < 0) ReturnAccent
                else MaterialTheme.colorScheme.primary
            )

            SummaryRow(
                title = when {
                    buyerDebt == 0L -> "وضعیت حساب قبلی"
                    buyerDebt > 0L -> "بدهی پیشین"
                    else -> "بستانکاری"
                },
                amountText = kotlin.math.abs(buyerDebt).toString().toPriceFormat(),
                valueColor = when {
                    buyerDebt == 0L -> Color.Gray
                    buyerDebt > 0L -> Color.Red
                    else -> Color(0xFF097219)
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    "مانده نهایی حساب",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                val finalColor = when {
                    amountLeft == 0L -> MaterialTheme.colorScheme.primary
                    amountLeft > 0 -> MaterialTheme.colorScheme.error
                    else -> Color(0xFF2E7D32)
                }
                Text(
                    text = when {
                        amountLeft > 0L ->
                            "${amountLeft.toString().toPriceFormat()} تومان "
                        amountLeft < 0L ->
                            "${kotlin.math.abs(amountLeft).toString().toPriceFormat()} تومان "
                        else -> "تسویه"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = finalColor
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    "اعتبار باقی‌مانده: $currentCredits فاکتور",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (currentCredits < 3) Color.Red
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                enabled = !isSubmitting && (receiptItem.isNotEmpty() || returnedItem.isNotEmpty()),
                onClick = {
                    if (currentCredits > 0) showSignatureDialog = true else onNoCredit()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Default.Draw, null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "دریافت امضا و ثبت فاکتور",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }

    if (showSignatureDialog) {
        Dialog(
            onDismissRequest = { showSignatureDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.97f)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(28.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, start = 4.dp, end = 4.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("امضای دیجیتال مشتری", fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, Color.LightGray, RoundedCornerShape(16.dp))
                    ) {
                        SignaturePad(
                            onDraw = { currentPath = it },
                            clearTrigger = clearTrigger,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { clearTrigger++ },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("پاک‌کردن", color = Color.Red) }

                        Button(
                            enabled = !isSubmitting,
                            onClick = {
                                if (isSubmitting) return@Button
                                isSubmitting = true
                                showSignatureDialog = false
                                scope.launch {
                                    val signatureBytes =
                                        currentPath?.let { convertPathToByteArray(it) }
                                    // ── Sowda 2.0: single atomic recording ──
                                    // Engine totals (BigDecimal, HALF_UP) → one Room
                                    // transaction (receipt+items+balance+stock).
                                    // Credit is consumed only after DB success.
                                    val lineInputs = receiptItem.map { item ->
                                        InvoiceLineInput(
                                            productId = item.productId,
                                            productName = item.productName,
                                            type = item.type,
                                            quantity = BigDecimal(item.quantity.toDouble().toString()),
                                            unitPriceToman = item.unitPrice,
                                            returned = false,
                                            knownProfitToman = item.profit
                                        )
                                    } + returnedItem.map { item ->
                                        InvoiceLineInput(
                                            productId = item.productId,
                                            productName = item.productName,
                                            type = item.type,
                                            quantity = BigDecimal(item.quantity.toDouble().toString()),
                                            unitPriceToman = item.unitPrice,
                                            returned = true,
                                            knownProfitToman = item.profit
                                        )
                                    }
                                    val computed = AccountingEngine.compute(
                                        lines = lineInputs,
                                        discount = PercentAndFlat(
                                            BigDecimal.fromUserText(percentDiscountText),
                                            flatDiscountText.toLongOrNull() ?: 0L
                                        ),
                                        tax = PercentAndFlat(
                                            BigDecimal.fromUserText(percentTaxText),
                                            flatTaxText.toLongOrNull() ?: 0L
                                        ),
                                        wageToman = wageAmount,
                                        paidToman = paidAmount
                                    )
                                    when (computed) {
                                        is AccountingEngine.Result.Error -> {
                                            android.widget.Toast.makeText(
                                                context,
                                                "خطا در محاسبه فاکتور: ${computed.error}",
                                                android.widget.Toast.LENGTH_LONG
                                            ).show()
                                            isSubmitting = false
                                        }
                                        is AccountingEngine.Result.Ok -> {
                                            val request = InvoiceRepository.RecordRequest(
                                                totals = computed.totals,
                                                paymentMethod = PaymentMethod.fromLegacyLabel(selectedPaymentMethod),
                                                buyerId = buyer?.id ?: 0,
                                                buyerName = buyer?.buyerName ?: "",
                                                buyerPhone = buyer?.buyerPhone ?: "",
                                                buyerDebtBefore = buyer?.buyerDebt ?: 0L,
                                                sellerName = seller?.sellerName ?: "",
                                                sellerNIN = seller?.sellerNIN ?: "",
                                                sellerPhone = seller?.sellerPhone ?: "",
                                                sellerCN = seller?.sellerCN ?: "",
                                                sellerIBAN = seller?.sellerIBAN ?: "",
                                                sellerAddress = seller?.address ?: "",
                                                sellerBusiness = seller?.businessName ?: "",
                                                signatureBytes = signatureBytes,
                                                dateJalali = JalaliCalendar.format(
                                                    JalaliCalendar.fromEpochMillis(
                                                        System.currentTimeMillis(),
                                                        LedgerRepository.TEHRAN_OFFSET_MILLIS
                                                    )
                                                ),
                                                dueEpochDay = dueDate?.let { JalaliCalendar.toEpochDay(it) },
                                                dueDateJalali = dueDate?.let { JalaliCalendar.format(it) },
                                                nowMillis = System.currentTimeMillis()
                                            )
                                            when (val res = invoiceVM.recordInvoice(request)) {
                                                is InvoiceRepository.RecordResult.Success -> {
                                                    prefManager.useOneCredit()
                                                    currentCredits = prefManager.getInvoiceCredits()
                                                    onFinish()
                                                    isSubmitting = false
                                                    navController.navigate("${Screens.ReceiptPreview.rout}/${res.receiptId}")
                                                }
                                                is InvoiceRepository.RecordResult.InsufficientStock -> {
                                                    android.widget.Toast.makeText(
                                                        context,
                                                        "موجودی «${res.productName}» برای این تعداد کافی نیست",
                                                        android.widget.Toast.LENGTH_LONG
                                                    ).show()
                                                    isSubmitting = false
                                                }
                                                is InvoiceRepository.RecordResult.Failed -> {
                                                    android.widget.Toast.makeText(
                                                        context,
                                                        "ثبت فاکتور ناموفق بود: ${res.message}",
                                                        android.widget.Toast.LENGTH_LONG
                                                    ).show()
                                                    isSubmitting = false
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isSubmitting) CircularProgressIndicator(color = Color.White)
                            else Text("تایید نهایی", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    title: String,
    amountText: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = valueColor.copy(alpha = 0.7f), fontWeight = FontWeight.Medium)
        Text("$amountText تومان", fontWeight = FontWeight.Bold, color = valueColor)
    }
}

/* ══════════════════════════════════════════════════════════════
 *  کارت مشتری در گرید
 * ══════════════════════════════════════════════════════════════ */
@Composable
fun CustomerCardModal(
    name: String,
    debit: Long,
    id: Int,
    content: (Int) -> Unit
) {
    val isSettled = debit == 0L
    val isDebtor = debit > 0L
    val statusColor = when {
        isSettled -> Color.Gray
        isDebtor -> Color(0xFFD32F2F)
        else -> Color(0xFF2E7D32)
    }
    val statusText = when {
        isSettled -> "تسویه شده"
        isDebtor -> "بدهکار"
        else -> "بستانکار"
    }

    Card(
        onClick = { content(id) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(8.dp, 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "مشتری",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = name,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = kotlin.math.abs(debit).toString().toPriceFormat(),
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSettled) MaterialTheme.colorScheme.onSurface else statusColor
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "تومان",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSettled) Color.Gray else statusColor,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isSettled) MaterialTheme.colorScheme.onPrimary
                            else statusColor.copy(alpha = 0.12f)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSettled) MaterialTheme.colorScheme.onSurfaceVariant else statusColor
                    )
                }
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  کارت محصول
 * ══════════════════════════════════════════════════════════════ */
@Composable
fun ProductCard(
    name: String,
    price: Long?,
    img: String?,
    id: Int,
    isSelect: Boolean,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: (Int) -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (isSelect) accentColor else Color.Transparent,
        label = "borderColor"
    )
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelect) accentColor.copy(alpha = 0.12f)
        else MaterialTheme.colorScheme.surface,
        label = "backgroundColor"
    )

    Card(
        onClick = { content(id) },
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(if (isSelect) 0.dp else 4.dp),
        border = BorderStroke(width = if (isSelect) 2.dp else 0.dp, color = borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(115.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.03f)),
                contentAlignment = Alignment.Center
            ) {
                if (img != null) {
                    AsyncImage(
                        model = File(img),
                        contentDescription = name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.product),
                        contentDescription = "Default Product",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                if (isSelect) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(accentColor.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.product),
                            contentDescription = "Default Product",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = name,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "قیمت واحد :",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = (price ?: 0L).toString().toPriceFormat(),
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleLarge,
                            color = accentColor,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "تومان",
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
