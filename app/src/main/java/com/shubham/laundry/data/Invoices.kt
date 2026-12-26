package com.shubham.laundry.data
import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class FullInvoice(
    @Embedded val invoice: Invoice,
    @Relation(parentColumn = "customerId", entityColumn = "id") val customer: Customer,
    @Relation(parentColumn = "id", entityColumn = "invoiceId") val items: List<Item>,
    @Relation(parentColumn = "id", entityColumn = "invoiceId") val payments: List<Payment>
)

data class OrderRow(val id: Long, val number: String, val customer: String, val status: Status, val dueAt: Long?, val total: Long, val paid: Long)

@Dao interface InvoiceDao {
    @Query("""SELECT i.id, i.number, c.name AS customer, i.status, i.dueAt, i.total,
        (SELECT COALESCE(SUM(amount),0) FROM Payment WHERE invoiceId = i.id) AS paid
        FROM Invoice i JOIN Customer c ON c.id = i.customerId ORDER BY i.dueAt IS NULL, i.dueAt, i.createdAt""")
    fun orders(): Flow<List<OrderRow>>
    @Query("UPDATE Invoice SET status = :status WHERE id = :id") suspend fun setStatus(id: Long, status: Status)
    @Query("UPDATE Invoice SET dueAt = :dueAt, instructions = :note WHERE id = :id") suspend fun setDetails(id: Long, dueAt: Long?, note: String)

    @Transaction @Query("SELECT * FROM Invoice WHERE id = :id") fun full(id: Long): Flow<FullInvoice?>
}
