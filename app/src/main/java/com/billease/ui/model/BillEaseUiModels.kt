package com.billease.ui.model

import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI")
}

enum class PaymentStatus(val label: String) {
    PAID("Paid"),
    UNPAID("Unpaid")
}

enum class BillStatus(val label: String) {
    ACTIVE("Active"),
    CANCELLED("Cancelled")
}

data class ShopProfile(
    val shopName: String = "Sharma Kirana Store",
    val ownerName: String = "Ramesh Sharma",
    val mobile: String = "9876543210",
    val address: String = "12, Main Market, MG Road",
    val businessType: String = "Kirana / Grocery",
    val isGstEnabled: Boolean = true,
    val gstin: String = "27AABCS1429B1Z5"
)

data class BillLineItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val quantity: Int,
    val unitPricePaise: Long,
    val discountPercent: Int = 0,
    val gstRatePercent: Int = 0
) {
    val grossPaise: Long
        get() = unitPricePaise * quantity

    val discountPaise: Long
        get() = (grossPaise * discountPercent) / 100L

    val taxablePaise: Long
        get() = grossPaise - discountPaise

    val gstPaise: Long
        get() = (taxablePaise * gstRatePercent) / 100L

    val totalPaise: Long
        get() = taxablePaise + gstPaise
}

data class BillRecord(
    val billId: String = UUID.randomUUID().toString(),
    val invoiceNumber: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val customerName: String = "",
    val customerMobile: String = "",
    val items: List<BillLineItem>,
    val paymentMethod: PaymentMethod,
    val paymentStatus: PaymentStatus,
    val status: BillStatus = BillStatus.ACTIVE,
    val isGstBill: Boolean
) {
    val subtotalPaise: Long get() = items.sumOf { it.grossPaise }
    val totalDiscountPaise: Long get() = items.sumOf { it.discountPaise }
    val totalGstPaise: Long get() = if (isGstBill) items.sumOf { it.gstPaise } else 0L
    val grandTotalPaise: Long get() = (subtotalPaise - totalDiscountPaise) + totalGstPaise
}

fun formatRupees(paise: Long): String {
    val rupees = paise / 100.0
    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    return format.format(rupees)
}
