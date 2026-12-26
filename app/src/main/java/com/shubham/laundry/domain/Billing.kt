package com.shubham.laundry.domain

/** Money is in paise, quantity in thousandths (2.5 kg = 2500), percentages in basis points (18% = 1800). */
data class Line(val qtyMilli: Long, val unitPaise: Long) {
    init { require(qtyMilli > 0) { "Quantity must be above zero" }; require(unitPaise >= 0) { "Price cannot be negative" } }
    val totalPaise: Long = roundDiv(Math.multiplyExact(qtyMilli, unitPaise), 1000)
}
sealed interface Discount {
    data class Fixed(val paise: Long) : Discount
    data class Percent(val bps: Int) : Discount
}
data class Totals(val subtotal: Long, val discount: Long, val tax: Long, val total: Long, val paid: Long) {
    val balance: Long get() = total - paid
}
private fun roundDiv(n: Long, d: Long) = Math.addExact(n, d / 2) / d

fun calculate(lines: List<Line>, discount: Discount = Discount.Fixed(0), taxBps: Int = 0, advance: Long = 0): Totals {
    require(lines.isNotEmpty()) { "Add at least one item" }
    require(taxBps in 0..10_000) { "Invalid tax rate" }
    val sub = lines.fold(0L) { a, l -> Math.addExact(a, l.totalPaise) }
    val off = when (discount) {
        is Discount.Fixed -> discount.paise
        is Discount.Percent -> {
            require(discount.bps in 0..10_000) { "Discount must be 0-100%" }
            roundDiv(Math.multiplyExact(sub, discount.bps.toLong()), 10_000)
        }
    }
    require(off in 0..sub) { "Discount exceeds subtotal" }
    val tax = roundDiv(Math.multiplyExact(sub - off, taxBps.toLong()), 10_000)
    val total = Math.addExact(sub - off, tax)
    require(advance in 0..total) { "Advance must be between zero and the total" }
    return Totals(sub, off, tax, total, advance)
}
