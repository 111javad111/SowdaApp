package com.example.arioonefactor.accounting

/** Shared rules; no Android dependency, so financial/date edge cases can be unit tested. */
object AccountingRules {
    fun latinDigits(value: String): String = buildString(value.length) {
        value.forEach { c ->
            append(when (c) {
                in '۰'..'۹' -> '0' + (c - '۰')
                in '٠'..'٩' -> '0' + (c - '٠')
                else -> c
            })
        }
    }

    fun normalizeDate(raw: String?): String {
        val parts = latinDigits(raw.orEmpty().trim().substringBefore(' ')).split('/', '-', '.')
        if (parts.size != 3) return ""
        val year = parts[0].toIntOrNull() ?: return ""
        val month = parts[1].toIntOrNull() ?: return ""
        val day = parts[2].toIntOrNull() ?: return ""
        if (year !in 1..9999 || month !in 1..12 || day !in 1..(if (month <= 6) 31 else 30)) return ""
        return "${year.toString().padStart(4, '0')}/${month.toString().padStart(2, '0')}/${day.toString().padStart(2, '0')}"
    }

    fun netSale(totalPrice: Long, returned: Boolean): Long = if (returned) -totalPrice else totalPrice

    /** Preserve large integer prices; Float multiplication loses units above 16,777,216. */
    fun lineTotal(unitPrice: Long, quantity: Float): Long {
        require(unitPrice >= 0 && quantity.isFinite() && quantity >= 0f)
        return java.math.BigDecimal.valueOf(unitPrice)
            .multiply(java.math.BigDecimal(quantity.toString()))
            .setScale(0, java.math.RoundingMode.DOWN).longValueExact()
    }

    fun percentageAmount(base: Long, percent: Int): Long {
        require(percent in 0..100)
        return java.math.BigDecimal.valueOf(base).multiply(java.math.BigDecimal.valueOf(percent.toLong()))
            .divide(java.math.BigDecimal.valueOf(100), 0, java.math.RoundingMode.DOWN).longValueExact()
    }

    /** Money is an integer in the app's existing unit (toman); never parse via Float. */
    fun positiveMoney(raw: String): Long? = latinDigits(raw).trim().let {
        if (it.isEmpty() || it.any { char -> char !in '0'..'9' }) null
        else it.toLongOrNull()?.takeIf { amount -> amount in 1..1_000_000_000_000L }
    }

    /** RFC 4180 plus spreadsheet-formula injection protection for user-supplied fields. */
    fun csvCell(raw: String): String {
        val safe = if (raw.trimStart().firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r', '\n')) "'$raw" else raw
        return "\"${safe.replace("\"", "\"\"")}\""
    }
}
