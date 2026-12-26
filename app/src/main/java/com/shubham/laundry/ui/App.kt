package com.shubham.laundry.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shubham.laundry.domain.rupees

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun LaundryApp(vm: DashboardViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var orderMode by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var billing by rememberSaveable { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(billing && tab == 0) { billing = false }
    var invoiceId by rememberSaveable { mutableStateOf<Long?>(null) }
    LifecycleResumeEffect(Unit) { vm.refresh(); onPauseOrDispose { } }
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1557B0), background = Color(0xFFF7F9FC))) {
        Scaffold(
            topBar = { TopAppBar(title = { Text("SHUBHAM LAUNDRY", fontWeight = FontWeight.Bold) },
                navigationIcon = { androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.shubham.laundry.R.drawable.logo), "Logo", Modifier.padding(horizontal = 12.dp).size(36.dp)) }) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(tab == 0, { tab = 0; billing = false; invoiceId = null }, { Icon(Icons.Filled.Home, null) }, label = { Text("Home") })
                    NavigationBarItem(tab == 1, { tab = 1; invoiceId = null }, { Icon(Icons.Filled.Person, null) }, label = { Text("Customers") })
                    NavigationBarItem(tab == 2, { tab = 2; invoiceId = null }, { Icon(Icons.Filled.ShoppingCart, null) }, label = { Text("Orders") })
                    NavigationBarItem(tab == 3, { tab = 3; invoiceId = null }, { Icon(Icons.Filled.Build, null) }, label = { Text("Services") })
                    NavigationBarItem(tab == 4, { tab = 4; invoiceId = null }, { Icon(Icons.Filled.Settings, null) }, label = { Text("More") })
                }
            }
        ) { pad ->
            val selected = invoiceId
            if (selected != null) {
                androidx.activity.compose.BackHandler { invoiceId = null }
                InvoiceScreen(selected, Modifier.padding(pad)) { invoiceId = null }
            } else if (tab == 1) CustomersScreen(Modifier.padding(pad), { invoiceId = it })
            else if (tab == 2) OrdersScreen(Modifier.padding(pad)) { invoiceId = it }
            else if (tab == 4) MoreScreen(Modifier.padding(pad))
            else if (tab == 3) ServicesScreen(Modifier.padding(pad))
            else if (billing) BillScreen(Modifier.padding(pad), orderMode, { billing = false })
            else LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Stats("Today's revenue" to rupees(s.summary.today), "This month" to rupees(s.summary.month)) }
                item { Stats("Total orders" to "${s.summary.orders}", "Pending orders" to "${s.summary.pending}") }
                item { Stat("Pending customer payments", rupees(s.summary.due), Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button({ orderMode = false; billing = true }, Modifier.weight(1f)) { Text("New Bill") }
                        OutlinedButton({ orderMode = true; billing = true }, Modifier.weight(1f)) { Text("New Order") }
                    }
                }
                item { Text("Recent invoices", style = MaterialTheme.typography.titleMedium) }
                if (s.recent.isEmpty()) item { Text("No invoices yet") }
                items(s.recent, key = { it.id }) {
                    Card({ invoiceId = it.id }, Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = { Text(it.customer) },
                            supportingContent = { Text("${it.number} · ${it.status.name.lowercase().replaceFirstChar(Char::uppercase)}") },
                            trailingContent = { Text(rupees(it.total)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable private fun Stats(a: Pair<String, String>, b: Pair<String, String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Stat(a.first, a.second, Modifier.weight(1f)); Stat(b.first, b.second, Modifier.weight(1f))
    }
}
@Composable private fun Stat(label: String, value: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
