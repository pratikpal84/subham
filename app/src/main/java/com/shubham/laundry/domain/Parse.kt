package com.shubham.laundry.domain

/** "12.5" with 2 places -> 1250. Null if not a plain non-negative number within the limit. */
fun parseFixed(text: String, places: Int): Long? {
    val t = text.trim()
    if (!Regex("[0-9]{1,9}(\\.[0-9]{0,$places})?").matches(t)) return null
    return t.toBigDecimal().movePointRight(places).longValueExact()
}
