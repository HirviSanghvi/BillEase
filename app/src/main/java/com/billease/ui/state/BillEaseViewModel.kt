package com.billease.ui.state

import androidx.lifecycle.ViewModel
import com.billease.ui.model.BillLineItem
import com.billease.ui.model.BillRecord
import com.billease.ui.model.BillStatus
import com.billease.ui.model.CustomerSummary
import com.billease.ui.model.PaymentMethod
import com.billease.ui.model.PaymentStatus
import com.billease.ui.model.ShopProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class BillEaseViewModel : ViewModel() {

    private val _shopProfile = MutableStateFlow(ShopProfile())
    val shopProfile: StateFlow<ShopProfile> = _shopProfile.asStateFlow()

    private val _bills = MutableStateFlow(sampleBills())
    val bills: StateFlow<List<BillRecord>> = _bills.asStateFlow()

    private var nextInvoiceSeq = 5

    fun updateShopProfile(profile: ShopProfile) {
        _shopProfile.value = profile
    }

    fun createBill(
        items: List<BillLineItem>,
        customerName: String,
        customerMobile: String,
        customerEmail: String = "",
        customerAddress: String = "",
        customerGstin: String = "",
        overallDiscountPercent: Int = 0,
        paymentMethod: PaymentMethod,
        paymentStatus: PaymentStatus,
        paidAmountPaise: Long = 0L
    ): BillRecord {
        val seq = nextInvoiceSeq++
        val invoiceNo = "INV-2026-27-%04d".format(seq)
        val newBill = BillRecord(
            invoiceNumber = invoiceNo,
            customerName = customerName.trim(),
            customerMobile = customerMobile.trim(),
            customerEmail = customerEmail.trim(),
            customerAddress = customerAddress.trim(),
            customerGstin = customerGstin.trim().uppercase(),
            items = items,
            overallDiscountPercent = overallDiscountPercent.coerceIn(0, 99),
            paymentMethod = paymentMethod,
            paymentStatus = paymentStatus,
            paidAmountPaise = paidAmountPaise,
            isGstBill = _shopProfile.value.isGstEnabled
        )
        _bills.update { listOf(newBill) + it }
        return newBill
    }

    fun cancelBill(billId: String) {
        _bills.update { list ->
            list.map { bill ->
                if (bill.billId == billId) bill.copy(status = BillStatus.CANCELLED) else bill
            }
        }
    }

    fun refundBill(billId: String) {
        _bills.update { list ->
            list.map { bill ->
                if (bill.billId == billId) bill.copy(status = BillStatus.REFUNDED) else bill
            }
        }
    }

    fun recordPayment(billId: String, additionalPaise: Long) {
        _bills.update { list ->
            list.map { bill ->
                if (bill.billId == billId && bill.status == BillStatus.ACTIVE) {
                    val newPaid = (bill.effectivePaidPaise + additionalPaise).coerceAtMost(bill.grandTotalPaise)
                    val newStatus = when {
                        newPaid >= bill.grandTotalPaise -> PaymentStatus.PAID
                        newPaid > 0L -> PaymentStatus.PARTIALLY_PAID
                        else -> PaymentStatus.UNPAID
                    }
                    bill.copy(paymentStatus = newStatus, paidAmountPaise = newPaid)
                } else {
                    bill
                }
            }
        }
    }

    fun togglePaymentStatus(billId: String) {
        _bills.update { list ->
            list.map { bill ->
                if (bill.billId == billId && bill.status == BillStatus.ACTIVE) {
                    val nextStatus = if (bill.paymentStatus == PaymentStatus.PAID) {
                        PaymentStatus.UNPAID
                    } else {
                        PaymentStatus.PAID
                    }
                    bill.copy(
                        paymentStatus = nextStatus,
                        paidAmountPaise = if (nextStatus == PaymentStatus.PAID) bill.grandTotalPaise else 0L
                    )
                } else {
                    bill
                }
            }
        }
    }

    fun getSavedCustomers(): List<CustomerSummary> {
        return _bills.value
            .filter { it.customerName.isNotBlank() && it.customerName != "Walk-in Customer" }
            .groupBy { it.customerMobile.ifBlank { it.customerName } }
            .map { (_, customerBills) ->
                val latest = customerBills.first()
                val active = customerBills.filter { it.status == BillStatus.ACTIVE }
                CustomerSummary(
                    name = latest.customerName,
                    mobile = latest.customerMobile,
                    email = latest.customerEmail,
                    address = latest.customerAddress,
                    gstin = latest.customerGstin,
                    totalSpentPaise = active.sumOf { it.grandTotalPaise },
                    pendingPaise = active.sumOf { it.remainingBalancePaise },
                    billCount = active.size
                )
            }
            .sortedByDescending { it.totalSpentPaise }
    }

    private fun sampleBills(): List<BillRecord> {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        return listOf(
            BillRecord(
                invoiceNumber = "INV-2026-27-0004",
                createdAtMillis = now - 1_800_000L,
                customerName = "Ananya Verma",
                customerMobile = "9820012345",
                items = listOf(
                    BillLineItem(name = "Basmati Rice 5kg", quantity = 1, unitPricePaise = 52000, gstRatePercent = 5),
                    BillLineItem(name = "Toor Dal 1kg", quantity = 2, unitPricePaise = 16500, gstRatePercent = 5)
                ),
                paymentMethod = PaymentMethod.UPI,
                paymentStatus = PaymentStatus.PAID,
                paidAmountPaise = 89250,
                isGstBill = true
            ),
            BillRecord(
                invoiceNumber = "INV-2026-27-0003",
                createdAtMillis = now - 5_400_000L,
                customerName = "Rajesh Patel",
                customerMobile = "9898011223",
                items = listOf(
                    BillLineItem(name = "Sunflower Oil 5L", quantity = 2, unitPricePaise = 72000, gstRatePercent = 5)
                ),
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.PARTIALLY_PAID,
                paidAmountPaise = 100000,
                isGstBill = true
            ),
            BillRecord(
                invoiceNumber = "INV-2026-27-0002",
                createdAtMillis = now - dayMs,
                customerName = "Meera Joshi",
                customerMobile = "9765432100",
                items = listOf(
                    BillLineItem(name = "Wheat Flour 10kg", quantity = 1, unitPricePaise = 42000, gstRatePercent = 5),
                    BillLineItem(name = "Sugar 2kg", quantity = 1, unitPricePaise = 9600, gstRatePercent = 5)
                ),
                paymentMethod = PaymentMethod.CARD,
                paymentStatus = PaymentStatus.PAID,
                paidAmountPaise = 54180,
                isGstBill = true
            ),
            BillRecord(
                invoiceNumber = "INV-2026-27-0001",
                createdAtMillis = now - (2 * dayMs),
                customerName = "Walk-in Customer",
                items = listOf(
                    BillLineItem(name = "Amul Butter 500g", quantity = 2, unitPricePaise = 28500, gstRatePercent = 12)
                ),
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.PAID,
                paidAmountPaise = 63840,
                isGstBill = true
            )
        )
    }
}
