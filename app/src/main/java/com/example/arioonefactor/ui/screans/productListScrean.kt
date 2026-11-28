package com.example.arioonefactor.ui.screans

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.ui.components.*
import com.example.arioonefactor.utils.ModernBottomAppBar
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.viewModel.*
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductList(navController: NavHostController, viewModel: ProductViewModel = hiltViewModel(),
    onBake: () -> Unit = { navController.popBackStack() }) {
    val products by viewModel.products.collectAsState()
    var search by remember { mutableStateOf("") }
    var selectedUnit by remember { mutableStateOf("همه") }
    var order by remember { mutableStateOf("نام") }
    var filters by remember { mutableStateOf(false) }
    val displayed = remember(products, search, selectedUnit, order) {
        val matching = products.filter { (search.isBlank() || it.name.contains(search, true) || it.details.contains(search, true)) &&
            (selectedUnit == "همه" || it.type == selectedUnit) }
        when (order) { "قیمت کمتر" -> matching.sortedBy { it.price ?: 0 }; "قیمت بیشتر" -> matching.sortedByDescending { it.price ?: 0 }; else -> matching.sortedBy { it.name } }
    }
    Scaffold(
        topBar = { SowdaTopAppBar(title = { Column {
            Text("محصولات", fontWeight = FontWeight.Bold)
            Text("کاتالوگ کالا و خدمات", style = MaterialTheme.typography.bodySmall)
        } }, navigationIcon = { SowdaIconButton(onBake) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } }) },
        bottomBar = { Column(Modifier.padding(horizontal = 16.dp)) {
            SowdaButton(onClick = { navController.navigate(Screens.AddProduct.rout) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("افزودن محصول جدید")
            }
            ModernBottomAppBar(navController)
        } }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { SowdaOutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(),
                placeholder = { Text("جستجوی نام کالا یا خدمات…") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true) }
            item { StitchBarcodeButton { search = it } }
            item { Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                (listOf("همه") + products.map { it.type }.filter { it.isNotBlank() }.distinct()).forEach { unit ->
                    StitchPill("$unit (${products.count { unit == "همه" || it.type == unit }})", selectedUnit == unit, { selectedUnit = unit })
                }
            } }
            item { SowdaOutlinedButton({ filters = !filters }, Modifier.fillMaxWidth()) { Text("مرتب‌سازی: $order") } }
            if (filters) item { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("نام", "قیمت کمتر", "قیمت بیشتر").forEach { value -> StitchPill(value, order == value, { order = value; filters = false }, Modifier.fillMaxWidth()) }
            } }
            item { StitchSectionTitle("فهرست اقلام فعال", "${displayed.size} قلم کالا و خدمات") }
            if (displayed.isEmpty()) item { StitchWell(Modifier.fillMaxWidth()) {
                Text(if (search.isBlank()) "هنوز محصولی ثبت نشده" else "محصولی پیدا نشد")
                Text("برای شروع، محصول جدید ثبت کنید یا عبارت جستجو را تغییر دهید.", style = MaterialTheme.typography.bodySmall)
            } }
            items(displayed, key = { it.id }, contentType = { "product" }) { product ->
                ProductCardOne(navController, product.name, product.price, product.img, product.id, unit = product.type)
            }
        }
    }
}

@Composable
fun ProductCardOne(navController: NavHostController, name: String, price: Long?, img: String?, id: Int,
    fallbackPainter: Painter? = null, unit: String = "") {
    SowdaCard(Modifier.fillMaxWidth(), onClick = { navController.navigate("${Screens.ProductDetails.rout}/$id") }) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!img.isNullOrBlank()) AsyncImage(File(img), name, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop, error = fallbackPainter)
            else StitchIcon(Icons.Default.Inventory2)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (unit.isNotBlank()) Text("واحد فروش: $unit", style = MaterialTheme.typography.bodySmall)
                Text("${(price ?: 0).toString().toPriceFormat()} تومان", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "جزئیات محصول", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f))
        }
    }
}
