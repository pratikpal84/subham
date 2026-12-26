package com.shubham.laundry.data
import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class Summary(val today: Long = 0, val month: Long = 0, val orders: Int = 0, val pending: Int = 0, val due: Long = 0)
data class RecentInvoice(val id: Long, val number: String, val customer: String, val total: Long, val status: Status)

@Dao interface DashboardDao {
    @Query("""SELECT
        (SELECT COALESCE(SUM(total),0) FROM Invoice WHERE createdAt >= :day AND createdAt < :nextDay) AS today,
        (SELECT COALESCE(SUM(total),0) FROM Invoice WHERE createdAt >= :month AND createdAt < :nextMonth) AS month,
        (SELECT COUNT(*) FROM Invoice) AS orders,
        (SELECT COUNT(*) FROM Invoice WHERE status != 'DELIVERED') AS pending,
        (SELECT COALESCE(SUM(total),0) FROM Invoice) - (SELECT COALESCE(SUM(amount),0) FROM Payment) AS due""")
    fun summary(day: Long, nextDay: Long, month: Long, nextMonth: Long): Flow<Summary>

    @Query("""SELECT i.id, i.number, c.name AS customer, i.total, i.status FROM Invoice i
        JOIN Customer c ON c.id = i.customerId ORDER BY i.createdAt DESC LIMIT 10""")
    fun recent(): Flow<List<RecentInvoice>>
}
