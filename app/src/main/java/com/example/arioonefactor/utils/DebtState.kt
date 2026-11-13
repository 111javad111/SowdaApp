package com.example.arioonefactor.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color

/* رنگ‌های ثابت مالی — هماهنگ با بقیهٔ اپ */
val DebtRed = Color(0xFFC62828)
val CreditGreen = Color(0xFF2E7D32)

/**
 * وضعیت حساب مشتری.
 *
 * چون سه حالت داریم، Boolean کافی نیست.
 * enum هم برچسب می‌دهد هم رنگ، و `when` رویش کامل بررسی می‌شود.
 */
enum class DebtState(val label: String) {
    /** بدهی مثبت — مشتری به ما بدهکار است */
    DEBTOR("بدهکار"),

    /** بدهی منفی — ما به مشتری بدهکاریم */
    CREDITOR("بستانکار"),

    /** صفر */
    SETTLED("تسویه شده");

    val isDebtor: Boolean get() = this == DEBTOR
    val isCreditor: Boolean get() = this == CREDITOR
    val isSettled: Boolean get() = this == SETTLED

    /** رنگ متناسب — داخل Composable صدا بزن */
    val color: Color
        @Composable @ReadOnlyComposable
        get() = when (this) {
            DEBTOR -> DebtRed
            CREDITOR -> CreditGreen
            SETTLED -> MaterialTheme.colorScheme.primary
        }

    /** رنگ کم‌رنگ برای پس‌زمینهٔ بج */
    val softColor: Color
        @Composable @ReadOnlyComposable
        get() = color.copy(alpha = 0.12f)
}

/** تبدیل مبلغ به وضعیت */
val Long.debtState: DebtState
    get() = when {
        this > 0L -> DebtState.DEBTOR
        this < 0L -> DebtState.CREDITOR
        else -> DebtState.SETTLED
    }

/* ── میان‌برها، اگر نخواهی هر بار debtState بنویسی ── */

val Long.debtLabel: String
    get() = debtState.label

val Long.debtColor: Color
    @Composable @ReadOnlyComposable
    get() = debtState.color

/** مبلغ بدون علامت — برای نمایش */
val Long.absAmount: Long
    get() = kotlin.math.abs(this)
