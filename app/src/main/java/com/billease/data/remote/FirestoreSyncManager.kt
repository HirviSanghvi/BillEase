package com.billease.data.remote

import android.content.Context
import com.billease.data.local.entity.BillEntity
import com.billease.data.local.entity.BillItemEntity
import com.billease.data.local.entity.CustomerEntity
import com.billease.data.local.entity.ProductEntity
import com.billease.data.local.entity.ShopEntity
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * Live two-way sync helper between local Room SQLite and Cloud Firestore:
 *   shops/{ownerUid}
 *   shops/{ownerUid}/bills/{billId}
 *   shops/{ownerUid}/bills/{billId}/items/{billItemId}
 *
 * Room remains the primary offline source of truth; sync failures never
 * block local billing.
 */
class FirestoreSyncManager(private val context: Context) {

    private val isReady: Boolean
        get() = try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Exception) {
            false
        }

    private val firestore: FirebaseFirestore?
        get() = if (isReady) FirebaseFirestore.getInstance() else null

    suspend fun syncShopProfile(ownerUid: String, shop: ShopEntity): Boolean {
        val db = firestore ?: return false
        return runCatching {
            val data = mapOf(
                "shopId" to ownerUid,
                "ownerId" to ownerUid,
                "shopName" to shop.shopName,
                "ownerName" to shop.ownerName,
                "phoneNumber" to shop.phoneNumber,
                "address" to shop.address,
                "businessType" to shop.businessType,
                "isGstRegistered" to shop.isGstRegistered,
                "gstin" to (shop.gstin ?: ""),
                "gstPricingMode" to shop.gstPricingMode,
                "upiId" to shop.upiId,
                "logoUri" to shop.logoUri,
                "signatureUri" to shop.signatureUri,
                "footerNote" to shop.footerNote,
                "isOnboardingComplete" to shop.isOnboardingComplete,
                "updatedAt" to shop.updatedAt
            )
            db.collection("shops").document(ownerUid)
                .set(data, SetOptions.merge())
                .await()
            true
        }.getOrDefault(false)
    }

    suspend fun syncCustomer(ownerUid: String, customer: CustomerEntity): Boolean {
        val db = firestore ?: return false
        return runCatching {
            val data = mapOf(
                "customerId" to customer.customerId,
                "shopId" to ownerUid,
                "name" to customer.name,
                "phoneNumber" to (customer.phoneNumber ?: ""),
                "email" to (customer.email ?: ""),
                "address" to (customer.address ?: ""),
                "gstin" to (customer.gstin ?: ""),
                "updatedAt" to customer.updatedAt
            )
            db.collection("shops").document(ownerUid)
                .collection("customers").document(customer.customerId)
                .set(data, SetOptions.merge())
                .await()
            true
        }.getOrDefault(false)
    }

    suspend fun syncProduct(ownerUid: String, product: ProductEntity): Boolean {
        val db = firestore ?: return false
        return runCatching {
            val data = mapOf(
                "productId" to product.productId,
                "shopId" to ownerUid,
                "name" to product.name,
                "description" to product.description,
                "defaultPrice" to product.defaultPrice,
                "gstRatePercent" to product.gstRatePercent,
                "isTaxInclusive" to product.isTaxInclusive,
                "unit" to product.unit,
                "updatedAt" to product.updatedAt
            )
            db.collection("shops").document(ownerUid)
                .collection("products").document(product.productId)
                .set(data, SetOptions.merge())
                .await()
            true
        }.getOrDefault(false)
    }

    suspend fun syncInvoiceCounter(
        ownerUid: String,
        financialYear: String,
        lastSequence: Int
    ): Boolean {
        val db = firestore ?: return false
        return runCatching {
            val data = mapOf(
                "shopId" to ownerUid,
                "financialYear" to financialYear,
                "lastSequence" to lastSequence,
                "updatedAt" to System.currentTimeMillis()
            )
            db.collection("shops").document(ownerUid)
                .collection("invoice_counters").document(financialYear)
                .set(data, SetOptions.merge())
                .await()
            true
        }.getOrDefault(false)
    }

    suspend fun syncBill(
        ownerUid: String,
        bill: BillEntity,
        items: List<BillItemEntity>
    ): Boolean {
        val db = firestore ?: return false
        return runCatching {
            val billRef = db.collection("shops").document(ownerUid)
                .collection("bills").document(bill.billId)

            val billData = mapOf(
                "billId" to bill.billId,
                "shopId" to ownerUid,
                "customerName" to (bill.customerName ?: ""),
                "customerPhone" to (bill.customerPhone ?: ""),
                "customerEmail" to (bill.customerEmail ?: ""),
                "customerAddress" to (bill.customerAddress ?: ""),
                "customerGstin" to (bill.customerGstin ?: ""),
                "invoiceNumber" to bill.invoiceNumber,
                "invoiceDate" to bill.invoiceDate,
                "subtotal" to bill.subtotal,
                "discountTotal" to bill.discountTotal,
                "overallDiscountPercent" to bill.overallDiscountPercent,
                "taxableAmount" to bill.taxableAmount,
                "cgstTotal" to bill.cgstTotal,
                "sgstTotal" to bill.sgstTotal,
                "igstTotal" to bill.igstTotal,
                "taxTotal" to bill.taxTotal,
                "roundOff" to bill.roundOff,
                "grandTotal" to bill.grandTotal,
                "paidAmount" to bill.paidAmount,
                "paymentMethod" to bill.paymentMethod,
                "paymentStatus" to bill.paymentStatus,
                "invoiceType" to bill.invoiceType,
                "transactionStatus" to bill.transactionStatus,
                "updatedAt" to bill.updatedAt
            )

            billRef.set(billData, SetOptions.merge()).await()

            for (item in items) {
                val itemData = mapOf(
                    "billItemId" to item.billItemId,
                    "billId" to item.billId,
                    "itemDescription" to item.itemDescription,
                    "quantity" to item.quantity,
                    "unitPrice" to item.unitPrice,
                    "discountAmount" to item.discountAmount,
                    "taxableAmount" to item.taxableAmount,
                    "gstRatePercent" to item.gstRatePercent,
                    "cgstAmount" to item.cgstAmount,
                    "sgstAmount" to item.sgstAmount,
                    "igstAmount" to item.igstAmount,
                    "taxAmount" to item.taxAmount,
                    "lineTotal" to item.lineTotal
                )
                billRef.collection("items").document(item.billItemId)
                    .set(itemData, SetOptions.merge())
                    .await()
            }
            true
        }.getOrDefault(false)
    }

    suspend fun fetchShopProfile(ownerUid: String): ShopEntity? {
        val db = firestore ?: return null
        return runCatching {
            val doc = db.collection("shops").document(ownerUid).get().await()
            if (!doc.exists()) return@runCatching null
            ShopEntity(
                shopId = ownerUid,
                ownerId = ownerUid,
                shopName = doc.getString("shopName").orEmpty(),
                ownerName = doc.getString("ownerName").orEmpty(),
                phoneNumber = doc.getString("phoneNumber").orEmpty(),
                address = doc.getString("address").orEmpty(),
                businessType = doc.getString("businessType") ?: "Retail",
                isGstRegistered = doc.getBoolean("isGstRegistered") ?: false,
                gstin = doc.getString("gstin")?.ifBlank { null },
                gstPricingMode = doc.getString("gstPricingMode") ?: "EXCLUSIVE",
                upiId = doc.getString("upiId").orEmpty(),
                logoUri = doc.getString("logoUri").orEmpty(),
                signatureUri = doc.getString("signatureUri").orEmpty(),
                footerNote = doc.getString("footerNote") ?: "Thank you for shopping with us!",
                isOnboardingComplete = doc.getBoolean("isOnboardingComplete") ?: false,
                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis(),
                syncStatus = "SYNCED"
            )
        }.getOrNull()
    }

    suspend fun fetchAllBills(ownerUid: String): List<Pair<BillEntity, List<BillItemEntity>>> {
        val db = firestore ?: return emptyList()
        return runCatching {
            val snapshot = db.collection("shops").document(ownerUid)
                .collection("bills").get().await()
            snapshot.documents.mapNotNull { doc ->
                val billId = doc.getString("billId") ?: return@mapNotNull null
                val bill = BillEntity(
                    billId = billId,
                    shopId = ownerUid,
                    customerName = doc.getString("customerName")?.ifBlank { null },
                    customerPhone = doc.getString("customerPhone")?.ifBlank { null },
                    customerEmail = doc.getString("customerEmail")?.ifBlank { null },
                    customerAddress = doc.getString("customerAddress")?.ifBlank { null },
                    customerGstin = doc.getString("customerGstin")?.ifBlank { null },
                    invoiceNumber = doc.getString("invoiceNumber") ?: "",
                    invoiceDate = doc.getLong("invoiceDate") ?: System.currentTimeMillis(),
                    subtotal = doc.getString("subtotal") ?: "0.00",
                    discountTotal = doc.getString("discountTotal") ?: "0.00",
                    overallDiscountPercent = (doc.getLong("overallDiscountPercent") ?: 0L).toInt(),
                    taxableAmount = doc.getString("taxableAmount") ?: "0.00",
                    cgstTotal = doc.getString("cgstTotal") ?: "0.00",
                    sgstTotal = doc.getString("sgstTotal") ?: "0.00",
                    igstTotal = doc.getString("igstTotal") ?: "0.00",
                    taxTotal = doc.getString("taxTotal") ?: "0.00",
                    roundOff = doc.getString("roundOff") ?: "0.00",
                    grandTotal = doc.getString("grandTotal") ?: "0.00",
                    paidAmount = doc.getString("paidAmount") ?: "0.00",
                    paymentMethod = doc.getString("paymentMethod") ?: "CASH",
                    paymentStatus = doc.getString("paymentStatus") ?: "PAID",
                    invoiceType = doc.getString("invoiceType") ?: "NON_GST",
                    transactionStatus = doc.getString("transactionStatus") ?: "ACTIVE",
                    updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis(),
                    syncStatus = "SYNCED"
                )
                val itemsSnap = doc.reference.collection("items").get().await()
                val items = itemsSnap.documents.mapNotNull { iDoc ->
                    val itemId = iDoc.getString("billItemId") ?: return@mapNotNull null
                    BillItemEntity(
                        billItemId = itemId,
                        billId = billId,
                        itemDescription = iDoc.getString("itemDescription") ?: "",
                        quantity = iDoc.getString("quantity") ?: "1",
                        unitPrice = iDoc.getString("unitPrice") ?: "0.00",
                        discountAmount = iDoc.getString("discountAmount") ?: "0",
                        taxableAmount = iDoc.getString("taxableAmount") ?: "0.00",
                        gstRatePercent = iDoc.getString("gstRatePercent") ?: "0",
                        cgstAmount = iDoc.getString("cgstAmount") ?: "0.00",
                        sgstAmount = iDoc.getString("sgstAmount") ?: "0.00",
                        igstAmount = iDoc.getString("igstAmount") ?: "0.00",
                        taxAmount = iDoc.getString("taxAmount") ?: "0.00",
                        lineTotal = iDoc.getString("lineTotal") ?: "0.00"
                    )
                }
                bill to items
            }
        }.getOrDefault(emptyList())
    }
}
