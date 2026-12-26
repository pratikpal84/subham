package com.shubham.laundry
import com.shubham.laundry.domain.*
import org.junit.Assert.*
import org.junit.Test

class InvoiceTextTest {
    @Test fun showsAmountsAndHidesZeroTax() {
        val r = invoiceRows("SL-00001", "d", "A", "m", listOf(PrintItem("Wash", 2500, 4000, 10000)),
            10000, 1000, 0, 9000, 5000, listOf("Cash", "Cash"))
        assertTrue(PrintRow("2.5 x ₹40.00", "₹100.00") in r)
        assertTrue(PrintRow("Balance", "₹40.00", true) in r)
        assertTrue(PrintRow("Paid by: Cash") in r)
        assertFalse(r.any { it.left == "GST" })
    }
}
