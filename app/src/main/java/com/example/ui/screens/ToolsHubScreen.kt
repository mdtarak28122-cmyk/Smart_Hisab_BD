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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Notifications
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.core.util.DateTimeUtil
import com.example.core.util.MoneyUtil
import com.example.data.local.CustomerEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ProductEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SupplierEntity
import com.example.ui.components.StatusPill
import com.example.ui.state.AiMessage

enum class ToolTab { SEARCH, AI, EMPLOYEES, ALERTS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsHubScreen(
    initialTab: ToolTab,
    customers: List<CustomerEntity>,
    products: List<ProductEntity>,
    sales: List<SaleEntity>,
    suppliers: List<SupplierEntity>,
    employees: List<EmployeeEntity>,
    notifications: List<NotificationEntity>,
    aiMessages: List<AiMessage>,
    currencySymbol: String,
    isBengali: Boolean,
    onBack: () -> Unit,
    onOpenCustomer: (CustomerEntity) -> Unit,
    onOpenSaleReceipt: (SaleEntity) -> Unit,
    onAskAi: (String) -> Unit,
    onAddEmployee: (String, String, String) -> Unit,
    onToggleEmployee: (String, Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableStateOf(initialTab) }
    var search by remember { mutableStateOf("") }
    var aiInput by remember { mutableStateOf("") }
    var showAddEmp by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (tab) {
                            ToolTab.SEARCH -> if (isBengali) "গ্লোবাল সার্চ" else "Global Search"
                            ToolTab.AI -> if (isBengali) "বাংলা হিসাব সহকারী" else "Smart Assistant"
                            ToolTab.EMPLOYEES -> if (isBengali) "কর্মচারী ব্যবস্থাপনা" else "Employees"
                            ToolTab.ALERTS -> if (isBengali) "নোটিফিকেশন ও অ্যালার্ট" else "Alerts & Reminders"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("tools_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                FilterChip(selected = tab == ToolTab.SEARCH, onClick = { tab = ToolTab.SEARCH }, label = { Text(if (isBengali) "সার্চ" else "Search") }, leadingIcon = { Icon(Icons.Default.Search, null) })
                FilterChip(selected = tab == ToolTab.AI, onClick = { tab = ToolTab.AI }, label = { Text(if (isBengali) "সহকারী" else "Assistant") }, leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null) })
                FilterChip(selected = tab == ToolTab.EMPLOYEES, onClick = { tab = ToolTab.EMPLOYEES }, label = { Text(if (isBengali) "কর্মচারী" else "Staff") }, leadingIcon = { Icon(Icons.Outlined.Badge, null) })
                FilterChip(selected = tab == ToolTab.ALERTS, onClick = { tab = ToolTab.ALERTS }, label = { Text(if (isBengali) "অ্যালার্ট" else "Alerts") }, leadingIcon = { Icon(Icons.Outlined.Notifications, null) })
            }

