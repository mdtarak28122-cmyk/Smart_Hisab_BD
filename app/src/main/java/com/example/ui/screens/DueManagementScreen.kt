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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Payments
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
import com.example.data.local.CustomerEntity
import com.example.data.local.PaymentEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueManagementScreen(
    customers: List<CustomerEntity>,
    payments: List<PaymentEntity>,
    currencySymbol: String,
    isBengali: Boolean,
    onBack: () -> Unit,
    onOpenCustomer: (CustomerEntity) -> Unit,
    onReceivePayment: (CustomerEntity, Long, String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val dueCustomers = remember(customers) {
        customers.filter { it.currentDuePaisa > 0L }.sortedByDescending { it.currentDuePaisa }
    }
    val duePayments = remember(payments) { payments.filter { it.paymentType == "DUE_COLLECTION" } }
    val totalDue = dueCustomers.sumOf { it.currentDuePaisa }
    var payTarget by remember { mutableStateOf<CustomerEntity?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (isBengali) "বাকি হিসাব ব্যবস্থাপনা" else "Customer Due Management", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("due_back")) {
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
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(if (isBengali) "মোট কাস্টমার বাকি" else "Total Customer Due", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            MoneyUtil.formatBdt(totalDue, isBengali, currencySymbol),
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            if (isBengali) "${DateTimeUtil.localizeDigits(dueCustomers.size.toString(), true)} জন কাস্টমারের কাছে বাকি" else "${dueCustomers.size} customers with balance due",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            if (dueCustomers.isEmpty()) {
                item {
                    EmptyStateView(
                        imageRes = null,
                        icon = Icons.Outlined.Payments,
                        title = if (isBengali) "কোনো বাকি নেই!" else "No outstanding dues",
                        subtitle = if (isBengali) "সকল কাস্টমারের হিসাব পরিশোধিত রয়েছে।" else "All customer accounts are settled."
                    )
                }
            } else {
                items(dueCustomers, key = { it.id }) { c ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenCustomer(c) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name ?: c.mobileNumber ?: c.customerCode, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text("${c.customerCode} • ${c.mobileNumber.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${if (isBengali) "বাকি" else "Due"}: ${MoneyUtil.formatBdt(c.currentDuePaisa, isBengali, currencySymbol)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = { payTarget = c }, modifier = Modifier.height(48.dp).testTag("receive_due_${c.customerCode}")) {
                                Text(if (isBengali) "আদায়" else "Receive")
                            }
                        }
                    }
                }
            }

            if (duePayments.isNotEmpty()) {
                item { SectionHeader(title = if (isBengali) "সাম্প্রতিক বাকি আদায়" else "Recent Due Payments") }
                items(duePayments.take(20), key = { it.id }) { p ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
                            Column {
                                Text("${p.method} • ${p.note.orEmpty()}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                Text(DateTimeUtil.formatDateTime(p.createdAt, isBengali), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(MoneyUtil.formatBdt(p.amountPaisa, isBengali, currencySymbol), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    payTarget?.let { c ->
        ReceivePaymentDialog(
            title = c.name ?: c.customerCode,
            currentDuePaisa = c.currentDuePaisa,
            currencySymbol = currencySymbol,
            isBengali = isBengali,
            onDismiss = { payTarget = null },
            onConfirm = { amountPaisa, method, note ->
                onReceivePayment(c, amountPaisa, method, note)
                payTarget = null
            }
        )
    }
}

@Composable
fun ReceivePaymentDialog(
    title: String,
    currentDuePaisa: Long,
    currencySymbol: String,
    isBengali: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long, String, String) -> Unit
) {
    var amountText by remember { mutableStateOf((currentDuePaisa / 100L).toString()) }
    var method by remember { mutableStateOf("CASH") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${if (isBengali) "পেমেন্ট গ্রহণ" else "Receive Payment"}: $title") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${if (isBengali) "বর্তমান বাকি" else "Current Due"}: ${MoneyUtil.formatBdt(currentDuePaisa, isBengali, currencySymbol)}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text(if (isBengali) "প্রাপ্ত টাকা (৳)" else "Amount (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth().testTag("receive_payment_amount"))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    PAYMENT_METHODS.forEach { m -> FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) }) }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(if (isBengali) "নোট" else "Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = MoneyUtil.parseTakaToPaisa(amountText) ?: 0L
                if (p > 0L) onConfirm(p, method, note)
            }, modifier = Modifier.testTag("confirm_receive_payment")) { Text(if (isBengali) "জমা নিন" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isBengali) "বাতিল" else "Cancel") } }
    )
}
