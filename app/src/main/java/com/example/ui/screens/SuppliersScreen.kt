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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.util.DateTimeUtil
import com.example.core.util.MoneyUtil
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseEntity
import com.example.data.local.SupplierEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuppliersScreen(
    suppliers: List<SupplierEntity>,
    purchases: List<PurchaseEntity>,
    products: List<ProductEntity>,
    currencySymbol: String,
    isBengali: Boolean,
    onBack: () -> Unit,
    onAddSupplier: (String, String, String, String) -> Unit,
    onRecordPurchase: (SupplierEntity?, String?, String, Long, Long, Long, String) -> Unit,
    onPaySupplier: (SupplierEntity, Long, String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    var showAddSupplier by remember { mutableStateOf(false) }
    var showNewPurchase by remember { mutableStateOf(false) }
    var payTarget by remember { mutableStateOf<SupplierEntity?>(null) }

    val totalPayable = suppliers.sumOf { it.payablePaisa }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (isBengali) "সাপ্লায়ার ও ক্রয়" else "Suppliers & Purchases", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("suppliers_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(if (isBengali) "মোট সাপ্লায়ার দেনা" else "Total Supplier Payable", style = MaterialTheme.typography.labelLarge)
                        Text(MoneyUtil.formatBdt(totalPayable, isBengali, currencySymbol), style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { showNewPurchase = true }, modifier = Modifier.weight(1f).height(48.dp).testTag("new_purchase_button")) {
                        Text(if (isBengali) "নতুন ক্রয়" else "New Purchase")
                    }
                    OutlinedButton(onClick = { showAddSupplier = true }, modifier = Modifier.weight(1f).height(48.dp).testTag("add_supplier_button")) {
                        Text(if (isBengali) "সাপ্লায়ার যোগ" else "Add Supplier")
                    }
                }
            }
            if (suppliers.isEmpty()) {
                item {
                    EmptyStateView(null, Icons.Outlined.LocalShipping, if (isBengali) "কোনো সাপ্লায়ার নেই" else "No suppliers yet", if (isBengali) "সাপ্লায়ার যোগ করে ক্রয় ও দেনার হিসাব রাখুন।" else "Add suppliers to track purchases and payables.")
                }
            } else {
                items(suppliers, key = { it.id }) { s ->
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.name, fontWeight = FontWeight.SemiBold)
                                Text("${s.supplierCode} • ${s.phoneNumber.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${if (isBengali) "দেনা" else "Payable"}: ${MoneyUtil.formatBdt(s.payablePaisa, isBengali, currencySymbol)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                            if (s.payablePaisa > 0L) {
                                Button(onClick = { payTarget = s }, modifier = Modifier.height(48.dp)) {
                                    Text(if (isBengali) "পরিশোধ" else "Pay")
                                }
                            }
                        }
                    }
                }
            }
            if (purchases.isNotEmpty()) {
                item { SectionHeader(title = if (isBengali) "সাম্প্রতিক ক্রয়" else "Recent Purchases") }
                items(purchases.take(20), key = { it.id }) { p ->
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
                            Column {
                                Text(p.receiptNumber, fontWeight = FontWeight.SemiBold)
                                Text(DateTimeUtil.formatDateTime(p.createdAt, isBengali), style = MaterialTheme.typography.labelSmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(MoneyUtil.formatBdt(p.totalPaisa, isBengali, currencySymbol), fontWeight = FontWeight.Bold)
                                if (p.payablePaisa > 0L) Text("${if (isBengali) "দেনা" else "Due"}: ${MoneyUtil.formatBdt(p.payablePaisa, isBengali, currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSupplier) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSupplier = false },
            title = { Text(if (isBengali) "নতুন সাপ্লায়ার" else "New Supplier") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isBengali) "নাম *" else "Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (isBengali) "মোবাইল" else "Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(if (isBengali) "ঠিকানা" else "Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(if (isBengali) "নোট" else "Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) { onAddSupplier(name, phone, address, notes); showAddSupplier = false }
                }) { Text(if (isBengali) "সংরক্ষণ" else "Save") }
            },
            dismissButton = { TextButton(onClick = { showAddSupplier = false }) { Text(if (isBengali) "বাতিল" else "Cancel") } }
        )
    }

    if (showNewPurchase) {
        var selectedSup by remember { mutableStateOf<SupplierEntity?>(suppliers.firstOrNull()) }
        var selectedProd by remember { mutableStateOf<ProductEntity?>(null) }
        var prodName by remember { mutableStateOf("") }
        var qtyText by remember { mutableStateOf("1") }
        var unitPriceText by remember { mutableStateOf("") }
        var paidText by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("CASH") }
        AlertDialog(
            onDismissRequest = { showNewPurchase = false },
            title = { Text(if (isBengali) "নতুন ক্রয় এন্ট্রি" else "New Purchase") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (suppliers.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            suppliers.forEach { s -> FilterChip(selected = selectedSup?.id == s.id, onClick = { selectedSup = s }, label = { Text(s.name) }) }
                        }
                    }
                    if (products.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            products.take(6).forEach { p ->
                                FilterChip(selected = selectedProd?.id == p.id, onClick = {
                                    selectedProd = p; prodName = p.name; unitPriceText = (p.purchasePricePaisa / 100.0).toString()
                                }, label = { Text(p.name) })
                            }
                        }
                    }
                    OutlinedTextField(value = prodName, onValueChange = { prodName = it }, label = { Text(if (isBengali) "পণ্যের নাম *" else "Product *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text(if (isBengali) "পরিমাণ" else "Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = unitPriceText, onValueChange = { unitPriceText = it }, label = { Text(if (isBengali) "একক দর" else "Price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = paidText, onValueChange = { paidText = it }, label = { Text(if (isBengali) "পরিশোধিত (৳)" else "Paid (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("CASH", "BANK", "BKASH", "NAGAD").forEach { m -> FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val qty = ((qtyText.toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
                    val price = MoneyUtil.parseTakaToPaisa(unitPriceText) ?: 0L
                    val paid = MoneyUtil.parseTakaToPaisa(paidText) ?: 0L
                    if (prodName.isNotBlank() && qty > 0L) {
                        onRecordPurchase(selectedSup, selectedProd?.id, prodName, qty, price, paid, method)
                        showNewPurchase = false
                    }
                }) { Text(if (isBengali) "সংরক্ষণ" else "Save") }
            },
            dismissButton = { TextButton(onClick = { showNewPurchase = false }) { Text(if (isBengali) "বাতিল" else "Cancel") } }
        )
    }

    payTarget?.let { sup ->
        var amountText by remember { mutableStateOf((sup.payablePaisa / 100L).toString()) }
        var method by remember { mutableStateOf("CASH") }
        AlertDialog(
            onDismissRequest = { payTarget = null },
            title = { Text("${sup.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text(if (isBengali) "পরিশোধ (৳)" else "Amount (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CASH", "BANK", "BKASH", "NAGAD").forEach { m -> FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = MoneyUtil.parseTakaToPaisa(amountText) ?: 0L
                    if (p > 0L) { onPaySupplier(sup, p, method, ""); payTarget = null }
                }) { Text(if (isBengali) "পরিশোধ" else "Pay") }
            },
            dismissButton = { TextButton(onClick = { payTarget = null }) { Text(if (isBengali) "বাতিল" else "Cancel") } }
        )
    }
}