            when (tab) {
                ToolTab.SEARCH -> {
                    val q = search.trim().lowercase()
                    val matchedCustomers = if (q.isEmpty()) customers.take(5) else customers.filter {
                        it.name?.lowercase()?.contains(q) == true || it.mobileNumber?.contains(q) == true ||
                            it.customerCode.lowercase().contains(q) || it.nidNumber?.contains(q) == true
                    }
                    val matchedProducts = if (q.isEmpty()) products.take(5) else products.filter {
                        it.name.lowercase().contains(q) || it.barcode?.lowercase()?.contains(q) == true
                    }
                    val matchedSales = if (q.isEmpty()) sales.take(5) else sales.filter {
                        it.receiptNumber.lowercase().contains(q) || it.saleDate.contains(q)
                    }
                    val matchedSuppliers = if (q.isEmpty()) suppliers.take(3) else suppliers.filter {
                        it.name.lowercase().contains(q) || it.phoneNumber?.contains(q) == true
                    }

                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text(if (isBengali) "কাস্টমার, রসিদ, পণ্য, NID, তারিখ..." else "Customer, receipt, product, NID...") },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("global_search_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(matchedCustomers, key = { "c_${it.id}" }) { c ->
                                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth().clickable { onOpenCustomer(c) }) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
                                        Text("${c.name ?: c.mobileNumber ?: c.customerCode} (${c.customerCode})", fontWeight = FontWeight.SemiBold)
                                        StatusPill(if (isBengali) "কাস্টমার" else "Customer", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                }
                            }
                            items(matchedSales, key = { "s_${it.id}" }) { s ->
                                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth().clickable { onOpenSaleReceipt(s) }) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
                                        Text("${s.receiptNumber} • ${MoneyUtil.formatBdt(s.grandTotalPaisa, isBengali, currencySymbol)}", fontWeight = FontWeight.SemiBold)
                                        StatusPill(if (isBengali) "রসিদ" else "Receipt", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                    }
                                }
                            }
                            items(matchedProducts, key = { "p_${it.id}" }) { p ->
                                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
                                        Text("${p.name} (${p.stockQtyMilli / 1000.0} ${p.unit})", fontWeight = FontWeight.SemiBold)
                                        StatusPill(if (isBengali) "পণ্য" else "Product", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                                    }
                                }
                            }
                            items(matchedSuppliers, key = { "sup_${it.id}" }) { sup ->
                                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
                                        Text("${sup.name} (${sup.supplierCode})", fontWeight = FontWeight.SemiBold)
                                        StatusPill(if (isBengali) "সাপ্লায়ার" else "Supplier", MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }

                ToolTab.AI -> {
                    val quickPrompts = if (isBengali) {
                        listOf("আজ কত টাকা বিক্রি হয়েছে?", "আজ কত টাকা খরচ হয়েছে?", "কার কাছে কত টাকা বাকি?", "মোট লাভ কত?", "কোন পণ্যের স্টক কম?", "হাতে কত টাকা আছে?")
                    } else {
                        listOf("Today's sales?", "Today's expenses?", "Who owes money?", "Total profit?", "Low stock items?", "Cash balance?")
                    }
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (isBengali) "আপনার ফোনের আসল লোকাল ডেটাবেস থেকে তাৎক্ষণিক হিসাব। ক্লাউড Gemini AI চালু করতে Firebase প্রয়োজন।" else "Instant answers from your real local database. Enable Firebase for cloud Gemini AI.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            quickPrompts.forEach { qp ->
                                FilterChip(selected = false, onClick = { onAskAi(qp) }, label = { Text(qp) })
                            }
                        }
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(aiMessages.size) { idx ->
                                val msg = aiMessages[idx]
                                Row(
                                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = msg.text,
                                            color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                            OutlinedTextField(
                                value = aiInput,
                                onValueChange = { aiInput = it },
                                placeholder = { Text(if (isBengali) "প্রশ্ন লিখুন..." else "Ask a question...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("ai_question_input")
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = { if (aiInput.isNotBlank()) { onAskAi(aiInput); aiInput = "" } },
                                modifier = Modifier.testTag("ai_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                ToolTab.EMPLOYEES -> {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        Button(onClick = { showAddEmp = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text(if (isBengali) "+ নতুন কর্মচারী যোগ করুন" else "+ Add Employee")
                        }
                        Spacer(Modifier.height(10.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(employees, key = { it.id }) { e ->
                                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(e.name, fontWeight = FontWeight.SemiBold)
                                            Text("${e.role} • ${e.phone.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Switch(checked = e.isActive, onCheckedChange = { onToggleEmployee(e.id, it) })
                                    }
                                }
                            }
                        }
                    }
                }

                ToolTab.ALERTS -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notifications, key = { it.id }) { n ->
                            Surface(
                                onClick = { onMarkNotificationRead(n.id) },
                                shape = MaterialTheme.shapes.medium,
                                color = if (n.isRead) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(n.title, fontWeight = FontWeight.Bold)
                                    Text(n.message, style = MaterialTheme.typography.bodySmall)
                                    Text(DateTimeUtil.formatDateTime(n.createdAt, isBengali), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEmp) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("CASHIER") }
        AlertDialog(
            onDismissRequest = { showAddEmp = false },
            title = { Text(if (isBengali) "নতুন কর্মচারী" else "New Employee") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isBengali) "নাম *" else "Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (isBengali) "মোবাইল" else "Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("MANAGER", "CASHIER", "SALESPERSON", "ACCOUNTANT").forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { if (name.isNotBlank()) { onAddEmployee(name, phone, role); showAddEmp = false } }) {
                    Text(if (isBengali) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = { TextButton(onClick = { showAddEmp = false }) { Text(if (isBengali) "বাতিল" else "Cancel") } }
        )
    }
}
