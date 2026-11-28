package com.example.arioonefactor.ui.screans

import com.example.arioonefactor.ui.components.SowdaRadioButton

import com.example.arioonefactor.ui.components.SowdaSwitch

import androidx.compose.foundation.layout.heightIn

import com.example.arioonefactor.ui.components.SowdaButton
import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaOutlinedButton
import com.example.arioonefactor.ui.components.SowdaOutlinedTextField
import com.example.arioonefactor.ui.components.SowdaSurface
import com.example.arioonefactor.ui.components.SowdaTopAppBar

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.canopas.lib.showcase.IntroShowcase
import com.canopas.lib.showcase.IntroShowcaseScope
import com.example.arioonefactor.R
import com.example.arioonefactor.base.PersianDate
import com.example.arioonefactor.buyManagment.PreferenceManager
import com.example.arioonefactor.data.local.store.AppThemeType
import com.example.arioonefactor.data.local.store.displayNameFa
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.utils.BackupManager
import com.example.arioonefactor.utils.BackupManager.shareBackupFile
import com.example.arioonefactor.utils.FaqItem
import com.example.arioonefactor.utils.GuideDataStore
import com.example.arioonefactor.utils.ModernBottomAppBar
import com.example.arioonefactor.utils.PaperWidth
import com.example.arioonefactor.utils.PurchasePackage
import com.example.arioonefactor.utils.faqCategories
import com.example.arioonefactor.utils.guide.AppGuide
import com.example.arioonefactor.utils.guide.GuideDialog
import com.example.arioonefactor.viewModel.SellerViewModel
import com.example.arioonefactor.viewModel.SettingsViewModel
import com.example.arioonefactor.viewModel.ThemeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Setting(
    navController: NavHostController,
    viewModel: SellerViewModel = hiltViewModel(),
    settingVM: SettingsViewModel = hiltViewModel(),
    themVM: ThemeViewModel = hiltViewModel(),
    date: PersianDate = PersianDate(),
    onBake: () -> Unit = { navController.popBackStack() }
) {
    val isProfileCompleted by viewModel.isProfileCompleted.collectAsState(initial = false)
    val seller by viewModel.seller.collectAsState()
    val type = seller?.type

    var alert by remember { mutableStateOf(false) }

    val notificationEnabled by settingVM.notificationEnabled.collectAsState()
    val discountEnabled by settingVM.discountEnabled.collectAsState()
    val taxEnabled by settingVM.taxEnabled.collectAsState()
    val wageEnabled by settingVM.wageEnabled.collectAsState()

    val context = LocalContext.current
    val currentTheme by themVM.currentTheme.collectAsState()

    val versionName = remember(context) {
        try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName ?: "نامشخص"
        } catch (e: PackageManager.NameNotFoundException) {
            "نامشخص"
        }
    }

    var expanded by remember { mutableStateOf(false) }
    val rotationAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "arrow_rotation"
    )

    val scope = rememberCoroutineScope()
    val prefManager = remember { PreferenceManager(context) }

    var showPurchaseDialog by remember { mutableStateOf(false) }
    var currentCredits by remember { mutableIntStateOf(prefManager.getInvoiceCredits()) }

    val packages = listOf(
        PurchasePackage("بسته ۵۰ عددی", "Receipt50", "۵۰ عدد فاکتور جدید"),
        PurchasePackage("بسته ۱۵۰ عددی", "Receipt150", "۱۵۰ عدد فاکتور جدید"),
        PurchasePackage("بسته ۵۰۰ عددی", "Receipt500", "۵۰۰ عدد فاکتور جدید"),
        PurchasePackage("بسته ۱۰۰۰ عددی", "Receipt1000", "۱۰۰۰ عدد فاکتور جدید")
    )


    val scrollState = rememberScrollState()

    var showGuide by remember { mutableStateOf(false) }


    Scaffold(
            topBar = {
                SowdaTopAppBar(
                    title = { Text("تنظیمات", fontWeight = FontWeight.Bold) },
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
                    ),
                    actions = {
                        SowdaIconButton(onClick = { showGuide = true }) {
                            Icon(
                                Icons.AutoMirrored.Filled.HelpOutline,
                                "راهنما",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            }
        ) { padding ->

            if (showGuide) {
                AppGuide.topicOf(AppGuide.SETTING)?.let {
                    GuideDialog(topic = it, onDismiss = { showGuide = false })
                }
            }

            // ═══════════ دیالوگ خروج ═══════════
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
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .rotate(180f)
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            Text(
                                "پاک‌سازی اطلاعات کسب‌وکار",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                "تمام اطلاعات شما شامل مشتریان، محصولات و فاکتورها پاک می‌شود. آیا مطمئن هستید؟",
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
                                    onClick = { alert = false },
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
                                        scope.launch {
                                            try {
                                                settingVM.logOutAndClearData()
                                                androidx.work.WorkManager.getInstance(context).cancelAllWorkByTag("sowda-shopping-reminders")
                                                androidx.core.app.NotificationManagerCompat.from(context).cancelAll()
                                                // Purchased credits belong to the installation, not the business profile.
                                                prefManager.clearAllPreferences()
                                                context.dataStore.edit { it.clear() }
                                                alert = false
                                                navController.navigate(Screens.Login.rout) {
                                                    popUpTo(navController.graph.id) { inclusive = true }
                                                    launchSingleTop = true
                                                }
                                            } catch (e: Exception) {
                                                android.widget.Toast.makeText(context, "پاک‌سازی انجام نشد؛ دوباره تلاش کنید", android.widget.Toast.LENGTH_LONG).show()
                                            }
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
                                        "پاک‌سازی",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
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

            Box(modifier = Modifier.padding(padding)) {
                Column(
                    modifier = Modifier
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Spacer(Modifier.height(2.dp))

                    // ═══════════ نمایه ═══════════
                    ProfileCard(
                        businessName = seller?.businessName,
                        sellerName = seller?.sellerName,
                        phone = seller?.sellerPhone,
                        joinDate = seller?.date
                            ?: "${date.year}/${date.month}/${date.dayOfMonth}",
                        isWoman = type == false,
                        isNew = seller == null,
                        onEdit = { navController.navigate(Screens.Login.rout) }
                    )

                    // ═══════════ اندازهٔ متن ═══════════
                    SectionLabel("نمایش")

                    val fontScale by settingVM.fontScale.collectAsState()

                    SettingCard(title = "اندازهٔ متن", icon = Icons.Default.TextFields) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "بزرگی نوشته‌های برنامه",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            Text(
                                "${(fontScale * 100).toInt()}٪",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("A", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            SmoothStepSlider(
                                value = fontScale,
                                onValueChange = { settingVM.updateFontScale(it) },
                                valueRange = 0.8f..1.2f,
                                stepCount = 8,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp)
                            )
                            Text("A", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        }

                        SowdaSurface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "کیفیت، تعهد ماست.",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (16 * fontScale).sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "نمونه متن نمایشی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                                )
                            }
                        }
                    }

                    // ═══════════ فیلدهای فاکتور ═══════════
                    SectionLabel("فیلدهای فاکتور")

                    SettingCard(title = "افزودن به فاکتور", icon = Icons.Default.Tune) {
                        SwitchRow(
                            icon = Icons.Default.Discount,
                            title = "تخفیف",
                            subtitle = "افزودن فیلد تخفیف",
                            checked = discountEnabled,
                            onCheckedChange = { settingVM.toggleDiscount(context, it) }
                        )
                        RowDivider()
                        SwitchRow(
                            icon = Icons.Default.Percent,
                            title = "مالیات",
                            subtitle = "افزودن فیلد مالیات",
                            checked = taxEnabled,
                            onCheckedChange = { settingVM.toggleTax(context, it) }
                        )
                        RowDivider()
                        SwitchRow(
                            icon = Icons.Default.Handyman,
                            title = "کارمزد (دستمزد)",
                            subtitle = "افزودن فیلد کارمزد",
                            checked = wageEnabled,
                            onCheckedChange = { settingVM.toggleWage(context, it) }
                        )
                    }

                    // ═══════════ چاپ ═══════════
                    SectionLabel("چاپ")
                    PaperWidthSetting()

                    // ═══════════ پوسته ═══════════
                    SectionLabel("ظاهر برنامه")

                    SettingCard(title = "پوستهٔ برنامه", icon = Icons.Default.Palette) {
                        AppThemeType.entries.forEach { theme ->
                            val isSelected = theme == currentTheme

                            SowdaSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .selectable(
                                        selected = isSelected,
                                        onClick = { themVM.changeTheme(theme) },
                                        role = Role.RadioButton
                                    ),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected)
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                else Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SowdaRadioButton(
                                        selected = isSelected,
                                        onClick = null,
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = theme.displayNameFa,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold
                                        else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // ═══════════ عمومی ═══════════
                    SectionLabel("عمومی")

                    SettingCard(title = "تنظیمات عمومی", icon = Icons.Default.Notifications) {
                        SwitchRow(
                            icon = Icons.Default.Notifications,
                            title = "اعلانات",
                            subtitle = "مدیریت پیام‌ها و هشدارها",
                            checked = notificationEnabled,
                            onCheckedChange = { settingVM.toggleNotification(context, it) }
                        )
                        RowDivider()
                        NavRow(
                            icon = Icons.AutoMirrored.Filled.HelpOutline,
                            title = "راهنمای برنامه",
                            subtitle = "آموزش کامل همهٔ بخش‌ها",
                            onClick = { navController.navigate(Screens.Guide.rout) }
                        )
                    }

                    // ═══════════ پشتیبانی ═══════════
                    SectionLabel("پشتیبانی")

                    SowdaCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.elevatedCardElevation(2.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expanded = !expanded }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconBadge(Icons.AutoMirrored.Filled.Help)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        "راهنما و سؤالات متداول",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    "ArrowDown",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f),
                                    modifier = Modifier
                                        .size(26.dp)
                                        .rotate(rotationAngle)
                                )
                            }

                            AnimatedVisibility(
                                visible = expanded,
                                enter = expandVertically(),
                                exit = shrinkVertically()
                            ) {
                                FaqScreen()
                            }
                        }
                    }


                    // ═══════════ پشتیبان‌گیری ═══════════
                    SectionLabel("پشتیبان‌گیری")

                    BackupRestoreSection(currentCredits = currentCredits) {
                        showPurchaseDialog = true
                    }

                    // ═══════════ خروج ═══════════
                    Spacer(Modifier.height(8.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { alert = true }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                "Logout",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(180f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "پاک‌سازی اطلاعات کسب‌وکار",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        Text(
                            "نسخه $versionName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                        )
                    }

                    Spacer(Modifier.height(90.dp))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 15.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    ModernBottomAppBar(
                        navController = navController,
                        isProfileCompleted = isProfileCompleted
                    )
                }
            }
        }
}

/* ══════════════════════════════════════════════════════════════
 *  کارت نمایه
 * ══════════════════════════════════════════════════════════════ */

@Composable
private fun ProfileCard(
    businessName: String?,
    sellerName: String?,
    phone: String?,
    joinDate: String,
    isWoman: Boolean,
    isNew: Boolean,
    onEdit: () -> Unit
) {
    SowdaCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(3.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Row(verticalAlignment = Alignment.CenterVertically) {

                Box(modifier = Modifier.size(84.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                3.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                CircleShape
                            )
                    ) {
                        Image(
                            painter = painterResource(
                                if (isWoman) R.drawable.women_seller
                                else R.drawable.man_seller
                            ),
                            contentDescription = "SellerImage",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Verified,
                            "Verified",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = businessName ?: "بدون نام تجاری",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(3.dp))
                    ProfileLine("مدیر", sellerName ?: "—")
                    ProfileLine("تماس", phone ?: "—")
                    ProfileLine("عضویت", joinDate)
                }
            }

            Spacer(Modifier.height(14.dp))

            SowdaOutlinedButton(
                onClick = onEdit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    Icons.Default.Edit,
                    "Edit",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isNew) "ثبت اطلاعات" else "ویرایش نمایه",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ProfileLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            maxLines = Int.MAX_VALUE
        )
    }
}

/* ══════════════════════════════════════════════════════════════
 *  اجزای مشترک
 * ══════════════════════════════════════════════════════════════ */

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f),
        modifier = Modifier.padding(start = 6.dp, top = 8.dp)
    )
}

