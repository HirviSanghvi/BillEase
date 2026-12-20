package com.billease.data.remote

import android.content.Context
import com.billease.data.local.entity.BillEntity
import com.billease.data.local.entity.BillItemEntity
import com.billease.data.local.entity.ShopEntity
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * Syncs local Room records to Cloud Firestore under:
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
                "updatedAt" to shop.updatedAt
            )
            db.collection("shops").document(ownerUid)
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
                "invoiceNumber" to bill.invoiceNumber,
                "invoiceDate" to bill.invoiceDate,
                "subtotal" to bill.subtotal,
                "discountTotal" to bill.discountTotal,
                "taxableAmount" to bill.taxableAmount,
                "cgstTotal" to bill.cgstTotal,
                "sgstTotal" to bill.sgstTotal,
                "igstTotal" to bill.igstTotal,
                "taxTotal" to bill.taxTotal,
                "roundOff" to bill.roundOff,
                "grandTotal" to bill.grandTotal,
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
}
