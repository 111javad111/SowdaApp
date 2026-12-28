package com.example.arioonefactor.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.arioonefactor.ui.screans.Login
import com.example.arioonefactor.ui.screans.Receipts
import com.example.arioonefactor.ui.screans.AddCustomer
import com.example.arioonefactor.ui.screans.AddProduct
import com.example.arioonefactor.ui.screans.CustomSplashScreen
import com.example.arioonefactor.ui.screans.CustomerDetails
import com.example.arioonefactor.ui.screans.CustomerList
import com.example.arioonefactor.ui.screans.InvoiceScreen
import com.example.arioonefactor.ui.screans.ProductDetails
import com.example.arioonefactor.ui.screans.ProductList
import com.example.arioonefactor.ui.screans.ReceiptPreview
import com.example.arioonefactor.ui.screans.SellChart
import com.example.arioonefactor.ui.screans.Setting
import com.example.arioonefactor.ui.screans.UpdateCustomer
import com.example.arioonefactor.ui.screans.UpdateProduct
import com.example.arioonefactor.ui.screans.SowdaDashboardScreen
import com.example.arioonefactor.ui.screans.SowdaCashbookScreen
import com.example.arioonefactor.ui.screans.SowdaCashbookEntryScreen
import com.example.arioonefactor.ui.screans.SowdaPurchaseScreen
import com.example.arioonefactor.ui.screans.SowdaReminderScreen
import com.example.arioonefactor.ui.screans.SowdaProductReportScreen
import com.example.arioonefactor.domain.model.CashbookKind


import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.arioonefactor.ui.screans.AccountDetails
import com.example.arioonefactor.ui.screans.GuideScreen

// گرفتن مسیر (Route) فعلی
@Composable
fun getCurrentRoute(navController: NavHostController): String? {
    val backStackEntry by navController.currentBackStackEntryAsState()
    return backStackEntry?.destination?.route
}

// ⭐ Modifier کشیدن انگشت
@Composable
fun Modifier.swipeToNavigate(
    navController: NavHostController,
    currentRoute: String?
): Modifier {
    // لیست ۵ صفحه اصلی شما (مهم: به همین ترتیب)
    val mainRoutes = listOf(
        Screens.Setting.rout,          // تنظیمات
        Screens.Receipts.rout,        // فاکتورها
        Screens.AdminDashboard.rout,  // خانه
        Screens.CustomerList.rout,    // مشتریان
        Screens.ProductList.rout,     // محصولات
    )

    val currentIndex = mainRoutes.indexOf(currentRoute)
    var screenWidth = remember { mutableIntStateOf(1) }

    // اگه تو صفحه فرعی هستیم (مثل جزئیات فاکتور)، کشیدن رو غیرفعال کن
    if (currentIndex == -1) return this

    return this
        .onSizeChanged { screenWidth.intValue = it.width }
        .pointerInput(currentRoute) {
            var totalDrag = 0f
            detectHorizontalDragGestures(
                onDragStart = { totalDrag = 0f },
                onHorizontalDrag = { change, dragAmount ->
                    totalDrag += dragAmount
                    change.consume()
                },
                onDragEnd = {
                    val threshold = screenWidth.value / 4f // کشیدن به اندازه یک‌چهارم صفحه
                    when {
                        // 👈 کشیدن به راست = برگشت به قبلی
                        totalDrag > threshold && currentIndex > 0 -> {
                            navController.navigate(mainRoutes[currentIndex - 1]) {
                                launchSingleTop = true
                                restoreState = true
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                            }
                        }
                        // 👉 کشیدن به چپ = رفتن به بعدی
                        totalDrag < -threshold && currentIndex < mainRoutes.lastIndex -> {
                            navController.navigate(mainRoutes[currentIndex + 1]) {
                                launchSingleTop = true
                                restoreState = true
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                            }
                        }
                    }
                }
            )
        }
}


