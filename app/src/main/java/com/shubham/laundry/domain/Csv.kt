package com.shubham.laundry.domain

/** Quotes every cell and stops spreadsheet programs running text as a formula. */
fun csv(rows: List<List<String>>): String = rows.joinToString("") { r ->
    r.joinToString(",") { c ->
        val safe = if (c.firstOrNull() in listOf('=', '+', '-', '@')) "'$c" else c
        "\"" + safe.replace("\"", "\"\"") + "\""
    } + "\r\n"
}
