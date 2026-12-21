package com.billease.domain.model

import com.billease.ui.model.BillLineItem
import com.billease.ui.model.BillRecord

data class QuickItem(
    val name: String,
    val unitPricePaise: Long,
    val gstRatePercent: Int = 0
)

/**
 * Provides fast 1-tap item chips per business type and a helper
 * to repeat a customer's previous bill.
 */
object QuickItemsHelper {

    fun defaultItemsFor(businessType: String, isGstEnabled: Boolean): List<QuickItem> {
        val rate = if (isGstEnabled) 5 else 0
        return when {
            businessType.contains("Juice", ignoreCase = true) -> listOf(
                QuickItem("Mango Juice", 5000, rate),
                QuickItem("Orange Juice", 4000, rate),
                QuickItem("Mosambi Juice", 4000, rate),
                QuickItem("Cold Coffee", 6000, rate),
                QuickItem("Sandwich", 7000, rate)
            )
            businessType.contains("Salon", ignoreCase = true) -> listOf(
                QuickItem("Haircut", 15000, if (isGstEnabled) 18 else 0),
                QuickItem("Shaving / Beard Trim", 8000, if (isGstEnabled) 18 else 0),
                QuickItem("Hair Wash", 10000, if (isGstEnabled) 18 else 0),
                QuickItem("Facial", 50000, if (isGstEnabled) 18 else 0)
            )
            businessType.contains("Kirana", ignoreCase = true) -> listOf(
                QuickItem("Milk 500ml", 3000, 0),
                QuickItem("Bread Packet", 4000, 0),
                QuickItem("Sugar 1kg", 4800, rate),
                QuickItem("Basmati Rice 1kg", 11000, rate),
                QuickItem("Cooking Oil 1L", 14500, rate)
            )
            else -> listOf(
                QuickItem("Standard Item", 10000, rate),
                QuickItem("Service Charge", 20000, if (isGstEnabled) 18 else 0)
            )
        }
    }

    fun toBillLineItem(quickItem: QuickItem): BillLineItem {
        return BillLineItem(
            name = quickItem.name,
            quantity = 1,
            unitPricePaise = quickItem.unitPricePaise,
            gstRatePercent = quickItem.gstRatePercent
        )
    }

    fun cloneItemsForRepeatBill(bill: BillRecord): List<BillLineItem> {
        return bill.items.map { item ->
            BillLineItem(
                name = item.name,
                quantity = item.quantity,
                unitPricePaise = item.unitPricePaise,
                discountPercent = item.discountPercent,
                gstRatePercent = item.gstRatePercent
            )
        }
    }
}
