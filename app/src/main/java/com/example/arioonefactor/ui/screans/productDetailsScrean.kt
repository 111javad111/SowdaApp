package com.example.arioonefactor.ui.screans

import androidx.compose.foundation.layout.heightIn

import com.example.arioonefactor.ui.components.SowdaButton
import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaOutlinedButton
import com.example.arioonefactor.ui.components.SowdaTopAppBar

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.viewModel.ProductViewModel
import java.io.File

/** سبز سود — هم‌رنگ با بقیهٔ صفحات */
private val ProfitGreenPd = Color(0xFF2E7D32)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetails(
    viewModel: ProductViewModel = hiltViewModel(),
    navController: NavHostController,
    id: Int,
    onBake: () -> Unit = { navController.popBackStack() }
) {
    LaunchedEffect(id) {
        viewModel.getProduct(id)
    }

    val product by viewModel.product.collectAsState()

    product?.let {
        LaunchedEffect(it.name) {
            viewModel.setReceiptItem(it.name)
        }
    }

    val receiptItem by viewModel.receiptItemsByName.collectAsState()

    val sellWeight = receiptItem.sumOf { if (it.returned) -it.quantity.toDouble() else it.quantity.toDouble() }
    val profit = receiptItem.sumOf { it.profit }
    val totalSell = receiptItem.sumOf { if (it.returned) -it.totalPrice else it.totalPrice }

    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf<Long?>(0L) }
    var sellPrice by remember { mutableStateOf<Long?>(0L) }
    var details by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("") }
    var img by remember { mutableStateOf<String?>("") }

    var showDeleteAlert by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (id > 0) {
            viewModel.getProduct(id) {
                name = it.name
                price = it.price
                sellPrice = it.sellePrice
                details = it.details
                img = it.img
                type = it.type
            }
        }
    }

    Scaffold(
        topBar = {
            SowdaTopAppBar(
                title = { Text("جزئیات محصول", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    SowdaIconButton(onClick = { onBake() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "ArrowBack",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->

        // ═══════════ دیالوگ حذف ═══════════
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
                            "حذف محصول",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "این محصول از لیست حذف می‌شود. فاکتورهای ثبت‌شدهٔ قبلی بدون تغییر باقی می‌مانند.",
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
                                    viewModel.deleteProduct(id)
                                    navController.navigate(Screens.ProductList.rout)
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(2.dp))

            GeneralInformation(name, img, sellWeight, profit, totalSell, type)

            MinorInformation(
                navController = navController,
                id = id,
                price = price,
                sellPrice = sellPrice,
                details = details,
                onDelete = { showDeleteAlert = true }
            )

            Spacer(Modifier.height(20.dp))
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  تصویر + نام + آمار فروش
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun GeneralInformation(
    name: String?,
    img: String?,
    sellWeight: Double,
    profit: Long,
    totalSell: Long,
    type: String
) {
    // نمایش تمیز تعداد: 3 به‌جای 3.0
    val qtyText = if (sellWeight == sellWeight.toInt().toDouble())
        sellWeight.toInt().toString()
    else String.format(java.util.Locale.US, "%.2f", sellWeight)

    SowdaCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(3.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            // ─── تصویر ───
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                if (img != null) {
                    AsyncImage(
                        model = File(img),
                        contentDescription = "Product",
                        alignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Image(
                        painterResource(R.drawable.product),
                        "ProductImage",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            // ─── نام محصول ───
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Inventory,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name ?: "بدون نام",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (type.isNotBlank()) {
                        Text(
                            text = "واحد: $type",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
            )

            // ─── سه آمار ───
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(
                    label = "میزان فروش",
                    value = qtyText,
                    unit = type.ifBlank { "عدد" },
                    icon = Icons.Default.Scale,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "درآمد کل",
                    value = totalSell.toString().toPriceFormat(),
                    unit = "تومان",
                    icon = Icons.Default.Sell,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "سود",
                    value = profit.toString().toPriceFormat(),
                    unit = "تومان",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    accent = if (profit >= 0) ProfitGreenPd else MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.07f))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accent.copy(alpha = 0.85f)
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = unit,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
    }
}

/* ══════════════════════════════════════════════════════════════
 *  قیمت‌ها + توضیحات + عملیات
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun MinorInformation(
    navController: NavHostController,
    id: Int,
    price: Long?,
    sellPrice: Long?,
    details: String,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    // ─── قیمت‌گذاری ───
    SowdaCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            SectionTitle("قیمت‌گذاری", Icons.Default.Sell)

            InfoRow(
                label = "قیمت فروش",
                value = "${(price ?: 0L).toString().toPriceFormat()} تومان",
                valueColor = MaterialTheme.colorScheme.primary
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
            )

            InfoRow(
                label = "قیمت خرید",
                value = "${(sellPrice ?: 0L).toString().toPriceFormat()} تومان",
                valueColor = MaterialTheme.colorScheme.onSurface
            )

            val margin = (price ?: 0L) - (sellPrice ?: 0L)
            if (margin != 0L) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
                )
                InfoRow(
                    label = "سود هر واحد",
                    value = "${margin.toString().toPriceFormat()} تومان",
                    valueColor = if (margin > 0) ProfitGreenPd
                    else MaterialTheme.colorScheme.error
                )
            }
        }
    }

    Spacer(Modifier.height(10.dp))

    // ─── توضیحات ───
    SowdaCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                )
        ) {
            SectionTitle("توضیحات", Icons.Default.Description)

            Text(
                text = details.ifBlank { "توضیحاتی ثبت نشده است." },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(
                    alpha = if (details.isBlank()) 0.5f else 0.8f
                ),
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis
            )

            if (details.length > 80) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (expanded) "کمتر" else "بیشتر",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }

    Spacer(Modifier.height(10.dp))

    // ─── عملیات ───
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SowdaOutlinedButton(
            onClick = onDelete,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(
                Icons.Default.Delete,
                "Trash",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "حذف",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        }

        SowdaButton(
            onClick = {
                navController.navigate("${Screens.UpdateProduct.rout}/$id")
            },
            modifier = Modifier
                .weight(1.6f)
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(
                Icons.Default.Edit,
                "EditProduct",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "ویرایش محصول",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

/* ─────────── اجزای کمکی ─────────── */

@Composable
private fun SectionTitle(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 12.dp)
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
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor
        )
    }
}
