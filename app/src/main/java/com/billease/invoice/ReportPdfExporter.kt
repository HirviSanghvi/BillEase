package com.billease.invoice

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ReportPdfExporter {

    fun shareReportPdf(
        context: Context,
        title: String,
        generatedAt: String,
        summaryBoxes: List<Pair<String, String>>,
        columns: List<String>,
        rows: List<List<String>>,
        grandTotalRow: List<String>
    ) {
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val safeName = title.replace(Regex("[^A-Za-z0-9]"), "_")
        val file = File(dir, "$safeName.pdf")

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)

        val scale = 2
        val bitmap = Bitmap.createBitmap(595 * scale, 842 * scale, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        canvas.scale(scale.toFloat(), scale.toFloat())

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1D4ED8") }
        canvas.drawRect(0f, 0f, 595f, 56f, headerPaint)

        val headerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("BillEase Report", 32f, 35f, headerText)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 16f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
            textAlign = Paint.Align.CENTER
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10.5f
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        var y = 88f
        canvas.drawText(title, 297.5f, y, titlePaint)
        y += 16f
        canvas.drawText("Generated: $generatedAt", 297.5f, y, mutedPaint)
        y += 24f

        // Summary boxes
        val boxWidth = (595f - 64f - (summaryBoxes.size - 1) * 10f) / summaryBoxes.size.coerceAtLeast(1)
        summaryBoxes.forEachIndexed { i, (label, value) ->
            val x = 32f + i * (boxWidth + 10f)
            canvas.drawRoundRect(RectF(x, y, x + boxWidth, y + 48f), 6f, 6f, borderPaint)
            canvas.drawText(label, x + 10f, y + 18f, bodyPaint)
            canvas.drawText(value, x + 10f, y + 36f, boldPaint)
        }
        y += 72f

        // Table
        val colWidth = (595f - 64f) / columns.size.coerceAtLeast(1)
        val tableHeaderBg = Paint().apply { color = Color.parseColor("#F1F5F9") }
        canvas.drawRect(32f, y, 563f, y + 26f, tableHeaderBg)
        canvas.drawRect(32f, y, 563f, y + 26f, borderPaint)
        columns.forEachIndexed { i, col ->
            canvas.drawText(col, 40f + i * colWidth, y + 17f, boldPaint)
        }
        y += 26f

        rows.forEach { row ->
            canvas.drawRect(32f, y, 563f, y + 26f, borderPaint)
            row.forEachIndexed { i, cell ->
                canvas.drawText(cell, 40f + i * colWidth, y + 17f, bodyPaint)
            }
            y += 26f
        }

        canvas.drawRect(32f, y, 563f, y + 28f, tableHeaderBg)
        canvas.drawRect(32f, y, 563f, y + 28f, borderPaint)
        grandTotalRow.forEachIndexed { i, cell ->
            canvas.drawText(cell, 40f + i * colWidth, y + 18f, boldPaint)
        }

        page.canvas.drawBitmap(bitmap, null, RectF(0f, 0f, 595f, 842f), Paint(Paint.ANTI_ALIAS_FLAG))
        bitmap.recycle()
        document.finishPage(page)

        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Report PDF"))
    }
}
