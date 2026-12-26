package com.shubham.laundry.domain
import java.time.*

fun paymentStatus(total: Long, paid: Long) = when {
    paid >= total -> "Paid"
    paid > 0 -> "Part paid"
    else -> "Unpaid"
}

/** dueAt is UTC midnight of the chosen date (what the date picker returns). Overdue from the next day. */
fun isOverdue(dueAt: Long?, now: Long, zone: ZoneId): Boolean =
    dueAt != null && Instant.ofEpochMilli(dueAt).atZone(ZoneOffset.UTC).toLocalDate()
        .isBefore(Instant.ofEpochMilli(now).atZone(zone).toLocalDate())
