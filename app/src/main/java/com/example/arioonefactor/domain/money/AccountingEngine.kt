package com.example.arioonefactor.domain.money

import com.example.arioonefactor.domain.model.ComputedLine
import com.example.arioonefactor.domain.model.InvoiceLineInput
import com.example.arioonefactor.domain.model.InvoiceTotals
import com.example.arioonefactor.domain.model.PercentAndFlat
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Centralised, deterministic invoice arithmetic — the single source of truth
 * for every Toman figure the app persists or displays.
 *
 * Business rules (frozen from the legacy app, see docs/PHASE1_AUDIT.md §13):
 *  - base      = Σ sale line totals − Σ return line totals
 *  - discount  = percent% of base (HALF_UP) + flat
 *  - tax       = percent% of base (pre-discount) + flat
 *  - wage      = flat add-on
 *  - final     = base − discount + tax + wage     (must be ≥ 0)
 *  - remaining = final − paid                     (may be negative = overpaid/credit)
 *  - line profit = lineTotal − round(buyPrice × qty); returns negate profit
 *
 * Rounding POLICY CHANGE vs legacy: legacy used Float + truncation; v2.0 uses
 * BigDecimal + HALF_UP to whole Toman. Per-line drift is at most 1 Toman on
 * fractional quantities. Money is integer Toman everywhere — never Float.
 */
object AccountingEngine {

    sealed interface Result {
        data class Ok(val totals: InvoiceTotals) : Result
        data class Error(val error: InvoiceError) : Result
    }

    enum class InvoiceError {
        EMPTY_INVOICE,
        INVALID_QUANTITY,
        INVALID_UNIT_PRICE,
        INVALID_PERCENT,
        NEGATIVE_FLAT_AMOUNT,
        DISCOUNT_EXCEEDS_BASE,
        FINAL_NEGATIVE,
        PAID_NEGATIVE
    }

    /** round(unitPrice × quantity) to whole Toman, HALF_UP. */
    fun lineTotal(quantity: BigDecimal, unitPriceToman: Long): Long =
        (quantity.multiply(BigDecimal.valueOf(unitPriceToman)))
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()

    /** round(base × percent / 100) to whole Toman, HALF_UP. */
    fun percentOf(baseToman: Long, percent: BigDecimal): Long =
        BigDecimal.valueOf(baseToman)
            .multiply(percent)
            .divide(BigDecimal(100), 0, RoundingMode.HALF_UP)
            .toLong()

    fun computeLine(line: InvoiceLineInput): ComputedLine {
        val total = lineTotal(line.quantity, line.unitPriceToman)
        val profit = line.knownProfitToman ?: run {
            val cost = lineTotal(line.quantity, line.buyPriceToman)
            val grossProfit = total - cost
            if (line.returned) -grossProfit else grossProfit
        }
        return ComputedLine(
            input = line,
            totalToman = total,
            profitToman = profit
        )
    }

    fun compute(
        lines: List<InvoiceLineInput>,
        discount: PercentAndFlat = PercentAndFlat(),
        tax: PercentAndFlat = PercentAndFlat(),
        wageToman: Long = 0L,
        paidToman: Long = 0L
    ): Result {
        if (lines.isEmpty()) return Result.Error(InvoiceError.EMPTY_INVOICE)

        for (line in lines) {
            if (line.quantity.signum() <= 0) return Result.Error(InvoiceError.INVALID_QUANTITY)
            if (line.unitPriceToman < 0L) return Result.Error(InvoiceError.INVALID_UNIT_PRICE)
        }
        if (!validPercent(discount.percent) || !validPercent(tax.percent)) {
            return Result.Error(InvoiceError.INVALID_PERCENT)
        }
        if (discount.flatToman < 0L || tax.flatToman < 0L || wageToman < 0L) {
            return Result.Error(InvoiceError.NEGATIVE_FLAT_AMOUNT)
        }
        if (paidToman < 0L) return Result.Error(InvoiceError.PAID_NEGATIVE)

        val computed = lines.map(::computeLine)
        val salesTotal = computed.filter { !it.input.returned }.sumOf { it.totalToman }
        val returnsTotal = computed.filter { it.input.returned }.sumOf { it.totalToman }
        val base = salesTotal - returnsTotal

        val discountAmount = percentOf(base, discount.percent) + discount.flatToman
        if (discountAmount > base) return Result.Error(InvoiceError.DISCOUNT_EXCEEDS_BASE)

        val taxAmount = percentOf(base, tax.percent) + tax.flatToman
        val final = base - discountAmount + taxAmount + wageToman
        if (final < 0L) return Result.Error(InvoiceError.FINAL_NEGATIVE)

        return Result.Ok(
            InvoiceTotals(
                lines = computed,
                baseToman = base,
                discountToman = discountAmount,
                taxToman = taxAmount,
                wageToman = wageToman,
                finalToman = final,
                paidToman = paidToman,
                remainingToman = final - paidToman,
                profitToman = computed.sumOf { it.profitToman }
            )
        )
    }

    private fun validPercent(p: BigDecimal): Boolean =
        p.signum() >= 0 && p.compareTo(BigDecimal(100)) <= 0
}
