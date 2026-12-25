package com.example.core.pdf

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.core.util.DateTimeUtil
import com.example.core.util.MoneyUtil
import com.example.data.local.CustomerEntity
import com.example.data.local.ReceiptEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

enum class ReceiptFormat(val label: String, val widthPt: Int, val heightPt: Int, val isThermal: Boolean) {
    A4("A4 PDF", 595, 842, false),
    A5("A5 PDF", 420, 595, false),
    THERMAL_80("80mm", 226, 600, true),
    THERMAL_58("58mm", 164, 560, true)
}

data class StatementLine(
    val timestamp: Long,
    val refNumber: String,
    val description: String,
    val purchasePaisa: Long,
    val paymentPaisa: Long,
    val method: String,
    val runningDuePaisa: Long
)

data class CustomerStatementData(
    val shopName: String,
    val shopCode: String,
    val shopLogoPath: String?,
    val shopAddress: String?,
    val shopPhone: String?,
    val customer: CustomerEntity,
    val startDateMillis: Long,
    val endDateMillis: Long,
    val openingDuePaisa: Long,
    val totalPurchasesPaisa: Long,
    val totalPaymentsPaisa: Long,
    val closingDuePaisa: Long,
    val lines: List<StatementLine>,
    val currencySymbol: String
)

object ReceiptPdfGenerator {

    private val emerald = Color.rgb(11, 110, 79)
    private val darkText = Color.rgb(20, 32, 27)
    private val mutedText = Color.rgb(90, 108, 100)
    private val dividerColor = Color.rgb(213, 225, 219)
    private val softBg = Color.rgb(240, 247, 244)

