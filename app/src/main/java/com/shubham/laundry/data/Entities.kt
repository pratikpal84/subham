package com.shubham.laundry.data
import androidx.room.*

@Entity(indices = [Index("mobile", unique = true), Index("name")])
data class Customer(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val mobile: String, val address: String? = null)

@Entity data class Service(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val pricePaise: Long, val active: Boolean = true)

enum class Status { RECEIVED, WASHING, IRONING, READY, DELIVERED }

/** One row is both the order and its invoice. */
@Entity(
    foreignKeys = [ForeignKey(entity = Customer::class, parentColumns = ["id"], childColumns = ["customerId"])],
    indices = [Index("number", unique = true), Index("customerId"), Index("createdAt")]
)
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0, val number: String = "", val customerId: Long,
    val createdAt: Long, val dueAt: Long?, val instructions: String = "", val status: Status = Status.RECEIVED,
    val subtotal: Long, val discount: Long, val tax: Long, val total: Long
)

/** Name and price are copied so later catalogue edits never change old bills. */
@Entity(foreignKeys = [ForeignKey(entity = Invoice::class, parentColumns = ["id"], childColumns = ["invoiceId"])], indices = [Index("invoiceId")])
data class Item(@PrimaryKey(autoGenerate = true) val id: Long = 0, val invoiceId: Long = 0, val name: String, val qtyMilli: Long, val unitPaise: Long, val totalPaise: Long)

@Entity(foreignKeys = [ForeignKey(entity = Invoice::class, parentColumns = ["id"], childColumns = ["invoiceId"])], indices = [Index("invoiceId")])
data class Payment(@PrimaryKey(autoGenerate = true) val id: Long = 0, val invoiceId: Long, val amount: Long, val method: String, val paidAt: Long)

@Entity data class Counter(@PrimaryKey val prefix: String, val last: Long)
