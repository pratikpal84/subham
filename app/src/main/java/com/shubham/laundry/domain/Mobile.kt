package com.shubham.laundry.domain

/** Returns the 10-digit Indian mobile number, or null if invalid. */
fun normalizeMobile(input: String): String? {
    var s = input.filterNot { it == ' ' || it == '-' }
    s = when {
        s.startsWith("+91") -> s.drop(3)
        s.length == 12 && s.startsWith("91") -> s.drop(2)
        s.length == 11 && s.startsWith("0") -> s.drop(1)
        else -> s
    }
    return s.takeIf { Regex("[6-9][0-9]{9}").matches(it) }
}
