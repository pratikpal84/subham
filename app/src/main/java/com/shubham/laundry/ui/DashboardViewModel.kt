package com.shubham.laundry.ui
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shubham.laundry.data.*
import com.shubham.laundry.domain.periods
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

data class DashboardState(val summary: Summary = Summary(), val recent: List<RecentInvoice> = emptyList())

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).dashboard()
    private val now = MutableStateFlow(System.currentTimeMillis())
    fun refresh() { now.value = System.currentTimeMillis() }
    val state = now.flatMapLatest {
        val p = periods(it, ZoneId.systemDefault())
        combine(dao.summary(p.dayStart, p.nextDay, p.monthStart, p.nextMonth), dao.recent(), ::DashboardState)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardState())
}
