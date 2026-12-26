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
import com.example.core.util.QrCodeGenerator
import com.example.core.util.ShopPresetCatalog
import com.example.data.local.CustomerEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.ReceiptEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

enum class ReceiptFormat(val label: String, val widthPt: Int, val heightPt: Int, val isThermal: Boolean) {
    A4("A4 PDF", 595, 842, false),
    A5("A5 PDF", 420, 595, false),
    THERMAL_80("80mm", 226, 680, true),
    THERMAL_58("58mm", 164, 640, true)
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

data class MonthlyReportData(
    val shopName: String,
    val shopCode: String,
    val shopAddress: String?,
    val shopPhone: String?,
    val ownerEmail: String?,
    val year: Int,
    val month1Based: Int,
    val totalIncomePaisa: Long,
    val totalExpensePaisa: Long,
    val netIncomePaisa: Long,
    val totalSalesPaisa: Long,
    val salesPaidPaisa: Long,
    val salesDuePaisa: Long,
    val dueCollectedPaisa: Long,
    val incomes: List<IncomeEntity>,
    val expenses: List<ExpenseEntity>,
    val currencySymbol: String
)

object ReceiptPdfGenerator {

    private val emerald = Color.rgb(11, 110, 79)
    private val darkText = Color.rgb(20, 32, 27)
    private val mutedText = Color.rgb(90, 108, 100)
    private val dividerColor = Color.rgb(213, 225, 219)
    private val softBg = Color.rgb(240, 247, 244)
    private val errorRed = Color.rgb(179, 38, 30)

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
        val qrSizePt = if (format.isThermal) 72f else 90f
        val extraDescHeight = (0 until items.length()).count {
            items.getJSONObject(it).optString("description", "").isNotBlank()
        } * 11
        val terms = shopJson.optString("termsAndConditions", "")
        val termsHeight = if (terms.isNotBlank()) 32 else 0
        val height = if (format.isThermal) {
            (465 + items.length() * 30 + extraDescHeight + termsHeight).coerceAtLeast(540)
        } else {
            format.heightPt
        }

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(width, height, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas
        val margin = if (format.isThermal) 10f else 32f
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
        y += titlePaint.textSize + 5f

        mutedPaint.textAlign = Paint.Align.CENTER
        shopJson.optString("customCategoryLabel", "").takeIf { it.isNotBlank() }?.let {
            c.drawText(it.take(52), width / 2f, y + mutedPaint.textSize, mutedPaint)
            y += mutedPaint.textSize + 3f
        }
        shopJson.optString("address", "").takeIf { it.isNotBlank() }?.let {
            c.drawText(it.take(56), width / 2f, y + mutedPaint.textSize, mutedPaint)
            y += mutedPaint.textSize + 4f
        }
        val phoneText = listOfNotNull(
            shopJson.optString("primaryPhone", "").takeIf { it.isNotBlank() },
            shopJson.optString("altPhone", "").takeIf { it.isNotBlank() }
        ).joinToString(" / ")
        if (phoneText.isNotBlank()) {
            c.drawText("Tel: $phoneText", width / 2f, y + mutedPaint.textSize, mutedPaint)
            y += mutedPaint.textSize + 4f
        }
        val receiptType = payload.optString("type", "SALE")
        val templateKey = shopJson.optString("receiptTemplate", ShopPresetCatalog.TEMPLATE_MODERN)
        val docTitle = ShopPresetCatalog.receiptHeading(templateKey, receiptType, isBengali)
        c.drawText(docTitle, width / 2f, y + boldPaint.textSize, boldPaint.apply { textAlign = Paint.Align.CENTER })
        y += boldPaint.textSize + 8f
        boldPaint.textAlign = Paint.Align.LEFT
        mutedPaint.textAlign = Paint.Align.LEFT

        c.drawLine(margin, y, width - margin, y, linePaint)
        y += 12f

        // Metadata
        c.drawText("Receipt: ${receipt.receiptNumber}", margin, y, boldPaint)
        y += bodyPaint.textSize + 5f
        c.drawText("Date: ${DateTimeUtil.formatDateTime(receipt.createdAt, false)}", margin, y, mutedPaint)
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
        val totalForQr: Long
        val paidForQr: Long
        val dueForQr: Long

        if (receiptType == "PAYMENT") {
            val amount = payload.optLong("amountPaisa", 0L)
            val method = payload.optString("method", "CASH")
            val remDue = payload.optLong("remainingDuePaisa", 0L)
            totalForQr = amount
            paidForQr = amount
            dueForQr = remDue
            drawSummaryRow(c, "Received Amount", MoneyUtil.formatBdt(amount, false, currency), margin, width - margin, y, boldPaint)
            y += 18f
            drawSummaryRow(c, "Payment Method", method, margin, width - margin, y, bodyPaint)
            y += 16f
            drawSummaryRow(c, "Remaining Due", MoneyUtil.formatBdt(remDue, false, currency), margin, width - margin, y, boldPaint)
            y += 20f
        } else {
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
                val qtyMilli = item.optLong("qtyMilli", 1000L)
                val unit = item.optString("unit", "PCS")
                val price = item.optLong("unitPricePaisa", 0L)
                val total = item.optLong("totalPaisa", 0L)
                val qtyStr = MoneyUtil.formatMilliPlain(qtyMilli)
                c.drawText("${i + 1}. ${name.take(if (format.isThermal) 18 else 34)}", margin + 2f, y, bodyPaint)
                bodyPaint.textAlign = Paint.Align.RIGHT
                c.drawText(MoneyUtil.formatBdt(total, false, currency), width - margin - 2f, y, bodyPaint)
                bodyPaint.textAlign = Paint.Align.LEFT
                y += bodyPaint.textSize + 2f
                c.drawText("   $qtyStr $unit x ${MoneyUtil.formatBdt(price, false, currency)}", margin + 2f, y, mutedPaint)
                y += mutedPaint.textSize + 3f
                val itemDesc = item.optString("description", "").trim()
                if (itemDesc.isNotBlank()) {
                    c.drawText("   ${itemDesc.take(if (format.isThermal) 24 else 58)}", margin + 2f, y, mutedPaint)
                    y += mutedPaint.textSize + 3f
                }
                y += 4f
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
            totalForQr = payload.optLong("grandTotalPaisa")
            val tendered = payload.optLong("tenderedPaisa", payload.optLong("paidPaisa"))
            paidForQr = payload.optLong("paidPaisa")
            val changeReturn = payload.optLong("changeReturnPaisa", 0L)
            dueForQr = payload.optLong("duePaisa")
            drawSummaryRow(c, "Grand Total", MoneyUtil.formatBdt(totalForQr, false, currency), margin, width - margin, y, boldPaint)
            y += 15f
            drawSummaryRow(c, "Total Paid", MoneyUtil.formatBdt(if (changeReturn > 0L) tendered else paidForQr, false, currency), margin, width - margin, y, bodyPaint)
            y += 14f
            if (changeReturn > 0L) {
                drawSummaryRow(c, "Change Return", MoneyUtil.formatBdt(changeReturn, false, currency), margin, width - margin, y, boldPaint.apply { color = emerald })
                boldPaint.color = darkText
                y += 14f
            }
            drawSummaryRow(c, "Due", MoneyUtil.formatBdt(dueForQr, false, currency), margin, width - margin, y, boldPaint.apply {
                color = if (dueForQr > 0L) errorRed else emerald
            })
            boldPaint.color = darkText
            y += 14f
            val payMethods = payload.optJSONArray("payments") ?: JSONArray()
            if (payMethods.length() > 0) {
                val methodSummary = (0 until payMethods.length()).joinToString(", ") { idx ->
                    val pm = payMethods.getJSONObject(idx)
                    "${pm.optString("method")}: ${MoneyUtil.formatBdt(pm.optLong("amountPaisa"), false, currency)}"
                }
                c.drawText("Payment: ${methodSummary.take(64)}", margin, y, mutedPaint)
                y += 14f
            }
        }

        // Dedicated Square Verification QR Code Box inside receipt
        c.drawLine(margin, y, width - margin, y, linePaint)
        y += 12f
        val qrPayload = QrCodeGenerator.buildReceiptQrPayload(
            shopCode = shopJson.optString("shopCode", ""),
            shopName = shopJson.optString("shopName", "Smart Hisab BD"),
            receiptNumber = receipt.receiptNumber,
            dateIso = DateTimeUtil.formatDateIso(receipt.createdAt),
            type = receiptType,
            totalPaisa = totalForQr,
            paidPaisa = paidForQr,
            duePaisa = dueForQr,
            status = statusText
        )
        val qrBitmap = QrCodeGenerator.generateSquareBitmap(qrPayload, sizePx = 320)
        if (qrBitmap != null) {
            val qrLeft = (width - qrSizePt) / 2f
            val borderPaint = Paint().apply {
                color = emerald
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val boxRect = RectF(qrLeft - 5f, y - 2f, qrLeft + qrSizePt + 5f, y + qrSizePt + 8f)
            c.drawRoundRect(boxRect, 6f, 6f, Paint().apply { color = Color.WHITE })
            c.drawRoundRect(boxRect, 6f, 6f, borderPaint)
            c.drawBitmap(qrBitmap, null, RectF(qrLeft, y + 3f, qrLeft + qrSizePt, y + qrSizePt + 3f), null)
            y += qrSizePt + 18f
            mutedPaint.textAlign = Paint.Align.CENTER
            c.drawText("Scan QR to verify • ${receipt.receiptNumber}", width / 2f, y, mutedPaint)
            y += 14f
        }

        mutedPaint.textAlign = Paint.Align.CENTER
        if (terms.isNotBlank()) {
            terms.lines().take(3).forEach { line ->
                c.drawText(line.take(if (format.isThermal) 34 else 72), width / 2f, y, mutedPaint)
                y += 10f
            }
            y += 3f
        }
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

    fun generateMonthlyReportPdf(
        data: MonthlyReportData,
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
        val cur = data.currencySymbol

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, pageNum).create())
        var c = page.canvas
        var y = 40f

        fun newPageIfNeeded(needed: Float = 24f) {
            if (y + needed > height - 44f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, pageNum).create())
                c = page.canvas
                y = 40f
            }
        }

