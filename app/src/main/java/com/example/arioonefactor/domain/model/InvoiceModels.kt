package com.example.arioonefactor.domain.model

import java.math.BigDecimal

/**
 * Domain models for the accounting engine. Pure Kotlin — no Android types.
 *
 * Money is ALWAYS integer Toman (`Long`). Quantities and percents are
 * [BigDecimal] parsed from user text; floating point never touches money.
 */

/** One invoice line as entered by the user (before calculation). */
data class InvoiceLineInput(
    /** Null for free-text lines / legacy compatibility. */
    val productId: Int? = null,
    val productName: String,
    val type: String = "",
    /** e.g. grams, kg, pieces — decimal allowed (weight-based goods). */
    val quantity: BigDecimal,
    val unitPriceToman: Long,
    val buyPriceToman: Long = 0L,
    val returned: Boolean = false,
    /**
     * When the caller already computed line profit (legacy wizard UI does, via
     * the product's buy price at edit time), the engine uses it verbatim
     * instead of recomputing from [buyPriceToman]. Sign convention matches the
     * stored legacy value (already negative for returns).
     */
    val knownProfitToman: Long? = null
)

/** A line after engine calculation (persisted snapshot). */
data class ComputedLine(
    val input: InvoiceLineInput,
    val totalToman: Long,
    /** Negative for return lines (matches legacy behaviour). */
    val profitToman: Long
)

/** Discount/tax specification: percent (0..100, decimal allowed) + flat Toman. */
data class PercentAndFlat(
    val percent: BigDecimal = BigDecimal.ZERO,
    val flatToman: Long = 0L
)

/** Fully computed invoice totals. All amounts integer Toman. */
data class InvoiceTotals(
    val lines: List<ComputedLine>,
    /** Σ sale lines − Σ return lines. */
    val baseToman: Long,
    val discountToman: Long,
    val taxToman: Long,
    val wageToman: Long,
    /** base − discount + tax + wage. Never negative (validated). */
    val finalToman: Long,
    val paidToman: Long,
    /** final − paid (≥0 means customer still owes this much). */
    val remainingToman: Long,
    /** Σ line profits (returns contribute negatively). */
    val profitToman: Long
) {
    /** Effect on the customer's denormalised balance when recorded. */
    val customerBalanceEffect: Long get() = finalToman - paidToman
}

/**
 * Payment methods. [legacyLabel] is the exact string the existing app stored
 * in `Receipt.paymentMethod`, so old and new rows stay indistinguishable.
 */
enum class PaymentMethod(val legacyLabel: String) {
    CASH("نقد"),
    CHEQUE("چک"),
    CREDIT("مانده (نسیه)"),
    CARD_POS("کارتخوان"),
    TRANSFER("حواله"),
    OTHER("سایر");

    companion object {
        fun fromLegacyLabel(label: String?): PaymentMethod =
            entries.firstOrNull { it.legacyLabel == label } ?: OTHER
    }
}

enum class InvoiceStatus { ACTIVE, CANCELLED }

enum class CashbookKind { INCOME, EXPENSE }

enum class DebtState {
    DEBTOR,      // balance > 0 — customer owes us
    CREDITOR,    // balance < 0 — we owe the customer
    SETTLED;     // balance == 0

    companion object {
        fun of(balanceToman: Long): DebtState = when {
            balanceToman > 0L -> DEBTOR
            balanceToman < 0L -> CREDITOR
            else -> SETTLED
        }
    }
}

fun BigDecimal.Companion.fromUserText(text: String?): BigDecimal {
    if (text.isNullOrBlank()) return BigDecimal.ZERO
    val cleaned = text
        .map { ch ->
            when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                ',' -> '\u0000' // group separator, dropped below
                else -> ch
            }
        }
        .filter { it != '\u0000' }
        .toString()
        .trim()
        .replace('٫', '.')
        .replace('٬', '.')
    if (cleaned.isEmpty() || cleaned == "." || cleaned == "-") return BigDecimal.ZERO
    return runCatching { BigDecimal(cleaned) }.getOrDefault(BigDecimal.ZERO)
}
