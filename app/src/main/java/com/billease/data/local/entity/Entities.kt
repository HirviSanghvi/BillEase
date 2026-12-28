package com.billease.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "shops")
data class ShopEntity(
    @PrimaryKey val shopId: String,
    val ownerId: String? = null,
    val shopName: String,
    val ownerName: String,
    val phoneNumber: String,
    val address: String,
    val businessType: String,
    val isGstRegistered: Boolean = false,
    val gstin: String? = null,
    val gstPricingMode: String = "EXCLUSIVE",
    val upiId: String = "",
    val logoUri: String = "",
    val signatureUri: String = "",
    val footerNote: String = "Thank you for shopping with us!",
    val isOnboardingComplete: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "customers",
    indices = [Index("shopId")]
)
data class CustomerEntity(
    @PrimaryKey val customerId: String,
    val shopId: String,
    val name: String,
    val phoneNumber: String? = null,
    val email: String? = null,
    val address: String? = null,
    val gstin: String? = null,
    val messagingConsent: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "products",
    indices = [Index("shopId")]
)
data class ProductEntity(
    @PrimaryKey val productId: String,
    val shopId: String,
    val name: String,
    val description: String = "",
    val defaultPrice: String, // Stored as String for exact BigDecimal precision
    val gstRatePercent: String = "0",
    val isTaxInclusive: Boolean = false,
    val unit: String = "pcs",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "bills",
    indices = [
        Index("shopId"),
        Index("customerId"),
        Index(value = ["shopId", "invoiceNumber"], unique = true)
    ]
)
data class BillEntity(
    @PrimaryKey val billId: String,
    val shopId: String,
    val customerId: String? = null,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val customerEmail: String? = null,
    val customerAddress: String? = null,
    val customerGstin: String? = null,
    val invoiceNumber: String,
    val invoiceDate: Long,
    val subtotal: String,
    val discountTotal: String,
    val overallDiscountPercent: Int = 0,
    val taxableAmount: String,
    val cgstTotal: String,
    val sgstTotal: String,
    val igstTotal: String,
    val taxTotal: String,
    val roundOff: String,
    val grandTotal: String,
    val paidAmount: String = "0.00",
    val paymentMethod: String, // CASH, UPI, CARD
    val paymentStatus: String, // PAID, UNPAID, PARTIALLY_PAID
    val invoiceType: String,   // NON_GST, CGST_SGST, IGST
    val transactionStatus: String = TransactionStatus.ACTIVE, // ACTIVE, CANCELLED, REFUNDED
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

@Entity(
    tableName = "bill_items",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["billId"],
            childColumns = ["billId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("billId")]
)
data class BillItemEntity(
    @PrimaryKey val billItemId: String,
    val billId: String,
    val productId: String? = null,
    val itemDescription: String,
    val quantity: String,
    val unitPrice: String,
    val discountAmount: String,
    val taxableAmount: String,
    val gstRatePercent: String,
    val cgstAmount: String,
    val sgstAmount: String,
    val igstAmount: String,
    val taxAmount: String,
    val lineTotal: String
)

@Entity(
    tableName = "invoice_counters",
    primaryKeys = ["shopId", "financialYear"]
)
data class InvoiceCounterEntity(
    val shopId: String,
    val financialYear: String,
    val lastSequence: Int
)

data class BillWithItems(
    @Embedded val bill: BillEntity,
    @Relation(
        parentColumn = "billId",
        entityColumn = "billId"
    )
    val items: List<BillItemEntity>
)

object SyncStatus {
    const val PENDING = "PENDING"
    const val SYNCED = "SYNCED"
    const val FAILED = "FAILED"
}

object TransactionStatus {
    const val ACTIVE = "ACTIVE"
    const val CANCELLED = "CANCELLED"
    const val REFUNDED = "REFUNDED"
}

object PaymentMethod {
    const val CASH = "CASH"
    const val UPI = "UPI"
    const val CARD = "CARD"
}

object PaymentStatus {
    const val PAID = "PAID"
    const val UNPAID = "UNPAID"
    const val PARTIALLY_PAID = "PARTIALLY_PAID"
}
