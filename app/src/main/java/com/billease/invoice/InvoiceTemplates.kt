package com.billease.invoice

import com.billease.ui.model.BillRecord
import com.billease.ui.model.ShopProfile
import com.billease.ui.model.formatRupees
import java.net.URLEncoder
import java.util.Locale

enum class InvoiceTemplate(val displayName: String, val description: String) {
    CLASSIC_BW("Classic B&W", "Clean black & white layout ideal for printing"),
    MODERN_TEAL("Modern Teal", "Branded teal accent header for WhatsApp sharing"),
    COMPACT_RECEIPT("Compact Receipt", "Quick, minimal receipt for juice shops & salons"),
    FORMAL_GST("Formal GST Invoice", "Full tax breakdown with HSN/GSTIN & signature line")
}

object InvoiceCustomizationHelper {

    const val DEFAULT_WHATSAPP_TEMPLATE =
        "Thank you for shopping at {{ShopName}}! Here is your invoice {{InvoiceNo}} of {{Total}}."

    fun formatWhatsAppMessage(
        template: String,
        shop: ShopProfile,
        bill: BillRecord
    ): String {
        val base = template.ifBlank { DEFAULT_WHATSAPP_TEMPLATE }
        return base
            .replace("{{ShopName}}", shop.shopName.ifBlank { "our shop" })
            .replace("{{InvoiceNo}}", bill.invoiceNumber)
            .replace("{{Total}}", formatRupees(bill.grandTotalPaise))
            .replace("{{CustomerName}}", bill.customerName.ifBlank { "Customer" })
    }

    /**
     * Generates a standard NPCI UPI payment URI that can be encoded
     * into a scannable "Scan to Pay" QR code on PDF invoices.
     */
    fun buildUpiPaymentUri(
        upiId: String,
        shopName: String,
        amountPaise: Long,
        invoiceNumber: String
    ): String? {
        if (upiId.isBlank() || amountPaise <= 0L) return null
        val amountStr = String.format(Locale.US, "%.2f", amountPaise / 100.0)
        val encodedName = URLEncoder.encode(shopName.ifBlank { "BillEase Shop" }, "UTF-8")
        val encodedNote = URLEncoder.encode("Bill $invoiceNumber", "UTF-8")
        return "upi://pay?pa=${upiId.trim()}&pn=$encodedName&am=$amountStr&cu=INR&tn=$encodedNote"
    }
}
