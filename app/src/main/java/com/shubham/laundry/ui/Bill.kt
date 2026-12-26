package com.shubham.laundry.ui
import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shubham.laundry.data.*
import com.shubham.laundry.domain.*
import kotlinx.coroutines.launch

data class Draft(val name: String = "", val qty: String = "1", val price: String = "")

class BillViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    val services = db.services().all()
    var customer by mutableStateOf<Customer?>(null)
    val rows = mutableStateListOf<Draft>()
    var discount by mutableStateOf("")
    var percent by mutableStateOf(false)
    var gst by mutableStateOf("")
    var advance by mutableStateOf("")
    var method by mutableStateOf("Cash")
    var error by mutableStateOf<String?>(null)
    var dueAt by mutableStateOf<Long?>(null)
    var note by mutableStateOf("")
    var saving by mutableStateOf(false); private set

    private fun number(text: String, places: Int, label: String, blank: Long? = null): Long =
        requireNotNull(if (text.isBlank()) blank else parseFixed(text, places)) { "Check $label" }

    fun build(): Pair<Totals, List<Item>> {
        val items = rows.map {
            require(it.name.isNotBlank()) { "Enter every item name" }
            val line = Line(number(it.qty, 3, "quantity"), number(it.price, 2, "price"))
            Item(name = it.name.trim(), qtyMilli = line.qtyMilli, unitPaise = line.unitPaise, totalPaise = line.totalPaise)
        }
        val d = number(discount, 2, "discount", 0)
        require(!percent || d <= 10_000) { "Discount must be 0-100%" }
        val tax = number(gst, 2, "GST %", 0)
        require(tax <= 10_000) { "Invalid tax rate" }
        val totals = calculate(items.map { Line(it.qtyMilli, it.unitPaise) },
            if (percent) Discount.Percent(d.toInt()) else Discount.Fixed(d), tax.toInt(), number(advance, 2, "advance", 0))
        return totals to items
    }

    fun save(done: () -> Unit) {
        if (saving) return
        val who = customer ?: run { error = "Select a customer"; return }
        val (t, items) = runCatching { build() }.getOrElse { error = it.message; return }
        saving = true
        viewModelScope.launch {
            runCatching {
                val draft = Invoice(customerId = who.id, createdAt = System.currentTimeMillis(), dueAt = dueAt, instructions = note.trim(),
                    subtotal = t.subtotal, discount = t.discount, tax = t.tax, total = t.total)
                db.billing().create(prefs(getApplication<Application>()).getString("prefix", "").orEmpty().ifBlank { "SL" }, draft, items, t.paid, method)
            }.onSuccess {
                customer = null; rows.clear(); discount = ""; gst = ""; advance = ""; method = "Cash"; error = null; dueAt = null; note = ""
                done()
            }.onFailure { error = "Could not save the bill. Try again." }
            saving = false
        }
    }
    fun saveService(s: Service) = viewModelScope.launch { db.services().save(s) }
}

@Composable private fun Field(value: String, label: String, onChange: (String) -> Unit) =
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true)

