package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.Strings
import com.example.core.security.SecurityUtil
import com.example.core.util.DateTimeUtil
import com.example.core.util.MoneyUtil
import com.example.data.local.CustomerEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalImageOrInitials
import com.example.ui.components.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    customer: CustomerEntity,
    currencySymbol: String,
    strings: Strings,
    customerSales: List<com.example.data.local.SaleEntity> = emptyList(),
    customerPayments: List<com.example.data.local.PaymentEntity> = emptyList(),
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onReceivePayment: ((Long, String, String) -> Unit)? = null,
    onDownloadStatement: ((Long, Long, android.net.Uri?, Boolean) -> Unit)? = null,
    onOpenSaleReceipt: ((com.example.data.local.SaleEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    var showNid by remember { mutableStateOf(false) }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showReceiveDialog by remember { mutableStateOf(false) }
    var showStatementDialog by remember { mutableStateOf(false) }
    var pendingRange by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    val statementSaver = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val range = pendingRange
        if (uri != null && range != null && onDownloadStatement != null) {
            onDownloadStatement(range.first, range.second, uri, false)
        }
    }

    val displayName = customer.name ?: strings.unnamedCustomer
    val canArchive = customer.transactionCount == 0 && customer.currentDuePaisa == 0L

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(strings.customerProfileTitle, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("customer_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("customer_detail_edit")) {
                        Icon(Icons.Default.Edit, contentDescription = strings.editBtn)
                    }
                    if (canArchive) {
                        IconButton(onClick = { showArchiveConfirm = true }, modifier = Modifier.testTag("customer_detail_archive")) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = strings.deleteBtn, tint = MaterialTheme.colorScheme.error)
                        }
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                // Hero Profile Card
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        LocalImageOrInitials(
                            imagePath = customer.photoPath,
                            initialsText = displayName,
                            contentDescription = displayName,
                            size = 84.dp
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        StatusPill(
                            text = "${strings.customerIdLabel}: ${customer.customerCode}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = DateTimeUtil.formatDateTime(customer.createdAt, strings.isBengali),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!customer.mobileNumber.isNullOrBlank()) {
                                Button(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.mobileNumber}"))
                                        context.startActivity(intent)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp).testTag("customer_call_button")
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.callBtn)
                                }
                            }
                            OutlinedButton(
                                onClick = onEdit,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp).testTag("customer_edit_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.editBtn)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // 4 Financial Summary KPI Cards (backed by real DB columns)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CustomerKpiCard(
                        title = strings.totalPurchases,
                        value = MoneyUtil.formatBdt(customer.totalPurchasesPaisa, strings.isBengali, currencySymbol),
                        modifier = Modifier.weight(1f)
                    )
                    CustomerKpiCard(
                        title = strings.totalPaid,
                        value = MoneyUtil.formatBdt(customer.totalPaidPaisa, strings.isBengali, currencySymbol),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CustomerKpiCard(
                        title = strings.currentDue,
                        value = MoneyUtil.formatBdt(customer.currentDuePaisa, strings.isBengali, currencySymbol),
                        highlightError = customer.currentDuePaisa > 0L,
                        modifier = Modifier.weight(1f)
                    )
                    CustomerKpiCard(
                        title = strings.totalTransactions,
                        value = DateTimeUtil.localizeDigits(customer.transactionCount.toString(), strings.isBengali),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Profile Details Card
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        if (!customer.mobileNumber.isNullOrBlank()) {
                            DetailRow(Icons.Outlined.Phone, strings.mobileNumber, customer.mobileNumber)
                        }
                        if (!customer.nidNumber.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(strings.nidNumber, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = if (showNid) customer.nidNumber else SecurityUtil.maskNid(customer.nidNumber),
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                                        )
                                    }
                                }
                                TextButton(onClick = { showNid = !showNid }, modifier = Modifier.testTag("toggle_nid_visibility")) {
                                    Icon(
                                        imageVector = if (showNid) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (showNid) strings.hideNid else strings.revealNid)
                                }
                            }
                        }
                        if (!customer.address.isNullOrBlank()) {
                            DetailRow(Icons.Outlined.LocationOn, strings.address, customer.address)
                        }
                        if (!customer.notes.isNullOrBlank()) {
                            DetailRow(Icons.Outlined.Notes, strings.additionalNotes, customer.notes)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Action buttons: Receive Payment & Download Statement PDF
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (onReceivePayment != null && customer.currentDuePaisa > 0L) {
                        Button(
                            onClick = { showReceiveDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("customer_receive_payment_button")
                        ) {
                            Text(if (strings.isBengali) "বাকি আদায়" else "Receive Due")
                        }
                    }
                    if (onDownloadStatement != null) {
                        OutlinedButton(
                            onClick = { showStatementDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("customer_statement_button")
                        ) {
                            Text(if (strings.isBengali) "স্টেটমেন্ট PDF" else "Statement PDF")
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Real Transaction History Section
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = strings.historyTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        if (customerSales.isEmpty() && customerPayments.isEmpty()) {
                            EmptyStateView(
                                imageRes = null,
                                icon = Icons.Outlined.ReceiptLong,
                                title = DateTimeUtil.localizeDigits("0", strings.isBengali) + " " + strings.totalTransactions,
                                subtitle = strings.historyEmptyNote
                            )
                        } else {
                            customerSales.forEach { s ->
                                Surface(
                                    onClick = { onOpenSaleReceipt?.invoke(s) },
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(10.dp)) {
                                        Column {
                                            Text(s.receiptNumber, fontWeight = FontWeight.SemiBold)
                                            Text(DateTimeUtil.formatDateTime(s.createdAt, strings.isBengali), style = MaterialTheme.typography.labelSmall)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(MoneyUtil.formatBdt(s.grandTotalPaisa, strings.isBengali, currencySymbol), fontWeight = FontWeight.Bold)
                                            Text(s.paymentStatus, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                            customerPayments.filter { it.paymentType == "DUE_COLLECTION" }.forEach { p ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(10.dp)) {
                                        Column {
                                            Text(if (strings.isBengali) "বাকি পরিশোধ (${p.method})" else "Due Payment (${p.method})", fontWeight = FontWeight.SemiBold)
                                            Text(DateTimeUtil.formatDateTime(p.createdAt, strings.isBengali), style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(MoneyUtil.formatBdt(p.amountPaisa, strings.isBengali, currencySymbol), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showReceiveDialog && onReceivePayment != null) {
        ReceivePaymentDialog(
            title = displayName,
            currentDuePaisa = customer.currentDuePaisa,
            currencySymbol = currencySymbol,
            isBengali = strings.isBengali,
            onDismiss = { showReceiveDialog = false },
            onConfirm = { amount, method, note ->
                onReceivePayment(amount, method, note)
                showReceiveDialog = false
            }
        )
    }

    if (showStatementDialog && onDownloadStatement != null) {
        val now = DateTimeUtil.nowEpochMillis()
        val dayMs = 86_400_000L
        val presets = listOf(
            (if (strings.isBengali) "আজ" else "Today") to (now - dayMs to now),
            (if (strings.isBengali) "গত ১ মাস" else "Last 1 Month") to (now - 30 * dayMs to now),
            (if (strings.isBengali) "গত ৩ মাস" else "Last 3 Months") to (now - 90 * dayMs to now),
            (if (strings.isBengali) "গত ৬ মাস" else "Last 6 Months") to (now - 180 * dayMs to now),
            (if (strings.isBengali) "গত ১ বছর" else "Last 1 Year") to (now - 365 * dayMs to now)
        )
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showStatementDialog = false },
            title = { Text(if (strings.isBengali) "তারিখভিত্তিক স্টেটমেন্ট PDF" else "Date-wise Statement PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { (label, range) ->
                        OutlinedButton(
                            onClick = {
                                pendingRange = range
                                showStatementDialog = false
                                statementSaver.launch("Statement_${customer.customerCode}.pdf")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(label) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStatementDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showArchiveConfirm) {
        ConfirmActionDialog(
            title = strings.deleteCustomerConfirmTitle,
            message = strings.deleteCustomerConfirmMsg,
            confirmText = strings.deleteBtn,
            cancelText = strings.cancel,
            isDestructive = true,
            onConfirm = {
                showArchiveConfirm = false
                onArchive()
            },
            onDismiss = { showArchiveConfirm = false }
        )
    }
}

@Composable
private fun CustomerKpiCard(
    title: String,
    value: String,
    highlightError: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (highlightError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (highlightError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
