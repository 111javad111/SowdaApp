package com.example.arioonefactor.ui.screans

import com.example.arioonefactor.ui.components.SowdaRadioButton

import androidx.compose.foundation.layout.heightIn

import com.example.arioonefactor.ui.components.SowdaButton
import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaCenterAlignedTopAppBar
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaOutlinedButton
import com.example.arioonefactor.ui.components.SowdaOutlinedTextField
import com.example.arioonefactor.ui.components.SowdaSurface
import com.example.arioonefactor.ui.components.SowdaTextButton

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.example.arioonefactor.R
import com.example.arioonefactor.data.local.db.entities.Amount
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.utils.PriceVisualTransformation
import com.example.arioonefactor.utils.shareBitmapWithoutSaving
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.viewModel.AmountViewModel
import com.example.arioonefactor.viewModel.BuyerViewModel
import com.example.arioonefactor.viewModel.ReceiptViewModel
import kotlinx.coroutines.launch

/** سبز بستانکاری — هم‌رنگ با بقیهٔ صفحات */
private val CreditGreen = Color(0xFF2E7D32)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetails(
    navController: NavHostController,
    id: Int,
    viewModel: BuyerViewModel = hiltViewModel(),
    recVM: ReceiptViewModel = hiltViewModel(),
    amountVM: AmountViewModel = hiltViewModel(),
    onBake: () -> Unit = { navController.popBackStack() }
) {
    val context = LocalContext.current

    val buyer by viewModel.getBuyerByList(id).collectAsState(initial = null)
    val receipts by recVM.receiptCustomer.collectAsState(initial = emptyList())

    LaunchedEffect(id) {
        amountVM.getAmount(id)
    }

    val amount by amountVM.amount.collectAsState(initial = emptyList())

    var typePayment by remember { mutableStateOf("نقد") }
    var amountText by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(buyer?.id) {
        buyer?.id
            ?.let { recVM.getReceiptCustomer(it) }
    }

    val currentDebt = buyer?.buyerDebt ?: 0L
    val paidAmount = amountText.toLongOrNull() ?: 0L
    val finalDebt = currentDebt - paidAmount

    val debtTitle = when {
        currentDebt == 0L -> "تسویه شده"
        currentDebt > 0L -> "بدهکار"
        else -> "بستانکار"
    }

    val debtColor = when {
        currentDebt == 0L -> MaterialTheme.colorScheme.primary
        currentDebt > 0L -> MaterialTheme.colorScheme.error
        else -> CreditGreen
    }

    val debtBgColor = debtColor.copy(alpha = 0.12f)

    var showReceipt by remember { mutableStateOf(false) }
    var showReceipts by remember { mutableStateOf(false) }
    var alert by remember { mutableStateOf(false) }
    var showDeleteAlert by remember { mutableStateOf(false) }

    var lastPaidAmount by remember { mutableLongStateOf(0L) }
    var lastFinalDebt by remember { mutableLongStateOf(0L) }
    var buyerDebt by remember { mutableLongStateOf(0L) }

    val a4GraphicsLayer = rememberGraphicsLayer()
    val graphicsLayer = rememberGraphicsLayer()

    val date by remember { mutableStateOf("${viewModel.setDate()} | ${viewModel.setHour()}") }
    var switch by remember { mutableStateOf(true) }
    var selectedPaymentId by remember { mutableIntStateOf(-1) }

    Scaffold(
        topBar = {
            SowdaCenterAlignedTopAppBar(
                title = { Text("مشخصات مشتری", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    SowdaIconButton(onClick = onBake) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                actions = {
                    SowdaTextButton(
                        onClick = {
                            navController.navigate("${Screens.UpdateCustomer.rout}/$id")
                        }
                    ) {
                        Text(
                            text = "ویرایش",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = Color.Unspecified,
                    navigationIconContentColor = Color.Unspecified,
                    titleContentColor = Color.Unspecified,
                    actionIconContentColor = Color.Unspecified
                )
            )
        },
        bottomBar = {
            BottomAppBar(
                containerColor = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SowdaOutlinedButton(
                        onClick = { showDeleteAlert = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "حذف",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    SowdaButton(
                        onClick = {
                            navController.navigate("${Screens.UpdateCustomer.rout}/$id")
                        },
                        modifier = Modifier
                            .weight(1.6f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "ویرایش اطلاعات",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    ) TextButton@{ padding ->

        // ═══════════ دیالوگ تایید پرداخت ═══════════
        if (alert) {
            Dialog(
                onDismissRequest = { alert = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                SowdaCard(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .wrapContentHeight(),
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            "ثبت پرداختی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            "${paidAmount.toString().toPriceFormat()} تومان",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(Modifier.height(16.dp))

                        Text(
                            "نحوهٔ پرداخت را انتخاب کنید:",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PaymentTypeOption(
                                label = "نقدی",
                                selected = typePayment == "نقد",
                                modifier = Modifier.weight(1f)
                            ) { typePayment = "نقد" }

                            PaymentTypeOption(
                                label = "چکی",
                                selected = typePayment == "چک",
                                modifier = Modifier.weight(1f)
                            ) { typePayment = "چک" }
                        }

                        Spacer(Modifier.height(24.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SowdaOutlinedButton(
                                onClick = { alert = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    "خیر",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            SowdaButton(
                                onClick = {
                                    val updatedBuyer =
                                        buyer?.copy(buyerDebt = finalDebt) ?: return@SowdaButton

                                    lastPaidAmount = paidAmount
                                    lastFinalDebt = finalDebt
                                    buyerDebt = buyer?.buyerDebt ?: 0L
                                    scope.launch {
                                        viewModel.updateBuyer(updatedBuyer)
                                        val amountItem = Amount(
                                            userId = buyer?.id ?: 0,
                                            name = buyer?.buyerName ?: "",
                                            pasDebt = buyerDebt,
                                            amount = lastPaidAmount,
                                            newDebt = lastFinalDebt,
                                            date = date,
                                            typePayment = typePayment
                                        )
                                        amountVM.addAmount(amountItem)

                                        amountText = ""
                                        showReceipt = true
                                    }
                                    alert = false
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    "بله، ثبت شود",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // ═══════════ دیالوگ حذف مشتری ═══════════
        if (showDeleteAlert) {
            Dialog(
                onDismissRequest = { showDeleteAlert = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                SowdaCard(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .wrapContentHeight(),
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            "حذف مشتری",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "با حذف این مشتری، سوابق مالی او نیز از دسترس خارج می‌شود. مطمئن هستید؟",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )

                        Spacer(Modifier.height(24.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SowdaOutlinedButton(
                                onClick = { showDeleteAlert = false },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    "انصراف",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            SowdaButton(
                                onClick = {
                                    showDeleteAlert = false
                                    scope.launch {
                                        viewModel.deleteBuyer(id)
                                        onBake()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onError
                                )
                            ) {
                                Text(
                                    "حذف",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        // ═══════════ رسید پرداخت ═══════════
        if (showReceipt) {
            Dialog(
                onDismissRequest = { showReceipt = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                PaymentSuccessReceipt(
                    buyerName = buyer?.buyerName ?: "",
                    buyerDebt = buyerDebt,
                    paidAmount = lastPaidAmount,
                    finalDebt = lastFinalDebt,
                    typeAmount = typePayment,
                    date = date,
                    onShareClick = {
                        scope.launch {
                            try {
                                val imageBitmap = a4GraphicsLayer.toImageBitmap()
                                shareBitmapWithoutSaving(context, imageBitmap.asAndroidBitmap())
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                        showReceipt = false
                    },
                    onClose = { showReceipt = false }
                )
            }
        }

        if (buyer == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                Spacer(Modifier.height(2.dp))

                // ─── کارت پروفایل ───
                SowdaCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.elevatedCardElevation(3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.size(130.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(
                                        width = 4.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    )
                            ) {
                                Image(
                                    painter = painterResource(
                                        if (buyer?.type == true) R.drawable.women_buyer
                                        else R.drawable.man_buyer
                                    ),
                                    contentDescription = "CustomerImage",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .border(
                                        3.dp,
                                        MaterialTheme.colorScheme.surface,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Verified",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = buyer?.buyerName ?: "بدون نام",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = buyer?.date ?: "وارد نشده",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                // ─── کارت وضعیت حساب ───
                DetailSection(
                    title = "وضعیت حساب",
                    icon = Icons.Default.AccountBalanceWallet
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = debtTitle,
                            color = debtColor,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier
                                .background(debtBgColor, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = kotlin.math.abs(currentDebt).toString().toPriceFormat() + " تومان",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = debtColor
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = (buyer?.buyerAddress ?: "").ifBlank { "بدون آدرس" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                        )
                    }
                }

                // ─── ثبت پرداختی ───
                DetailSection(
                    title = "ثبت پرداختی",
                    icon = Icons.Default.Payments
                ) {
                    SowdaOutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it.filter { char -> char.isDigit() }
                        },
                        visualTransformation = PriceVisualTransformation(),
                        label = {
                            Text(
                                text = "مبلغ پرداختی مشتری",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(0.7f)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        trailingIcon = {
                            Text(
                                text = "تومان",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 16.dp)
                            )
                        }
                    )

                    if (amountText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))

                        val previewTitle = when {
                            finalDebt == 0L -> "بعد از پرداخت: تسویه شده"
                            finalDebt > 0L -> "بعد از پرداخت: بدهکار"
                            else -> "بعد از پرداخت: بستانکار"
                        }

                        val previewColor = when {
                            finalDebt == 0L -> MaterialTheme.colorScheme.primary
                            finalDebt > 0L -> MaterialTheme.colorScheme.error
                            else -> CreditGreen
                        }

                        SowdaSurface(
                            shape = RoundedCornerShape(12.dp),
                            color = previewColor.copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = previewTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = previewColor.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "${
                                        kotlin.math.abs(finalDebt).toString().toPriceFormat()
                                    } تومان",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = previewColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    SowdaButton(
                        onClick = { alert = true },
                        enabled = buyer != null && paidAmount > 0L,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = MaterialTheme.colorScheme.background
                        )
                    ) {
                        Icon(
                            Icons.Default.Paid,
                            null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "تایید و کسر پرداختی",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                SowdaCard(
                    onClick = {
                        navController.navigate("${Screens.AccountDetails.rout}/$id")
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ){
                        Text(
                            "ریزحساب مشتری",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }


                // ─── سوییچ سوابق ───
                SowdaSurface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HistoryTab(
                            label = "فاکتورها",
                            count = receipts.size,
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            selected = switch,
                            modifier = Modifier.weight(1f)
                        ) { switch = true }

                        HistoryTab(
                            label = "پرداختی‌ها",
                            count = amount.size,
                            icon = Icons.Default.Paid,
                            selected = !switch,
                            modifier = Modifier.weight(1f)
                        ) { switch = false }
                    }
                }

                // لایهٔ مخفی رندر رسید
                Box(
                    modifier = Modifier
                        .height(0.dp)
                        .alpha(0F)
                        .wrapContentSize(unbounded = true)
                        .drawWithContent {
                            a4GraphicsLayer.record { this@drawWithContent.drawContent() }
                            drawContent()
                        }
                ) {
                    PaymentSuccessReceipt1(
                        buyerName = buyer?.buyerName ?: "",
                        buyerDebt = buyerDebt,
                        paidAmount = lastPaidAmount,
                        finalDebt = lastFinalDebt,
                        typeAmount = typePayment,
                        date = date
                    )
                }

                if (switch) {
                    if (receipts.isEmpty()) {
                        EmptyHistoryCard("فاکتوری برای این مشتری ثبت نشده است.")
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp)
                        ) {
                            receipts.reversed().forEach { receipt ->
                                ReceiptCardCustomer(
                                    navController = navController,
                                    id = receipt.id,
                                    buyer = receipt.buyerName,
                                    count = receipt.recNum,
                                    receiptAmount = receipt.finalAmount,
                                    date = receipt.date
                                )
                            }
                        }
                    }
                } else {
                    if (amount.isEmpty()) {
                        EmptyHistoryCard("پرداختی برای این مشتری ثبت نشده است.")
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp)
                        ) {
                            amount.reversed().forEach { am ->
                                PaymentCardCustomer(
                                    id = am.id,
                                    buyer = am.name,
                                    paymentAmount = am.amount,
                                    date = am.date,
                                    paymentMethod = am.typePayment
                                ) { pid ->
                                    selectedPaymentId = pid
                                    showReceipts = true
                                }
                            }
                        }
                    }
                }

                if (showReceipts) {
                    val selectedPayment = amount.find { it.id == selectedPaymentId }

                    val paymentName = selectedPayment?.name ?: ""
                    val paymentPasDebt = selectedPayment?.pasDebt ?: 0L
                    val paymentAmount = selectedPayment?.amount ?: 0L
                    val paymentNewDebt = selectedPayment?.newDebt ?: 0L
                    val paymentType = selectedPayment?.typePayment ?: ""
                    val paymentDate = selectedPayment?.date ?: ""

                    Dialog(
                        onDismissRequest = { showReceipts = false },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .height(0.dp)
                                .alpha(0F)
                                .wrapContentSize(unbounded = true)
                                .drawWithContent {
                                    graphicsLayer.record { this@drawWithContent.drawContent() }
                                    drawContent()
                                }
                        ) {
                            PaymentSuccessReceipt1(
                                buyerName = paymentName,
                                buyerDebt = paymentPasDebt,
                                paidAmount = paymentAmount,
                                finalDebt = paymentNewDebt,
                                typeAmount = paymentType,
                                date = paymentDate
                            )
                        }

                        PaymentSuccessReceipt(
                            buyerName = paymentName,
                            buyerDebt = paymentPasDebt,
                            paidAmount = paymentAmount,
                            finalDebt = paymentNewDebt,
                            typeAmount = paymentType,
                            date = paymentDate,
                            onShareClick = {
                                scope.launch {
                                    try {
                                        val imageBitmap = graphicsLayer.toImageBitmap()
                                        shareBitmapWithoutSaving(
                                            context,
                                            imageBitmap.asAndroidBitmap()
                                        )
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                                showReceipts = false
                            },
                            onClose = { showReceipts = false }
                        )
                    }
                }
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  اجزای مشترک
 * ══════════════════════════════════════════════════════════════ */

@Composable
private fun DetailSection(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    SowdaCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            content()
        }
    }
}

@Composable
private fun PaymentTypeOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    SowdaSurface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            SowdaRadioButton(selected = selected, onClick = onClick)
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun HistoryTab(
    label: String,
    count: Int,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    SowdaSurface(
        modifier = modifier
            .height(46.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "$label ($count)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun EmptyHistoryCard(text: String) {
    SowdaSurface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 20.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/* ══════════════════════════════════════════════════════════════
 *  کارت فاکتور
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun ReceiptCardCustomer(
    navController: NavHostController,
    id: Int,
    buyer: String = "جواد زمانی",
    count: String = "",
    receiptAmount: Long = 1_500_000L,
    date: String = "1405/2/24"
) {
    val statusText = when {
        receiptAmount == 0L -> "تسویه شده"
        receiptAmount > 0L -> "بدهکار"
        else -> "بستانکار"
    }

    val statusColor = when {
        receiptAmount == 0L -> MaterialTheme.colorScheme.primary
        receiptAmount > 0L -> MaterialTheme.colorScheme.error
        else -> CreditGreen
    }

    SowdaCard(
        onClick = {
            navController.navigate("${Screens.ReceiptPreview.rout}/$id")
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = "فاکتور",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = buyer,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "فاکتور: $count",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = date,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = kotlin.math.abs(receiptAmount).toString().toPriceFormat(),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "ت",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier
                        .background(
                            color = statusColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  رسید پرداخت
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun PaymentSuccessReceipt(
    buyerName: String,
    buyerDebt: Long,
    paidAmount: Long,
    finalDebt: Long,
    typeAmount: String,
    date: String,
    onShareClick: () -> Unit,
    onClose: () -> Unit
) {
    SowdaCard(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .wrapContentHeight(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(CreditGreen.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = CreditGreen,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "پرداختی با موفقیت ثبت شد",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(20.dp))

            ReceiptDetailRow("مشتری:", buyerName)
            ReceiptDetailRow(
                "بدهی قبلی:",
                "${kotlin.math.abs(buyerDebt).toString().toPriceFormat()} تومان"
            )
            ReceiptDetailRow(
                "مبلغ پرداختی:",
                "${paidAmount.toString().toPriceFormat()} تومان",
                valueColor = CreditGreen
            )

            val statusText = when {
                finalDebt == 0L -> "تسویه کامل"
                finalDebt > 0 -> "بدهی باقی‌مانده"
                else -> "بستانکاری جدید"
            }
            ReceiptDetailRow(
                "$statusText:",
                "${kotlin.math.abs(finalDebt).toString().toPriceFormat()} تومان",
                valueColor = when {
                    finalDebt == 0L -> MaterialTheme.colorScheme.primary
                    finalDebt > 0L -> MaterialTheme.colorScheme.error
                    else -> CreditGreen
                }
            )
            ReceiptDetailRow("نحوه پرداخت:", typeAmount)
            ReceiptDetailRow("تاریخ:", date)

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SowdaOutlinedButton(
                    onClick = onClose,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        "بستن",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                SowdaButton(
                    onClick = onShareClick,
                    modifier = Modifier
                        .weight(1.5f)
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        painterResource(id = android.R.drawable.ic_menu_share),
                        null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "ارسال رسید",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentSuccessReceipt1(
    buyerName: String,
    buyerDebt: Long,
    paidAmount: Long,
    finalDebt: Long,
    typeAmount: String,
    date: String,
) {
    SowdaCard(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .wrapContentHeight()
            .padding(16.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(CreditGreen.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = CreditGreen,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "پرداختی با موفقیت ثبت شد",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(20.dp))

            ReceiptDetailRow("مشتری:", buyerName)
            ReceiptDetailRow(
                "بدهی قبلی:",
                "${kotlin.math.abs(buyerDebt).toString().toPriceFormat()} تومان"
            )
            ReceiptDetailRow(
                "مبلغ پرداختی:",
                "${paidAmount.toString().toPriceFormat()} تومان",
                valueColor = CreditGreen
            )

            val statusText = when {
                finalDebt == 0L -> "تسویه کامل"
                finalDebt > 0 -> "بدهی باقی‌مانده"
                else -> "بستانکاری جدید"
            }
            ReceiptDetailRow(
                "$statusText:",
                "${kotlin.math.abs(finalDebt).toString().toPriceFormat()} تومان",
                valueColor = when {
                    finalDebt == 0L -> MaterialTheme.colorScheme.primary
                    finalDebt > 0L -> MaterialTheme.colorScheme.error
                    else -> CreditGreen
                }
            )
            ReceiptDetailRow("نحوه پرداخت:", typeAmount)
            ReceiptDetailRow("تاریخ:", date)

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ReceiptDetailRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor
        )
    }
}

/* ══════════════════════════════════════════════════════════════
 *  کارت پرداختی
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun PaymentCardCustomer(
    id: Int,
    buyer: String = "جواد زمانی",
    paymentAmount: Long = 1_500_000L,
    date: String = "1405/2/24",
    paymentMethod: String = "نقد",
    description: String? = null,
    onClick: (id: Int) -> Unit
) {
    val paymentColor = CreditGreen

    val methodColor = when (paymentMethod) {
        "نقد" -> CreditGreen
        "چک" -> MaterialTheme.colorScheme.tertiary
        "کارت" -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    }

    SowdaCard(
        onClick = { onClick(id) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(paymentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Paid,
                        contentDescription = "پرداختی",
                        tint = paymentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = buyer,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "پرداختی",
                        color = paymentColor,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = date,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    if (description != null) {
                        Text(
                            text = description,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "+ ${paymentAmount.toString().toPriceFormat()}",
                        color = paymentColor,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "ت",
                        color = paymentColor.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                Text(
                    text = paymentMethod,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = methodColor,
                    modifier = Modifier
                        .background(
                            color = methodColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
