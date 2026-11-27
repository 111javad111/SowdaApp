import com.example.arioonefactor.accounting.AccountingRules as Rules

fun main() {
    var checks = 0
    fun expect(expected: Any?, actual: Any?) {
        check(expected == actual) { "Expected $expected, got $actual" }
        checks++
    }
    expect(100000001L, Rules.lineTotal(100000001L, 1f))
    expect(250L, Rules.lineTotal(100L, 2.5f))
    expect(33L, Rules.lineTotal(101L, 0.33f))
    expect(true, runCatching { Rules.lineTotal(Long.MAX_VALUE, 2f) }.isFailure)
    expect(true, runCatching { Rules.lineTotal(1, Float.NaN) }.isFailure)
    expect(1000000L, Rules.percentageAmount(100000001L, 1))
    expect(99L, Rules.percentageAmount(199L, 50))
    expect(-99L, Rules.percentageAmount(-199L, 50))
    expect(80L, Rules.netSale(100, false) + Rules.netSale(20, true))
    expect(-20L, Rules.netSale(20, true))
    expect(0L, Rules.netSale(100, false) + Rules.netSale(100, true))
    listOf("1405/2/5", "۱۴۰۵/۲/۵", "١٤٠٥-٢-٥ 12:00", " 1405.2.5 ").forEach { expect("1405/02/05", Rules.normalizeDate(it)) }
    listOf(null, "", "1405", "1405/0/5", "1405/13/5", "1405/7/31", "1405/2/0", "abc/2/3", "1405/1/1/2").forEach { expect("", Rules.normalizeDate(it)) }
    expect(123456789012L, Rules.positiveMoney("۱۲۳۴۵۶۷۸۹۰۱۲"))
    expect(123L, Rules.positiveMoney("١٢٣"))
    listOf("", "0", "-1", "1.5", "1e6", "9223372036854775808", "1000000000001", "1,000").forEach { expect(null, Rules.positiveMoney(it)) }
    expect("\"hello,\"\"world\"\"\nnext\"", Rules.csvCell("hello,\"world\"\nnext"))
    listOf("=1+1", "+cmd", "-cmd", "@SUM(A1)", "  =1", "\t=1").forEach { expect(true, Rules.csvCell(it).startsWith("\"'")) }
    expect("\"عنوان\"", Rules.csvCell("عنوان"))
    println("PASS: $checks accounting/date/CSV checks")
}
