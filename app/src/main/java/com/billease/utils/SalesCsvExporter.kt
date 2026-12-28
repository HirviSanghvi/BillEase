package com.billease.utils

import android.content.Context
import com.billease.ui.model.BillRecord
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports monthly/daily sales reports to a CA-ready CSV file
 * stored in app-private cache (shareable via WhatsApp / Email).
 */
object SalesCsvExporter {

    fun exportToCsv(context: Context, bills: List<BillRecord>, fileName: String = "BillEase_Sales_Report.csv"): File {
        val dateFormat = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault())
        val sb = StringBuilder()
        sb.appendLine("Invoice No,Date,Customer,Mobile,Subtotal,Discount,GST,Grand Total,Paid,Payment Method,Payment Status,Bill Status")

        for (bill in bills) {
            val date = dateFormat.format(Date(bill.createdAtMillis))
            val customer = csvEscape(bill.customerName.ifBlank { "Walk-in Customer" })
            val mobile = csvEscape(bill.customerMobile)
            val subtotal = formatPlain(bill.subtotalPaise)
            val discount = formatPlain(bill.totalDiscountPaise)
            val gst = formatPlain(bill.totalGstPaise)
            val total = formatPlain(bill.grandTotalPaise)
            val paid = formatPlain(bill.effectivePaidPaise)

            sb.appendLine(
                "${bill.invoiceNumber},$date,$customer,$mobile,$subtotal,$discount,$gst,$total,$paid,${bill.paymentMethod.label},${bill.paymentStatus.label},${bill.status.label}"
            )
        }

        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val outFile = File(dir, fileName)
        outFile.writeText(sb.toString())
        return outFile
    }

    private fun formatPlain(paise: Long): String = String.format(Locale.US, "%.2f", paise / 100.0)

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\"")) "\"$escaped\"" else escaped
    }
}
