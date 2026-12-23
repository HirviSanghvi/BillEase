package com.billease.invoice

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.billease.ui.model.BillRecord
import com.billease.ui.model.ShopProfile

object InvoiceShareHelper {

    fun shareInvoicePdf(context: Context, shop: ShopProfile, bill: BillRecord) {
        val pdfFile = PdfInvoiceGenerator.generate(context, shop, bill)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Invoice ${bill.invoiceNumber} from ${shop.shopName}")
            putExtra(Intent.EXTRA_TEXT, "Please find attached invoice ${bill.invoiceNumber} from ${shop.shopName}.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(shareIntent, "Share Invoice via")
        )
    }

    /**
     * Explicit Intent: opens WhatsApp (or WhatsApp Business) directly with
     * the PDF invoice attached and a pre-filled caption, skipping the share sheet.
     * Falls back to the standard share sheet if WhatsApp is not installed.
     */
    fun shareInvoiceDirectlyToWhatsApp(context: Context, shop: ShopProfile, bill: BillRecord) {
        if (bill.customerMobile.isNotBlank()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Customer Mobile", bill.customerMobile))
            Toast.makeText(
                context,
                "Copied ${bill.customerMobile} — paste in WhatsApp",
                Toast.LENGTH_SHORT
            ).show()
        }

        val pdfFile = PdfInvoiceGenerator.generate(context, shop, bill)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val message = InvoiceCustomizationHelper.formatWhatsAppMessage(
            template = InvoiceCustomizationHelper.DEFAULT_WHATSAPP_TEMPLATE,
            shop = shop,
            bill = bill
        )

        val whatsappPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in whatsappPackages) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                setPackage(pkg)
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // Try next WhatsApp package
            }
        }

        // Graceful fallback if neither WhatsApp nor WhatsApp Business is installed
        shareInvoicePdf(context, shop, bill)
    }
}
