package com.example.arioonefactor.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.arioonefactor.utils.GuideDataStore
import com.example.arioonefactor.utils.guide.AppGuide
import com.example.arioonefactor.utils.guide.GuideDialog
import kotlinx.coroutines.launch

/**
 * راهنمای بار اول یک صفحه.
 *
 * فقط یک خط در هر صفحه:
 *     GuideOnce(AppGuide.LEDGER)
 *
 * خودش چک می‌کند قبلاً دیده شده یا نه، و بعد از پایان
 * علامت‌گذاری می‌کند.
 */
@Composable
fun GuideOnce(key: String) {
    val context = LocalContext.current
    val store = remember { GuideDataStore(context) }
    val scope = rememberCoroutineScope()
    val topic = remember(key) { AppGuide.topicOf(key) } ?: return

    // ⭐ initial = false تا قبل از لود شدن DataStore
    //    دیالوگ یک لحظه فلش نزند
    val show by store.getGuideState(key).collectAsState(initial = false)

    if (show) {
        GuideDialog(
            topic = topic,
            onDismiss = { scope.launch { store.setGuideShown(key) } },
            onFinish  = { scope.launch { store.setGuideShown(key) } }
        )
    }
}