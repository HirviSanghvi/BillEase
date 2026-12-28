package com.billease.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.billease.data.local.database.BillEaseDatabase
import com.billease.data.local.entity.BillEntity
import com.billease.data.local.entity.BillItemEntity
import com.billease.data.local.entity.BillWithItems
import com.billease.data.local.entity.CustomerEntity
import com.billease.data.local.entity.ShopEntity
import com.billease.data.local.entity.SyncStatus
import com.billease.data.local.entity.TransactionStatus
import com.billease.data.remote.AuthRepository
import com.billease.data.remote.FirestoreSyncManager
import com.billease.domain.calculator.InvoiceNumberGenerator
import com.billease.sync.CloudBackupState
import com.billease.ui.model.BillLineItem
import com.billease.ui.model.BillRecord
import com.billease.ui.model.BillStatus
import com.billease.ui.model.CustomerSummary
import com.billease.ui.model.PaymentMethod
import com.billease.ui.model.PaymentStatus
import com.billease.ui.model.ShopProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    private val authRepository = AuthRepository(application)
    private val syncManager = FirestoreSyncManager(application)

    private val activeShopId: String
        get() = authRepository.currentUser?.uid ?: DEFAULT_SHOP_ID

    private val _shopProfile = MutableStateFlow(ShopProfile())
    val shopProfile: StateFlow<ShopProfile> = _shopProfile.asStateFlow()

    private val _bills = MutableStateFlow<List<BillRecord>>(emptyList())
    val bills: StateFlow<List<BillRecord>> = _bills.asStateFlow()

    private val _backupState = MutableStateFlow(CloudBackupState.OFFLINE_ONLY)
    val backupState: StateFlow<CloudBackupState> = _backupState.asStateFlow()

    private var nextInvoiceSeq = 1
    private var lastCreatedBill: BillRecord? = null
    private var billsObserverJob: Job? = null
    private var shopObserverJob: Job? = null

    fun getBillById(billId: String): BillRecord? {
        return _bills.value.firstOrNull { it.billId == billId }
            ?: lastCreatedBill?.takeIf { it.billId == billId }
    }

    init {
        loadForShop(activeShopId)
    }

    /**
     * Must be called immediately after Firebase Sign-In / Create Account
     * so Room observers and Firestore sync switch from "default-shop" to
     * the logged-in user's real UID.
     */
    fun onUserSignedIn(uid: String, fallbackShopName: String = "") {
        if (fallbackShopName.isNotBlank() && _shopProfile.value.shopName.isBlank()) {
            _shopProfile.value = _shopProfile.value.copy(shopName = fallbackShopName)
        }
        loadForShop(uid)
    }

    /**
     * Clears in-memory state when signing out so another shop owner
     * logging in on the same device never sees cached data.
     */
    fun onUserSignedOut() {
        billsObserverJob?.cancel()
        shopObserverJob?.cancel()
        _shopProfile.value = ShopProfile()
        _bills.value = emptyList()
        nextInvoiceSeq = 1
        lastCreatedBill = null
    }

    private fun loadForShop(shopId: String) {
        shopObserverJob?.cancel()
        billsObserverJob?.cancel()

        // Observe saved shop profile from Room by exact shopId
        shopObserverJob = viewModelScope.launch(Dispatchers.IO) {
            dao.observeShopById(shopId).collect { entity ->
                if (entity != null) {
                    _shopProfile.value = entity.toShopProfile()
                }
            }
        }

        // Observe all saved bills for this exact shopId from Room
        billsObserverJob = viewModelScope.launch(Dispatchers.IO) {
            dao.observeAllBills(shopId).collect { rows ->
                val records = rows.map { it.toBillRecord() }
                _bills.value = records
                recomputeNextInvoiceSeq(shopId, records)
                _backupState.value = when {
                    authRepository.currentUser == null -> CloudBackupState.OFFLINE_ONLY
                    rows.any { it.bill.syncStatus != SyncStatus.SYNCED } -> CloudBackupState.PENDING
                    else -> CloudBackupState.ALL_BACKED_UP
                }
            }
        }

        // Pull live data from Cloud Firestore when signed in
        val uid = authRepository.currentUser?.uid
        if (uid != null && uid == shopId) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    syncManager.fetchShopProfile(uid)?.let { remoteShop ->
                        val local = dao.getShop()
                        val merged = remoteShop.copy(
                            logoUri = remoteShop.logoUri.ifBlank { local?.logoUri.orEmpty() },
                            signatureUri = remoteShop.signatureUri.ifBlank { local?.signatureUri.orEmpty() }
                        )
                        dao.upsertShop(merged)
                        _shopProfile.value = merged.toShopProfile()
                    }
                    val remoteBills = syncManager.fetchAllBills(uid)
                    for ((bill, items) in remoteBills) {
                        if (dao.getBillWithItems(bill.billId) == null) {
                            dao.insertBill(bill)
                            dao.insertBillItems(items)
                        }
                    }
                }
            }
        }
    }

    private suspend fun recomputeNextInvoiceSeq(shopId: String, records: List<BillRecord>) {
        val fy = InvoiceNumberGenerator.financialYearLabel()
        val counterSeq = dao.getLastSequence(shopId, fy) ?: 0
        val maxFromBills = records
            .mapNotNull { record ->
                if (record.invoiceNumber.contains("-$fy-")) {
                    record.invoiceNumber.substringAfterLast("-").toIntOrNull()
                } else null
            }
            .maxOrNull() ?: 0
        nextInvoiceSeq = maxOf(counterSeq, maxFromBills) + 1
    }

    fun updateShopProfile(profile: ShopProfile) {
        _shopProfile.value = profile
        val shopId = activeShopId
        viewModelScope.launch(Dispatchers.IO) {
            val entity = profile.toEntity(shopId)
            dao.upsertShop(entity)
            authRepository.currentUser?.uid?.let { uid ->
                syncManager.syncShopProfile(uid, entity)
            }
        }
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
        val now = System.currentTimeMillis()
        val shopId = activeShopId
        val fy = InvoiceNumberGenerator.financialYearLabel(now)
        val seq = nextInvoiceSeq++
        val invoiceNo = InvoiceNumberGenerator.format(fy, seq)
        val isGst = _shopProfile.value.isGstEnabled
        val cleanGstin = customerGstin.trim().uppercase()
        val cleanAddr = customerAddress.trim()
        val shopGstin = _shopProfile.value.gstin.trim().uppercase()
        val shopAddr = _shopProfile.value.address.trim()
        val customerStatePart = cleanAddr.split(",").lastOrNull()?.trim().orEmpty()
        val isInterState = isGst && when {
            shopGstin.length >= 2 && cleanGstin.length >= 2 -> shopGstin.take(2) != cleanGstin.take(2)
            customerStatePart.length >= 3 && shopAddr.isNotBlank() -> !shopAddr.contains(customerStatePart, ignoreCase = true)
            else -> false
        }

        val newBill = BillRecord(
            invoiceNumber = invoiceNo,
            createdAtMillis = now,
            customerName = customerName.trim(),
            customerMobile = customerMobile.trim(),
            customerEmail = customerEmail.trim(),
            customerAddress = cleanAddr,
            customerGstin = cleanGstin,
            items = items,
            overallDiscountPercent = overallDiscountPercent.coerceIn(0, 99),
            paymentMethod = paymentMethod,
            paymentStatus = paymentStatus,
            paidAmountPaise = paidAmountPaise,
            isGstBill = isGst,
            isInterState = isInterState
        )

        // Update UI immediately
        lastCreatedBill = newBill
        _bills.update { listOf(newBill) + it }

        // Persist atomically to Room + sync live to Firestore (never crashes the app)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val billEntity = newBill.toEntity(shopId)
                val itemEntities = newBill.items.map { it.toEntity(newBill.billId, isGst) }

                // Save customer if provided
                var savedCustomer: CustomerEntity? = null
                if (newBill.customerName.isNotBlank() && newBill.customerName != "Walk-in Customer") {
                    val custId = newBill.customerMobile.ifBlank { newBill.customerName }
                    savedCustomer = CustomerEntity(
                        customerId = custId,
                        shopId = shopId,
                        name = newBill.customerName,
                        phoneNumber = newBill.customerMobile.ifBlank { null },
                        email = newBill.customerEmail.ifBlank { null },
                        address = newBill.customerAddress.ifBlank { null },
                        gstin = newBill.customerGstin.ifBlank { null },
                        updatedAt = now
                    )
                    dao.upsertCustomer(savedCustomer)
                }

                dao.saveBillAtomically(
                    bill = billEntity,
                    items = itemEntities,
                    financialYear = fy,
                    sequenceUsed = seq
                )

                authRepository.currentUser?.uid?.let { uid ->
                    savedCustomer?.let { syncManager.syncCustomer(uid, it) }
                    syncManager.syncInvoiceCounter(uid, fy, seq)
                    val synced = syncManager.syncBill(uid, billEntity, itemEntities)
                    if (synced) {
                        dao.updateBill(billEntity.copy(syncStatus = SyncStatus.SYNCED))
                    }
                }
            }
        }

        return newBill
    }

    fun cancelBill(billId: String) {
        updateBillAndSync(billId) { it.copy(status = BillStatus.CANCELLED) }
    }

    fun refundBill(billId: String) {
        updateBillAndSync(billId) { it.copy(status = BillStatus.REFUNDED) }
    }

    fun recordPayment(billId: String, additionalPaise: Long) {
        updateBillAndSync(billId) { bill ->
            if (bill.status == BillStatus.ACTIVE) {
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

    fun togglePaymentStatus(billId: String) {
        updateBillAndSync(billId) { bill ->
            if (bill.status == BillStatus.ACTIVE) {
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

    private fun updateBillAndSync(billId: String, transform: (BillRecord) -> BillRecord) {
        var updatedRecord: BillRecord? = null
        _bills.update { list ->
            list.map { bill ->
                if (bill.billId == billId) {
                    transform(bill).also { updatedRecord = it }
                } else {
                    bill
                }
            }
        }
        val toSave = updatedRecord ?: return
        val shopId = activeShopId
        viewModelScope.launch(Dispatchers.IO) {
            val entity = toSave.toEntity(shopId)
            dao.updateBill(entity)
            authRepository.currentUser?.uid?.let { uid ->
                val itemEntities = toSave.items.map { it.toEntity(toSave.billId, toSave.isGstBill) }
                val synced = syncManager.syncBill(uid, entity, itemEntities)
                if (synced) {
                    dao.updateBill(entity.copy(syncStatus = SyncStatus.SYNCED))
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

    // --- Mapping helpers ---

    private fun ShopEntity.toShopProfile() = ShopProfile(
        shopName = shopName,
        ownerName = ownerName,
        mobile = phoneNumber,
        address = address,
        businessType = businessType,
        isGstEnabled = isGstRegistered,
        gstin = gstin.orEmpty(),
        gstPricingMode = gstPricingMode,
        upiId = upiId,
        logoUri = logoUri,
        signatureUri = signatureUri,
        footerNote = footerNote,
        isOnboardingComplete = isOnboardingComplete
    )

    private fun ShopProfile.toEntity(shopId: String) = ShopEntity(
        shopId = shopId,
        ownerId = shopId,
        shopName = shopName,
        ownerName = ownerName,
        phoneNumber = mobile,
        address = address,
        businessType = businessType,
        isGstRegistered = isGstEnabled,
        gstin = gstin.ifBlank { null },
        gstPricingMode = gstPricingMode,
        upiId = upiId,
        logoUri = logoUri,
        signatureUri = signatureUri,
        footerNote = footerNote,
        isOnboardingComplete = isOnboardingComplete,
        updatedAt = System.currentTimeMillis()
    )

    private fun BillRecord.toEntity(shopId: String): BillEntity {
        val totalGst = if (isGstBill) totalGstPaise else 0L
        val halfGst = totalGst / 2L
        val otherHalfGst = totalGst - halfGst
        val txStatus = when (status) {
            BillStatus.CANCELLED -> TransactionStatus.CANCELLED
            BillStatus.REFUNDED -> TransactionStatus.REFUNDED
            BillStatus.ACTIVE -> TransactionStatus.ACTIVE
        }
        return BillEntity(
            billId = billId,
            shopId = shopId,
            customerName = customerName.ifBlank { null },
            customerPhone = customerMobile.ifBlank { null },
            customerEmail = customerEmail.ifBlank { null },
            customerAddress = customerAddress.ifBlank { null },
            customerGstin = customerGstin.ifBlank { null },
            invoiceNumber = invoiceNumber,
            invoiceDate = createdAtMillis,
            subtotal = paiseToRupeesString(subtotalPaise),
            discountTotal = paiseToRupeesString(totalDiscountPaise),
            overallDiscountPercent = overallDiscountPercent,
            taxableAmount = paiseToRupeesString(subtotalPaise - totalDiscountPaise),
            cgstTotal = paiseToRupeesString(halfGst),
            sgstTotal = paiseToRupeesString(otherHalfGst),
            igstTotal = "0.00",
            taxTotal = paiseToRupeesString(totalGst),
            roundOff = "0.00",
            grandTotal = paiseToRupeesString(grandTotalPaise),
            paidAmount = paiseToRupeesString(effectivePaidPaise),
            paymentMethod = paymentMethod.name,
            paymentStatus = paymentStatus.name,
            invoiceType = when {
                !isGstBill -> "NON_GST"
                isInterState -> "IGST"
                else -> "CGST_SGST"
            },
            transactionStatus = txStatus,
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
        val billStatus = when (bill.transactionStatus) {
            TransactionStatus.CANCELLED -> BillStatus.CANCELLED
            TransactionStatus.REFUNDED -> BillStatus.REFUNDED
            else -> BillStatus.ACTIVE
        }
        return BillRecord(
            billId = bill.billId,
            invoiceNumber = bill.invoiceNumber,
            createdAtMillis = bill.invoiceDate,
            customerName = bill.customerName.orEmpty(),
            customerMobile = bill.customerPhone.orEmpty(),
            customerEmail = bill.customerEmail.orEmpty(),
            customerAddress = bill.customerAddress.orEmpty(),
            customerGstin = bill.customerGstin.orEmpty(),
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
            overallDiscountPercent = bill.overallDiscountPercent,
            paymentMethod = payMethod,
            paymentStatus = payStatus,
            paidAmountPaise = rupeesStringToPaise(bill.paidAmount),
            status = billStatus,
            isGstBill = isGst,
            isInterState = bill.invoiceType == "IGST"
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