    fun generateReceiptPdf(
        context: Context,
        receipt: ReceiptEntity,
        format: ReceiptFormat,
        isBengali: Boolean,
        outputFile: File
    ): File {
        val shopJson = JSONObject(receipt.shopSnapshotJson)
        val customerJson = JSONObject(receipt.customerSnapshotJson)
        val payload = JSONObject(receipt.payloadJson)

        val width = format.widthPt
        val items = payload.optJSONArray("items") ?: JSONArray()
        val height = if (format.isThermal) {
            (320 + items.length() * 28).coerceAtLeast(420)
        } else {
            format.heightPt
        }

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(width, height, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas
        val margin = if (format.isThermal) 10f else 32f
        val contentWidth = width - margin * 2f
        var y = if (format.isThermal) 18f else 36f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald
            textSize = if (format.isThermal) 13f else 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = if (format.isThermal) 8f else 10.5f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = if (format.isThermal) 8.5f else 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = if (format.isThermal) 7.5f else 9.5f
        }
        val linePaint = Paint().apply {
            color = dividerColor
            strokeWidth = 1f
        }

        // Optional Logo
        val logoPath = shopJson.optString("logoPath", "")
        if (logoPath.isNotBlank()) {
            runCatching {
                val bmpFile = File(logoPath)
                if (bmpFile.exists()) {
                    val bmp = BitmapFactory.decodeFile(bmpFile.absolutePath)
                    if (bmp != null) {
                        val size = if (format.isThermal) 30f else 48f
                        c.drawBitmap(bmp, null, RectF(width / 2f - size / 2f, y, width / 2f + size / 2f, y + size), null)
                        y += size + 8f
                    }
                }
            }
        }

        // Shop Header
        c.drawText(shopJson.optString("shopName", "Smart Hisab BD"), width / 2f, y + titlePaint.textSize, titlePaint)
        y += titlePaint.textSize + 6f

        mutedPaint.textAlign = Paint.Align.CENTER
        shopJson.optString("address", "").takeIf { it.isNotBlank() }?.let {
            c.drawText(it.take(56), width / 2f, y + mutedPaint.textSize, mutedPaint)
            y += mutedPaint.textSize + 4f
        }
        shopJson.optString("primaryPhone", "").takeIf { it.isNotBlank() }?.let {
            c.drawText("Tel: $it", width / 2f, y + mutedPaint.textSize, mutedPaint)
            y += mutedPaint.textSize + 4f
        }
        val docTitle = if (payload.optString("type") == "PAYMENT") {
            if (isBengali) "পেমেন্ট রসিদ" else "PAYMENT RECEIPT"
        } else {
            if (isBengali) "বিক্রয় রসিদ" else "SALES RECEIPT"
        }
        c.drawText(docTitle, width / 2f, y + boldPaint.textSize, boldPaint.apply { textAlign = Paint.Align.CENTER })
        y += boldPaint.textSize + 8f
        boldPaint.textAlign = Paint.Align.LEFT
        mutedPaint.textAlign = Paint.Align.LEFT

        c.drawLine(margin, y, width - margin, y, linePaint)
        y += 12f

        // Metadata
        c.drawText("Receipt: ${receipt.receiptNumber}", margin, y, boldPaint)
        y += bodyPaint.textSize + 5f
        c.drawText("Date: ${DateTimeUtil.formatDateTime(receipt.createdAt, isBengali)}", margin, y, mutedPaint)
        y += mutedPaint.textSize + 5f
        val custName = customerJson.optString("name", if (isBengali) "ওয়াক-ইন কাস্টমার" else "Walk-in Customer")
        c.drawText("Customer: $custName", margin, y, bodyPaint)
        y += bodyPaint.textSize + 4f
        customerJson.optString("mobile", "").takeIf { it.isNotBlank() }?.let {
            c.drawText("Mobile: $it", margin, y, mutedPaint)
            y += mutedPaint.textSize + 4f
        }
        val statusText = payload.optString("paymentStatus", "PAID")
        c.drawText("Status: $statusText", margin, y, boldPaint.apply { color = emerald })
        boldPaint.color = darkText
        y += 10f

        c.drawLine(margin, y, width - margin, y, linePaint)
        y += 12f

        val currency = shopJson.optString("currencySymbol", "৳")

        if (payload.optString("type") == "PAYMENT") {
            val amount = payload.optLong("amountPaisa", 0L)
            val method = payload.optString("method", "CASH")
            val remDue = payload.optLong("remainingDuePaisa", 0L)
            drawSummaryRow(c, "Received Amount", MoneyUtil.formatBdt(amount, false, currency), margin, width - margin, y, boldPaint)
            y += 18f
            drawSummaryRow(c, "Payment Method", method, margin, width - margin, y, bodyPaint)
            y += 16f
            drawSummaryRow(c, "Remaining Due", MoneyUtil.formatBdt(remDue, false, currency), margin, width - margin, y, boldPaint)
            y += 20f
        } else {
            // Table Header
            val bgPaint = Paint().apply { color = softBg }
            c.drawRect(margin, y - 9f, width - margin, y + 6f, bgPaint)
            c.drawText("Item", margin + 2f, y + 2f, boldPaint)
            boldPaint.textAlign = Paint.Align.RIGHT
            c.drawText("Total", width - margin - 2f, y + 2f, boldPaint)
            boldPaint.textAlign = Paint.Align.LEFT
            y += 16f

            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                val name = item.optString("productName", "Item")
                val qty = item.optLong("qtyMilli", 1000L) / 1000.0
                val unit = item.optString("unit", "PCS")
                val price = item.optLong("unitPricePaisa", 0L)
                val total = item.optLong("totalPaisa", 0L)
                val qtyStr = if (qty % 1.0 == 0.0) qty.toInt().toString() else "%.2f".format(qty)
                c.drawText("${i + 1}. ${name.take(if (format.isThermal) 18 else 34)}", margin + 2f, y, bodyPaint)
                bodyPaint.textAlign = Paint.Align.RIGHT
                c.drawText(MoneyUtil.formatBdt(total, false, currency), width - margin - 2f, y, bodyPaint)
                bodyPaint.textAlign = Paint.Align.LEFT
                y += bodyPaint.textSize + 2f
                c.drawText("   $qtyStr $unit x ${MoneyUtil.formatBdt(price, false, currency)}", margin + 2f, y, mutedPaint)
                y += mutedPaint.textSize + 7f
            }

            c.drawLine(margin, y, width - margin, y, linePaint)
            y += 12f
            drawSummaryRow(c, "Subtotal", MoneyUtil.formatBdt(payload.optLong("subtotalPaisa"), false, currency), margin, width - margin, y, bodyPaint)
            y += 15f
            val disc = payload.optLong("discountPaisa")
            if (disc > 0L) {
                drawSummaryRow(c, "Discount", "-${MoneyUtil.formatBdt(disc, false, currency)}", margin, width - margin, y, bodyPaint)
                y += 15f
            }
            val charges = payload.optLong("chargesPaisa")
            if (charges > 0L) {
                drawSummaryRow(c, "Charges", MoneyUtil.formatBdt(charges, false, currency), margin, width - margin, y, bodyPaint)
                y += 15f
            }
            drawSummaryRow(c, "Grand Total", MoneyUtil.formatBdt(payload.optLong("grandTotalPaisa"), false, currency), margin, width - margin, y, boldPaint)
            y += 16f
            drawSummaryRow(c, "Total Paid", MoneyUtil.formatBdt(payload.optLong("paidPaisa"), false, currency), margin, width - margin, y, bodyPaint)
            y += 15f
            val due = payload.optLong("duePaisa")
            drawSummaryRow(c, "Due", MoneyUtil.formatBdt(due, false, currency), margin, width - margin, y, boldPaint.apply {
                color = if (due > 0L) Color.rgb(179, 38, 30) else emerald
            })
            boldPaint.color = darkText
            y += 20f
        }

