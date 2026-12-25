package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.util.MoneyUtil
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.data.repository.DraftPaymentSplit
import com.example.data.repository.DraftSaleItem
import com.example.ui.components.StatusPill

val PAYMENT_METHODS = listOf("CASH", "BKASH", "NAGAD", "ROCKET", "BANK", "CARD", "OTHER")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewSaleScreen(
    customers: List<CustomerEntity>,
    products: List<ProductEntity>,
    currencySymbol: String,
    isBengali: Boolean,
    onBack: () -> Unit,
    onQuickAddCustomer: () -> Unit,
    onSaveSale: (
        customer: CustomerEntity?,
        items: List<DraftSaleItem>,
        discountPaisa: Long,
        chargesPaisa: Long,
        payments: List<DraftPaymentSplit>,
        notes: String,
        onResult: (Boolean, String?) -> Unit
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showProductPicker by remember { mutableStateOf(false) }
    var showManualItemDialog by remember { mutableStateOf(false) }

    val items = remember { mutableStateListOf<DraftSaleItem>() }
    var overallDiscountText by remember { mutableStateOf("0") }
    var chargesText by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }

    var paymentMode by remember { mutableStateOf("PAID") } // PAID, PARTIAL, DUE
    var selectedMethod by remember { mutableStateOf("CASH") }
    var paidAmountText by remember { mutableStateOf("") }
    val extraSplits = remember { mutableStateListOf<DraftPaymentSplit>() }
    var saving by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    val subtotal = items.sumOf { it.lineTotalPaisa }
    val discount = MoneyUtil.parseTakaToPaisa(overallDiscountText) ?: 0L
    val charges = MoneyUtil.parseTakaToPaisa(chargesText) ?: 0L
    val grandTotal = (subtotal - discount + charges).coerceAtLeast(0L)
    val mainPaid = when (paymentMode) {
        "PAID" -> grandTotal
        "DUE" -> 0L
        else -> MoneyUtil.parseTakaToPaisa(paidAmountText) ?: 0L
    }
    val totalPaid = (mainPaid + extraSplits.sumOf { it.amountPaisa }).coerceAtMost(grandTotal)
    val due = (grandTotal - totalPaid).coerceAtLeast(0L)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (isBengali) "নতুন বিক্রি / বাজার রসিদ" else "New Sale / Receipt", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("new_sale_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding()
        ) {
            // Step 1: Customer Selection
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(if (isBengali) "১. কাস্টমার নির্বাচন" else "1. Select Customer", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showCustomerPicker = true }, modifier = Modifier.weight(1f).testTag("select_customer_button")) {
                                Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(selectedCustomer?.let { it.name ?: it.mobileNumber ?: it.customerCode } ?: (if (isBengali) "ওয়াক-ইন / বাছুন" else "Walk-in / Select"))
                            }
                            if (selectedCustomer != null) {
                                TextButton(onClick = { selectedCustomer = null }) {
                                    Text(if (isBengali) "রিসেট" else "Clear")
                                }
                            } else {
                                TextButton(onClick = onQuickAddCustomer) {
                                    Text(if (isBengali) "+ নতুন" else "+ New")
                                }
                            }
                        }
                    }
                }
            }

            // Step 2: Add Products
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showManualItemDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("add_manual_item_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBengali) "ম্যানুয়াল পণ্য" else "Manual Item")
                    }
                    OutlinedButton(
                        onClick = { showProductPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pick_saved_product_button")
                    ) {
                        Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBengali) "স্টক পণ্য" else "Saved Stock")
                    }
                }
            }

            items(items, key = { it.localId }) { item ->
                val qtyStr = (item.qtyMilli / 1000.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else "%.2f".format(it) }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.productName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                "$qtyStr ${item.unit} × ${MoneyUtil.formatBdt(item.unitPricePaisa, isBengali, currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            MoneyUtil.formatBdt(item.lineTotalPaisa, isBengali, currencySymbol),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { items.remove(item) }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove")
                        }
                    }
                }
            }

            // Step 3: Summary & Payment
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                        Text(if (isBengali) "৩. বিল ও পেমেন্ট" else "3. Bill & Payment", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = overallDiscountText, onValueChange = { overallDiscountText = it }, label = { Text(if (isBengali) "ছাড় (৳)" else "Discount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = chargesText, onValueChange = { chargesText = it }, label = { Text(if (isBengali) "অতিরিক্ত চার্জ" else "Charges") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider()
                        SummaryLine(if (isBengali) "মোট (সাবটোটাল)" else "Subtotal", MoneyUtil.formatBdt(subtotal, isBengali, currencySymbol))
                        SummaryLine(if (isBengali) "সর্বমোট (গ্র্যান্ড টোটাল)" else "Grand Total", MoneyUtil.formatBdt(grandTotal, isBengali, currencySymbol), bold = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = paymentMode == "PAID", onClick = { paymentMode = "PAID"; err = null }, label = { Text(if (isBengali) "পূর্ণ পরিশোধ" else "Paid") })
                            FilterChip(selected = paymentMode == "PARTIAL", onClick = { paymentMode = "PARTIAL"; err = null }, label = { Text(if (isBengali) "আংশিক" else "Partial") })
                            FilterChip(selected = paymentMode == "DUE", onClick = { paymentMode = "DUE"; err = null }, label = { Text(if (isBengali) "বাকি" else "Due") })
                        }
                        if (paymentMode != "DUE") {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                PAYMENT_METHODS.forEach { m ->
                                    FilterChip(selected = selectedMethod == m, onClick = { selectedMethod = m }, label = { Text(m) })
                                }
                            }
                        }
                        if (paymentMode == "PARTIAL") {
                            OutlinedTextField(
                                value = paidAmountText,
                                onValueChange = { paidAmountText = it; err = null },
                                label = { Text(if (isBengali) "পরিশোধিত টাকা (৳)" else "Paid Amount (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("sale_paid_input")
                            )
                        }
                        val statusLabel = when { due == 0L -> "PAID"; totalPaid > 0L -> "PARTIALLY_PAID"; else -> "UNPAID" }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            StatusPill(
                                text = statusLabel,
                                containerColor = if (due > 0L) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (due > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "${if (isBengali) "বাকি" else "Due"}: ${MoneyUtil.formatBdt(due, isBengali, currencySymbol)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (due > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(if (isBengali) "নোট (ঐচ্ছিক)" else "Notes (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            if (err != null) {
                item { Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }

            item {
                Button(
                    enabled = !saving && items.isNotEmpty(),
                    onClick = {
                        if (due > 0L && selectedCustomer == null) {
                            err = if (isBengali) "বাকি বিক্রির জন্য একজন কাস্টমার নির্বাচন করুন।" else "Please select a customer for credit/due sales."
                            return@Button
                        }
                        saving = true
                        val paymentList = buildList {
                            if (mainPaid > 0L) add(DraftPaymentSplit(method = selectedMethod, amountPaisa = mainPaid))
                            addAll(extraSplits)
                        }
                        onSaveSale(selectedCustomer, items.toList(), discount, charges, paymentList, notes) { ok, message ->
                            saving = false
                            if (!ok) err = message ?: if (isBengali) "সংরক্ষণ করা যায়নি" else "Failed to save sale"
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_sale_receipt_button")
                ) {
                    Text(if (isBengali) "রসিদ সংরক্ষণ ও জেনারেট করুন" else "Save & Generate Receipt", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }

    if (showCustomerPicker) {
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = { Text(if (isBengali) "কাস্টমার নির্বাচন করুন" else "Select Customer") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(260.dp)) {
                    items(customers, key = { it.id }) { c ->
                        Surface(
                            onClick = { selectedCustomer = c; err = null; showCustomerPicker = false },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(c.name ?: c.mobileNumber ?: c.customerCode, fontWeight = FontWeight.SemiBold)
                                Text("${c.customerCode} • ${c.mobileNumber.orEmpty()}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCustomerPicker = false }) { Text(if (isBengali) "বন্ধ" else "Close") } }
        )
    }

    if (showProductPicker) {
        AlertDialog(
            onDismissRequest = { showProductPicker = false },
            title = { Text(if (isBengali) "স্টক থেকে পণ্য বাছুন" else "Pick Saved Product") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(260.dp)) {
                    items(products, key = { it.id }) { p ->
                        Surface(
                            onClick = {
                                items.add(DraftSaleItem(productId = p.id, productName = p.name, qtyMilli = 1000L, unit = p.unit, unitPricePaisa = p.sellingPricePaisa))
                                showProductPicker = false
                            },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(10.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, fontWeight = FontWeight.SemiBold)
                                    Text("${p.stockQtyMilli / 1000.0} ${p.unit}", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(MoneyUtil.formatBdt(p.sellingPricePaisa, isBengali, currencySymbol), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showProductPicker = false }) { Text(if (isBengali) "বন্ধ" else "Close") } }
        )
    }

    if (showManualItemDialog) {
        var name by remember { mutableStateOf("") }
        var qtyText by remember { mutableStateOf("1") }
        var priceText by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("PCS") }
        AlertDialog(
            onDismissRequest = { showManualItemDialog = false },
            title = { Text(if (isBengali) "ম্যানুয়াল পণ্য যোগ করুন" else "Add Manual Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isBengali) "পণ্যের নাম *" else "Item Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("manual_item_name"))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text(if (isBengali) "পরিমাণ" else "Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text(if (isBengali) "দর (৳)" else "Unit Price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f).testTag("manual_item_price"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        PRODUCT_UNITS.forEach { u ->
                            FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val price = MoneyUtil.parseTakaToPaisa(priceText) ?: 0L
                    val qty = ((qtyText.toDoubleOrNull() ?: 1.0) * 1000.0).toLong().coerceAtLeast(1L)
                    if (name.isNotBlank() && price >= 0L) {
                        items.add(DraftSaleItem(productName = name.trim(), qtyMilli = qty, unit = unit, unitPricePaisa = price))
                        showManualItemDialog = false
                    }
                }, modifier = Modifier.testTag("confirm_manual_item_button")) { Text(if (isBengali) "যোগ করুন" else "Add") }
            },
            dismissButton = { TextButton(onClick = { showManualItemDialog = false }) { Text(if (isBengali) "বাতিল" else "Cancel") } }
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String, bold: Boolean = false) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium)
        Text(value, style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium, color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}
