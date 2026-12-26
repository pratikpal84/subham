package com.shubham.laundry.data
import androidx.room.*

data class NameAmount(val name: String, val amount: Long)
data class SaleRow(val number: String, val createdAt: Long, val customer: String, val total: Long, val paid: Long, val status: Status)

@Dao interface ReportDao {
    @Query("""SELECT i.number, i.createdAt, c.name AS customer, i.total, i.status,
        (SELECT COALESCE(SUM(amount),0) FROM Payment WHERE invoiceId = i.id) AS paid
        FROM Invoice i JOIN Customer c ON c.id = i.customerId WHERE i.createdAt >= :from AND i.createdAt < :to ORDER BY i.createdAt""")
    suspend fun sales(from: Long, to: Long): List<SaleRow>
    @Query("SELECT COALESCE(SUM(amount),0) FROM Payment WHERE paidAt >= :from AND paidAt < :to")
    suspend fun collected(from: Long, to: Long): Long
    @Query("SELECT (SELECT COALESCE(SUM(total),0) FROM Invoice) - (SELECT COALESCE(SUM(amount),0) FROM Payment)")
    suspend fun outstanding(): Long
    @Query("""SELECT t.name, SUM(t.totalPaise) AS amount FROM Item t JOIN Invoice i ON i.id = t.invoiceId
        WHERE i.createdAt >= :from AND i.createdAt < :to GROUP BY t.name ORDER BY amount DESC""")
    suspend fun byService(from: Long, to: Long): List<NameAmount>
}