        c.drawLine(margin, y, width - margin, y, linePaint)
        y += 16f

        mutedPaint.textAlign = Paint.Align.CENTER
        val footer = shopJson.optString("footerMessage", "Thank you, please visit again!")
        c.drawText(footer.take(60), width / 2f, y, mutedPaint)
        y += 12f
        c.drawText("Powered by Smart Hisab BD", width / 2f, y, mutedPaint)

        doc.finishPage(page)
        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { doc.writeTo(it) }
        doc.close()
        return outputFile
    }

    fun generateCustomerStatementPdf(
        data: CustomerStatementData,
        outputFile: File
    ): File {
        val doc = PdfDocument()
        val width = 595
        val height = 842
        val margin = 32f
        val linePaint = Paint().apply { color = dividerColor; strokeWidth = 1f }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald; textSize = 18f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText; textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkText; textSize = 9f }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedText; textSize = 8.5f }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, pageNum).create())
        var c = page.canvas
        var y = 40f

        c.drawText(data.shopName, margin, y, titlePaint)
        y += 16f
        c.drawText("${data.shopAddress.orEmpty()}  ${data.shopPhone.orEmpty()}".trim(), margin, y, mutedPaint)
        y += 18f
        c.drawLine(margin, y, width - margin, y, linePaint)
        y += 18f

        c.drawText("CUSTOMER LEDGER STATEMENT", margin, y, boldPaint)
        y += 14f
        val custTitle = data.customer.name ?: data.customer.mobileNumber ?: data.customer.customerCode
        c.drawText("Customer: $custTitle (${data.customer.customerCode})", margin, y, bodyPaint)
        y += 13f
        c.drawText("Period: ${DateTimeUtil.formatDate(data.startDateMillis, false)} to ${DateTimeUtil.formatDate(data.endDateMillis, false)}", margin, y, mutedPaint)
        y += 16f

        val cur = data.currencySymbol
        drawSummaryRow(c, "Opening Due", MoneyUtil.formatBdt(data.openingDuePaisa, false, cur), margin, width - margin, y, boldPaint)
        y += 14f
        drawSummaryRow(c, "Total Purchases", MoneyUtil.formatBdt(data.totalPurchasesPaisa, false, cur), margin, width - margin, y, bodyPaint)
        y += 14f
        drawSummaryRow(c, "Total Payments", MoneyUtil.formatBdt(data.totalPaymentsPaisa, false, cur), margin, width - margin, y, bodyPaint)
        y += 14f
        drawSummaryRow(c, "Closing Due", MoneyUtil.formatBdt(data.closingDuePaisa, false, cur), margin, width - margin, y, boldPaint.apply { color = emerald })
        boldPaint.color = darkText
        y += 18f

        c.drawRect(margin, y - 10f, width - margin, y + 6f, Paint().apply { color = softBg })
        c.drawText("Date", margin + 2f, y + 1f, boldPaint)
        c.drawText("Ref / Details", margin + 82f, y + 1f, boldPaint)
        c.drawText("Purchase", margin + 290f, y + 1f, boldPaint)
        c.drawText("Payment", margin + 375f, y + 1f, boldPaint)
        c.drawText("Due", width - margin - 20f, y + 1f, boldPaint)
        y += 16f

        data.lines.forEach { line ->
            if (y > height - 50f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, pageNum).create())
                c = page.canvas
                y = 40f
            }
            c.drawText(DateTimeUtil.formatDate(line.timestamp, false), margin + 2f, y, bodyPaint)
            c.drawText("${line.refNumber} ${line.description}".take(34), margin + 82f, y, bodyPaint)
            c.drawText(if (line.purchasePaisa > 0L) MoneyUtil.formatBdt(line.purchasePaisa, false, cur) else "-", margin + 290f, y, bodyPaint)
            c.drawText(if (line.paymentPaisa > 0L) MoneyUtil.formatBdt(line.paymentPaisa, false, cur) else "-", margin + 375f, y, bodyPaint)
            c.drawText(MoneyUtil.formatBdt(line.runningDuePaisa, false, cur), width - margin - 48f, y, bodyPaint)
            y += 14f
        }

        doc.finishPage(page)
        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { doc.writeTo(it) }
        doc.close()
        return outputFile
    }

    private fun drawSummaryRow(
        canvas: Canvas,
        label: String,
        value: String,
        left: Float,
        right: Float,
        y: Float,
        paint: Paint
    ) {
        val prev = paint.textAlign
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(label, left, y, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText(value, right, y, paint)
        paint.textAlign = prev
    }
}
