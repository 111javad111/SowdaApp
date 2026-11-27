package com.example.arioonefactor.ui.screans

import androidx.compose.foundation.layout.heightIn

import com.example.arioonefactor.ui.components.SowdaButton
import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaOutlinedButton
import com.example.arioonefactor.ui.components.SowdaOutlinedTextField
import com.example.arioonefactor.ui.components.SowdaSurface
import com.example.arioonefactor.ui.components.SowdaTopAppBar

import android.widget.Toast
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.ui.theme.Vazirmatn
import com.example.arioonefactor.utils.PriceVisualTransformation
import com.example.arioonefactor.utils.saveImageToInternalStorage
import com.example.arioonefactor.viewModel.ProductViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateProduct(
    navController: NavHostController,
    viewModel: ProductViewModel = hiltViewModel(),
    id: Int,
    onBake: () -> Unit = { navController.popBackStack() }
) {
    LaunchedEffect(viewModel) {
        viewModel.getProduct(id)
    }

    val product by viewModel.product.collectAsState()

    var img by remember { mutableStateOf<String?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    val context = LocalContext.current

    val photo = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            selectedUri = uri
            uri?.let {
                img = saveImageToInternalStorage(context, uri)
            }
        }
    )

    val choos = listOf("عدد", "بسته‌", "کیلوگرم", "کارتن")
    var textFocused by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("") }
    var consumerPrice by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var sellePrice by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }

    LaunchedEffect(product) {
        product?.let {
            name = it.name
            price = it.price?.toString().orEmpty()
            consumerPrice = it.consumerPrice?.toString().orEmpty()
            type = it.type
            sellePrice = it.sellePrice?.toString().orEmpty()
            details = it.details
            img = it.img
        }
    }

    var alert by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            SowdaTopAppBar(
                title = { Text("ویرایش محصول", fontWeight = FontWeight.Bold) },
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

        // ═══════════ دیالوگ تایید ═══════════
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
                                Icons.Default.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            "ذخیره تغییرات",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "آیا مطمئن هستید که همه فیلدها را پر کرده‌اید؟",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )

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
                                    if (name.isBlank() || price.toLongOrNull() == null || price.toLongOrNull()!! <= 0 ||
                                        sellePrice.toLongOrNull() == null || (consumerPrice.isNotBlank() && (consumerPrice.toLongOrNull() ?: 0L) <= 0L)) {
                                        Toast.makeText(context, "نام، قیمت فروش و قیمت خرید معتبر وارد کنید", Toast.LENGTH_LONG).show()
                                        return@SowdaButton
                                    }
                                    product?.let { p ->
                                        val result = p.copy(
                                            name = name,
                                            price = price.toLongOrNull() ?: 0L,
                                            sellePrice = sellePrice.toLongOrNull() ?: 0L,
                                            type = type,
                                            details = details,
                                            img = img,
                                            consumerPrice = consumerPrice.toLongOrNull()
                                        )
                                        viewModel.updateProduct(result)

                                        navController.navigate(Screens.ProductList.rout) {
                                            popUpTo(Screens.ProductList.rout) {
                                                inclusive = true
                                            }
                                            launchSingleTop = true
                                        }
                                        alert = false
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    "بله، ذخیره شود",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // ═══════════ محتوای صفحه ═══════════
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // ─── نوار راهنما ───
            SowdaSurface(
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
                        "تغییر قیمت روی فاکتورهای ثبت‌شدهٔ قبلی اثری ندارد و فقط برای فروش‌های بعدی اعمال می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // ─── تصویر محصول ───
            EditProductSection(
                title = "تصویر محصول",
                icon = Icons.Default.AddAPhoto
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
                        .border(
                            1.5.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            photo.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        selectedUri != null -> {
                            AsyncImage(
                                model = selectedUri,
                                contentDescription = "image",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            EditImageOverlay()
                        }

                        img != null -> {
                            AsyncImage(
                                model = File(img!!),
                                contentDescription = "image",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            EditImageOverlay()
                        }

                        else -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.AddAPhoto,
                                        "AddPhoto",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }

                                Spacer(Modifier.height(12.dp))

                                Text(
                                    "برای بارگذاری ضربه بزنید",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    "تصویر محصول اختیاری است",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }

            // ─── مشخصات محصول ───
            EditProductSection(
                title = "مشخصات محصول",
                icon = Icons.Default.Inventory
            ) {
                EditProductLabel("نام محصول", required = true)
                SowdaOutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    textStyle = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = Vazirmatn,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    placeholder = {
                        Text(
                            "مثال: پسته اکبری اعلاء",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Inventory,
                            "InventoryName",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    colors = editProductColors()
                )

                Spacer(Modifier.height(16.dp))

                // ─── دسته‌بندی ───
                EditProductLabel("دسته‌بندی محصول")
                SowdaOutlinedTextField(
                    value = type,
                    onValueChange = { type = it },
                    textStyle = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = Vazirmatn,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    placeholder = {
                        Text(
                            "واحد شمارش را انتخاب یا وارد کنید",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focus: FocusState ->
                            textFocused = focus.isFocused
                        },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Category,
                            "Category",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    colors = editProductColors()
                )

                if (textFocused) {
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        choos.forEach { choo ->
                            SowdaSurface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        type = choo
                                        textFocused = false
                                    }
                            ) {
                                Text(
                                    choo,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // ─── قیمت‌گذاری ───
            EditProductSection(
                title = "قیمت‌گذاری",
                icon = Icons.Default.Sell
            ) {
                EditProductLabel("قیمت فروش شما به مشتری (هر واحد)", required = true)
                SowdaOutlinedTextField(
                    value = price,
                    onValueChange = { price = com.example.arioonefactor.accounting.AccountingRules.latinDigits(it).filter { char -> char.isDigit() }.take(12) },
                    visualTransformation = PriceVisualTransformation(),
                    textStyle = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = Vazirmatn,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = {
                        Text(
                            "0",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Sell,
                            "SellPrice",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    trailingIcon = {
                        Text(
                            "تومان",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 16.dp)
                        )
                    },
                    colors = editProductColors()
                )

                Spacer(Modifier.height(16.dp))

                EditProductLabel("قیمت خرید", required = true)
                SowdaOutlinedTextField(
                    value = sellePrice,
                    onValueChange = { sellePrice = com.example.arioonefactor.accounting.AccountingRules.latinDigits(it).filter { char -> char.isDigit() }.take(12) },
                    visualTransformation = PriceVisualTransformation(),
                    textStyle = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = Vazirmatn,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = {
                        Text(
                            "0",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Sell,
                            "BuyPrice",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    trailingIcon = {
                        Text(
                            "تومان",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 16.dp)
                        )
                    },
                    colors = editProductColors()
                )

                Spacer(Modifier.height(12.dp))
                EditProductLabel("قیمت مصرف‌کننده (اختیاری)")
                SowdaOutlinedTextField(
                    value = consumerPrice,
                    onValueChange = { raw -> consumerPrice = com.example.arioonefactor.accounting.AccountingRules.latinDigits(raw).filter { it.isDigit() }.take(12) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = PriceVisualTransformation(),
                    suffix = { Text("تومان") },
                    supportingText = { Text("قیمت پیشنهادی فروش مجدد توسط مشتری؛ جدا از قیمت فروش شما در فاکتور درج می‌شود.") },
                    colors = com.example.arioonefactor.ui.components.sowdaFieldColors(),
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(Modifier.height(8.dp))

                Text(
                    "قیمت خرید فقط برای محاسبهٔ سود استفاده می‌شود و در فاکتور مشتری نمایش داده نمی‌شود.",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            // ─── توضیحات ───
            EditProductSection(
                title = "توضیحات",
                icon = Icons.Default.Description
            ) {
                EditProductLabel("توضیحات (اختیاری)")
                SowdaOutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    textStyle = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = Vazirmatn,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    placeholder = {
                        Text(
                            "ویژگی‌های خاص محصول را اینجا بنویسید...",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = editProductColors()
                )
            }

            Spacer(Modifier.height(8.dp))

            // ─── دکمه ذخیره ───
            SowdaButton(
                onClick = { alert = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Icon(
                    Icons.Default.Edit,
                    null,
                    tint = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "ذخیره تغییرات",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  اجزای مشترک
 * ══════════════════════════════════════════════════════════════ */

/** نوار «تغییر تصویر» روی عکس */
@Composable
private fun BoxScope.EditImageOverlay() {
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "تغییر تصویر",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
private fun EditProductSection(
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
private fun EditProductLabel(text: String, required: Boolean = false) {
    Row(
        modifier = Modifier.padding(bottom = 6.dp, start = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (required) {
            Text(
                " *",
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun editProductColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.background,
    unfocusedContainerColor = MaterialTheme.colorScheme.background,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
)
