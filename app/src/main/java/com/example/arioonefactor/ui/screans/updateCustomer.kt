package com.example.arioonefactor.ui.screans

import com.example.arioonefactor.ui.components.StitchContactPicker

import com.example.arioonefactor.ui.components.SowdaCheckbox

import com.example.arioonefactor.ui.components.SowdaSwitch

import androidx.compose.foundation.layout.heightIn

import com.example.arioonefactor.ui.components.SowdaButton
import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaOutlinedButton
import com.example.arioonefactor.ui.components.SowdaOutlinedTextField
import com.example.arioonefactor.ui.components.SowdaSurface
import com.example.arioonefactor.ui.components.SowdaTopAppBar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhoneEnabled
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.ui.theme.Vazirmatn
import com.example.arioonefactor.utils.PriceVisualTransformation
import com.example.arioonefactor.viewModel.BuyerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateCustomer(
    navController: NavHostController,
    viewModel: BuyerViewModel = hiltViewModel(),
    onBake: () -> Unit = { navController.popBackStack() },
    id: Int
) {
    LaunchedEffect(id) {
        viewModel.getBuyer(id)
    }

    val buyer by viewModel.buyer.collectAsState()

    var alert by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var phon by remember { mutableStateOf("") }
    var debt by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(false) }
    var debtType by remember { mutableStateOf(false) }

    LaunchedEffect(buyer) {
        buyer?.let {
            name = it.buyerName
            phon = it.buyerPhone
            debt = kotlin.math.abs(it.buyerDebt).toString()
            address = it.buyerAddress
            type = it.type
            debtType = it.buyerDebt < 0L
        }
    }

    Scaffold(
        topBar = {
            SowdaTopAppBar(
                title = { Text("ویرایش مشخصات مشتری", fontWeight = FontWeight.Bold) },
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
                                    buyer?.let {
                                        val amount = debt.toLongOrNull() ?: 0L
                                        val finalDebt = if (debtType) -amount else amount
                                        val result = it.copy(
                                            buyerName = name,
                                            buyerPhone = phon,
                                            buyerDebt = finalDebt,
                                            buyerAddress = address,
                                            type = type
                                        )
                                        viewModel.updateBuyer(result)
                                    }

                                    navController.navigate(Screens.CustomerList.rout) {
                                        popUpTo(Screens.CustomerList.rout) {
                                            inclusive = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                    alert = false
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
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StitchContactPicker { selectedName, selectedPhone -> name = selectedName; phon = selectedPhone }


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
                        "لطفاً اطلاعات مشتری را با دقت ویرایش کنید. فیلدهای ستاره‌دار الزامی است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // ─── مشخصات اصلی ───
            EditFormSection(
                title = "مشخصات مشتری",
                icon = Icons.Default.Store
            ) {
                EditFieldLabel("نام مشتری / فروشگاه", required = true)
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
                            "مثال: فروشگاه نمونه",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Store,
                            "StoreName",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    colors = editFieldColors()
                )

                Spacer(Modifier.height(16.dp))

                EditFieldLabel("شماره تماس", required = true)
                SowdaOutlinedTextField(
                    value = phon,
                    onValueChange = { phon = it },
                    textStyle = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = Vazirmatn,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    placeholder = {
                        Text(
                            "مثال: 09121111111",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Default.PhoneEnabled,
                            "PhoneNumber",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    colors = editFieldColors()
                )

                Spacer(Modifier.height(16.dp))

                // ─── جنسیت ───
                EditFieldLabel("جنسیت")
                SowdaSurface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "آقا",
                            fontWeight = if (!type) FontWeight.ExtraBold else FontWeight.Medium,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (!type) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                        )
                        Spacer(Modifier.width(12.dp))
                        SowdaSwitch(
                            checked = type,
                            onCheckedChange = { type = it },
                            colors = SwitchDefaults.colors(
                                uncheckedTrackColor = Color.Transparent,
                                uncheckedBorderColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "خانم",
                            fontWeight = if (type) FontWeight.ExtraBold else FontWeight.Medium,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (type) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                        )
                    }
                }
            }

            // ─── وضعیت مالی ───
            EditFormSection(
                title = "وضعیت مالی",
                icon = Icons.Default.AccountBalanceWallet
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "مانده حساب (تومان)",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "بستانکار",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (debtType) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        SowdaCheckbox(
                            checked = debtType,
                            onCheckedChange = { debtType = it }
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                SowdaOutlinedTextField(
                    value = debt,
                    onValueChange = { value ->
                        debt = value.filter { char -> char.isDigit() }
                    },
                    visualTransformation = PriceVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = Vazirmatn,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    placeholder = {
                        Text(
                            "0",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Default.AccountBalanceWallet,
                            "Wallet",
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
                    colors = editFieldColors()
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = if (debtType)
                        "این مبلغ به‌عنوان طلب مشتری از شما ثبت می‌شود."
                    else
                        "در صورت نداشتن بدهی، مقدار را ۰ وارد کنید.",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f),
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            // ─── آدرس ───
            EditFormSection(
                title = "آدرس",
                icon = Icons.Default.LocationOn
            ) {
                EditFieldLabel("آدرس فروشگاه (اختیاری)")
                SowdaOutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    textStyle = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = Vazirmatn,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    placeholder = {
                        Text(
                            "آدرس کامل را وارد کنید...",
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = editFieldColors()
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

@Composable
private fun EditFormSection(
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
private fun EditFieldLabel(text: String, required: Boolean = false) {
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
private fun editFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.background,
    unfocusedContainerColor = MaterialTheme.colorScheme.background,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
)
