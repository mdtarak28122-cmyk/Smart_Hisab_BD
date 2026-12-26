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
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Edit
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.util.DateTimeUtil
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
    shopCategory: String = "",
    onLoadTarekServices: (() -> Unit)? = null,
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
    var editingCartItem by remember { mutableStateOf<DraftSaleItem?>(null) }

    val items = remember { mutableStateListOf<DraftSaleItem>() }
    var overallDiscountText by remember { mutableStateOf("0") }
    var chargesText by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }

    var paymentMode by remember { mutableStateOf("PAID") } // PAID, PARTIAL, DUE
    var selectedMethod by remember { mutableStateOf("CASH") }
    var paidAmountText by remember { mutableStateOf("") }
    var tenderedText by remember { mutableStateOf("") }
    val extraSplits = remember { mutableStateListOf<DraftPaymentSplit>() }
    var saving by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    val subtotal = items.sumOf { it.lineTotalPaisa }
    val discount = MoneyUtil.parseTakaToPaisa(overallDiscountText) ?: 0L
    val charges = MoneyUtil.parseTakaToPaisa(chargesText) ?: 0L
    val grandTotal = (subtotal - discount + charges).coerceAtLeast(0L)
    val tenderedInputPaisa = MoneyUtil.parseTakaToPaisa(tenderedText) ?: 0L
    val mainPaid = when (paymentMode) {
        "PAID" -> grandTotal
        "DUE" -> 0L
        else -> MoneyUtil.parseTakaToPaisa(paidAmountText) ?: 0L
    }
    val effectiveMainSplitPaisa = if (paymentMode == "PAID" && tenderedInputPaisa > grandTotal) {
        tenderedInputPaisa
    } else {
        mainPaid
    }
    val totalTendered = effectiveMainSplitPaisa + extraSplits.sumOf { it.amountPaisa }
    val totalPaid = totalTendered.coerceAtMost(grandTotal)
    val changeReturn = (totalTendered - grandTotal).coerceAtLeast(0L)
    val due = (grandTotal - totalPaid).coerceAtLeast(0L)
    val isServiceShop = shopCategory == "COMPUTER_ONLINE" || shopCategory == "PHOTOCOPY_PRINTING"

    fun addOrIncrementStockProduct(p: ProductEntity) {
        val idx = items.indexOfFirst { it.productId == p.id }
        if (idx >= 0) {
            val current = items[idx]
            items[idx] = current.copy(qtyMilli = current.qtyMilli + 1000L)
        } else {
            items.add(
                DraftSaleItem(
                    productId = p.id,
                    productName = p.name,
                    qtyMilli = 1000L,
                    unit = p.unit,
                    unitPricePaisa = p.sellingPricePaisa
                )
            )
        }
    }

    fun decrementStockProduct(p: ProductEntity) {
        val idx = items.indexOfFirst { it.productId == p.id }
        if (idx >= 0) {
            val current = items[idx]
            val nextQty = current.qtyMilli - 1000L
            if (nextQty <= 0L) items.removeAt(idx) else items[idx] = current.copy(qtyMilli = nextQty)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            when {
                                isServiceShop && isBengali -> "নতুন সেবা / কাজের রসিদ"
                                isServiceShop -> "New Service Receipt"
                                isBengali -> "নতুন বিক্রি / বাজার রসিদ"
                                else -> "New Sale / Receipt"
                            },
                            fontWeight = FontWeight.Bold
                        )
                        if (items.isNotEmpty()) {
                            Text(
                                text = if (isBengali) {
                                    "${DateTimeUtil.localizeDigits(items.size.toString(), true)} টি পণ্য যোগ হয়েছে"
                                } else {
                                    "${items.size} items in cart"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { showCustomerPicker = true }, modifier = Modifier.weight(1f).height(48.dp).testTag("select_customer_button")) {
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

            // Step 2: Add Multiple Stock or Manual Products
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (isBengali) "২. একাধিক পণ্য যোগ করুন (স্টক ও ম্যানুয়াল একই রসিদে)" else "2. Add Multiple Items (Stock & Manual)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { showManualItemDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("add_manual_item_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBengali) "ম্যানুয়াল পণ্য" else "Manual Items")
                        }
                        OutlinedButton(
                            onClick = { showProductPicker = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("pick_saved_product_button")
                        ) {
                            Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBengali) "স্টক সার্চ" else "Search Stock")
                        }
                    }
                }
            }

            // Cart line items with Stock/Manual badge & inline edit/remove
            items(items, key = { it.localId }) { item ->
                val qtyStr = MoneyUtil.formatMilli(item.qtyMilli, isBengali)
                val isStock = item.productId != null
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    item.productName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                StatusPill(
                                    text = if (isStock) (if (isBengali) "স্টক" else "Stock") else (if (isBengali) "ম্যানুয়াল" else "Manual"),
                                    containerColor = if (isStock) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = if (isStock) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "$qtyStr ${item.unit} × ${MoneyUtil.formatBdt(item.unitPricePaisa, isBengali, currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (item.description.isNotBlank()) {
                                Text(
                                    item.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            MoneyUtil.formatBdt(item.lineTotalPaisa, isBengali, currencySymbol),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = { editingCartItem = item },
                            modifier = Modifier.testTag("edit_cart_item_${item.localId}")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = if (isBengali) "সম্পাদনা" else "Edit", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { items.remove(item) }) {
                            Icon(Icons.Default.Close, contentDescription = if (isBengali) "মুছুন" else "Remove", modifier = Modifier.size(18.dp))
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
                        SummaryLine(
                            if (isBengali) "মোট (${DateTimeUtil.localizeDigits(items.size.toString(), true)} টি পণ্য)" else "Subtotal (${items.size} items)",
                            MoneyUtil.formatBdt(subtotal, isBengali, currencySymbol)
                        )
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
                        if (paymentMode == "PAID") {
                            OutlinedTextField(
                                value = tenderedText,
                                onValueChange = { tenderedText = it; err = null },
                                label = { Text(if (isBengali) "প্রাপ্ত টাকা / কাস্টমার দিয়েছেন (৳, ঐচ্ছিক)" else "Cash Tendered (৳, optional)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("sale_tendered_input")
                            )
                            if (changeReturn > 0L) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            if (isBengali) "ফেরত টাকা (Change Return)" else "Change Return",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            MoneyUtil.formatBdt(changeReturn, isBengali, currencySymbol),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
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
                            if (effectiveMainSplitPaisa > 0L) add(DraftPaymentSplit(method = selectedMethod, amountPaisa = effectiveMainSplitPaisa))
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

    // Customer Picker Dialog
    if (showCustomerPicker) {
        var custSearch by remember { mutableStateOf("") }
        val filteredCustomers by remember(customers, custSearch) {
            derivedStateOf {
                val q = custSearch.trim().lowercase()
                if (q.isEmpty()) customers else customers.filter {
                    it.name?.lowercase()?.contains(q) == true ||
                        it.mobileNumber?.contains(q) == true ||
                        it.customerCode.lowercase().contains(q)
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = { Text(if (isBengali) "কাস্টমার নির্বাচন করুন" else "Select Customer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = custSearch,
                        onValueChange = { custSearch = it },
                        placeholder = { Text(if (isBengali) "নাম বা মোবাইল খুঁজুন..." else "Search name or phone...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(240.dp)) {
                        items(filteredCustomers, key = { it.id }) { c ->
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
                }
            },
            confirmButton = { TextButton(onClick = { showCustomerPicker = false }) { Text(if (isBengali) "বন্ধ" else "Close") } }
        )
    }

    // Multi-Select Searchable Stock Product Picker (stays open until Done!)
    if (showProductPicker) {
        var stockQuery by remember { mutableStateOf("") }
        val filteredProducts by remember(products, stockQuery) {
            derivedStateOf {
                val q = stockQuery.trim().lowercase()
                if (q.isEmpty()) products else products.filter {
                    it.name.lowercase().contains(q) ||
                        it.barcode?.lowercase()?.contains(q) == true ||
                        it.productCode?.lowercase()?.contains(q) == true
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showProductPicker = false },
            title = {
                Column {
                    Text(if (isBengali) "স্টক পণ্য সার্চ ও একাধিক যোগ" else "Search & Add Stock Products")
                    Text(
                        if (isBengali) "ট্যাপ করে একাধিক পণ্য যোগ করুন, শেষে সম্পন্ন চাপুন।" else "Tap items to add multiple, then tap Done.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockQuery,
                        onValueChange = { stockQuery = it },
                        placeholder = { Text(if (isBengali) "নাম, কোড বা বারকোড..." else "Name, code or barcode...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("stock_picker_search_input")
                    )
                    if (onLoadTarekServices != null && products.none { it.categoryId == "SERVICE" }) {
                        OutlinedButton(
                            onClick = onLoadTarekServices,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("load_tarek_services_picker_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBengali) "TAREK COMPUTER BD ৮টি সেবা লোড করুন" else "Load 8 TAREK COMPUTER BD Services")
                        }
                    }
                    if (filteredProducts.isEmpty()) {
                        Text(
                            if (isBengali) "কোনো স্টক পণ্য বা সেবা পাওয়া যায়নি" else "No matching products or services",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(280.dp)) {
                            items(filteredProducts, key = { it.id }) { p ->
                                val inCartQty = items.firstOrNull { it.productId == p.id }?.qtyMilli ?: 0L
                                Surface(
                                    onClick = { addOrIncrementStockProduct(p) },
                                    shape = MaterialTheme.shapes.small,
                                    color = if (inCartQty > 0L) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = if (inCartQty > 0L) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier.fillMaxWidth().testTag("stock_picker_item_${p.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                            val isService = p.categoryId == "SERVICE"
                                            Text(
                                                if (isService) {
                                                    "${if (isBengali) "সেবা" else "Service"} • ${MoneyUtil.formatBdt(p.sellingPricePaisa, isBengali, currencySymbol)} / ${p.unit}"
                                                } else {
                                                    "${if (isBengali) "স্টক" else "Stock"}: ${MoneyUtil.formatMilli(p.stockQtyMilli, isBengali)} ${p.unit} • ${MoneyUtil.formatBdt(p.sellingPricePaisa, isBengali, currencySymbol)}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isService) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (inCartQty > 0L) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { decrementStockProduct(p) },
                                                    modifier = Modifier.testTag("stock_dec_${p.id}")
                                                ) {
                                                    Icon(Icons.Default.Remove, contentDescription = "Decrease")
                                                }
                                                Text(
                                                    MoneyUtil.formatMilli(inCartQty, isBengali),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                IconButton(
                                                    onClick = { addOrIncrementStockProduct(p) },
                                                    modifier = Modifier.testTag("stock_inc_${p.id}")
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "Increase")
                                                }
                                            }
                                        } else {
                                            Icon(Icons.Default.Add, contentDescription = "Add", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showProductPicker = false }, modifier = Modifier.testTag("stock_picker_done_button")) {
                    Text(
                        if (isBengali) "সম্পন্ন (${DateTimeUtil.localizeDigits(items.size.toString(), true)})"
                        else "Done (${items.size})"
                    )
                }
            }
        )
    }

    // Sequential Manual Item Dialog ("Add & Next" keeps dialog open!)
    if (showManualItemDialog) {
        var name by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var qtyText by remember { mutableStateOf("1") }
        var priceText by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf(if (isServiceShop) "JOB" else "PCS") }
        var addedCount by remember { mutableIntStateOf(0) }
        var localErr by remember { mutableStateOf<String?>(null) }

        val previewQty = MoneyUtil.parseDecimalToMilli(qtyText) ?: 0L
        val previewPrice = MoneyUtil.parseTakaToPaisa(priceText) ?: 0L
        val previewTotal = ((previewQty * previewPrice) + 500L) / 1000L

        fun tryAddManual(): Boolean {
            if (name.isBlank()) {
                localErr = if (isBengali) "পণ্য বা সেবার নাম লিখুন" else "Enter item or service name"
                return false
            }
            val qty = MoneyUtil.parseDecimalToMilli(qtyText)
            val price = MoneyUtil.parseTakaToPaisa(priceText) ?: 0L
            if (qty == null || qty <= 0L) {
                localErr = if (isBengali) "সঠিক পরিমাণ দিন (যেমন 1 বা 1.5)" else "Enter valid quantity (e.g. 1 or 1.5)"
                return false
            }
            items.add(
                DraftSaleItem(
                    productName = name.trim(),
                    qtyMilli = qty,
                    unit = unit,
                    unitPricePaisa = price.coerceAtLeast(0L),
                    description = description.trim()
                )
            )
            addedCount++
            name = ""
            description = ""
            qtyText = "1"
            priceText = ""
            localErr = null
            return true
        }

        AlertDialog(
            onDismissRequest = { showManualItemDialog = false },
            title = {
                Column {
                    Text(if (isBengali) "ম্যানুয়াল পণ্য যোগ করুন" else "Add Manual Items")
                    if (addedCount > 0) {
                        Text(
                            if (isBengali) "✓ ${DateTimeUtil.localizeDigits(addedCount.toString(), true)} টি যোগ হয়েছে"
                            else "✓ $addedCount item(s) added",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; localErr = null },
                        label = { Text(if (isBengali) "পণ্য বা সেবার নাম *" else "Item / Service Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("manual_item_name")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(if (isBengali) "বিবরণ (ঐচ্ছিক)" else "Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("manual_item_description")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it; localErr = null },
                            label = { Text(if (isBengali) "পরিমাণ (দশমিক)" else "Qty (decimal)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("manual_item_qty")
                        )
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it; localErr = null },
                            label = { Text(if (isBengali) "দর (৳)" else "Unit Price") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("manual_item_price")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        PRODUCT_UNITS.forEach { u ->
                            FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u) })
                        }
                    }
                    if (previewTotal > 0L) {
                        Text(
                            "${if (isBengali) "মোট মূল্য" else "Line Total"}: ${MoneyUtil.formatBdt(previewTotal, isBengali, currencySymbol)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    localErr?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { tryAddManual() },
                        modifier = Modifier.testTag("manual_add_next_button")
                    ) {
                        Text(if (isBengali) "+ আরেকটি" else "+ Add Next")
                    }
                    Button(
                        onClick = {
                            if (name.isBlank() && addedCount > 0) {
                                showManualItemDialog = false
                            } else if (tryAddManual()) {
                                showManualItemDialog = false
                            }
                        },
                        modifier = Modifier.testTag("confirm_manual_item_button")
                    ) {
                        Text(if (isBengali) "যোগ ও বন্ধ" else "Add & Done")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualItemDialog = false }) {
                    Text(if (isBengali) "বন্ধ" else "Close")
                }
            }
        )
    }

    // Inline Edit Dialog for any Cart Item (Stock or Manual) — supports decimals!
    editingCartItem?.let { target ->
        var editQtyText by remember(target.localId) { mutableStateOf(MoneyUtil.formatMilliPlain(target.qtyMilli)) }
        var editPriceText by remember(target.localId) { mutableStateOf(MoneyUtil.formatPaisaForInput(target.unitPricePaisa)) }
        var editDescription by remember(target.localId) { mutableStateOf(target.description) }
        var editUnit by remember(target.localId) { mutableStateOf(target.unit) }
        var editErr by remember { mutableStateOf<String?>(null) }

        val previewQty = MoneyUtil.parseDecimalToMilli(editQtyText) ?: 0L
        val previewPrice = MoneyUtil.parseTakaToPaisa(editPriceText) ?: 0L
        val previewTotal = ((previewQty * previewPrice) + 500L) / 1000L

        AlertDialog(
            onDismissRequest = { editingCartItem = null },
            title = { Text(target.productName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editQtyText,
                            onValueChange = { editQtyText = it; editErr = null },
                            label = { Text(if (isBengali) "পরিমাণ" else "Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editPriceText,
                            onValueChange = { editPriceText = it; editErr = null },
                            label = { Text(if (isBengali) "দর (৳)" else "Price (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = editDescription,
                        onValueChange = { editDescription = it },
                        label = { Text(if (isBengali) "বিবরণ (ঐচ্ছিক)" else "Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_item_description")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        PRODUCT_UNITS.forEach { u ->
                            FilterChip(selected = editUnit == u, onClick = { editUnit = u }, label = { Text(u) })
                        }
                    }
                    Text(
                        "${if (isBengali) "মোট মূল্য" else "Total"}: ${MoneyUtil.formatBdt(previewTotal, isBengali, currencySymbol)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    editErr?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val q = MoneyUtil.parseDecimalToMilli(editQtyText)
                    val pr = MoneyUtil.parseTakaToPaisa(editPriceText) ?: 0L
                    if (q == null || q <= 0L) {
                        editErr = if (isBengali) "সঠিক পরিমাণ দিন" else "Enter valid qty"
                        return@Button
                    }
                    val idx = items.indexOfFirst { it.localId == target.localId }
                    if (idx >= 0) {
                        items[idx] = items[idx].copy(
                            qtyMilli = q,
                            unit = editUnit,
                            unitPricePaisa = pr.coerceAtLeast(0L),
                            description = editDescription.trim()
                        )
                    }
                    editingCartItem = null
                }) {
                    Text(if (isBengali) "আপডেট" else "Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCartItem = null }) {
                    Text(if (isBengali) "বাতিল" else "Cancel")
                }
            }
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
