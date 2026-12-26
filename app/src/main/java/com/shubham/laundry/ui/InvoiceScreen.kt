package com.shubham.laundry.ui
import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shubham.laundry.data.AppDatabase
import com.shubham.laundry.data.Status
import com.shubham.laundry.domain.*
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

@Composable fun InvoiceScreen(id: Long, modifier: Modifier, back: () -> Unit) {
    val context = LocalContext.current
    val db = remember { AppDatabase.get(context) }
    val scope = rememberCoroutineScope()
    val full by remember(id) { db.invoices().full(id) }.collectAsStateWithLifecycle(null)
    var width by remember { mutableStateOf(595) }
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("Cash") }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val f = full ?: return
    val v = f.invoice
    val paid = f.payments.sumOf { it.amount }
    val rows = invoiceRows(v.number, DateFormat.getDateInstance().format(Date(v.createdAt)), f.customer.name, f.customer.mobile,
        f.items.map { PrintItem(it.name, it.qtyMilli, it.unitPaise, it.totalPaise) },
        v.subtotal, v.discount, v.tax, v.total, paid, f.payments.map { it.method }, shopHeader(context))
    val saver = rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
        if (uri != null) message = runCatching { context.contentResolver.openOutputStream(uri)!!.use { writePdf(rows, width, it) } }
            .fold({ "PDF saved" }, { "Could not save the PDF" })
    }
    fun share() = runCatching {
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val file = File(dir, "invoice-${v.id}.pdf")
        file.outputStream().use { writePdf(rows, width, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri("", uri)
        context.startActivity(Intent.createChooser(send, "Share invoice"))
    }.onFailure { message = "Could not share the PDF" }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(back) { Text("Back") }
        Text("Order: ${v.status.label()} · ${paymentStatus(v.total, paid)}", style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Status.entries) { s ->
                AssistChip({ scope.launch { db.invoices().setStatus(v.id, s) } }, { Text(if (s == v.status) "✓ ${s.label()}" else s.label()) })
            }
        }
        DueDate(v.dueAt) { scope.launch { db.invoices().setDetails(v.id, it, v.instructions) } }
        var note by remember(v.instructions) { mutableStateOf(v.instructions) }
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Special instructions") })
        if (note != v.instructions) TextButton({ scope.launch { db.invoices().setDetails(v.id, v.dueAt, note.trim()) } }) { Text("Save instructions") }
        HorizontalDivider()
        rows.forEach { Text(if (it.right.isEmpty()) it.left else "${it.left}    ${it.right}") }
        Row { listOf("A4" to 595, "80mm" to 227, "58mm" to 164).forEach { (n, w) -> TextButton({ width = w }) { Text(if (w == width) "✓ $n" else n) } } }
        Button({ share() }, Modifier.fillMaxWidth()) { Text("Share PDF") }
        OutlinedButton({ saver.launch("${v.number.replace('/', '-')}.pdf") }, Modifier.fillMaxWidth()) { Text("Save PDF") }
        if (paid < v.total) {
            OutlinedTextField(amount, { amount = it }, label = { Text("Payment received ₹") })
            Row { listOf("Cash", "UPI", "Card").forEach { m -> TextButton({ method = m }) { Text(if (m == method) "✓ $m" else m) } } }
            Button(enabled = !busy, onClick = {
                val paise = parseFixed(amount, 2)
                if (paise == null || paise < 1 || paise > v.total - paid) message = "Enter an amount up to ${rupees(v.total - paid)}"
                else {
                    busy = true
                    scope.launch {
                        runCatching { db.billing().pay(v.id, paise, method, System.currentTimeMillis()) }
                            .onSuccess { amount = ""; message = "Payment recorded" }
                            .onFailure { message = "Could not record the payment" }
                        busy = false
                    }
                }
            }) { Text("Record payment") }
        }
        message?.let { Text(it) }
    }
}