@Composable
fun SetupNavigation() {

    val navController = rememberNavController()

    val currentRoute = getCurrentRoute(navController)

    Box(
        Modifier
            .fillMaxSize()
            .swipeToNavigate(navController, currentRoute)
    ){
        NavHost(
            navController = navController,
            startDestination = Screens.Splash.rout,
            enterTransition = { fadeIn(animationSpec = tween(800)) },
            exitTransition = { fadeOut(animationSpec = tween(800)) }

        ) {



            composable(route = Screens.Splash.rout) {
                CustomSplashScreen(onNavigationComplete = { route ->
                    navController.navigate(route) {
                        popUpTo(Screens.Splash.rout) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                })
            }

            composable(
                route = Screens.Login.rout
            ) {
                Login(navController = navController)
            }

            composable(
                route = Screens.AdminDashboard.rout
            ) {
                SowdaDashboardScreen(navController = navController)
            }

            composable(
                route = Screens.ProductList.rout
            ) {
                ProductList(navController = navController)
            }

            composable(
                route = "${Screens.ProductDetails.rout}/{id}",
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) {
                val id = it.arguments?.getInt("id")!!
                ProductDetails(
                    navController = navController,
                    id = id
                )
            }
            composable(
                route = "${Screens.UpdateProduct.rout}/{id}",
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) {
                val id = it.arguments?.getInt("id")!!
                UpdateProduct(
                    navController = navController,
                    id = id
                )
            }
            composable(
                route = Screens.AddProduct.rout
            ) {
                AddProduct(navController = navController)
            }
            composable(
                route = Screens.CustomerList.rout
            ) {
                CustomerList(navController = navController)
            }
            composable(
                route = "${Screens.CustomerDetails.rout}/{id}",
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) {
                val id = it.arguments?.getInt("id")!!
                CustomerDetails(
                    navController = navController,
                    id = id
                )
            }

            composable(
                route = "${Screens.AccountDetails.rout}/{id}",
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) {
                val id = it.arguments?.getInt("id")!!
                AccountDetails(
                    navController = navController,
                    id = id
                )
            }

            composable(
                route = "${Screens.UpdateCustomer.rout}/{id}",
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) {
                val id = it.arguments?.getInt("id")!!
                UpdateCustomer(
                    navController = navController,
                    id = id
                )
            }
            composable(
                route = Screens.AddCustomer.rout
            ) {
                AddCustomer(navController = navController)
            }
            composable(
                route = Screens.CreateInvoice.rout
            ) {
                InvoiceScreen(navController = navController)
            }
            composable(
                route = Screens.Receipts.rout
            ) {
                Receipts(navController = navController)
            }
            composable(
                route = Screens.Setting.rout
            ) {
                Setting(
                    navController = navController
                )
            }
            composable(
                route = "${Screens.ReceiptPreview.rout}/{id}",
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) {
                val id = it.arguments?.getInt("id")!!
                ReceiptPreview(
                    navController = navController,
                    id = id
                )
            }

            composable(
                route = Screens.SellChart.rout
            ) {
                SellChart(navController = navController)
            }

            composable(route = Screens.Guide.rout) {
                GuideScreen(navController = navController)
            }

            // ── Sowda 2.0 destinations ──
            composable(route = Screens.Cashbook.rout) {
                SowdaCashbookScreen(navController = navController)
            }

            composable(
                route = "${Screens.CashbookEntry.rout}/{kind}",
                arguments = listOf(
                    navArgument("kind") {
                        type = NavType.StringType
                        defaultValue = "INCOME"
                    }
                )
            ) {
                val kindStr = it.arguments?.getString("kind") ?: "INCOME"
                val kind = runCatching { CashbookKind.valueOf(kindStr) }
                    .getOrDefault(CashbookKind.INCOME)
                SowdaCashbookEntryScreen(
                    navController = navController,
                    initialKind = kind
                )
            }

            composable(route = Screens.Purchases.rout) {
                SowdaPurchaseScreen(navController = navController)
            }

            composable(route = Screens.Reminders.rout) {
                SowdaReminderScreen(navController = navController)
            }

            composable(route = Screens.ProductReport.rout) {
                SowdaProductReportScreen(navController = navController)
            }
        }
    }

}