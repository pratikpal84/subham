package com.shubham.laundry
import com.shubham.laundry.domain.parseFixed
import org.junit.Assert.*
import org.junit.Test

class ParseTest {
    @Test fun valid() { assertEquals(1250L, parseFixed("12.5", 2)); assertEquals(2500L, parseFixed("2.5", 3)); assertEquals(700L, parseFixed("7.", 2)) }
    @Test fun invalid() = listOf("", "-1", "1.234", "1,000", "abc", "1e3").forEach { assertNull(parseFixed(it, 2)) }
}