@Composable
private fun SettingCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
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

            content()
        }
    }
}

@Composable
private fun IconBadge(icon: ImageVector) {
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
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                )
            }
        }
        SowdaSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                uncheckedTrackColor = MaterialTheme.colorScheme.onPrimary
            )
        )
    }
}

@Composable
private fun NavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    note: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                )
                note?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            "Open",
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp, horizontal = 46.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    )
}

/* ══════════════════════════════════════════════════════════════
 *  اسلایدر روان با نقطه‌های راهنما
 * ══════════════════════════════════════════════════════════════ */

@Composable
private fun SmoothStepSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    stepCount: Int = 8,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val trackIdle = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    // مقدارهای مجاز (نقطه‌ها)
    val stops = remember(valueRange, stepCount) {
        List(stepCount) { i ->
            valueRange.start +
                    (valueRange.endInclusive - valueRange.start) * i / (stepCount - 1).toFloat()
        }
    }

    // مقدار پیوستهٔ زیر انگشت — مستقل از مقدار ذخیره‌شده
    val liveValue = remember { Animatable(value) }
    var dragging by remember { mutableStateOf(false) }

    // وقتی از بیرون تغییر کرد و دست کاربر روی اسلایدر نیست، نرم برو سر جاش
    LaunchedEffect(value, dragging) {
        if (!dragging && liveValue.value != value) {
            liveValue.animateTo(
                targetValue = value,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val scope = rememberCoroutineScope()
    var lastStop by remember { mutableStateOf(value) }

    Box(modifier = modifier.height(44.dp)) {
        // ── ریل و نقطه‌های راهنما (راست ← چپ) ──
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            val padSide = 14.dp.toPx()
            val usable = size.width - padSide * 2
            val cy = size.height / 2f

            // مبدأ سمت راست است
            val startX = size.width - padSide
            val endX = padSide

            val fraction =
                ((liveValue.value - valueRange.start) /
                        (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)

            // هرچه مقدار بیشتر، دسته بیشتر به چپ می‌رود
            val thumbX = startX - usable * fraction

            // ریل خاکستری (کل مسیر)
            drawLine(
                color = trackIdle,
                start = Offset(startX, cy),
                end = Offset(endX, cy),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
            // ریل پرشده — از راست تا دسته
            drawLine(
                color = primary,
                start = Offset(startX, cy),
                end = Offset(thumbX, cy),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )

            // نقطه‌ها
            stops.forEachIndexed { i, _ ->
                val x = startX - usable * i / (stepCount - 1).toFloat()
                val passed = x >= thumbX - 1f
                drawCircle(
                    color = if (passed) primary else trackIdle,
                    radius = 3.dp.toPx(),
                    center = Offset(x, cy),
                    alpha = if (passed) 0.9f else 1f
                )
            }

            // هالهٔ فشار
            drawCircle(
                color = primary.copy(alpha = 0.16f),
                radius = if (dragging) 20.dp.toPx() else 0f,
                center = Offset(thumbX, cy)
            )
            // دستهٔ اسلایدر
            drawCircle(
                color = primary,
                radius = 11.dp.toPx(),
                center = Offset(thumbX, cy)
            )
        }

        // ── لایهٔ لمس ──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(stops) {
                    val padSide = 14.dp.toPx()

                    // تبدیل معکوس: راست = کمینه، چپ = بیشینه
                    fun xToValue(x: Float): Float {
                        val usable = size.width - padSide * 2
                        val startX = size.width - padSide
                        val f = ((startX - x) / usable).coerceIn(0f, 1f)
                        return valueRange.start +
                                (valueRange.endInclusive - valueRange.start) * f
                    }

                    fun nearestStop(v: Float): Float =
                        stops.minByOrNull { kotlin.math.abs(it - v) } ?: v

                    detectDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            scope.launch {
                                liveValue.snapTo(xToValue(offset.x))
                            }
                        },
                        onDragEnd = {
                            dragging = false
                            val snapped = nearestStop(liveValue.value)
                            lastStop = snapped
                            onValueChange(snapped)
                            scope.launch {
                                liveValue.animateTo(
                                    targetValue = snapped,
                                    animationSpec = spring(
                                        dampingRatio = 0.6f,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        },
                        onDragCancel = {
                            dragging = false
                            scope.launch { liveValue.animateTo(lastStop) }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val raw = xToValue(change.position.x)
                            scope.launch { liveValue.snapTo(raw) }

                            // لرزش خفیف موقع رد شدن از هر نقطه
                            val near = nearestStop(raw)
                            if (near != lastStop &&
                                kotlin.math.abs(near - raw) < 0.02f
                            ) {
                                lastStop = near
                                haptic.performHapticFeedback(
                                    HapticFeedbackType.TextHandleMove
                                )
                            }
                        }
                    )
                }
                .pointerInput(stops) {
                    val padSide = 14.dp.toPx()
                    detectTapGestures { offset ->
                        val usable = size.width - padSide * 2
                        val startX = size.width - padSide
                        val f = ((startX - offset.x) / usable).coerceIn(0f, 1f)
                        val raw = valueRange.start +
                                (valueRange.endInclusive - valueRange.start) * f
                        val snapped = stops.minByOrNull {
                            kotlin.math.abs(it - raw)
                        } ?: raw
                        lastStop = snapped
                        onValueChange(snapped)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            liveValue.animateTo(
                                targetValue = snapped,
                                animationSpec = spring(
                                    dampingRatio = 0.6f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                }
        )
    }
}

/* ══════════════════════════════════════════════════════════════
 *  پشتیبان‌گیری
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun BackupRestoreSection(
    modifier: Modifier = Modifier,
    currentCredits: Int,
    onNoCredit: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val runWithCredit: (() -> Unit) -> Unit = { action ->
        if (currentCredits > 0) action() else onNoCredit()
    }

    var showBackupPasswordDialog by remember { mutableStateOf(false) }
    var showRestorePasswordDialog by remember { mutableStateOf(false) }
    var tempRestoreFile by remember { mutableStateOf<File?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let { selectedUri ->
                coroutineScope.launch(Dispatchers.IO) {
                    try {
                        val tempFile = File(context.cacheDir, "temp_restore.sowda")
                        context.contentResolver.openInputStream(selectedUri)?.use { inputStream ->
                            tempFile.outputStream().use { outputStream ->
                                inputStream.copyTo(outputStream)
                            }
                        }
                        tempRestoreFile = tempFile
                        showRestorePasswordDialog = true
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    )

    if (showBackupPasswordDialog) {
        PasswordDialog(
            title = "رمزگذاری فایل پشتیبان",
            requirePasswordConfirmation = true,
            desc = "یک رمز عبور قوی انتخاب کنید و فراموش نکنید. بکاپ شامل اطلاعات حسابداری، خریدهای کاری و یادآورهاست؛ تصاویر محصولات و اعتبار خریداری‌شده منتقل نمی‌شوند.",
            onConfirm = { userPassword ->
                showBackupPasswordDialog = false
                coroutineScope.launch(Dispatchers.IO) {
                    val backupFile = BackupManager.createBackup(context, userPassword)
                    withContext(Dispatchers.Main) {
                        if (backupFile != null) {
                            Toast.makeText(
                                context,
                                "فایل پشتیبان رمزگذاری و آماده شد.",
                                Toast.LENGTH_SHORT
                            ).show()
                            shareBackupFile(context, backupFile)
                        } else {
                            Toast.makeText(
                                context,
                                "خطا در ایجاد فایل پشتیبان!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            },
            onDismiss = { showBackupPasswordDialog = false }
        )
    }

    if (showRestorePasswordDialog && tempRestoreFile != null) {
        PasswordDialog(
            title = "بازیابی اطلاعات",
            confirmReplacement = true,
            desc = "لطفاً رمز عبوری که هنگام ساخت این فایل پشتیبان وارد کرده بودید را بنویسید.",
            onConfirm = { userPassword ->
                showRestorePasswordDialog = false
                coroutineScope.launch(Dispatchers.IO) {
                    val result =
                        BackupManager.restoreBackup(context, tempRestoreFile!!, userPassword)

                    withContext(Dispatchers.Main) {
                        when (result) {
                            1 -> {
                                Toast.makeText(
                                    context,
                                    "فایل تأیید شد؛ برنامه برای تکمیل بازیابی دوباره راه‌اندازی می‌شود...",
                                    Toast.LENGTH_LONG
                                ).show()
                                tempRestoreFile?.delete()
                                com.example.arioonefactor.base.restartAfterRestore(context)
                            }

                            0 -> {
                                Toast.makeText(context, "رمز اشتباه است یا فایل آسیب‌دیده و نامعتبر است.", Toast.LENGTH_LONG)
                                    .show()
                            }

                            else -> {
                                Toast.makeText(
                                    context,
                                    "خطا در بازیابی! فایل نامعتبر است.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                tempRestoreFile?.delete()
                            }
                        }
                    }
                }
            },
            onDismiss = {
                showRestorePasswordDialog = false
                tempRestoreFile?.delete()
            }
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ActionCard(
            text = "پشتیبان‌گیری",
            subtitle = "ذخیرهٔ اطلاعات",
            icon = Icons.Outlined.Backup,
            onClick = { runWithCredit { showBackupPasswordDialog = true } },
            modifier = Modifier.weight(1f)
        )

        ActionCard(
            text = "بازیابی",
            subtitle = "بازگرداندن فایل",
            icon = Icons.Outlined.RestartAlt,
            onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun ActionCard(
    text: String,
    subtitle: String = "",
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SowdaCard(
        onClick = onClick,
        modifier = modifier.heightIn(min = 125.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 2.dp,
            pressedElevation = 6.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f),
                    maxLines = 3
                )
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  سؤالات متداول
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun FaqScreen() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        faqCategories.forEach { category ->
            Text(
                text = category.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
            )

            category.items.forEach { faq ->
                FaqExpandableCard(faq = faq)
            }
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun FaqExpandableCard(faq: FaqItem) {
    var expanded by remember { mutableStateOf(false) }

    val rotationAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "arrow_rotation"
    )

    SowdaSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(14.dp),
        color = if (expanded)
            MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
        else MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = faq.question,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (expanded) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "باز کردن",
                    tint = if (expanded) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(rotationAngle)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Text(
                    text = faq.answer,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Justify,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
                )
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  دیالوگ رمز
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun PasswordDialog(
    title: String,
    desc: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    requirePasswordConfirmation: Boolean = false,
    confirmReplacement: Boolean = false
) {
    var repeatedPassword by remember { mutableStateOf("") }
    var acknowledged by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var click by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SowdaCard(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )

                Spacer(Modifier.height(16.dp))

                SowdaOutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("رمز عبور") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        SowdaIconButton({ click = !click }) {
                            Icon(
                                if (click) Icons.Default.Visibility
                                else Icons.Default.VisibilityOff,
                                "Visibility",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                            )
                        }
                    },
                    visualTransformation = if (click) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (requirePasswordConfirmation) {
                    Spacer(Modifier.height(16.dp))
                    SowdaOutlinedTextField(repeatedPassword, { repeatedPassword = it }, Modifier.fillMaxWidth(),
                        label = { Text("تکرار رمز عبور") }, singleLine = true,
                        visualTransformation = if (click) VisualTransformation.None else PasswordVisualTransformation(),
                        isError = repeatedPassword.isNotEmpty() && repeatedPassword != password,
                        supportingText = { if (repeatedPassword.isNotEmpty() && repeatedPassword != password) Text("رمزها یکسان نیستند") })
                }
                if (confirmReplacement) {
                    Spacer(Modifier.height(16.dp))
                    Text("بازیابی، اطلاعات فعلی این نسخه از برنامه را جایگزین می‌کند؛ اطلاعات ادغام نمی‌شوند. ابتدا نسخهٔ پشتیبان فعلی را تهیه کنید.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.example.arioonefactor.ui.components.SowdaCheckbox(acknowledged, { acknowledged = it })
                        Text("جایگزینی اطلاعات فعلی را تأیید می‌کنم", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SowdaOutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            "لغو",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    SowdaButton(
                        onClick = { onConfirm(password) },
                        enabled = password.isNotEmpty() && (!requirePasswordConfirmation || password == repeatedPassword) && (!confirmReplacement || acknowledged),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    ) {
                        Text(
                            "تایید",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  عرض کاغذ
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun PaperWidthSetting(
    settingVM: SettingsViewModel = hiltViewModel()
) {
    val paperDots by settingVM.paperWidth.collectAsState()
    val selected = remember(paperDots) { PaperWidth.fromDots(paperDots) }

    SettingCard(title = "عرض کاغذ پرینتر", icon = Icons.Default.Print) {
        Text(
            "اگر فاکتور بریده چاپ شد، عرض را تغییر دهید",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f),
            modifier = Modifier.padding(bottom = 6.dp)
        )

        PaperWidth.entries.forEach { paper ->
            val isSelected = selected == paper

            SowdaSurface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected)
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { settingVM.setPaperWidth(paper.dots) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SowdaRadioButton(
                        selected = isSelected,
                        onClick = { settingVM.setPaperWidth(paper.dots) }
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            paper.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.ExtraBold
                            else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "${paper.dots} نقطه",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                        )
                    }

                    if (paper == PaperWidth.MM_58) {
                        Text(
                            "رایج‌ترین",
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
                    }
                }
            }
        }
    }
}
