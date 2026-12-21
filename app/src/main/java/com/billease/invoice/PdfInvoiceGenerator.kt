package com.billease.invoice

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.billease.ui.model.BillRecord
import com.billease.ui.model.BillStatus
import com.billease.ui.model.ShopProfile
import com.billease.ui.model.formatRupees
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfInvoiceGenerator {

    fun generate(context: Context, shop: ShopProfile, bill: BillRecord): File {
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val file = File(dir, "${bill.invoiceNumber}.pdf")

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        var y = 48f
        val left = 40f
        val right = 555f

        // Draw uploaded shop logo in top-right corner if available
        if (shop.logoUri.isNotBlank() && File(shop.logoUri).exists()) {
            runCatching {
                val logoBitmap = BitmapFactory.decodeFile(shop.logoUri)
                if (logoBitmap != null) {
                    val destRect = RectF(490f, 28f, 555f, 93f)
                    canvas.drawBitmap(logoBitmap, null, destRect, null)
                }
            }
        }

        canvas.drawText(shop.shopName, left, y, titlePaint)
        y += 18f
        if (shop.address.isNotBlank()) {
            canvas.drawText(shop.address, left, y, bodyPaint)
            y += 16f
        }
        if (shop.mobile.isNotBlank()) {
            canvas.drawText("Phone: ${shop.mobile}", left, y, bodyPaint)
            y += 16f
        }
        if (shop.isGstEnabled && shop.gstin.isNotBlank()) {
            canvas.drawText("GSTIN: ${shop.gstin}", left, y, bodyPaint)
            y += 16f
        }

        y += 8f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 20f

        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            .format(Date(bill.createdAtMillis))

        canvas.drawText("Invoice: ${bill.invoiceNumber}", left, y, boldPaint)
        canvas.drawText("Date: $dateStr", 340f, y, bodyPaint)
        y += 16f

        val customerText = bill.customerName.ifEmpty { "Walk-in Customer" } +
            if (bill.customerMobile.isNotBlank()) " (${bill.customerMobile})" else ""
        canvas.drawText("Customer: $customerText", left, y, bodyPaint)
        canvas.drawText("Payment: ${bill.paymentMethod.label} (${bill.paymentStatus.label})", 340f, y, bodyPaint)
        y += 18f

        if (bill.status == BillStatus.CANCELLED) {
            val cancelPaint = Paint(boldPaint).apply { color = Color.RED }
            canvas.drawText("STATUS: CANCELLED", left, y, cancelPaint)
            y += 18f
        }

        canvas.drawLine(left, y, right, y, linePaint)
        y += 18f

        canvas.drawText("Item", left, y, boldPaint)
        canvas.drawText("Qty", 300f, y, boldPaint)
        canvas.drawText("Rate", 365f, y, boldPaint)
        canvas.drawText("Amount", 475f, y, boldPaint)
        y += 10f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 18f

        bill.items.forEach { item ->
            canvas.drawText(item.name.take(36), left, y, bodyPaint)
            canvas.drawText(item.quantity.toString(), 300f, y, bodyPaint)
            canvas.drawText(formatRupees(item.unitPricePaise), 365f, y, bodyPaint)
            canvas.drawText(formatRupees(item.totalPaise), 475f, y, bodyPaint)
            y += 18f
        }

        y += 8f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 20f

        canvas.drawText("Subtotal:", 365f, y, bodyPaint)
        canvas.drawText(formatRupees(bill.subtotalPaise), 475f, y, bodyPaint)
        y += 16f

        if (bill.totalDiscountPaise > 0) {
            canvas.drawText("Discount:", 365f, y, bodyPaint)
            canvas.drawText("- ${formatRupees(bill.totalDiscountPaise)}", 475f, y, bodyPaint)
            y += 16f
        }

        if (bill.isGstBill) {
            val cgst = bill.totalGstPaise / 2
            val sgst = bill.totalGstPaise - cgst
            canvas.drawText("CGST:", 365f, y, bodyPaint)
            canvas.drawText(formatRupees(cgst), 475f, y, bodyPaint)
            y += 16f
            canvas.drawText("SGST:", 365f, y, bodyPaint)
            canvas.drawText(formatRupees(sgst), 475f, y, bodyPaint)
            y += 16f
        }

        y += 4f
        canvas.drawText("Grand Total:", 365f, y, boldPaint)
        canvas.drawText(formatRupees(bill.grandTotalPaise), 475f, y, boldPaint)

        y += 28f
        if (shop.upiId.isNotBlank()) {
            canvas.drawText("Pay via UPI: ${shop.upiId}", left, y, boldPaint)
            y += 18f
        }
        val footer = shop.footerNote.ifBlank { "Thank you for shopping with ${shop.shopName}!" }
        canvas.drawText(footer, left, y, bodyPaint)

        document.finishPage(page)
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }
}
