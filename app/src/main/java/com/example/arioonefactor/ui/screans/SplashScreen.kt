package com.example.arioonefactor.ui.screans

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.ui.components.sowda.toFaDigits
import com.example.arioonefactor.ui.theme.sowda.LocalSowdaSurfaces
import com.example.arioonefactor.ui.theme.sowda.neuPressed
import com.example.arioonefactor.ui.theme.sowda.neuRaised
import com.example.arioonefactor.viewModel.BuyerViewModel
import com.example.arioonefactor.viewModel.SellerViewModel
import kotlinx.coroutines.delay

/**
 * Sowda 2.0 splash — Stitch `sowda_launch_screen` ("Sculpted Ledger" emblem):
 * raised outer plate → inset well → blue brand gem, offline badge on top,
 * encrypted-database note + version pill at the bottom.
 *
 * Routing (first-run gate): a truly empty install (no seller profile AND no
 * customers yet) goes to the business-setup wizard (Login); everyone else
 * lands on the dashboard exactly as before.
 */
@Composable
fun CustomSplashScreen(
    onNavigationComplete: (route: String) -> Unit,
    sellerViewModel: SellerViewModel = hiltViewModel(),
    buyerViewModel: BuyerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val surfaces = LocalSowdaSurfaces.current

    val seller by sellerViewModel.seller.collectAsState()
    val buyers by buyerViewModel.buyers.collectAsState()

    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.0.0"
        }.getOrDefault("2.0.0")
    }

    val alphaAnim = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(0.85f) }

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(1f, animationSpec = tween(durationMillis = 700))
        scaleAnim.animateTo(
            1f,
            animationSpec = tween(durationMillis = 700)
        )
        delay(1400)
        val destination = if (seller == null && buyers.isEmpty()) {
            Screens.Login.rout
        } else {
            Screens.AdminDashboard.rout
        }
        onNavigationComplete(destination)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaces.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .alpha(alphaAnim.value)
                .scale(scaleAnim.value)
                .padding(horizontal = 32.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top: offline local badge (inset pill)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .neuPressed(surfaces, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.secondary)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "حسابداری محلی و آفلاین",
                    style = MaterialTheme.typography.labelMedium,
                    color = surfaces.textHelper
                )
            }

            Spacer(Modifier.weight(1f))

            // Centre emblem: raised plate → inset well → blue ledger gem
            Box(
                modifier = Modifier
                    .size(128.dp)
                    .neuRaised(surfaces, RoundedCornerShape(34.dp), elevation = 14f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .neuPressed(surfaces, RoundedCornerShape(26.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(surfaces.primaryGradientTop, surfaces.primaryGradientBottom)
                                ),
                                RoundedCornerShape(20.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.MenuBook,
                            contentDescription = "سودا",
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(
                "سودا",
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                color = surfaces.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "مدیریت فروش و حساب مشتریان",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = surfaces.textHelper
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "سریع • بی‌نیاز از اینترنت • امن",
                style = MaterialTheme.typography.bodySmall,
                color = surfaces.textHelper
            )

            Spacer(Modifier.weight(1f))

            // Bottom: encryption note + version pill
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Lock,
                    contentDescription = null,
                    tint = surfaces.textHelper,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "پایگاه‌داده رمزنگاری‌شده اختصاصی",
                    style = MaterialTheme.typography.bodySmall,
                    color = surfaces.textHelper
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .neuPressed(surfaces, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    "نسخه ${versionName.toFaDigits()}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = surfaces.textHelper
                )
            }
        }
    }
}
