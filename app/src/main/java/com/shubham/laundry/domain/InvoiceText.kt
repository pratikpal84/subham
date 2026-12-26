package com.shubham.laundry.domain

data class PrintRow(val left: String, val right: String = "", val bold: Boolean = false)
data class PrintItem(val name: String, val qtyMilli: Long, val unit: Long, val total: Long)

fun invoiceRows(number: String, date: String, customer: String, mobile: String, items: List<PrintItem>,
                subtotal: Long, discount: Long, tax: Long, total: Long, paid: Long, methods: List<String>, header: List<String> = emptyList()): List<PrintRow> = buildList {
    add(PrintRow("SHUBHAM LAUNDRY", bold = true))
    header.forEach { add(PrintRow(it)) }
    add(PrintRow("Invoice $number")); add(PrintRow("Date: $date")); add(PrintRow(customer)); add(PrintRow(mobile)); add(PrintRow(""))
    items.forEach {
        add(PrintRow(it.name, bold = true))
        add(PrintRow("${it.qtyMilli.toBigDecimal().movePointLeft(3).stripTrailingZeros().toPlainString()} x ${rupees(it.unit)}", rupees(it.total)))
    }
    add(PrintRow(""))
    add(PrintRow("Subtotal", rupees(subtotal)))
    if (discount > 0) add(PrintRow("Discount", "-" + rupees(discount)))
    if (tax > 0) add(PrintRow("GST", rupees(tax)))
    add(PrintRow("Total", rupees(total), true))
    add(PrintRow("Paid", rupees(paid))); add(PrintRow("Balance", rupees(total - paid), true))
    if (methods.isNotEmpty()) add(PrintRow("Paid by: " + methods.distinct().joinToString()))
    add(PrintRow("")); add(PrintRow("Thank you!"))
}
