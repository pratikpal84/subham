package com.shubham.laundry.ui
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.shubham.laundry.domain.PrintRow
import java.io.OutputStream

/** widthPt: 595 = A4, 227 = 80mm roll, 164 = 58mm roll. */
fun writePdf(rows: List<PrintRow>, widthPt: Int, out: OutputStream) {
    val a4 = widthPt == 595
    val margin = if (a4) 40f else 8f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = if (a4) 12f else 8f }
    val step = paint.textSize * 1.6f
    // Wrap long text; amounts go on their own line so nothing overlaps.
    val lines = rows.flatMap { r ->
        val parts = mutableListOf<PrintRow>()
        var rest = r.left
        do {
            val n = paint.breakText(rest, true, widthPt - 2 * margin, null).coerceAtLeast(1).coerceAtMost(rest.length)
            parts += PrintRow(rest.take(n), bold = r.bold); rest = rest.drop(n)
        } while (rest.isNotEmpty())
        if (r.right.isNotEmpty()) {
            val last = parts.last()
            if (paint.measureText(last.left + "    " + r.right) <= widthPt - 2 * margin) parts[parts.lastIndex] = last.copy(right = r.right)
            else parts += PrintRow("", r.right, r.bold)
        }
        parts
    }
    val height = if (a4) 842 else (lines.size * step + 2 * margin + step).toInt()
    val perPage = if (a4) ((height - 2 * margin) / step).toInt() else lines.size
    val doc = PdfDocument()
    try {
        lines.chunked(perPage).forEachIndexed { i, chunk ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(widthPt, height, i + 1).create())
            var y = margin + step
            chunk.forEach {
                paint.typeface = if (it.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                paint.textAlign = Paint.Align.LEFT; page.canvas.drawText(it.left, margin, y, paint)
                paint.textAlign = Paint.Align.RIGHT; page.canvas.drawText(it.right, widthPt - margin, y, paint)
                y += step
            }
            doc.finishPage(page)
        }
        doc.writeTo(out)
    } finally { doc.close() }
}
