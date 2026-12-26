package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import com.example.data.local.ProductEntity
import com.example.data.repository.ProductFormData
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill

val PRODUCT_UNITS = listOf("PCS", "KG", "GM", "LTR", "ML", "PKT", "BOX", "DZN", "MTR", "PAGE", "JOB", "SET", "SERVICE")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    products: List<ProductEntity>,
    currencySymbol: String,
    isBengali: Boolean,
    onLoadTarekServices: (() -> Unit)? = null,
    onBack: () -> Unit,
    onSaveProduct: (ProductFormData, ProductEntity?) -> Unit,
    onAdjustStock: (ProductEntity, Long, String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    var search by remember { mutableStateOf("") }
    var onlyLowStock by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var stockAdjustProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val lowCount = remember(products) { products.count { it.categoryId != "SERVICE" && it.stockQtyMilli <= it.minStockAlertMilli } }
    val filtered by remember(products, search, onlyLowStock) {
        derivedStateOf {
            val q = search.trim().lowercase()
            products.filter { p ->
                val okLow = !onlyLowStock || (p.categoryId != "SERVICE" && p.stockQtyMilli <= p.minStockAlertMilli)
                val okSearch = q.isEmpty() || p.name.lowercase().contains(q) ||
                    p.barcode?.lowercase()?.contains(q) == true ||
                    p.productCode?.lowercase()?.contains(q) == true
                okLow && okSearch
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (isBengali) "পণ্য ও ইনভেন্টরি" else "Products & Inventory", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("inventory_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = { editingProduct = null; showAddDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.padding(end = 8.dp).height(48.dp).testTag("add_product_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBengali) "পণ্য যোগ" else "Add")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(if (isBengali) "পণ্য, কোড বা বারকোড খুঁজুন..." else "Search name, code, barcode...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("inventory_search_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                FilterChip(
                    selected = !onlyLowStock,
                    onClick = { onlyLowStock = false },
                    label = { Text(if (isBengali) "সব (${DateTimeUtil.localizeDigits(products.size.toString(), true)})" else "All (${products.size})") }
                )
                FilterChip(
                    selected = onlyLowStock,
                    onClick = { onlyLowStock = true },
                    label = { Text(if (isBengali) "লো-স্টক (${DateTimeUtil.localizeDigits(lowCount.toString(), true)})" else "Low Stock ($lowCount)") },
                    leadingIcon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            if (onLoadTarekServices != null) {
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.OutlinedButton(
                    onClick = onLoadTarekServices,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("inventory_load_tarek_services_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBengali) "TAREK COMPUTER BD ৮টি সেবা লোড করুন" else "Load 8 TAREK COMPUTER BD Services")
                }
            }
            Spacer(Modifier.height(8.dp))
            if (filtered.isEmpty()) {
                EmptyStateView(
                    imageRes = null,
                    icon = Icons.Outlined.Inventory2,
                    title = if (isBengali) "কোনো পণ্য নেই" else "No products yet",
                    subtitle = if (isBengali) "পণ্য যোগ করুন অথবা সরাসরি বিক্রির সময় ম্যানুয়ালি লিখুন।" else "Add products for stock tracking, or enter items manually in Sales.",
                    actionLabel = if (isBengali) "নতুন পণ্য যোগ করুন" else "Add Product",
                    onAction = { editingProduct = null; showAddDialog = true },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { p ->
                        val isService = p.categoryId == "SERVICE"
                        val isLow = !isService && p.stockQtyMilli <= p.minStockAlertMilli
                        val stockStr = (p.stockQtyMilli / 1000.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else "%.2f".format(it) }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isLow) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().clickable { editingProduct = p; showAddDialog = true }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text(
                                        text = if (isService) {
                                            "${if (isBengali) "সেবা ফি" else "Fee"}: ${MoneyUtil.formatBdt(p.sellingPricePaisa, isBengali, currencySymbol)} / ${p.unit}"
                                        } else {
                                            "${if (isBengali) "ক্রয়" else "Buy"}: ${MoneyUtil.formatBdt(p.purchasePricePaisa, isBengali, currencySymbol)}  •  ${if (isBengali) "বিক্রয়" else "Sell"}: ${MoneyUtil.formatBdt(p.sellingPricePaisa, isBengali, currencySymbol)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    if (isService) {
                                        StatusPill(
                                            text = if (isBengali) "সেবা • স্টক-মুক্ত" else "SERVICE • Unlimited",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    } else {
                                        StatusPill(
                                            text = "${DateTimeUtil.localizeDigits(stockStr, isBengali)} ${p.unit}" + if (isLow) (if (isBengali) " • লো-স্টক" else " • LOW") else "",
                                            containerColor = if (isLow) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                if (!isService) {
                                    IconButton(onClick = { stockAdjustProduct = p }, modifier = Modifier.testTag("adjust_stock_${p.id}")) {
                                        Icon(Icons.Outlined.SwapVert, contentDescription = "Stock In/Out")
                                    }
                                }
                                IconButton(onClick = { editingProduct = p; showAddDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ProductFormDialog(
            existing = editingProduct,
            isBengali = isBengali,
            onDismiss = { showAddDialog = false },
            onSave = { form ->
                onSaveProduct(form, editingProduct)
                showAddDialog = false
            }
        )
    }

    stockAdjustProduct?.let { prod ->
        StockAdjustDialog(
            product = prod,
            isBengali = isBengali,
            onDismiss = { stockAdjustProduct = null },
            onConfirm = { deltaMilli, type, note ->
                onAdjustStock(prod, deltaMilli, type, note)
                stockAdjustProduct = null
            }
        )
    }
}

@Composable
private fun ProductFormDialog(
    existing: ProductEntity?,
    isBengali: Boolean,
    onDismiss: () -> Unit,
    onSave: (ProductFormData) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var code by remember { mutableStateOf(existing?.productCode.orEmpty()) }
    var barcode by remember { mutableStateOf(existing?.barcode.orEmpty()) }
    var buyText by remember { mutableStateOf(existing?.let { (it.purchasePricePaisa / 100.0).toString() }.orEmpty()) }
    var sellText by remember { mutableStateOf(existing?.let { (it.sellingPricePaisa / 100.0).toString() }.orEmpty()) }
    var stockText by remember { mutableStateOf(existing?.let { (it.stockQtyMilli / 1000.0).toString() } ?: "0") }
    var alertText by remember { mutableStateOf(existing?.let { (it.minStockAlertMilli / 1000.0).toString() } ?: "5") }
    var unit by remember { mutableStateOf(existing?.unit ?: "PCS") }
    var isServiceItem by remember { mutableStateOf(existing?.categoryId == "SERVICE") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) (if (isBengali) "নতুন পণ্য" else "New Product") else (if (isBengali) "পণ্য সম্পাদনা" else "Edit Product")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it; err = null }, label = { Text(if (isBengali) "পণ্যের নাম *" else "Product Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("product_name_input"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = buyText, onValueChange = { buyText = it }, label = { Text(if (isBengali) "ক্রয় মূল্য (৳)" else "Buy Price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sellText, onValueChange = { sellText = it }, label = { Text(if (isBengali) "বিক্রয় মূল্য (৳)" else "Sell Price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stockText, onValueChange = { stockText = it }, label = { Text(if (isBengali) "স্টক পরিমাণ" else "Stock Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = alertText, onValueChange = { alertText = it }, label = { Text(if (isBengali) "লো-অ্যালার্ট" else "Low Alert") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    PRODUCT_UNITS.forEach { u ->
                        FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isServiceItem, onClick = { isServiceItem = false }, label = { Text(if (isBengali) "স্টক পণ্য" else "Stock Product") })
                    FilterChip(selected = isServiceItem, onClick = { isServiceItem = true; if (unit == "PCS") unit = "JOB" }, label = { Text(if (isBengali) "সেবা (Service)" else "Service") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text(if (isBengali) "কোড" else "Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text(if (isBengali) "বারকোড" else "Barcode") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank()) {
                    err = if (isBengali) "পণ্যের নাম দিন" else "Enter product name"
                    return@Button
                }
                val buy = MoneyUtil.parseTakaToPaisa(buyText) ?: 0L
                val sell = MoneyUtil.parseTakaToPaisa(sellText) ?: 0L
                val stock = ((stockText.toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
                val alert = ((alertText.toDoubleOrNull() ?: 5.0) * 1000.0).toLong()
                val cat = if (isServiceItem) "SERVICE" else (existing?.categoryId?.takeUnless { it == "SERVICE" } ?: "")
                onSave(ProductFormData(name, code, barcode, cat, buy, sell, stock, unit, alert))
            }, modifier = Modifier.testTag("save_product_button")) { Text(if (isBengali) "সংরক্ষণ" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isBengali) "বাতিল" else "Cancel") } }
    )
}

@Composable
private fun StockAdjustDialog(
    product: ProductEntity,
    isBengali: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long, String, String) -> Unit
) {
    var mode by remember { mutableStateOf("IN") }
    var qtyText by remember { mutableStateOf("1") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${product.name} (${product.unit})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = mode == "IN", onClick = { mode = "IN" }, label = { Text(if (isBengali) "স্টক ইন (+)" else "Stock In (+)") })
                    FilterChip(selected = mode == "OUT", onClick = { mode = "OUT" }, label = { Text(if (isBengali) "স্টক আউট (-)" else "Stock Out (-)") })
                }
                OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text(if (isBengali) "পরিমাণ" else "Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(if (isBengali) "নোট" else "Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val raw = ((qtyText.toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
                if (raw > 0L) onConfirm(if (mode == "OUT") -raw else raw, mode, note)
            }) { Text(if (isBengali) "আপডেট" else "Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isBengali) "বাতিল" else "Cancel") } }
    )
}