@Composable fun BillScreen(modifier: Modifier, isOrder: Boolean, done: () -> Unit, vm: BillViewModel = viewModel(), cvm: CustomerViewModel = viewModel()) {
    val services by vm.services.collectAsStateWithLifecycle(emptyList())
    val matches by cvm.rows.collectAsStateWithLifecycle()
    val query by cvm.query.collectAsStateWithLifecycle()
    var newCustomer by remember { mutableStateOf(false) }
    LaunchedEffect(isOrder) { if (isOrder) { vm.discount = ""; vm.gst = "" } else { vm.dueAt = null; vm.note = "" } }
    val result = runCatching { vm.build() }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text(if (isOrder) "New order (take in clothes)" else "New bill (counter billing)", style = MaterialTheme.typography.headlineSmall) }
        item {
            var open by remember { mutableStateOf(false) }
            Box {
                OutlinedButton({ open = true }, Modifier.fillMaxWidth()) { Text(vm.customer?.let { "${it.name} · ${it.mobile}" } ?: "Select customer ▾") }
                DropdownMenu(open, { open = false }) {
                    OutlinedTextField(query, { cvm.query.value = it }, Modifier.padding(horizontal = 12.dp), label = { Text("Search name or mobile") }, singleLine = true)
                    DropdownMenuItem({ Text("+ New customer") }, { open = false; newCustomer = true })
                    matches.take(20).forEach {
                        DropdownMenuItem({ Text("${it.customer.name} · ${it.customer.mobile}") }, { vm.customer = it.customer; cvm.query.value = ""; open = false })
                    }
                }
            }
        }
        item {
            var open by remember { mutableStateOf(false) }
            Box {
                OutlinedButton({ open = true }, Modifier.fillMaxWidth()) { Text("Add service ▾") }
                DropdownMenu(open, { open = false }) {
                    services.forEach { v ->
                        DropdownMenuItem({ Text("${v.name}  ${rupees(v.pricePaise)}") }, {
                            vm.rows.add(Draft(v.name, "1", v.pricePaise.toBigDecimal().movePointLeft(2).toPlainString())); open = false })
                    }
                    DropdownMenuItem({ Text("+ Custom item") }, { vm.rows.add(Draft()); open = false })
                }
            }
        }
        itemsIndexed(vm.rows) { i, r ->
            Card {
                Column(Modifier.padding(12.dp)) {
                    Field(r.name, "Item") { vm.rows[i] = r.copy(name = it) }
                    Field(r.qty, "Quantity") { vm.rows[i] = r.copy(qty = it) }
                    Field(r.price, "Unit price ₹") { vm.rows[i] = r.copy(price = it) }
                    result.getOrNull()?.let { Text("Total ${rupees(it.second[i].totalPaise)}") }
                    TextButton({ vm.rows.removeAt(i) }) { Text("Remove") }
                }
            }
        }
        item {
            if (!isOrder) {
            Field(vm.discount, if (vm.percent) "Discount %" else "Discount ₹") { vm.discount = it }
            TextButton({ vm.percent = !vm.percent; vm.discount = "" }) { Text(if (vm.percent) "Use ₹ discount" else "Use % discount") }
            Field(vm.gst, "GST % (optional)") { vm.gst = it }
            }
            Field(vm.advance, "Advance paid ₹") { vm.advance = it }
            if (isOrder) {
                DueDate(vm.dueAt) { vm.dueAt = it }
                Field(vm.note, "Special instructions") { vm.note = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Cash", "UPI", "Card").forEach { m -> TextButton({ vm.method = m }) { Text(if (vm.method == m) "✓ $m" else m) } }
            }
            result.fold(
                { (t, _) -> Text("Subtotal ${rupees(t.subtotal)}\nDiscount ${rupees(t.discount)}\nGST ${rupees(t.tax)}\nTotal ${rupees(t.total)}\nBalance ${rupees(t.balance)}", style = MaterialTheme.typography.titleMedium) },
                { Text(it.message.orEmpty()) })
            vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button({ vm.save(done) }, Modifier.fillMaxWidth(), enabled = !vm.saving && result.isSuccess) { Text(if (isOrder) "Save order" else "Save bill") }
        }
    }
    if (newCustomer) CustomerDialog(Customer(name = "", mobile = ""), cvm) { newCustomer = false }
}

@Composable fun ServicesScreen(modifier: Modifier, vm: BillViewModel = viewModel()) {
    val list by vm.services.collectAsStateWithLifecycle(emptyList())
    var edit by remember { mutableStateOf(Service(name = "", pricePaise = 0)) }
    var price by remember { mutableStateOf("") }
    var removing by remember { mutableStateOf<Service?>(null) }
    val paise = parseFixed(price, 2)
    fun clear() { edit = Service(name = "", pricePaise = 0); price = "" }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(if (edit.id == 0L) "Add service" else "Edit service", style = MaterialTheme.typography.headlineSmall)
            Field(edit.name, "Service name") { edit = edit.copy(name = it) }
            Field(price, "Price ₹") { price = it }
            Button({ vm.saveService(edit.copy(name = edit.name.trim(), pricePaise = paise!!)); clear() }, Modifier.fillMaxWidth(),
                enabled = edit.name.isNotBlank() && paise != null) { Text(if (edit.id == 0L) "Add" else "Update") }
            if (edit.id != 0L) TextButton({ clear() }) { Text("Cancel edit") }
        }
        if (list.isEmpty()) item { Text("No services yet") }
        items(list, key = { it.id }) { v ->
            Card(Modifier.fillMaxWidth()) {
                ListItem(headlineContent = { Text(v.name) }, supportingContent = { Text(rupees(v.pricePaise)) },
                    trailingContent = {
                        Row {
                            TextButton({ edit = v; price = v.pricePaise.toBigDecimal().movePointLeft(2).toPlainString() }) { Text("Edit") }
                            TextButton({ removing = v }) { Text("Remove") }
                        }
                    })
            }
        }
    }
    removing?.let { v ->
        AlertDialog(onDismissRequest = { removing = null }, title = { Text("Remove ${v.name}?") }, text = { Text("Old bills will not change.") },
            confirmButton = { TextButton({ vm.saveService(v.copy(active = false)); if (edit.id == v.id) clear(); removing = null }) { Text("Remove") } },
            dismissButton = { TextButton({ removing = null }) { Text("Cancel") } })
    }
}
