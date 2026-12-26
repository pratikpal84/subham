package com.shubham.laundry.data
import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao abstract class BillingDao {
    @Insert abstract suspend fun addCustomer(c: Customer): Long
    @Query("SELECT * FROM Customer WHERE name LIKE '%'||:q||'%' OR mobile LIKE '%'||:q||'%' ORDER BY name")
    abstract fun searchCustomers(q: String): Flow<List<Customer>>
    @Query("SELECT * FROM Invoice ORDER BY createdAt DESC LIMIT 20") abstract fun recent(): Flow<List<Invoice>>

    @Query("SELECT last FROM Counter WHERE prefix = :p") abstract suspend fun last(p: String): Long?
    @Upsert abstract suspend fun save(c: Counter)
    @Insert abstract suspend fun insert(i: Invoice): Long
    @Insert abstract suspend fun insert(items: List<Item>)
    @Insert abstract suspend fun insert(p: Payment)
    @Query("SELECT total - (SELECT COALESCE(SUM(amount),0) FROM Payment WHERE invoiceId = :id) FROM Invoice WHERE id = :id")
    abstract suspend fun balance(id: Long): Long?

    @Transaction open suspend fun create(prefix: String, draft: Invoice, items: List<Item>, advance: Long, method: String): Long {
        require(items.isNotEmpty() && advance in 0..draft.total)
        val next = (last(prefix) ?: 0) + 1
        save(Counter(prefix, next))
        val id = insert(draft.copy(id = 0, number = "$prefix-%05d".format(java.util.Locale.ROOT, next)))
        insert(items.map { it.copy(id = 0, invoiceId = id) })
        if (advance > 0) insert(Payment(invoiceId = id, amount = advance, method = method, paidAt = draft.createdAt))
        return id
    }

    @Transaction open suspend fun pay(id: Long, amount: Long, method: String, at: Long) {
        val due = requireNotNull(balance(id)) { "Invoice not found" }
        require(amount in 1..due) { "Payment must not exceed the balance" }
        insert(Payment(invoiceId = id, amount = amount, method = method, paidAt = at))
    }
}

// Never add destructive migration: existing invoices must survive updates.
@Database(entities = [Customer::class, Service::class, Invoice::class, Item::class, Payment::class, Counter::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun billing(): BillingDao
    abstract fun reports(): ReportDao
    abstract fun invoices(): InvoiceDao
    abstract fun services(): ServiceDao
    abstract fun customers(): CustomerDao
    abstract fun dashboard(): DashboardDao
    companion object {
        @Volatile private var db: AppDatabase? = null
        fun close() = synchronized(this) { db?.close(); db = null }
        fun get(c: Context) = db ?: synchronized(this) {
            db ?: Room.databaseBuilder(c.applicationContext, AppDatabase::class.java, "laundry.db").build().also { db = it }
        }
    }
}
