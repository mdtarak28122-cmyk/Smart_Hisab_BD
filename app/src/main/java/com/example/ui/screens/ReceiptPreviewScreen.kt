package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.pdf.ReceiptFormat
import com.example.core.util.DateTimeUtil
import com.example.core.util.MoneyUtil
import com.example.core.util.QrCodeGenerator
import com.example.core.util.ShopPresetCatalog
import com.example.data.local.ReceiptEntity
import com.example.ui.components.LocalImageOrInitials
import com.example.ui.components.StatusPill
import org.json.JSONArray
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptPreviewScreen(
    receipt: ReceiptEntity,
    isBengali: Boolean,
    onBack: () -> Unit,
    onExportPdf: (ReceiptFormat, android.net.Uri?, shareAfter: Boolean) -> Unit,
    onPrintPdf: ((ReceiptFormat) -> Unit)? = null,
    onCancelSale: ((saleId: String, reason: String) -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    var format by remember { mutableStateOf(ReceiptFormat.A4) }
    var showCancelDialog by remember { mutableStateOf(false) }

    val shopJson = remember(receipt.shopSnapshotJson) { JSONObject(receipt.shopSnapshotJson) }
    val customerJson = remember(receipt.customerSnapshotJson) { JSONObject(receipt.customerSnapshotJson) }
    val payload = remember(receipt.payloadJson) { JSONObject(receipt.payloadJson) }
    val currency = shopJson.optString("currencySymbol", "৳")
    val receiptType = payload.optString("type", "SALE")

    val qrBitmap = remember(receipt.id, receipt.receiptNumber) {
        val totalPaisa = if (receiptType == "PAYMENT") payload.optLong("amountPaisa") else payload.optLong("grandTotalPaisa")
        val paidPaisa = if (receiptType == "PAYMENT") payload.optLong("amountPaisa") else payload.optLong("paidPaisa")
        val duePaisa = if (receiptType == "PAYMENT") payload.optLong("remainingDuePaisa") else payload.optLong("duePaisa")
        val qrData = QrCodeGenerator.buildReceiptQrPayload(
            shopCode = shopJson.optString("shopCode", ""),
            shopName = shopJson.optString("shopName", "Smart Hisab BD"),
            receiptNumber = receipt.receiptNumber,
            dateIso = DateTimeUtil.formatDateIso(receipt.createdAt),
            type = receiptType,
            totalPaisa = totalPaisa,
            paidPaisa = paidPaisa,
            duePaisa = duePaisa,
            status = payload.optString("paymentStatus", "PAID")
        )
        QrCodeGenerator.generateSquareBitmap(qrData, sizePx = 360)
    }

    val pdfSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onExportPdf(format, uri, false)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(receipt.receiptNumber, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("receipt_preview_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                ReceiptFormat.entries.forEach { f ->
                    FilterChip(selected = format == f, onClick = { format = f }, label = { Text(f.label) })
                }
            }
            Spacer(Modifier.height(12.dp))

            val previewWidth = if (format.isThermal) 300.dp else 560.dp
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 3.dp,
                modifier = Modifier.widthIn(max = previewWidth).fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                    LocalImageOrInitials(
                        imagePath = shopJson.optString("logoPath").takeIf { it.isNotBlank() },
                        initialsText = shopJson.optString("shopName", "S"),
                        contentDescription = "Shop Logo",
                        size = 52.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = shopJson.optString("shopName"),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    shopJson.optString("customCategoryLabel").takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                    shopJson.optString("address").takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    }
                    val phones = listOfNotNull(
                        shopJson.optString("primaryPhone").takeIf { it.isNotBlank() },
                        shopJson.optString("altPhone").takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (phones.isNotBlank()) {
                        Text(phones, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(6.dp))
                    val templateKey = shopJson.optString("receiptTemplate", ShopPresetCatalog.TEMPLATE_MODERN)
                    Text(
                        text = ShopPresetCatalog.receiptHeading(templateKey, receiptType, isBengali),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    StatusPill(
                        text = payload.optString("paymentStatus", "PAID"),
                        containerColor = if (payload.optLong("duePaisa", 0L) > 0L) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (payload.optLong("duePaisa", 0L) > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(receipt.receiptNumber, style = MaterialTheme.typography.labelLarge)
                        Text(DateTimeUtil.formatDateTime(receipt.createdAt, isBengali), style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("${if (isBengali) "কাস্টমার" else "Customer"}: ${customerJson.optString("name")}", style = MaterialTheme.typography.bodySmall)
                        Text(customerJson.optString("mobile"), style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))

                    if (receiptType == "PAYMENT") {
                        ReceiptLine(if (isBengali) "প্রাপ্ত টাকা" else "Received Amount", MoneyUtil.formatBdt(payload.optLong("amountPaisa"), isBengali, currency), bold = true)
                        ReceiptLine(if (isBengali) "মাধ্যম" else "Method", payload.optString("method"))
                        ReceiptLine(if (isBengali) "অবশিষ্ট বাকি" else "Remaining Due", MoneyUtil.formatBdt(payload.optLong("remainingDuePaisa"), isBengali, currency), bold = true)
                    } else {
                        val items = payload.optJSONArray("items") ?: JSONArray()
                        for (i in 0 until items.length()) {
                            val obj = items.getJSONObject(i)
                            val qtyStr = MoneyUtil.formatMilli(obj.optLong("qtyMilli", 1000L), isBengali)
                            ReceiptLine(
                                "${DateTimeUtil.localizeDigits((i + 1).toString(), isBengali)}. ${obj.optString("productName")} ($qtyStr ${obj.optString("unit")})",
                                MoneyUtil.formatBdt(obj.optLong("totalPaisa"), isBengali, currency)
                            )
                            val desc = obj.optString("description", "").trim()
                            if (desc.isNotBlank()) {
                                Text(
                                    text = "   $desc",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))
                        ReceiptLine(if (isBengali) "সাবটোটাল" else "Subtotal", MoneyUtil.formatBdt(payload.optLong("subtotalPaisa"), isBengali, currency))
                        val disc = payload.optLong("discountPaisa")
                        if (disc > 0L) ReceiptLine(if (isBengali) "ছাড়" else "Discount", "-${MoneyUtil.formatBdt(disc, isBengali, currency)}")
                        val charges = payload.optLong("chargesPaisa")
                        if (charges > 0L) ReceiptLine(if (isBengali) "চার্জ" else "Charges", MoneyUtil.formatBdt(charges, isBengali, currency))
                        ReceiptLine(if (isBengali) "সর্বমোট" else "Grand Total", MoneyUtil.formatBdt(payload.optLong("grandTotalPaisa"), isBengali, currency), bold = true)
                        val tendered = payload.optLong("tenderedPaisa", payload.optLong("paidPaisa"))
                        val changeReturn = payload.optLong("changeReturnPaisa", 0L)
                        ReceiptLine(
                            if (isBengali) "পরিশোধিত" else "Paid",
                            MoneyUtil.formatBdt(if (changeReturn > 0L) tendered else payload.optLong("paidPaisa"), isBengali, currency)
                        )
                        if (changeReturn > 0L) {
                            ReceiptLine(
                                if (isBengali) "ফেরত টাকা" else "Change Return",
                                MoneyUtil.formatBdt(changeReturn, isBengali, currency),
                                bold = true
                            )
                        }
                        ReceiptLine(if (isBengali) "বাকি" else "Due", MoneyUtil.formatBdt(payload.optLong("duePaisa"), isBengali, currency), bold = true)
                        val payMethods = payload.optJSONArray("payments") ?: JSONArray()
                        if (payMethods.length() > 0) {
                            val summary = (0 until payMethods.length()).joinToString(", ") { idx ->
                                val pm = payMethods.getJSONObject(idx)
                                "${pm.optString("method")}: ${MoneyUtil.formatBdt(pm.optLong("amountPaisa"), isBengali, currency)}"
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${if (isBengali) "পেমেন্ট মাধ্যম" else "Payment"}: $summary",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Dedicated Square QR Scan Box
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))
                    if (qrBitmap != null) {
                        val qrSize = if (format.isThermal) 104.dp else 132.dp
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .background(Color.White, RoundedCornerShape(10.dp))
                                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                                .testTag("receipt_qr_box")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(qrSize).aspectRatio(1f)
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = if (isBengali) "রসিদ যাচাই QR কোড" else "Receipt verification QR code",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (isBengali) "রসিদ যাচাইয়ের জন্য স্ক্যান করুন" else "Scan QR to verify receipt",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF0B6E4F),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    shopJson.optString("termsAndConditions").takeIf { it.isNotBlank() }?.let { terms ->
                        Text(
                            text = terms,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Text(
                        text = shopJson.optString("footerMessage", "Thank you!"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                Button(
                    onClick = { pdfSaver.launch("${receipt.receiptNumber}_${format.name}.pdf") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("download_receipt_pdf")
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBengali) "PDF" else "Save PDF")
                }
                OutlinedButton(
                    onClick = { onExportPdf(format, null, true) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("share_receipt_pdf")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBengali) "শেয়ার" else "Share")
                }
                if (onPrintPdf != null) {
                    OutlinedButton(
                        onClick = { onPrintPdf(format) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("print_receipt_pdf")
                    ) {
                        Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBengali) "প্রিন্ট" else "Print")
                    }
                }
            }

            val saleId = receipt.saleId
            if (saleId != null && onCancelSale != null) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showCancelDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Outlined.Undo, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBengali) "রসিদ বাতিল ও রিভার্সাল" else "Cancel / Reverse Sale")
                }
            }
        }
    }

    if (showCancelDialog && receipt.saleId != null && onCancelSale != null) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text(if (isBengali) "রসিদ বাতিল করবেন?" else "Reverse this Sale?") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(if (isBengali) "কারণ লিখুন" else "Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelDialog = false
                        onCancelSale(receipt.saleId, reason)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(if (isBengali) "রিভার্স করুন" else "Reverse") }
            },
            dismissButton = { TextButton(onClick = { showCancelDialog = false }) { Text(if (isBengali) "বাতিল" else "Cancel") } }
        )
    }
}

@Composable
private fun ReceiptLine(label: String, value: String, bold: Boolean = false) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(value, style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall)
    }
}
