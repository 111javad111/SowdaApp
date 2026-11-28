package com.example.arioonefactor.ui.screans

import com.example.arioonefactor.ui.components.sowdaRelief

import androidx.compose.foundation.layout.heightIn

import com.example.arioonefactor.ui.components.SowdaButton
import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaOutlinedButton
import com.example.arioonefactor.ui.components.SowdaOutlinedTextField


import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneEnabled
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.utils.LoginQuestion
import com.example.arioonefactor.viewModel.SellerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Login(
    viewModel: SellerViewModel = hiltViewModel(),
    navController: NavHostController,
    onBake: () -> Unit = { navController.popBackStack() }
) {
    val context = LocalContext.current

    val seller by viewModel.seller.collectAsState()

    var name by remember { mutableStateOf("") }
    var business by remember { mutableStateOf("") }
    var phon by remember { mutableStateOf("") }
    var cn by remember { mutableStateOf("") }
    var iban by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var man by remember { mutableStateOf(false) }


    var isLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(seller) {
        if (!isLoaded && seller != null) {
            seller!!.let { s ->
                name = s.sellerName
                business = s.businessName
                phon = s.sellerPhone
                cn = s.sellerCN
                iban = s.sellerIBAN
                address = s.address
                man = s.type
            }
            isLoaded = true
        }
    }

    // متغیر نین اضافه شد چون در متد متد کارهای ویومدل استفاده شده بود
    var nin by remember { mutableStateOf("") }

    var alert by remember { mutableStateOf(false) }
    var number by remember { mutableIntStateOf(0) }

    var isMovingForward by remember { mutableStateOf(true) }

    val question = remember {
        listOf(
            LoginQuestion(
                "مدیر فروشگاه",
                "مثال : جواد زمانی",
                Icons.Default.Person,
                "Person",
                "نام مدیر را به فارسی وارد کنید!"
            ),
            LoginQuestion(
                "نام تجاری",
                "مثال : فروشگاه زمانی",
                Icons.Default.Store,
                "Store",
                "نام تجاری هویت فروشگاه شماست."
            ),
            LoginQuestion(
                "شماره تماس",
                "مثال : ...0912",
                Icons.Default.PhoneEnabled,
                "",
                "راه ارتباطی مشتری با فروشنده."
            ),
            LoginQuestion(
                "شماره کارت",
                "مثال : ...6063",
                Icons.Default.CreditCard,
                "PhoneEnabled",
                "برای پرداخت به موقع"
            ),
            LoginQuestion(
                "شماره شبا",
                "...IR0400",
                Icons.Default.AccountBalance,
                "AccountBalance",
                "برای پرداخت های بزرگ بدون IR وارد کن."
            ),
            LoginQuestion(
                "آدرس فروشگاه",
                "مثال : تهران٬موولوی...",
                Icons.Default.LocationOn,
                "LocationOn",
                "بزار مشتری بدونه کجایی!"
            ),
            LoginQuestion("جنسیت", "آقا یا خانم", Icons.Default.Person, "Person", "از کدوم گروهی؟؟")
        )
    }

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
                            Icons.Default.PersonAdd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        if (seller == null) "ثبت مدیریت جدید" else "ویرایش اطلاعات مدیریت",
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
                                if (seller == null) {

                                    viewModel.addSeller(
                                        name,
                                        business,
                                        nin,
                                        phon,
                                        cn,
                                        iban,
                                        man,
                                        address
                                    )
                                } else {
                                    seller?.let {

                                        val newSeller = seller?.copy(
                                            sellerName = name,
                                            businessName = business,
                                            sellerNIN = nin,
                                            sellerPhone = phon,
                                            sellerCN = cn,
                                            sellerIBAN = iban,
                                            type = man,
                                            address = address
                                        )
                                        viewModel.updateSeller(newSeller!!)
                                    }
                                }
                                // ریست کردن فرم
                                name = ""; business = ""; nin = ""; phon = ""; cn = ""; iban =
                                ""; address = ""; man = false
                                alert = false
                                navController.navigate(Screens.Setting.rout) {
                                    popUpTo(Screens.Setting.rout) {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }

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

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(end = 16.dp, start = 16.dp, top = 65.dp)
            .imePadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))

        // هدر صفحه
        Column(
            Modifier
                .fillMaxWidth()
                .sowdaRelief(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(10.dp, 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SowdaIconButton(onClick = { onBake() }) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        "ArrowBack",
                        Modifier.size(30.dp),
                        MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    "ثبت اطلاعات فروشگاه",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    Icons.Default.Business,
                    "BusinessInformation",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(50.dp)
                        .background(MaterialTheme.colorScheme.onPrimary, CircleShape)
                        .padding(10.dp)
                )
            }
        }

        Spacer(Modifier.height(70.dp))

        // بخش بدنه بر اساس مرحله جاری به همراه انیمیشن چپ و راست
        AnimatedContent(
            targetState = number,
            transitionSpec = {
                if (isMovingForward) {
                    // انیمیشن برای رفتن به سوال بعدی (ورود از راست، خروج از چپ)
                    slideInHorizontally { width -> width } + fadeIn() togetherWith
                            slideOutHorizontally { width -> -width } + fadeOut()
                } else {
                    // انیمیشن برای برگشتن به سوال قبلی (ورود از چپ، خروج از راست)
                    slideInHorizontally { width -> -width } + fadeIn() togetherWith
                            slideOutHorizontally { width -> width } + fadeOut()
                }
            },
            label = "FormNavigationAnimation"
        ) { targetNumber ->

            val currentTextValue = when (targetNumber) {
                0 -> name
                1 -> business
                2 -> phon
                3 -> cn
                4 -> iban
                5 -> address
                else -> if (man) "آقا" else "خانم"
            }

            LoginBody(
                data = question[targetNumber],
                value = currentTextValue,
                isGenderQuestion = (targetNumber == 6),
                isMan = man,
                onGenderChanged = { man = it },
                onValueChange = { newValue ->
                    when (targetNumber) {
                        0 -> name = newValue
                        1 -> business = newValue
                        2 -> phon = newValue
                        3 -> cn = newValue
                        4 -> iban = newValue
                        5 -> address = newValue
                    }
                }
            )
        }

        Spacer(Modifier.height(70.dp))

        // شمارنده و اندیکاتور دایره‌ای پویای صفحه
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "سوال ${number + 1} از ۷",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(7) { index ->
                    Icon(
                        imageVector = if (index == number) Icons.Default.Circle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = "Dot",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp) // مقدار دلخواه برای فاصله دایره‌ها
                    )
                }
            }
        }

        Spacer(Modifier.height(70.dp))

        // دکمه‌های ناوبری پایینی
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // دکمه قبلی
            SowdaCard(
                onClick = {
                    if (number > 0) {
                        isMovingForward = true
                        number -= 1
                    } else {
                        Toast.makeText(context, "سوال اول هستید!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.elevatedCardElevation(2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "سوال قبلی",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // دکمه بعدی / تکمیل
            SowdaCard(
                onClick = {
                    if (number < 6) {
                        isMovingForward = false
                        number += 1
                    } else {
                        alert = true
                    }
                },
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.elevatedCardElevation(2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (number == 6) "کامل شد" else "سوال بعدی",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

    }
}

@Composable
fun LoginBody(
    data: LoginQuestion,
    value: String,
    isGenderQuestion: Boolean = false,
    isMan: Boolean = false,
    onGenderChanged: (Boolean) -> Unit = {},
    onValueChange: (String) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 288.dp)
            .sowdaRelief(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
            .padding(24.dp, 20.dp),
        verticalArrangement = Arrangement.SpaceAround,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            data.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        if (isGenderQuestion) {
            // اگر سوال جنسیت بود، به جای تکست فیلد دوتا دکمه بگذارید
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SowdaButton(
                    onClick = { onGenderChanged(true) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor =
                            if (isMan) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Text(
                        "آقا",
                        color = if (isMan) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                    )
                }
                SowdaButton(
                    onClick = { onGenderChanged(false) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!isMan) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Text(
                        "خانم",
                        color = if (!isMan) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            // فیلد متنی معمولی برای بقیه سوالات
            SowdaOutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = MaterialTheme.typography.titleMedium,
                placeholder = {
                    Text(
                        data.textBox,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                leadingIcon = {
                    Icon(
                        data.iconBox,
                        data.iconDes,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f),
                        modifier = Modifier.size(35.dp)
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                )
            )
        }

        Text(
            data.des,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}











