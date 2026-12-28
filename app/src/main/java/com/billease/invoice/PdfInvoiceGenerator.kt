package com.billease.invoice

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.billease.R
import com.billease.ui.model.BillRecord
import com.billease.ui.model.BillStatus
import com.billease.ui.model.PaymentStatus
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

        // Render onto a 2x high-res Bitmap so text cannot be selected, copied, or edited
        val scale = 2
        val bitmap = android.graphics.Bitmap.createBitmap(595 * scale, 842 * scale, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        canvas.scale(scale.toFloat(), scale.toFloat())

        val centerX = 297.5f
        val left = 44f
        val right = 551f

        val primaryBlue = Color.parseColor("#2563EB")
        val softBlueBg = Color.parseColor("#EFF6FF")
        val softGrayBg = Color.parseColor("#F1F5F9")
        val borderGray = Color.parseColor("#E2E8F0")
        val textDark = Color.parseColor("#0F172A")
        val textMuted = Color.parseColor("#64748B")
        val paidGreenBg = Color.parseColor("#DCFCE7")
        val paidGreenText = Color.parseColor("#15803D")
        val unpaidAmberBg = Color.parseColor("#FEF3C7")
        val unpaidAmberText = Color.parseColor("#B45309")

        val centerBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val centerMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 11f
            textAlign = Paint.Align.CENTER
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 10f
        }
        val boldDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 12f
        }
        val rightBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 12f
            textAlign = Paint.Align.RIGHT
        }
        val rightBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 13f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var y = 36f

        // 1. Top Center Shop Logo (or initials badge like "SK")
        val logoSize = 54f
        val logoRect = RectF(centerX - logoSize / 2f, y, centerX + logoSize / 2f, y + logoSize)
        val hasLogo = shop.logoUri.isNotBlank() && File(shop.logoUri).exists()
        if (hasLogo) {
            val bitmap = runCatching { BitmapFactory.decodeFile(shop.logoUri) }.getOrNull()
            if (bitmap != null) {
                canvas.drawBitmap(bitmap, null, logoRect, null)
            } else {
                drawInitialsBadge(canvas, logoRect, shop.shopName)
            }
        } else {
            drawInitialsBadge(canvas, logoRect, shop.shopName)
        }
        y += logoSize + 18f

        // 2. Centered Shop Info
        canvas.drawText(shop.shopName.ifBlank { "BillEase Shop" }, centerX, y, centerBoldPaint)
        y += 18f
        if (shop.address.isNotBlank()) {
            canvas.drawText(shop.address, centerX, y, centerMutedPaint)
            y += 15f
        }
        if (shop.mobile.isNotBlank()) {
            canvas.drawText("Phone: ${shop.mobile}", centerX, y, centerMutedPaint)
            y += 15f
        }
        if (shop.isGstEnabled && shop.gstin.isNotBlank()) {
            canvas.drawText("GSTIN: ${shop.gstin}", centerX, y, centerMutedPaint)
            y += 15f
        }
        y += 14f

        // 3. Invoice No. & Date Card (Soft Blue)
        val invCardRect = RectF(left, y, right, y + 54f)
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBlueBg }
        canvas.drawRoundRect(invCardRect, 10f, 10f, cardFillPaint)

        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(bill.createdAtMillis))
        val blueBoldLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryBlue
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val blueBoldRight = Paint(blueBoldLeft).apply { textAlign = Paint.Align.RIGHT }
        val rightLabelPaint = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }

        canvas.drawText("Invoice no.", left + 16f, y + 20f, labelPaint)
        canvas.drawText("Date", right - 16f, y + 20f, rightLabelPaint)
        canvas.drawText(bill.invoiceNumber, left + 16f, y + 40f, blueBoldLeft)
        canvas.drawText(dateStr, right - 16f, y + 40f, blueBoldRight)
        y += 66f

        // 4. Billed To Card + Status Pill
        val billedRect = RectF(left, y, right, y + 66f)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderGray
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRoundRect(billedRect, 10f, 10f, strokePaint)

        canvas.drawText("Billed to", left + 16f, y + 20f, labelPaint)
        canvas.drawText(bill.customerName.ifBlank { "Walk-in Customer" }, left + 16f, y + 39f, boldDarkPaint)
        if (bill.customerMobile.isNotBlank()) {
            canvas.drawText(bill.customerMobile, left + 16f, y + 55f, Paint(labelPaint).apply { textSize = 11f })
        }

        val isPaid = bill.paymentStatus == PaymentStatus.PAID && bill.status == BillStatus.ACTIVE
        val pillText = when {
            bill.status == BillStatus.CANCELLED -> "CANCELLED"
            bill.status == BillStatus.REFUNDED -> "REFUNDED"
            isPaid -> "✓ PAID • ${bill.paymentMethod.label}"
            else -> "${bill.paymentStatus.label.uppercase()} • ${bill.paymentMethod.label}"
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isPaid) paidGreenBg else unpaidAmberBg
        }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isPaid) paidGreenText else unpaidAmberText
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val pillWidth = pillTextPaint.measureText(pillText) + 24f
        val pillRect = RectF(right - 16f - pillWidth, y + 20f, right - 16f, y + 46f)
        canvas.drawRoundRect(pillRect, 13f, 13f, pillPaint)
        canvas.drawText(pillText, pillRect.centerX(), y + 37f, pillTextPaint)
        y += 80f

        // 5. Items Table Header
        val headerRect = RectF(left, y, right, y + 28f)
        canvas.drawRoundRect(headerRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softGrayBg })
        val headerTextPaint = Paint(labelPaint).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightHeaderPaint = Paint(headerTextPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("ITEM", left + 14f, y + 18f, headerTextPaint)
        canvas.drawText("AMOUNT", right - 14f, y + 18f, rightHeaderPaint)
        y += 42f

        // Items
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderGray
            strokeWidth = 1f
        }
        bill.items.forEach { item ->
            canvas.drawText(item.name.take(36), left + 14f, y, boldDarkPaint)
            canvas.drawText(formatRupees(item.grossPaise), right - 14f, y, rightBoldPaint)
            y += 16f
            canvas.drawText("${item.quantity} × ${formatRupees(item.unitPricePaise)}", left + 14f, y, labelPaint)
            y += 18f
        }

        canvas.drawLine(left, y, right, y, dividerPaint)
        y += 22f

        // 6. Totals Breakdown
        canvas.drawText("Subtotal", left + 14f, y, bodyDarkPaint)
        canvas.drawText(formatRupees(bill.subtotalPaise), right - 14f, y, rightBodyPaint)
        y += 20f

        if (bill.totalDiscountPaise > 0) {
            canvas.drawText("Discount", left + 14f, y, bodyDarkPaint)
            canvas.drawText("− ${formatRupees(bill.totalDiscountPaise)}", right - 14f, y, rightBodyPaint)
            y += 20f
        }

        if (bill.isGstBill && bill.totalGstPaise > 0) {
            if (bill.isInterState) {
                canvas.drawText("IGST", left + 14f, y, bodyDarkPaint)
                canvas.drawText(formatRupees(bill.totalGstPaise), right - 14f, y, rightBodyPaint)
                y += 20f
            } else {
                val cgst = bill.totalGstPaise / 2
                val sgst = bill.totalGstPaise - cgst
                canvas.drawText("CGST", left + 14f, y, bodyDarkPaint)
                canvas.drawText(formatRupees(cgst), right - 14f, y, rightBodyPaint)
                y += 20f
                canvas.drawText("SGST", left + 14f, y, bodyDarkPaint)
                canvas.drawText(formatRupees(sgst), right - 14f, y, rightBodyPaint)
                y += 20f
            }
        }

        y += 6f

        // Highlighted TOTAL Box
        val totalRect = RectF(left, y, right, y + 52f)
        canvas.drawRoundRect(totalRect, 10f, 10f, cardFillPaint)
        canvas.drawRoundRect(totalRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BFDBFE")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        })
        val totalLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryBlue
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totalAmountPaint = Paint(totalLabelPaint).apply {
            textSize = 20f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("TOTAL", left + 16f, y + 32f, totalLabelPaint)
        canvas.drawText(formatRupees(bill.grandTotalPaise), right - 16f, y + 34f, totalAmountPaint)
        y += 68f

        // 7. Amount in Words
        val words = amountInWords(bill.grandTotalPaise)
        canvas.drawText(words, left, y, labelPaint)
        y += 32f

        // 8. Signature Block (Right-aligned)
        val sigRight = right - 10f
        val forPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 11f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("For ${shop.shopName.ifBlank { "Shop" }}", sigRight, y, forPaint)
        y += 8f

        if (shop.signatureUri.isNotBlank() && File(shop.signatureUri).exists()) {
            val sigBitmap = runCatching { BitmapFactory.decodeFile(shop.signatureUri) }.getOrNull()
            if (sigBitmap != null) {
                val sigRect = RectF(sigRight - 110f, y, sigRight, y + 38f)
                canvas.drawBitmap(sigBitmap, null, sigRect, null)
            }
        }
        y += 42f
        canvas.drawLine(sigRight - 130f, y, sigRight, y, dividerPaint)
        y += 14f
        canvas.drawText("Authorised Signatory", sigRight, y, rightLabelPaint)
        y += 28f

        // 9. Dashed Footer + BillEase Branding
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderGray
            strokeWidth = 1f
            pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
        }
        canvas.drawLine(left, y, right, y, dashPaint)
        y += 22f

        val footer = shop.footerNote.ifBlank { "Thank you for shopping with us!" }
        canvas.drawText(footer, centerX, y, Paint(centerBoldPaint).apply { textSize = 12f })
        y += 18f
        canvas.drawText("Generated by", centerX, y, centerMutedPaint)
        y += 6f
        val appLogo = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.billease_logo)
        }.getOrNull()
        if (appLogo != null) {
            val logoW = 90f
            val logoH = 34f
            val appLogoRect = RectF(centerX - logoW / 2f, y, centerX + logoW / 2f, y + logoH)
            canvas.drawBitmap(appLogo, null, appLogoRect, null)
        } else {
            y += 14f
            canvas.drawText("BillEase", centerX, y, Paint(centerBoldPaint).apply {
                textSize = 16f
                color = Color.parseColor("#1E3A8A")
            })
        }

        page.canvas.drawBitmap(bitmap, null, android.graphics.RectF(0f, 0f, 595f, 842f), android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG))
        bitmap.recycle()
        document.finishPage(page)
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    private fun drawInitialsBadge(canvas: android.graphics.Canvas, rect: RectF, shopName: String) {
        val initials = shopName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercaseChar() }
            .joinToString("")
            .ifBlank { "BE" }

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                Color.parseColor("#2563EB"),
                Color.parseColor("#7C3AED"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, 14f, 14f, badgePaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(initials, rect.centerX(), rect.centerY() + 7f, textPaint)
    }

    private fun amountInWords(paise: Long): String {
        val rupees = paise / 100L
        val remPaise = (paise % 100L).toInt()
        val rupeesWords = numberToWords(rupees)
        return if (remPaise > 0) {
            "Rupees $rupeesWords and ${numberToWords(remPaise.toLong())} Paise only"
        } else {
            "Rupees $rupeesWords only"
        }
    }

    private fun numberToWords(n: Long): String {
        if (n == 0L) return "Zero"
        val units = arrayOf(
            "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
            "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
            "Seventeen", "Eighteen", "Nineteen"
        )
        val tens = arrayOf("", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety")

        fun twoDigits(num: Int): String = when {
            num < 20 -> units[num]
            else -> tens[num / 10] + if (num % 10 != 0) " ${units[num % 10]}" else ""
        }

        val sb = StringBuilder()
        var rem = n
        if (rem >= 10_000_000) {
            sb.append(numberToWords(rem / 10_000_000)).append(" Crore ")
            rem %= 10_000_000
        }
        if (rem >= 100_000) {
            sb.append(twoDigits((rem / 100_000).toInt())).append(" Lakh ")
            rem %= 100_000
        }
        if (rem >= 1000) {
            sb.append(twoDigits((rem / 1000).toInt())).append(" Thousand ")
            rem %= 1000
        }
        if (rem >= 100) {
            sb.append(units[(rem / 100).toInt()]).append(" Hundred ")
            rem %= 100
        }
        if (rem > 0) {
            sb.append(twoDigits(rem.toInt()))
        }
        return sb.toString().trim()
    }
}
