package com.shubham.laundry
import com.shubham.laundry.domain.normalizeMobile
import org.junit.Assert.*
import org.junit.Test

class MobileTest {
    @Test fun acceptsCommonForms() = listOf("9876543210", "+91 98765 43210", "919876543210", "098765-43210")
        .forEach { assertEquals("9876543210", normalizeMobile(it)) }
    @Test fun keepsNumberStartingWith91() = assertEquals("9123456789", normalizeMobile("9123456789"))
    @Test fun rejectsInvalid() = listOf("", "12345", "1234567890", "98765432101", "98765abcde")
        .forEach { assertNull(normalizeMobile(it)) }
}
