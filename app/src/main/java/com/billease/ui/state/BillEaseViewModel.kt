package com.billease.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.billease.data.local.database.BillEaseDatabase
import com.billease.data.local.entity.BillEntity
import com.billease.data.local.entity.BillItemEntity
import com.billease.data.local.entity.BillWithItems
import com.billease.data.local.entity.ShopEntity
import com.billease.data.local.entity.SyncStatus
import com.billease.data.local.entity.TransactionStatus
import com.billease.domain.calculator.InvoiceNumberGenerator
import com.billease.ui.model.BillLineItem
import com.billease.ui.model.BillRecord
import com.billease.ui.model.BillStatus
import com.billease.ui.model.PaymentMethod
import com.billease.ui.model.PaymentStatus
import com.billease.ui.model.ShopProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

private const val DEFAULT_SHOP_ID = "default-shop"

class BillEaseViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = BillEaseDatabase.getInstance(application).billEaseDao()

    private val _shopProfile = MutableStateFlow(ShopProfile())
    val shopProfile: StateFlow<ShopProfile> = _shopProfile.asStateFlow()

    private val _bills = MutableStateFlow<List<BillRecord>>(emptyList())
    val bills: StateFlow<List<BillRecord>> = _bills.asStateFlow()

    private var nextInvoiceSeq = 1

    init {
        // Observe saved shop profile from Room
        viewModelScope.launch(Dispatchers.IO) {
            dao.observeShop().collect { entity ->
                if (entity != null) {
                    _shopProfile.value = entity.toShopProfile()
                }
            }
        }

        // Observe all saved bills from Room (survives app restarts)
        viewModelScope.launch(Dispatchers.IO) {
            dao.observeAllBills(DEFAULT_SHOP_ID).collect { rows ->
                val records = rows.map { it.toBillRecord() }
                _bills.value = records
            }
        }

        // Restore the latest invoice sequence counter for the current financial year
        viewModelScope.launch(Dispatchers.IO) {
            val fy = InvoiceNumberGenerator.financialYearLabel()
            val lastSeq = dao.getLastSequence(DEFAULT_SHOP_ID, fy) ?: 0
            nextInvoiceSeq = lastSeq + 1
        }
    }

    fun updateShopProfile(profile: ShopProfile) {
        _shopProfile.value = profile
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertShop(profile.toEntity())
        }
    }

    fun createBill(
        items: List<BillLineItem>,
        customerName: String,
        customerMobile: String,
        paymentMethod: PaymentMethod,
        paymentStatus: PaymentStatus
    ): BillRecord {
        val now = System.currentTimeMillis()
        val fy = InvoiceNumberGenerator.financialYearLabel(now)
        val seq = nextInvoiceSeq++
        val invoiceNo = InvoiceNumberGenerator.format(fy, seq)
        val isGst = _shopProfile.value.isGstEnabled

        val newBill = BillRecord(
            invoiceNumber = invoiceNo,
            createdAtMillis = now,
            customerName = customerName.trim(),
            customerMobile = customerMobile.trim(),
            items = items,
            paymentMethod = paymentMethod,
            paymentStatus = paymentStatus,
            isGstBill = isGst
        )

        // Update UI immediately
        _bills.update { listOf(newBill) + it }

        // Persist atomically to Room SQLite
        viewModelScope.launch(Dispatchers.IO) {
            val billEntity = newBill.toEntity()
            val itemEntities = newBill.items.map { it.toEntity(newBill.billId, isGst) }
            dao.saveBillAtomically(
                bill = billEntity,
                items = itemEntities,
                financialYear = fy,
                sequenceUsed = seq
            )
        }

        return newBill
    }

    fun cancelBill(billId: String) {
        _bills.update { list ->
            list.map { bill ->
                if (bill.billId == billId) bill.copy(status = BillStatus.CANCELLED) else bill
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateBillStatus(
                billId = billId,
                status = TransactionStatus.CANCELLED,
                updatedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING
            )
        }
    }

    fun togglePaymentStatus(billId: String) {
        var updatedRecord: BillRecord? = null
        _bills.update { list ->
            list.map { bill ->
                if (bill.billId == billId && bill.status == BillStatus.ACTIVE) {
                    val nextStatus = if (bill.paymentStatus == PaymentStatus.PAID) {
                        PaymentStatus.UNPAID
                    } else {
                        PaymentStatus.PAID
                    }
                    bill.copy(paymentStatus = nextStatus).also { updatedRecord = it }
                } else {
                    bill
                }
            }
        }
        val toSave = updatedRecord ?: return
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateBill(toSave.toEntity())
        }
    }

    fun getBillById(billId: String): BillRecord? {
        return _bills.value.firstOrNull { it.billId == billId }
    }

    // --- Mapping helpers between Room entities and UI models ---

    private fun ShopEntity.toShopProfile() = ShopProfile(
        shopName = shopName,
        ownerName = ownerName,
        mobile = phoneNumber,
        address = address,
        businessType = businessType,
        isGstEnabled = isGstRegistered,
        gstin = gstin.orEmpty()
    )

    private fun ShopProfile.toEntity() = ShopEntity(
        shopId = DEFAULT_SHOP_ID,
        shopName = shopName,
        ownerName = ownerName,
        phoneNumber = mobile,
        address = address,
        businessType = businessType,
        isGstRegistered = isGstEnabled,
        gstin = gstin.ifBlank { null },
        updatedAt = System.currentTimeMillis()
    )

    private fun BillRecord.toEntity(): BillEntity {
        val totalGst = if (isGstBill) totalGstPaise else 0L
        val halfGst = totalGst / 2L
        val otherHalfGst = totalGst - halfGst
        return BillEntity(
            billId = billId,
            shopId = DEFAULT_SHOP_ID,
            customerName = customerName.ifBlank { null },
            customerPhone = customerMobile.ifBlank { null },
            invoiceNumber = invoiceNumber,
            invoiceDate = createdAtMillis,
            subtotal = paiseToRupeesString(subtotalPaise),
            discountTotal = paiseToRupeesString(totalDiscountPaise),
            taxableAmount = paiseToRupeesString(subtotalPaise - totalDiscountPaise),
            cgstTotal = paiseToRupeesString(halfGst),
            sgstTotal = paiseToRupeesString(otherHalfGst),
            igstTotal = "0.00",
            taxTotal = paiseToRupeesString(totalGst),
            roundOff = "0.00",
            grandTotal = paiseToRupeesString(grandTotalPaise),
            paymentMethod = paymentMethod.name,
            paymentStatus = paymentStatus.name,
            invoiceType = if (isGstBill) "CGST_SGST" else "NON_GST",
            transactionStatus = if (status == BillStatus.CANCELLED) TransactionStatus.CANCELLED else TransactionStatus.ACTIVE,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun BillLineItem.toEntity(billId: String, isGstBill: Boolean): BillItemEntity {
        val gst = if (isGstBill) gstPaise else 0L
        val half = gst / 2L
        val otherHalf = gst - half
        return BillItemEntity(
            billItemId = id.ifBlank { UUID.randomUUID().toString() },
            billId = billId,
            itemDescription = name,
            quantity = quantity.toString(),
            unitPrice = paiseToRupeesString(unitPricePaise),
            discountAmount = discountPercent.toString(),
            taxableAmount = paiseToRupeesString(taxablePaise),
            gstRatePercent = gstRatePercent.toString(),
            cgstAmount = paiseToRupeesString(half),
            sgstAmount = paiseToRupeesString(otherHalf),
            igstAmount = "0.00",
            taxAmount = paiseToRupeesString(gst),
            lineTotal = paiseToRupeesString(if (isGstBill) totalPaise else taxablePaise)
        )
    }

    private fun BillWithItems.toBillRecord(): BillRecord {
        val isGst = bill.invoiceType != "NON_GST"
        val payMethod = runCatching { PaymentMethod.valueOf(bill.paymentMethod) }.getOrDefault(PaymentMethod.CASH)
        val payStatus = runCatching { PaymentStatus.valueOf(bill.paymentStatus) }.getOrDefault(PaymentStatus.PAID)
        val billStatus = if (bill.transactionStatus == TransactionStatus.CANCELLED) BillStatus.CANCELLED else BillStatus.ACTIVE
        return BillRecord(
            billId = bill.billId,
            invoiceNumber = bill.invoiceNumber,
            createdAtMillis = bill.invoiceDate,
            customerName = bill.customerName.orEmpty(),
            customerMobile = bill.customerPhone.orEmpty(),
            items = items.map { item ->
                BillLineItem(
                    id = item.billItemId,
                    name = item.itemDescription,
                    quantity = item.quantity.toIntOrNull() ?: 1,
                    unitPricePaise = rupeesStringToPaise(item.unitPrice),
                    discountPercent = item.discountAmount.toIntOrNull() ?: 0,
                    gstRatePercent = item.gstRatePercent.toIntOrNull() ?: 0
                )
            },
            paymentMethod = payMethod,
            paymentStatus = payStatus,
            status = billStatus,
            isGstBill = isGst
        )
    }

    private fun paiseToRupeesString(paise: Long): String =
        BigDecimal(paise).divide(BigDecimal(100), 2, RoundingMode.HALF_UP).toPlainString()

    private fun rupeesStringToPaise(rupees: String): Long =
        (rupees.toBigDecimalOrNull() ?: BigDecimal.ZERO)
            .multiply(BigDecimal(100))
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()
}
