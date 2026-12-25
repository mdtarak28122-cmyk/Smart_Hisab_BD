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
import androidx.compose.material.icons.outlined.SwapHoriz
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.util.DateTimeUtil
import com.example.core.util.MoneyUtil
import com.example.data.local.AccountEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.ui.components.SectionHeader

private val EXPENSE_CATEGORIES = listOf("Rent", "Electricity", "Salary", "Transport", "Internet", "Maintenance", "Packaging", "Other")
private val INCOME_CATEGORIES = listOf("Sales Income", "Service Income", "Other Income")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomeExpenseScreen(
    expenses: List<ExpenseEntity>,
    incomes: List<IncomeEntity>,
    accounts: List<AccountEntity>,
    currencySymbol: String,
    isBengali: Boolean,
    onBack: () -> Unit,
    onAddExpense: (String, Long, String, String) -> Unit,
    onAddIncome: (String, Long, String, String) -> Unit,
    onTransfer: (AccountEntity, AccountEntity, Long, String) -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableStateOf("EXPENSE") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }

    val totalExp = expenses.sumOf { it.amountPaisa }
    val totalInc = incomes.sumOf { it.amountPaisa }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (isBengali) "আয়, খরচ ও ট্রান্সফার" else "Income, Expense & Transfer", fontWeight = FontWeight.Bold) },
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
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(if (isBengali) "মোট আয়" else "Total Income", style = MaterialTheme.typography.labelMedium)
                            Text(MoneyUtil.formatBdt(totalInc, isBengali, currencySymbol), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(if (isBengali) "মোট খরচ" else "Total Expense", style = MaterialTheme.typography.labelMedium)
                            Text(MoneyUtil.formatBdt(totalExp, isBengali, currencySymbol), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { showAddDialog = true }, modifier = Modifier.weight(1f).height(48.dp).testTag("add_finance_entry_button")) {
                        Text(if (tab == "EXPENSE") (if (isBengali) "+ খরচ যোগ" else "+ Expense") else (if (isBengali) "+ আয় যোগ" else "+ Income"))
                    }
                    OutlinedButton(onClick = { showTransferDialog = true }, modifier = Modifier.weight(1f).height(48.dp).testTag("transfer_funds_button")) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBengali) "ট্রান্সফার" else "Transfer")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tab == "EXPENSE", onClick = { tab = "EXPENSE" }, label = { Text(if (isBengali) "খরচ" else "Expenses") })
                    FilterChip(selected = tab == "INCOME", onClick = { tab = "INCOME" }, label = { Text(if (isBengali) "আয়" else "Incomes") })
                }
            }

            if (tab == "EXPENSE") {
                items(expenses, key = { it.id }) { e ->
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(e.category, fontWeight = FontWeight.SemiBold)
                                e.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                Text("${e.method} • ${DateTimeUtil.formatDateTime(e.createdAt, isBengali)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(MoneyUtil.formatBdt(e.amountPaisa, isBengali, currencySymbol), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            } else {
                items(incomes, key = { it.id }) { inc ->
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inc.category, fontWeight = FontWeight.SemiBold)
                                inc.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                Text("${inc.method} • ${DateTimeUtil.formatDateTime(inc.createdAt, isBengali)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(MoneyUtil.formatBdt(inc.amountPaisa, isBengali, currencySymbol), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (tab == "EXPENSE") (if (isBengali) "নতুন খরচ" else "New Expense") else (if (isBengali) "নতুন আয়" else "New Income")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        cats.forEach { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                    }
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text(if (isBengali) "টাকা (৳)" else "Amount (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("CASH", "BANK", "BKASH", "NAGAD", "ROCKET").forEach { m -> FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) }) }
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(if (isBengali) "বিবরণ" else "Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = MoneyUtil.parseTakaToPaisa(amountText) ?: 0L
                    if (p > 0L) {
                        if (tab == "EXPENSE") onAddExpense(category, p, method, desc) else onAddIncome(category, p, method, desc)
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
