package com.shubham.laundry
import com.shubham.laundry.domain.*
import org.junit.Assert.*
import org.junit.Test

class BillingTest {
    private val lines = listOf(Line(2500, 4000), Line(3000, 1500)) // 100.00 + 45.00
    @Test fun percentDiscountTaxAdvance() {
        val t = calculate(lines, Discount.Percent(1000), 1800, 5000)
        assertEquals(listOf(14500L, 1450L, 2349L, 15399L, 10399L), listOf(t.subtotal, t.discount, t.tax, t.total, t.balance))
    }
    @Test fun fixedDiscount() = assertEquals(14000L, calculate(lines, Discount.Fixed(500)).total)
    @Test fun roundsHalfUp() = assertEquals(2L, Line(500, 3).totalPaise)
    @Test fun rejectsBadInput() {
        listOf<() -> Any>(
            { calculate(emptyList()) }, { calculate(lines, Discount.Fixed(20000)) },
            { calculate(lines, advance = 20000) }, { Line(0, 100) }, { Line(1000, -1) }
        ).forEach { assertThrows(IllegalArgumentException::class.java) { it() } }
    }
}
