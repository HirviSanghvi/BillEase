package com.billease.ui.model

import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    CARD("Card"),
    BANK_TRANSFER("Bank Transfer"),
    OTHER("Other")
}

enum class PaymentStatus(val label: String) {
    PAID("Paid"),
    PARTIALLY_PAID("Partially Paid"),
    UNPAID("Unpaid")
}

enum class BillStatus(val label: String) {
    ACTIVE("Active"),
    CANCELLED("Cancelled"),
    REFUNDED("Refunded")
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

data class CustomerSummary(
    val name: String,
    val mobile: String,
    val email: String = "",
    val address: String = "",
    val gstin: String = "",
    val totalSpentPaise: Long = 0L,
    val pendingPaise: Long = 0L,
    val billCount: Int = 0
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
    val customerEmail: String = "",
    val customerAddress: String = "",
    val customerGstin: String = "",
    val items: List<BillLineItem>,
    val overallDiscountPercent: Int = 0,
    val paymentMethod: PaymentMethod,
    val paymentStatus: PaymentStatus,
    val paidAmountPaise: Long = 0L,
    val status: BillStatus = BillStatus.ACTIVE,
    val isGstBill: Boolean
) {
    val subtotalPaise: Long get() = items.sumOf { it.grossPaise }
    val itemDiscountPaise: Long get() = items.sumOf { it.discountPaise }
    val afterItemDiscountPaise: Long get() = subtotalPaise - itemDiscountPaise
    val overallDiscountPaise: Long get() = (afterItemDiscountPaise * overallDiscountPercent) / 100L
    val totalDiscountPaise: Long get() = itemDiscountPaise + overallDiscountPaise
    val taxableTotalPaise: Long get() = afterItemDiscountPaise - overallDiscountPaise
    val totalGstPaise: Long get() = if (isGstBill) items.sumOf { it.gstPaise } else 0L
    val grandTotalPaise: Long get() = taxableTotalPaise + totalGstPaise

    val effectivePaidPaise: Long
        get() = when {
            status != BillStatus.ACTIVE -> 0L
            paymentStatus == PaymentStatus.PAID -> grandTotalPaise
            paymentStatus == PaymentStatus.UNPAID -> 0L
            else -> paidAmountPaise.coerceIn(0L, grandTotalPaise)
        }

    val remainingBalancePaise: Long
        get() = if (status == BillStatus.ACTIVE) {
            (grandTotalPaise - effectivePaidPaise).coerceAtLeast(0L)
        } else {
            0L
        }
}

data class DailyBarData(
    val dayLabel: String,
    val revenuePaise: Long,
    val billCount: Int
)

data class MonthlyBarData(
    val monthIndex: Int,
    val monthLabel: String,
    val revenuePaise: Long,
    val billCount: Int
)

data class GrowthInsight(
    val category: String,
    val headline: String,
    val detail: String,
    val isPositive: Boolean = true
)

fun formatRupees(paise: Long): String {
    val rupees = paise / 100.0
    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    return format.format(rupees)
}

fun formatCompactRupees(paise: Long): String {
    val rupees = paise / 100.0
    return when {
        rupees >= 100_000.0 -> "₹%.1fL".format(rupees / 100_000.0)
        rupees >= 1_000.0 -> "₹%.1fK".format(rupees / 1_000.0)
        else -> formatRupees(paise)
    }
}
