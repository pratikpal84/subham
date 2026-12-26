package com.shubham.laundry
import com.shubham.laundry.domain.*
import java.time.*
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test fun indianGrouping() {
        assertEquals("₹0.05", rupees(5))
        assertEquals("₹999.00", rupees(99900))
        assertEquals("₹1,23,456.78", rupees(12345678))
        assertEquals("₹1,00,00,000.00", rupees(1_000_000_000))
    }
    @Test fun yearEndInIndia() {
        val z = ZoneId.of("Asia/Kolkata")
        fun ms(s: String) = LocalDateTime.parse(s).atZone(z).toInstant().toEpochMilli()
        assertEquals(Periods(ms("2026-12-31T00:00"), ms("2027-01-01T00:00"), ms("2026-12-01T00:00"), ms("2027-01-01T00:00")),
            periods(ms("2026-12-31T23:59"), z))
    }
}
