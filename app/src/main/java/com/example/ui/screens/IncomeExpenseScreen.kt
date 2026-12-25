package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.util.DateTimeUtil
import com.example.core.util.MoneyUtil
import com.example.data.local.AccountEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.SaleEntity
import java.util.Calendar

private val EXPENSE_CATEGORIES = listOf("Rent", "Electricity", "Salary", "Transport", "Internet", "Maintenance", "Packaging", "Other")
private val INCOME_CATEGORIES = listOf("Sales Income", "Service Income", "Commission", "Other Income")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomeExpenseScreen(
    expenses: List<ExpenseEntity>,
    incomes: List<IncomeEntity>,
    sales: List<SaleEntity> = emptyList(),
    payments: List<PaymentEntity> = emptyList(),
    accounts: List<AccountEntity>,
    currencySymbol: String,
    isBengali: Boolean,
    onBack: () -> Unit,
    onAddExpense: (category: String, amountPaisa: Long, method: String, desc: String, dateIso: String) -> Unit,
    onAddIncome: (category: String, amountPaisa: Long, method: String, desc: String, dateIso: String) -> Unit,
    onTransfer: (AccountEntity, AccountEntity, Long, String) -> Unit,
    onExportMonthlyPdf: (year: Int, month1Based: Int, uri: android.net.Uri?, shareAfter: Boolean) -> Unit = { _, _, _, _ -> }
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val initialYm = remember { DateTimeUtil.currentYearMonth() }
    var selectedYear by remember { mutableIntStateOf(initialYm.first) }
    var selectedMonth by remember { mutableIntStateOf(initialYm.second) }
    var viewMode by remember { mutableStateOf("MONTHLY") } // MONTHLY, ALL

    var tab by remember { mutableStateOf("EXPENSE") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }

    val monthPrefix = remember(selectedYear, selectedMonth) {
        DateTimeUtil.yearMonthPrefix(selectedYear, selectedMonth)
    }

    val pdfSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onExportMonthlyPdf(selectedYear, selectedMonth, uri, false)
    }

    val visibleExpenses = remember(expenses, monthPrefix, viewMode) {
        if (viewMode == "ALL") expenses else expenses.filter { it.expenseDate.startsWith(monthPrefix) }
    }
    val visibleIncomes = remember(incomes, monthPrefix, viewMode) {
        if (viewMode == "ALL") incomes else incomes.filter { it.incomeDate.startsWith(monthPrefix) }
    }
    val visibleSales = remember(sales, monthPrefix, viewMode) {
        sales.filter { s ->
            s.status == "ACTIVE" && (viewMode == "ALL" || s.saleDate.startsWith(monthPrefix))
        }
    }
    val visibleDueCollections = remember(payments, monthPrefix, viewMode) {
        payments.filter { p ->
            p.paymentType == "DUE_COLLECTION" &&
                (viewMode == "ALL" || DateTimeUtil.formatDateIso(p.createdAt).startsWith(monthPrefix))
        }
    }

    val totalInc = visibleIncomes.sumOf { it.amountPaisa }
    val totalExp = visibleExpenses.sumOf { it.amountPaisa }
    val netInc = totalInc - totalExp

    val totalSales = visibleSales.sumOf { it.grandTotalPaisa }
    val salesPaid = visibleSales.sumOf { it.paidPaisa }
    val salesDue = visibleSales.sumOf { it.duePaisa }
    val dueCollected = visibleDueCollections.sumOf { it.amountPaisa }

    fun shiftMonth(delta: Int) {
        val totalMonths = selectedYear * 12 + (selectedMonth - 1) + delta
        selectedYear = (totalMonths / 12).coerceAtLeast(2000)
        selectedMonth = (totalMonths % 12) + 1
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (isBengali) "মাসিক আয়-ব্যয় হিসাব" else "Monthly Income & Expense", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("finance_back")) {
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
            // Month & Year Selector
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(onClick = { shiftMonth(-1) }, modifier = Modifier.testTag("month_prev_button")) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month")
                            }
                            Text(
                                text = DateTimeUtil.monthYearLabel(selectedYear, selectedMonth, isBengali),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(onClick = { shiftMonth(1) }, modifier = Modifier.testTag("month_next_button")) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 6.dp)) {
                            FilterChip(
                                selected = viewMode == "MONTHLY",
                                onClick = { viewMode = "MONTHLY" },
                                label = { Text(if (isBengali) "নির্বাচিত মাস" else "Selected Month") }
                            )
                            FilterChip(
                                selected = viewMode == "ALL",
                                onClick = { viewMode = "ALL" },
                                label = { Text(if (isBengali) "সব পুরোনো হিসাব" else "All History") }
                            )
                        }
                    }
                }
            }

            // Monthly Income, Expense & Net Income Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(if (isBengali) "মোট আয়" else "Total Income", style = MaterialTheme.typography.labelMedium)
                                Text(MoneyUtil.formatBdt(totalInc, isBengali, currencySymbol), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(if (isBengali) "মোট ব্যয়" else "Total Expense", style = MaterialTheme.typography.labelMedium)
                                Text(MoneyUtil.formatBdt(totalExp, isBengali, currencySymbol), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (netInc >= 0L) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(if (isBengali) "নিট আয় (আয় - ব্যয়)" else "Net Income (Income - Expense)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                MoneyUtil.formatBdt(netInc, isBengali, currencySymbol),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (netInc >= 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Separate Sales, Due & Collection Breakdown
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                        Text(
                            if (isBengali) "বিক্রয়, বাকি ও টাকা আদায় (আলাদা হিসাব)" else "Sales, Due & Collection (Separate)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider()
                        MetricRow(if (isBengali) "মোট বিক্রয়" else "Total Sales", MoneyUtil.formatBdt(totalSales, isBengali, currencySymbol))
                        MetricRow(if (isBengali) "বিক্রয় থেকে নগদ আদায়" else "Paid on Sales", MoneyUtil.formatBdt(salesPaid, isBengali, currencySymbol))
                        MetricRow(if (isBengali) "বিক্রয়ে বাকি" else "Sales Due / Credit", MoneyUtil.formatBdt(salesDue, isBengali, currencySymbol), error = salesDue > 0L)
                        MetricRow(if (isBengali) "বাকি টাকা আদায়" else "Due Collection Payments", MoneyUtil.formatBdt(dueCollected, isBengali, currencySymbol), highlight = true)
                    }
                }
            }

            // Actions: Add Entry, Transfer, Monthly PDF Download & Share
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { showAddDialog = true }, modifier = Modifier.weight(1f).height(48.dp).testTag("add_finance_entry_button")) {
                            Text(if (tab == "EXPENSE") (if (isBengali) "+ ব্যয় যোগ" else "+ Expense") else (if (isBengali) "+ আয় যোগ" else "+ Income"))
                        }
                        OutlinedButton(onClick = { showTransferDialog = true }, modifier = Modifier.weight(1f).height(48.dp).testTag("transfer_funds_button")) {
                            Icon(Icons.Outlined.SwapHoriz, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBengali) "ট্রান্সফার" else "Transfer")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { pdfSaver.launch("Monthly_Report_$monthPrefix.pdf") },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("download_monthly_pdf_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBengali) "মাসিক PDF" else "Monthly PDF")
                        }
                        OutlinedButton(
                            onClick = { onExportMonthlyPdf(selectedYear, selectedMonth, null, true) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("share_monthly_pdf_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBengali) "PDF শেয়ার" else "Share PDF")
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tab == "EXPENSE",
                        onClick = { tab = "EXPENSE" },
                        label = {
                            Text(if (isBengali) "ব্যয় (${DateTimeUtil.localizeDigits(visibleExpenses.size.toString(), true)})" else "Expenses (${visibleExpenses.size})")
                        }
                    )
                    FilterChip(
                        selected = tab == "INCOME",
                        onClick = { tab = "INCOME" },
                        label = {
                            Text(if (isBengali) "আয় (${DateTimeUtil.localizeDigits(visibleIncomes.size.toString(), true)})" else "Incomes (${visibleIncomes.size})")
                        }
                    )
                }
            }

            if (tab == "EXPENSE") {
                if (visibleExpenses.isEmpty()) {
                    item {
                        Text(
                            if (isBengali) "এই মাসে কোনো ব্যয়ের হিসাব নেই।" else "No expenses recorded for this month.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                } else {
                    items(visibleExpenses, key = { it.id }) { e ->
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(e.category, fontWeight = FontWeight.SemiBold)
                                    e.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                    Text(
                                        "${DateTimeUtil.formatDateIsoDisplay(e.expenseDate, isBengali)} • ${e.method}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(MoneyUtil.formatBdt(e.amountPaisa, isBengali, currencySymbol), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            } else {
                if (visibleIncomes.isEmpty()) {
                    item {
                        Text(
                            if (isBengali) "এই মাসে কোনো আয়ের হিসাব নেই।" else "No income recorded for this month.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                } else {
                    items(visibleIncomes, key = { it.id }) { inc ->
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inc.category, fontWeight = FontWeight.SemiBold)
                                    inc.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                    Text(
                                        "${DateTimeUtil.formatDateIsoDisplay(inc.incomeDate, isBengali)} • ${inc.method}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(MoneyUtil.formatBdt(inc.amountPaisa, isBengali, currencySymbol), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val cats = if (tab == "EXPENSE") EXPENSE_CATEGORIES else INCOME_CATEGORIES
        var category by remember { mutableStateOf(cats.first()) }
        var amountText by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("CASH") }
        var desc by remember { mutableStateOf("") }
        var entryDateIso by remember { mutableStateOf(DateTimeUtil.todayDateIso()) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (tab == "EXPENSE") (if (isBengali) "দৈনিক ব্যয় যোগ" else "Add Daily Expense") else (if (isBengali) "দৈনিক আয় যোগ" else "Add Daily Income")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance(DateTimeUtil.dhakaTimeZone())
                            DateTimeUtil.parseIsoToEpochMillis(entryDateIso)?.let { cal.timeInMillis = it }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    entryDateIso = "${y.toString().padStart(4, '0')}-${(m + 1).toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${if (isBengali) "তারিখ" else "Date"}: ${DateTimeUtil.formatDateIsoDisplay(entryDateIso, isBengali)}")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        cats.forEach { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                    }
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text(if (isBengali) "টাকা (৳)" else "Amount (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("CASH", "BANK", "BKASH", "NAGAD", "ROCKET").forEach { m -> FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) }) }
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(if (isBengali) "নোট / বিবরণ" else "Note / Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = MoneyUtil.parseTakaToPaisa(amountText) ?: 0L
                    if (p > 0L) {
                        if (tab == "EXPENSE") onAddExpense(category, p, method, desc, entryDateIso)
                        else onAddIncome(category, p, method, desc, entryDateIso)
                        showAddDialog = false
                    }
                }) { Text(if (isBengali) "সংরক্ষণ" else "Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(if (isBengali) "বাতিল" else "Cancel") } }
        )
    }

    if (showTransferDialog && accounts.size >= 2) {
        var fromAcct by remember { mutableStateOf(accounts.first()) }
        var toAcct by remember { mutableStateOf(accounts.last()) }
        var amountText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTransferDialog = false },
            title = { Text(if (isBengali) "অ্যাকাউন্ট ট্রান্সফার" else "Transfer Between Accounts") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isBengali) "হতে (From):" else "From:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        accounts.forEach { a -> FilterChip(selected = fromAcct.id == a.id, onClick = { fromAcct = a }, label = { Text(a.accountType) }) }
                    }
                    Text(if (isBengali) "প্রতি (To):" else "To:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        accounts.forEach { a -> FilterChip(selected = toAcct.id == a.id, onClick = { toAcct = a }, label = { Text(a.accountType) }) }
                    }
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text(if (isBengali) "টাকা (৳)" else "Amount (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(if (isBengali) "নোট" else "Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = MoneyUtil.parseTakaToPaisa(amountText) ?: 0L
                    if (p > 0L && fromAcct.id != toAcct.id) { onTransfer(fromAcct, toAcct, p, note); showTransferDialog = false }
                }) { Text(if (isBengali) "ট্রান্সফার করুন" else "Transfer") }
            },
            dismissButton = { TextButton(onClick = { showTransferDialog = false }) { Text(if (isBengali) "বাতিল" else "Cancel") } }
        )
    }
}

@Composable
private fun MetricRow(label: String, value: String, highlight: Boolean = false, error: Boolean = false) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (highlight || error) FontWeight.Bold else FontWeight.Medium),
            color = when {
                error -> MaterialTheme.colorScheme.error
                highlight -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
