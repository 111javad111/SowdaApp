package com.example.arioonefactor.ui.screans

import com.example.arioonefactor.ui.components.sowdaRelief
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.pm.PackageManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arioonefactor.R
import com.example.arioonefactor.navigation.Screens
import kotlinx.coroutines.delay

@Composable
fun CustomSplashScreen(onNavigationComplete: (route: String) -> Unit) {
    val context = LocalContext.current

    val versionName = remember(context) {
        try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName ?: "1.0.0"
        } catch (e: PackageManager.NameNotFoundException) {
            "1.0.0"
        }
    }

    val color1 = MaterialTheme.colorScheme.background
    val color2 = MaterialTheme.colorScheme.background.copy(alpha = 0.8f)

    // انیمیشن‌ها
    val alphaAnim = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(0.8f) } // شروع از اندازه کوچک‌تر

    LaunchedEffect(key1 = true) {
        // اجرای همزمان انیمیشن شفافیت و بزرگ‌نمایی
        alphaAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000)
        )
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800)
        )

        delay(1500) // مکث نهایی
        onNavigationComplete(Screens.AdminDashboard.rout)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                // گرادینت ملایم برای پس‌زمینه (مشابه کدی که برای وکتور نوشتم)
                brush = Brush.verticalGradient(
                    colors = listOf(color1, color2)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .alpha(alphaAnim.value)
                .scale(scaleAnim.value)
        ) {
            // لوگوی برنامه (یکی از آیکون‌های ۳ بعدی که ساختی را اینجا قرار بده)
            // فرض می‌کنیم نام فایل لوگوی شما logo_app_3d باشد
            Image(
                painter = painterResource(id = R.drawable.sevda_combo), // نام فایل را چک کن
                contentDescription = "Sevda Logo",
                modifier = Modifier
                    .size(160.dp)
                    .sowdaRelief(RoundedCornerShape(32.dp)) // اندازه لوگو را کمی بزرگتر کردم تا ۳ بعدی بودن مشخص شود
                    .padding(bottom = 16.dp)
            )

            // نام برند
            Text(
                text = "سودا",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 32.sp,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.onSurface // رنگ زغالی شیک
            )

            Spacer(modifier = Modifier.height(4.dp))

            // نسخه برنامه (دقیقاً زیر نام برنامه)
            Text(
                text = "نسخه $versionName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(24.dp))

            // شعار کوتاه (اختیاری)
            Text(
                text = "مدیریت هوشمند فاکتور و فروش",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}
