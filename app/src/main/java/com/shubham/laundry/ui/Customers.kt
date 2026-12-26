package com.shubham.laundry.ui
import android.app.Application
import android.database.sqlite.SQLiteConstraintException
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shubham.laundry.data.*
import com.shubham.laundry.domain.*
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).customers()
    val query = MutableStateFlow("")
    val rows = query.flatMapLatest { dao.search(it.trim()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun history(id: Long) = dao.history(id)

    /** Calls done(null) on success, otherwise done(error message). */
    fun save(c: Customer, done: (String?) -> Unit) {
        val name = c.name.trim()
        val mobile = normalizeMobile(c.mobile)
        if (name.isEmpty()) return done("Enter the customer's name")
        if (mobile == null) return done("Enter a valid 10-digit mobile number")
        val clean = c.copy(name = name, mobile = mobile, address = c.address?.trim()?.ifEmpty { null })
        viewModelScope.launch {
            try {
                if (clean.id == 0L) dao.insert(clean) else dao.update(clean)
                done(null)
            } catch (e: SQLiteConstraintException) { done("This mobile number is already saved") }
        }
    }
}

@Composable fun CustomersScreen(modifier: Modifier, openInvoice: (Long) -> Unit, vm: CustomerViewModel = viewModel()) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<Customer?>(null) }
    // Held separately so a new search cannot hide the open customer.
    var opened by remember { mutableStateOf<CustomerRow?>(null) }
    rows.find { it.customer.id == openId }?.let { opened = it }
    val open = opened?.takeIf { it.customer.id == openId }

    BackHandler(openId != null) { openId = null }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (open == null) {
            item { OutlinedTextField(query, { vm.query.value = it }, Modifier.fillMaxWidth(), label = { Text("Search name or mobile") }, singleLine = true) }
            item { Button({ editing = Customer(name = "", mobile = "") }, Modifier.fillMaxWidth()) { Text("Add customer") } }
            if (rows.isEmpty()) item { Text("No customers found") }
            items(rows, key = { it.customer.id }) { r ->
                Card(Modifier.fillMaxWidth().clickable { openId = r.customer.id }) {
                    ListItem(headlineContent = { Text(r.customer.name) }, supportingContent = { Text(r.customer.mobile) },
                        trailingContent = { if (r.due > 0) Text("Due ${rupees(r.due)}") })
                }
            }
        } else {
            item { TextButton({ openId = null }) { Text("Back to customers") } }
            item {
                Text(open.customer.name, style = MaterialTheme.typography.headlineSmall)
                Text(open.customer.mobile)
                open.customer.address?.let { Text(it) }
                Text("Total spending: ${rupees(open.spent)}")
                Text("Outstanding: ${rupees(open.due)}")
                OutlinedButton({ editing = open.customer }) { Text("Edit") }
            }
            item { History(vm, open.customer.id, openInvoice) }
        }
    }
    editing?.let { c -> CustomerDialog(c, vm) { editing = null } }
}

@Composable private fun History(vm: CustomerViewModel, id: Long, openInvoice: (Long) -> Unit) {
    val list by remember(id) { vm.history(id) }.collectAsStateWithLifecycle(emptyList())
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Order history", style = MaterialTheme.typography.titleMedium)
        if (list.isEmpty()) Text("No orders yet")
        list.forEach {
            Text("${it.number} · ${DateFormat.getDateInstance().format(Date(it.createdAt))} · ${it.status.name.lowercase()} · ${rupees(it.total)}", Modifier.clickable { openInvoice(it.id) }.padding(vertical = 8.dp))
        }
    }
}

@Composable internal fun CustomerDialog(c: Customer, vm: CustomerViewModel, close: () -> Unit) {
    var name by remember { mutableStateOf(c.name) }
    var mobile by remember { mutableStateOf(c.mobile) }
    var address by remember { mutableStateOf(c.address.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (c.id == 0L) "Add customer" else "Edit customer") },
        text = {
            Column {
                OutlinedTextField(name, { name = it }, label = { Text("Name") })
                OutlinedTextField(mobile, { mobile = it }, label = { Text("Mobile number") })
                OutlinedTextField(address, { address = it }, label = { Text("Address (optional)") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                saving = true
                vm.save(c.copy(name = name, mobile = mobile, address = address)) {
                    saving = false; error = it; if (it == null) close()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(close) { Text("Cancel") } }
    )
}
