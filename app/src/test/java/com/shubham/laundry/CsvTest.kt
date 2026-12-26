package com.shubham.laundry
import com.shubham.laundry.domain.csv
import org.junit.Assert.assertEquals
import org.junit.Test

class CsvTest {
    @Test fun escapes() = assertEquals("\"a,b\",\"say \"\"hi\"\"\",\"'=1+1\"\r\n", csv(listOf(listOf("a,b", "say \"hi\"", "=1+1"))))
}
