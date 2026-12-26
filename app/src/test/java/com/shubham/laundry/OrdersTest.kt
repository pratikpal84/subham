package com.shubham.laundry
import com.shubham.laundry.domain.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class OrdersTest {
    @Test fun payment() = assertEquals(listOf("Unpaid", "Part paid", "Paid"), listOf(0L, 5L, 10L).map { paymentStatus(10, it) })
    @Test fun overdueStartsNextDayInIndia() {
        val z = ZoneId.of("Asia/Kolkata")
        val due = Instant.parse("2026-12-22T00:00:00Z").toEpochMilli()
        fun at(s: String) = LocalDateTime.parse(s).atZone(z).toInstant().toEpochMilli()
        assertFalse(isOverdue(due, at("2026-12-22T23:59"), z))
        assertTrue(isOverdue(due, at("2026-12-23T00:00"), z))
        assertFalse(isOverdue(null, at("2026-12-23T00:00"), z))
    }
}
