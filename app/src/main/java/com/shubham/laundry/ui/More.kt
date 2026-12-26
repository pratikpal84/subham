package com.shubham.laundry.ui
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shubham.laundry.data.AppDatabase
import com.shubham.laundry.domain.*
import java.io.File
import java.text.DateFormat
import java.time.*
import java.util.Date
import kotlinx.coroutines.*

fun prefs(c: Context) = c.getSharedPreferences("shop", Context.MODE_PRIVATE)
fun shopHeader(c: Context): List<String> = listOf("address" to "", "phone" to "Phone: ", "gstin" to "GSTIN: ")
    .mapNotNull { (k, label) -> prefs(c).getString(k, "").orEmpty().takeIf { it.isNotBlank() }?.let { label + it } }

private fun backup(c: Context, out: java.io.OutputStream) {
    // Move recent changes from the write-ahead log into the main file before copying.
    AppDatabase.get(c).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use {
        check(it.moveToFirst() && it.getInt(0) == 0)
    }
    c.getDatabasePath("laundry.db").inputStream().use { it.copyTo(out) }
}

private fun restore(c: Context, input: java.io.InputStream) {
    val target = c.getDatabasePath("laundry.db")
    val temp = File(target.parentFile, "restore.tmp")
    temp.outputStream().use { input.copyTo(it) }
    SQLiteDatabase.openDatabase(temp.path, null, SQLiteDatabase.OPEN_READWRITE).use { d ->
        check(d.version == 1)
        d.rawQuery("PRAGMA integrity_check", null).use { check(it.moveToFirst() && it.getString(0) == "ok") }
        d.rawQuery("SELECT COUNT(*) FROM sqlite_master WHERE name IN ('Customer','Service','Invoice','Item','Payment','Counter')", null)
            .use { check(it.moveToFirst() && it.getInt(0) == 6) }
    }
    File(c.filesDir, "before-restore.db").outputStream().use { backup(c, it) }
    AppDatabase.close()
    listOf("-wal", "-shm").forEach { File(target.path + it).delete() }
    check(temp.renameTo(target))
}

@Composable fun MoreScreen(modifier: Modifier) {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var report by remember { mutableStateOf<List<PrintRow>>(emptyList()) }
    var table by remember { mutableStateOf("") }
    var restoreFrom by remember { mutableStateOf<android.net.Uri?>(null) }

    fun write(uri: android.net.Uri?, block: (java.io.OutputStream) -> Unit) {
        if (uri == null) return
        scope.launch {
            message = runCatching { withContext(Dispatchers.IO) { c.contentResolver.openOutputStream(uri, "wt")!!.use(block) } }
                .fold({ "Saved" }, { "Could not save the file" })
        }
    }
    val saveBackup = rememberLauncherForActivityResult(CreateDocument("application/octet-stream")) { write(it) { o -> backup(c, o) } }
    val saveCsv = rememberLauncherForActivityResult(CreateDocument("text/csv")) { write(it) { o -> o.write(("\uFEFF" + table).toByteArray()) } }
    val savePdf = rememberLauncherForActivityResult(CreateDocument("application/pdf")) { write(it) { o -> writePdf(report, 595, o) } }
    val pick = rememberLauncherForActivityResult(OpenDocument()) { restoreFrom = it }

    fun load(title: String, from: LocalDate) = scope.launch {
        val zone = ZoneId.systemDefault()
        val start = from.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = LocalDate.now().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val dao = AppDatabase.get(c).reports()
        val sales = dao.sales(start, end)
        report = buildList {
            add(PrintRow("$title report", bold = true))
            add(PrintRow("Orders", "${sales.size}"))
            add(PrintRow("Sales", rupees(sales.sumOf { it.total })))
            add(PrintRow("Payments collected", rupees(dao.collected(start, end))))
            add(PrintRow("Outstanding (all time)", rupees(dao.outstanding())))
            add(PrintRow("Orders by status", bold = true))
            sales.groupBy { it.status }.forEach { add(PrintRow(it.key.label(), "${it.value.size}")) }
            add(PrintRow("Service revenue (before discount and GST)", bold = true))
            dao.byService(start, end).forEach { add(PrintRow(it.name, rupees(it.amount))) }
        }
        fun money(p: Long) = p.toBigDecimal().movePointLeft(2).toPlainString()
        table = csv(listOf(listOf("Invoice", "Date", "Customer", "Total", "Paid", "Balance", "Status")) + sales.map {
            listOf(it.number, DateFormat.getDateInstance().format(Date(it.createdAt)), it.customer, money(it.total), money(it.paid), money(it.total - it.paid), it.status.label())
        })
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Reports", style = MaterialTheme.typography.titleLarge)
        Row {
            TextButton({ load("Daily", LocalDate.now()) }) { Text("Today") }
            TextButton({ load("Weekly", LocalDate.now().minusDays(6)) }) { Text("7 days") }
            TextButton({ load("Monthly", LocalDate.now().withDayOfMonth(1)) }) { Text("This month") }
        }
        if (report.isNotEmpty()) {
            report.forEach { Text("${it.left}  ${it.right}") }
            Row {
                TextButton({ savePdf.launch("report.pdf") }) { Text("Save PDF") }
                TextButton({ saveCsv.launch("sales.csv") }) { Text("Save CSV") }
            }
        }
        HorizontalDivider()
        Text("Shop details", style = MaterialTheme.typography.titleLarge)
        listOf("address" to "Address", "phone" to "Phone", "gstin" to "GSTIN (optional)", "prefix" to "Invoice prefix (default SL)").forEach { (key, label) ->
            var v by remember { mutableStateOf(prefs(c).getString(key, "").orEmpty()) }
            OutlinedTextField(v, { new ->
                v = if (key == "prefix") new.filter { it.isLetterOrDigit() }.take(6).uppercase() else new
                prefs(c).edit().putString(key, v).apply()
            }, Modifier.fillMaxWidth(), label = { Text(label) })
        }
        HorizontalDivider()
        Text("Backup", style = MaterialTheme.typography.titleLarge)
        Text("Save a backup every day to Google Drive or another phone.")
        Button({ saveBackup.launch("laundry-backup-${LocalDate.now()}.db") }, Modifier.fillMaxWidth()) { Text("Back up now") }
        OutlinedButton({ pick.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) { Text("Restore backup") }
        Text(message)
    }
    restoreFrom?.let { uri ->
        AlertDialog(onDismissRequest = { restoreFrom = null }, title = { Text("Replace all data?") },
            text = { Text("Current customers and bills will be replaced by the backup.") },
            dismissButton = { TextButton({ restoreFrom = null }) { Text("Cancel") } },
            confirmButton = { TextButton({
                restoreFrom = null
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { c.contentResolver.openInputStream(uri)!!.use { restore(c, it) } } }
                        .onSuccess {
                            // Restart so every screen reads the restored database.
                            c.startActivity(Intent.makeRestartActivityTask(c.packageManager.getLaunchIntentForPackage(c.packageName)!!.component))
                            Runtime.getRuntime().exit(0)
                        }
                        .onFailure { message = "This file is not a valid backup" }
                }
            }) { Text("Restore") } })
    }
}
