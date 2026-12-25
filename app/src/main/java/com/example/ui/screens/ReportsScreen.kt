package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.util.DateTimeUtil
import com.example.core.util.MoneyUtil
import com.example.data.local.ReturnEntity
import com.example.data.local.SaleEntity
import com.example.data.repository.ProfitLossReport
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    report: ProfitLossReport,
    sales: List<SaleEntity>,
    returns: List<ReturnEntity>,
    currencySymbol: String,
    isBengali: Boolean,
    onBack: () -> Unit,
    onOpenSaleReceipt: (SaleEntity) -> Unit,
    onExportSalesCsv: (android.net.Uri) -> Unit
) {
    BackHandler(onBack = onBack)
    val csvSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) onExportSalesCsv(uri) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val errorColor = MaterialTheme.colorScheme.error
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (isBengali) "লাভ-ক্ষতি ও রিপোর্ট" else "Profit & Loss Reports", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reports_back")) {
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
                Button(
                    onClick = { csvSaver.launch("smart_hisab_sales_${DateTimeUtil.todayDateIso()}.csv") },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_sales_csv")
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBengali) "সেলস CSV (Excel) এক্সপোর্ট" else "Export Sales CSV (Excel)")
                }
            }

            // Visual Canvas Bar Chart
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(if (isBengali) "বিক্রি, আদায়, খরচ ও লাভ তুলনা" else "Sales vs Collection vs Expense vs Profit", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Spacer(Modifier.height(14.dp))
                        val values = listOf(
                            report.totalSalesPaisa.coerceAtLeast(0L),
                            report.totalCollectionPaisa.coerceAtLeast(0L),
                            report.operatingExpensesPaisa.coerceAtLeast(0L),
                            report.netProfitPaisa.coerceAtLeast(0L)
                        )
                        val maxVal = (values.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()
                        val colors = listOf(primaryColor, secondaryColor, errorColor, tertiaryColor)
                        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                            val barWidth = size.width / (values.size * 2f)
                            values.forEachIndexed { idx, v ->
                                val barHeight = (v.toFloat() / maxVal) * (size.height - 8f)
                                val left = (idx * 2f + 0.5f) * barWidth
                                drawRoundRect(
                                    color = colors[idx],
                                    topLeft = Offset(left, size.height - barHeight),
                                    size = Size(barWidth, barHeight.coerceAtLeast(4f)),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.SpaceAround, modifier = Modifier.fillMaxWidth()) {
                            Text(if (isBengali) "বিক্রি" else "Sales", style = MaterialTheme.typography.labelSmall, color = primaryColor)
                            Text(if (isBengali) "আদায়" else "Paid", style = MaterialTheme.typography.labelSmall, color = secondaryColor)
                            Text(if (isBengali) "খরচ" else "Exp", style = MaterialTheme.typography.labelSmall, color = errorColor)
                            Text(if (isBengali) "লাভ" else "Profit", style = MaterialTheme.typography.labelSmall, color = tertiaryColor)
                        }
                    }
                }
            }

            // Accurate Accounting P&L Card
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                        Text(if (isBengali) "হিসাব বিবরণী (P&L)" else "Profit & Loss Statement", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        PnlRow(if (isBengali) "মোট বিক্রি" else "Total Sales", report.totalSalesPaisa, currencySymbol, isBengali)
                        PnlRow(if (isBengali) "মোট আদায়" else "Sales Collections", report.totalCollectionPaisa, currencySymbol, isBengali)
                        PnlRow(if (isBengali) "বকেয়া পাওনা" else "Outstanding Receivables", report.outstandingReceivablesPaisa, currencySymbol, isBengali)
                        PnlRow(if (isBengali) "পণ্যের ক্রয়মূল্য (COGS)" else "Cost of Goods Sold (COGS)", report.cogsPaisa, currencySymbol, isBengali)
                        HorizontalDivider()
                        PnlRow(if (isBengali) "গ্রস লাভ" else "Gross Profit", report.grossProfitPaisa, currencySymbol, isBengali, bold = true)
                        PnlRow(if (isBengali) "অন্যান্য আয়" else "Other Income", report.otherIncomePaisa, currencySymbol, isBengali)
                        PnlRow(if (isBengali) "পরিচালন খরচ" else "Operating Expenses", report.operatingExpensesPaisa, currencySymbol, isBengali)
                        HorizontalDivider()
                        PnlRow(if (isBengali) "নিট লাভ / ক্ষতি" else "Net Profit / Loss", report.netProfitPaisa, currencySymbol, isBengali, bold = true, highlight = true)
                        PnlRow(if (isBengali) "স্টক মূল্যায়ন" else "Inventory Valuation", report.inventoryValuationPaisa, currencySymbol, isBengali)
                    }
                }
            }

            if (sales.isNotEmpty()) {
                item { SectionHeader(title = if (isBengali) "সাম্প্রতিক রসিদ সমূহ" else "Recent Sales Receipts") }
                items(sales.take(20), key = { it.id }) { s ->
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth().clickable { onOpenSaleReceipt(s) }) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(12.dp)) {
                            Column {
                                Text(s.receiptNumber, fontWeight = FontWeight.SemiBold)
                                Text(DateTimeUtil.formatDateTime(s.createdAt, isBengali), style = MaterialTheme.typography.labelSmall)
                            }
                            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                Text(MoneyUtil.formatBdt(s.grandTotalPaisa, isBengali, currencySymbol), fontWeight = FontWeight.Bold)
                                StatusPill(
                                    text = s.status,
                                    containerColor = if (s.status == "CANCELLED") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = if (s.status == "CANCELLED") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            if (returns.isNotEmpty()) {
                item { SectionHeader(title = if (isBengali) "রিটার্ন ও বাতিল ইতিহাস" else "Returns & Reversals") }
                items(returns.take(10), key = { it.id }) { r ->
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${r.returnType} • ${MoneyUtil.formatBdt(r.amountPaisa, isBengali, currencySymbol)}", fontWeight = FontWeight.Bold)
                            Text(r.reason, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PnlRow(label: String, paisa: Long, currency: String, isBengali: Boolean, bold: Boolean = false, highlight: Boolean = false) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium)
        Text(
            MoneyUtil.formatBdt(paisa, isBengali, currency),
            style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium,
            color = when {
                highlight && paisa < 0L -> MaterialTheme.colorScheme.error
                highlight -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
