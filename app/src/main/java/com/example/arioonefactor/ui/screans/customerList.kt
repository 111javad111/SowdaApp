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
fun CustomerList(viewModel: BuyerViewModel = hiltViewModel(), navController: NavHostController,
    onBake: () -> Unit = { navController.popBackStack() }) {
    val buyers by viewModel.buyers.collectAsState(initial = emptyList())
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf("همه") }
    val displayed = remember(buyers, search, selected) { buyers.filter {
        (search.isBlank() || it.buyerName.contains(search, true) || it.buyerPhone.contains(search)) &&
            when (selected) { "بدهکار" -> it.buyerDebt > 0; "بستانکار" -> it.buyerDebt < 0; "تسویه‌شده" -> it.buyerDebt == 0L; else -> true }
    } }
    val debt = remember(buyers) { buyers.filter { it.buyerDebt > 0 }.sumOf { it.buyerDebt } }
    val credit = remember(buyers) { buyers.filter { it.buyerDebt < 0 }.sumOf { -it.buyerDebt } }
    Scaffold(
        topBar = { SowdaTopAppBar(title = { Column {
            Text("مشتریان", fontWeight = FontWeight.Bold)
            Text("دفتر حساب مشتریان", style = MaterialTheme.typography.bodySmall)
        } }, navigationIcon = { SowdaIconButton(onBake) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } }) },
        bottomBar = { Column(Modifier.padding(horizontal = 16.dp)) {
            SowdaButton(onClick = { navController.navigate(Screens.AddCustomer.rout) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.PersonAdd, null); Spacer(Modifier.width(8.dp)); Text("افزودن مشتری جدید")
            }
            ModernBottomAppBar(navController)
        } }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { StitchSection("وضعیت کلی دفتر حساب", "${buyers.size} مشتری") {
                StitchMetric("کل طلب از مشتریان", "${debt.toString().toPriceFormat()} تومان", Modifier.fillMaxWidth(), MaterialTheme.colorScheme.error)
                StitchMetric("کل بستانکاری مشتریان", "${credit.toString().toPriceFormat()} تومان", Modifier.fillMaxWidth())
            } }
            item { SowdaOutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(),
                placeholder = { Text("جستجوی نام یا شماره تماس مشتری…") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true) }
            item { Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("همه", "بدهکار", "بستانکار", "تسویه‌شده").forEach { label ->
                    StitchPill(label, label == selected, { selected = label })
                }
            } }
            item { StitchSectionTitle("فهرست مشتریان", "${displayed.size} نفر") }
            if (displayed.isEmpty()) item { EmptyCustomersState(search.isNotBlank() || selected != "همه") }
            items(displayed, key = { it.id }, contentType = { "customer" }) { buyer ->
                CustomerCard(navController, buyer.buyerName, buyer.type, buyer.buyerAddress, buyer.buyerDebt, buyer.id, phone = buyer.buyerPhone)
            }
        }
    }
}

@Composable
fun EmptyCustomersState(isFiltered: Boolean) {
    StitchWell(Modifier.fillMaxWidth()) {
        Text(if (isFiltered) "مشتری پیدا نشد" else "هنوز مشتری ثبت نشده", style = MaterialTheme.typography.titleMedium)
        Text(if (isFiltered) "عبارت جستجو یا فیلتر را تغییر دهید." else "با ثبت اولین مشتری، دفتر حساب خود را شروع کنید.",
            style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun CustomerCard(navController: NavHostController, name: String, type: Boolean, address: String,
    debit: Long, id: Int, route: String = Screens.CustomerDetails.rout, phone: String = "") {
    val ink = when { debit > 0 -> MaterialTheme.colorScheme.error; else -> MaterialTheme.colorScheme.primary }
    SowdaCard(Modifier.fillMaxWidth(), onClick = { navController.navigate("$route/$id") }) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).sowdaRelief(CircleShape).background(MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center) {
                Text(name.take(1), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (phone.isNotBlank()) Text(phone, style = MaterialTheme.typography.bodySmall)
                Text("${kotlin.math.abs(debit).toString().toPriceFormat()} تومان", color = ink, fontWeight = FontWeight.Bold)
                Text(when { debit > 0 -> "● بدهکار"; debit < 0 -> "● بستانکار"; else -> "✓ تسویه‌شده" },
                    color = ink, style = MaterialTheme.typography.labelMedium)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "جزئیات حساب")
        }
    }
}