        c.drawText(data.shopName, margin, y, titlePaint)
        y += 16f
        val subtitle = listOfNotNull(
            data.shopAddress?.takeIf { it.isNotBlank() },
            data.shopPhone?.takeIf { it.isNotBlank() },
            data.ownerEmail?.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        if (subtitle.isNotBlank()) {
            c.drawText(subtitle.take(86), margin, y, mutedPaint)
            y += 14f
        }
        c.drawLine(margin, y, width - margin, y, linePaint)
        y += 18f

        val periodLabel = DateTimeUtil.monthYearLabel(data.year, data.month1Based, false)
        c.drawText("MONTHLY INCOME & EXPENSE REPORT — $periodLabel", margin, y, boldPaint)
        y += 14f
        c.drawText("Generated: ${DateTimeUtil.formatDateTime(DateTimeUtil.nowEpochMillis(), false)} (Asia/Dhaka)", margin, y, mutedPaint)
        y += 18f

        // Box 1: Monthly Income & Expense Summary
        c.drawRect(margin, y - 10f, width - margin, y + 54f, Paint().apply { color = softBg })
        drawSummaryRow(c, "Total Income (Manual)", MoneyUtil.formatBdt(data.totalIncomePaisa, false, cur), margin + 10f, width - margin - 10f, y + 4f, boldPaint)
        drawSummaryRow(c, "Total Expense", MoneyUtil.formatBdt(data.totalExpensePaisa, false, cur), margin + 10f, width - margin - 10f, y + 22f, boldPaint.apply { color = errorRed })
        boldPaint.color = darkText
        drawSummaryRow(
            c,
            "Net Income (Income - Expense)",
            MoneyUtil.formatBdt(data.netIncomePaisa, false, cur),
            margin + 10f,
            width - margin - 10f,
            y + 40f,
            boldPaint.apply { color = if (data.netIncomePaisa < 0L) errorRed else emerald }
        )
        boldPaint.color = darkText
        y += 72f

        // Box 2: Separate Sales / Due / Collection Summary
        c.drawText("SALES, DUE & COLLECTION SUMMARY (SEPARATE)", margin, y, boldPaint)
        y += 14f
        drawSummaryRow(c, "Total Sales (Active)", MoneyUtil.formatBdt(data.totalSalesPaisa, false, cur), margin, width - margin, y, bodyPaint)
        y += 14f
        drawSummaryRow(c, "Paid on Sales", MoneyUtil.formatBdt(data.salesPaidPaisa, false, cur), margin, width - margin, y, bodyPaint)
        y += 14f
        drawSummaryRow(c, "Credit / Due from Sales", MoneyUtil.formatBdt(data.salesDuePaisa, false, cur), margin, width - margin, y, bodyPaint)
        y += 14f
        drawSummaryRow(c, "Due Collected (Payments)", MoneyUtil.formatBdt(data.dueCollectedPaisa, false, cur), margin, width - margin, y, boldPaint)
        y += 18f

        c.drawLine(margin, y, width - margin, y, linePaint)
        y += 18f

        // Income Ledger
        c.drawText("DAILY INCOME ENTRIES (${data.incomes.size})", margin, y, boldPaint)
        y += 14f
        if (data.incomes.isEmpty()) {
            c.drawText("No income entries recorded for this month.", margin, y, mutedPaint)
            y += 16f
        } else {
            data.incomes.forEach { inc ->
                newPageIfNeeded(18f)
                c.drawText(inc.incomeDate, margin, y, bodyPaint)
                c.drawText("${inc.category} • ${inc.description.orEmpty()} (${inc.method})".take(48), margin + 78f, y, bodyPaint)
                bodyPaint.textAlign = Paint.Align.RIGHT
                c.drawText(MoneyUtil.formatBdt(inc.amountPaisa, false, cur), width - margin, y, bodyPaint)
                bodyPaint.textAlign = Paint.Align.LEFT
                y += 14f
            }
            y += 8f
        }

        // Expense Ledger
        newPageIfNeeded(32f)
        c.drawLine(margin, y, width - margin, y, linePaint)
        y += 18f
        c.drawText("DAILY EXPENSE ENTRIES (${data.expenses.size})", margin, y, boldPaint)
        y += 14f
        if (data.expenses.isEmpty()) {
            c.drawText("No expense entries recorded for this month.", margin, y, mutedPaint)
            y += 16f
        } else {
            data.expenses.forEach { exp ->
                newPageIfNeeded(18f)
                c.drawText(exp.expenseDate, margin, y, bodyPaint)
                c.drawText("${exp.category} • ${exp.description.orEmpty()} (${exp.method})".take(48), margin + 78f, y, bodyPaint)
                bodyPaint.textAlign = Paint.Align.RIGHT
                c.drawText(MoneyUtil.formatBdt(exp.amountPaisa, false, cur), width - margin, y, bodyPaint)
                bodyPaint.textAlign = Paint.Align.LEFT
                y += 14f
            }
        }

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
