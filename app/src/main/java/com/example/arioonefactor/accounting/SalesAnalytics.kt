package com.example.arioonefactor.accounting

import com.example.arioonefactor.data.local.db.entities.ReceiptItem

/** All reports share date and return rules; grouping keeps different units separate. */
object SalesAnalytics {
    data class ProductTotal(
        val name: String, val unit: String,
        val soldQuantity: Double, val returnedQuantity: Double,
        val grossSales: Long, val returnedAmount: Long, val profit: Long
    ) {
        val netQuantity get() = soldQuantity - returnedQuantity
        val netSales get() = grossSales - returnedAmount
    }
    data class DayTotal(val day: Int, val grossSales: Long, val grossProfit: Long,
        val returnedAmount: Long, val returnedProfit: Long, val returnedCount: Int)

    fun inMonth(date: String, month: String) = AccountingRules.normalizeDate(date).take(7) == month

    fun shiftMonth(month: String, delta: Int): String {
        val parts = month.split('/').map { it.toInt() }
        val value = parts[0] * 12 + parts[1] - 1 + delta
        return "${(value / 12).toString().padStart(4, '0')}/${(value % 12 + 1).toString().padStart(2, '0')}"
    }

    fun products(items: List<ReceiptItem>, from: String, to: String): List<ProductTotal> = items.asSequence()
        .filter { AccountingRules.normalizeDate(it.date).let { date -> date.isNotEmpty() && date >= from && date <= to } }
        .groupBy { it.productName to it.type }.map { (key, lines) ->
            ProductTotal(key.first, key.second,
                lines.filterNot { it.returned }.sumOf { it.quantity.toDouble() },
                lines.filter { it.returned }.sumOf { it.quantity.toDouble() },
                lines.filterNot { it.returned }.sumOf { it.totalPrice },
                lines.filter { it.returned }.sumOf { it.totalPrice }, lines.sumOf { it.profit })
        }.sortedByDescending { it.netSales }

    fun days(items: List<ReceiptItem>, month: String, dayCount: Int): List<DayTotal> {
        val groups = items.filter { inMonth(it.date, month) }
            .groupBy { AccountingRules.normalizeDate(it.date).takeLast(2).toInt() }
        return (1..dayCount).map { day ->
            val lines = groups[day].orEmpty()
            DayTotal(day, lines.filterNot { it.returned }.sumOf { it.totalPrice },
                lines.filterNot { it.returned }.sumOf { it.profit },
                lines.filter { it.returned }.sumOf { it.totalPrice },
                -lines.filter { it.returned }.sumOf { it.profit }, lines.count { it.returned })
        }
    }
}
