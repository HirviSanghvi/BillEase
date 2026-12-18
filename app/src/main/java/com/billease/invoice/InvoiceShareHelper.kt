package com.billease.invoice

import android.content.Context
import android.content.Intent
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
}
