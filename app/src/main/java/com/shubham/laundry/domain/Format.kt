package com.shubham.laundry.domain
import java.time.*

/** Indian digit grouping: 12345678 paise -> ₹1,23,456.78 */
fun rupees(paise: Long): String {
    val a = Math.abs(paise)
    val r = (a / 100).toString()
    val head = r.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
    val grouped = if (head.isEmpty()) r else "$head,${r.takeLast(3)}"
    return (if (paise < 0) "-" else "") + "₹" + grouped + "." + (a % 100).toString().padStart(2, '0')
}

data class Periods(val dayStart: Long, val nextDay: Long, val monthStart: Long, val nextMonth: Long)

fun periods(now: Long, zone: ZoneId): Periods {
    val d = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    fun ms(x: LocalDate) = x.atStartOfDay(zone).toInstant().toEpochMilli()
    val m = d.withDayOfMonth(1)
    return Periods(ms(d), ms(d.plusDays(1)), ms(m), ms(m.plusMonths(1)))
}
