package com.shubham.laundry.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shubham.laundry.data.*
import com.shubham.laundry.domain.*
import java.text.DateFormat
import java.time.ZoneId
import java.util.Date
import java.util.TimeZone

fun Status.label() = if (this == Status.READY) "Ready for pickup" else name.lowercase().replaceFirstChar(Char::uppercase)

fun dueText(dueAt: Long?): String = if (dueAt == null) "Not set" else
    DateFormat.getDateInstance().apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(dueAt))

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun DueDate(dueAt: Long?, onPick: (Long?) -> Unit) {
    var show by remember { mutableStateOf(false) }
    OutlinedButton({ show = true }) { Text("Delivery date: ${dueText(dueAt)}") }
    if (show) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueAt)
        DatePickerDialog({ show = false },
            confirmButton = { TextButton({ onPick(state.selectedDateMillis); show = false }) { Text("OK") } },
            dismissButton = { TextButton({ show = false }) { Text("Cancel") } }) { DatePicker(state) }
    }
}

@Composable fun OrdersScreen(modifier: Modifier, open: (Long) -> Unit) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).invoices() }
    val all by remember { dao.orders() }.collectAsStateWithLifecycle(emptyList())
    var filter by rememberSaveable { mutableStateOf<Status?>(null) }
    // "Active" hides delivered orders.
    val list = all.filter { if (filter == null) it.status != Status.DELIVERED else it.status == filter }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf<Status?>(null) + Status.entries) { s ->
                    val name = s?.label() ?: "Active"
                    AssistChip({ filter = s }, { Text(if (filter == s) "✓ $name" else name) })
                }
            }
        }
        if (list.isEmpty()) item { Text("No orders here") }
        items(list, key = { it.id }) { o ->
            val late = o.status != Status.DELIVERED && isOverdue(o.dueAt, System.currentTimeMillis(), ZoneId.systemDefault())
            Card({ open(o.id) }, Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("${o.customer} · ${o.number}") },
                    supportingContent = { Text("${o.status.label()} · Due: ${dueText(o.dueAt)}${if (late) " (OVERDUE)" else ""}") },
                    trailingContent = { Text(paymentStatus(o.total, o.paid)) })
            }
        }
    }
}
