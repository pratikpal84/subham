package com.shubham.laundry.data
import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class CustomerRow(@Embedded val customer: Customer, val spent: Long, val due: Long)

@Dao interface CustomerDao {
    @Query("""SELECT c.*,
        (SELECT COALESCE(SUM(total),0) FROM Invoice WHERE customerId = c.id) AS spent,
        (SELECT COALESCE(SUM(total),0) FROM Invoice WHERE customerId = c.id)
          - (SELECT COALESCE(SUM(p.amount),0) FROM Payment p JOIN Invoice i ON i.id = p.invoiceId WHERE i.customerId = c.id) AS due
        FROM Customer c WHERE instr(lower(c.name), lower(:q)) > 0 OR instr(c.mobile, :q) > 0 ORDER BY c.name COLLATE NOCASE""")
    fun search(q: String): Flow<List<CustomerRow>>
    @Query("SELECT * FROM Invoice WHERE customerId = :id ORDER BY createdAt DESC") fun history(id: Long): Flow<List<Invoice>>
    @Insert suspend fun insert(c: Customer)
    @Update suspend fun update(c: Customer)
}
