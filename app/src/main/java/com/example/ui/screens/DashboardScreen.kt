package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.Strings
import com.example.core.util.DateTimeUtil
import com.example.core.util.MoneyUtil
import com.example.data.local.CustomerEntity
import com.example.data.local.ShopEntity
import com.example.data.local.UserEntity
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.LocalImageOrInitials
import com.example.ui.components.SectionHeader
import com.example.ui.state.DashboardMetrics

@Composable
fun DashboardScreen(
    user: UserEntity,
    shop: ShopEntity,
    metrics: DashboardMetrics,
    recentCustomers: List<CustomerEntity>,
    lowStockCount: Int,
    unreadAlertsCount: Int,
    strings: Strings,
    onToggleLanguage: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenAddCustomer: () -> Unit,
    onOpenCustomerDetail: (CustomerEntity) -> Unit,
    onOpenEditShop: () -> Unit,
    onOpenDatabase: () -> Unit,
    onOpenNewSale: () -> Unit,
    onOpenDues: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenSuppliers: () -> Unit,
    onOpenFinance: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenTools: (ToolTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = shop.currencySymbol
    val bn = strings.isBengali

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Branded Active Shop Header Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = onOpenEditShop)
                                    .testTag("dashboard_shop_header")
                            ) {
                                LocalImageOrInitials(
                                    imagePath = shop.logoPath,
                                    initialsText = shop.shopName,
                                    contentDescription = shop.shopName,
                                    size = 50.dp,
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = shop.shopName,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${shop.shopCode} • ${user.fullName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            LanguageToggleChip(
                                isBengali = bn,
                                onToggle = onToggleLanguage
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.clickable(onClick = onOpenFinance)) {
                                Text(
                                    text = strings.cashBalance,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = MoneyUtil.formatBdt(metrics.cashBalancePaisa, bn, currency),
                                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                            Surface(
                                onClick = { onOpenTools(ToolTab.ALERTS) },
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.testTag("dashboard_alerts_badge")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        if (unreadAlertsCount > 0) Icons.Outlined.Notifications else Icons.Outlined.CheckCircle,
                                        contentDescription = if (bn) "অ্যালার্ট" else "Alerts",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (unreadAlertsCount > 0) {
                                            if (bn) "${DateTimeUtil.localizeDigits(unreadAlertsCount.toString(), true)} অ্যালার্ট"
                                            else "$unreadAlertsCount Alerts"
                                        } else {
                                            "${DateTimeUtil.localizeDigits(metrics.tableCount.toString(), bn)} ${strings.tablesReadySuffix}"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = DateTimeUtil.formatDateTime(DateTimeUtil.nowEpochMillis(), bn) + " (Asia/Dhaka)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }

        // Low-stock banner if any products need restocking
        if (lowStockCount > 0) {
            item {
                Surface(
                    onClick = onOpenInventory,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_low_stock_alert")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (bn) {
                                "${DateTimeUtil.localizeDigits(lowStockCount.toString(), true)} টি পণ্যের স্টক কম — স্টক দেখতে ট্যাপ করুন"
                            } else {
                                "$lowStockCount products are low on stock — tap to review"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Primary Quick Actions / Modules Grid
        item {
            SectionHeader(title = strings.quickActionsTitle)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        icon = Icons.Outlined.PointOfSale,
                        label = if (bn) "নতুন বিক্রি" else "New Sale",
                        onClick = onOpenNewSale,
                        testTag = "quick_new_sale",
                        highlight = true,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.Payments,
                        label = if (bn) "বাকি আদায়" else "Dues",
                        onClick = onOpenDues,
                        testTag = "quick_dues",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.Inventory2,
                        label = if (bn) "পণ্য ও স্টক" else "Inventory",
                        onClick = onOpenInventory,
                        testTag = "quick_inventory",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        icon = Icons.Outlined.LocalShipping,
                        label = if (bn) "সাপ্লায়ার" else "Suppliers",
                        onClick = onOpenSuppliers,
                        testTag = "quick_suppliers",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.SwapHoriz,
                        label = if (bn) "আয় ও খরচ" else "Cashbook",
                        onClick = onOpenFinance,
                        testTag = "quick_finance",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.Assessment,
                        label = if (bn) "রিপোর্ট ও লাভ" else "Reports",
                        onClick = onOpenReports,
                        testTag = "quick_reports",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(
                        icon = Icons.Outlined.Search,
                        label = if (bn) "সার্চ" else "Search",
                        onClick = { onOpenTools(ToolTab.SEARCH) },
                        testTag = "quick_search",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.AutoAwesome,
                        label = if (bn) "সহকারী" else "Assistant",
                        onClick = { onOpenTools(ToolTab.AI) },
                        testTag = "quick_ai_assistant",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.Badge,
                        label = if (bn) "কর্মচারী" else "Staff",
                        onClick = { onOpenTools(ToolTab.EMPLOYEES) },
                        testTag = "quick_employees",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Primary Financial KPI Cards (Real Room DB Data)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardKpiCard(
                        title = strings.totalCustomers,
                        value = DateTimeUtil.localizeDigits(metrics.totalCustomers.toString(), bn),
                        icon = Icons.Outlined.People,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = onOpenCustomers,
                        testTag = "kpi_total_customers",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        title = strings.totalDue,
                        value = MoneyUtil.formatBdt(metrics.totalDuePaisa, bn, currency),
                        icon = Icons.Outlined.WarningAmber,
                        accentColor = MaterialTheme.colorScheme.error,
                        onClick = onOpenDues,
                        testTag = "kpi_total_due",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardKpiCard(
                        title = strings.totalSales,
                        value = MoneyUtil.formatBdt(metrics.totalSalesPaisa, bn, currency),
                        icon = Icons.Outlined.PointOfSale,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = onOpenReports,
                        testTag = "kpi_total_sales",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        title = strings.totalCollection,
                        value = MoneyUtil.formatBdt(metrics.totalCollectionPaisa, bn, currency),
                        icon = Icons.Outlined.Payments,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenReports,
                        testTag = "kpi_total_collection",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardKpiCard(
                        title = strings.todaySales,
                        value = MoneyUtil.formatBdt(metrics.todaySalesPaisa, bn, currency),
                        icon = Icons.Outlined.ReceiptLong,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = onOpenReports,
                        testTag = "kpi_today_sales",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        title = strings.todayProfit,
                        value = MoneyUtil.formatBdt(metrics.todayProfitPaisa, bn, currency),
                        icon = Icons.Outlined.TrendingUp,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        onClick = onOpenReports,
                        testTag = "kpi_today_profit",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardKpiCard(
                        title = strings.bankBalance,
                        value = MoneyUtil.formatBdt(metrics.bankBalancePaisa, bn, currency),
                        icon = Icons.Outlined.AccountBalance,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenDatabase,
                        testTag = "kpi_bank_balance",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        title = strings.mobileBankingBalance,
                        value = MoneyUtil.formatBdt(metrics.mobileBankingBalancePaisa, bn, currency),
                        icon = Icons.Outlined.PhoneAndroid,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        onClick = onOpenDatabase,
                        testTag = "kpi_mfs_balance",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardKpiCard(
                        title = strings.totalPayable,
                        value = MoneyUtil.formatBdt(metrics.totalPayablePaisa, bn, currency),
                        icon = Icons.Outlined.AccountBalanceWallet,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenSuppliers,
                        testTag = "kpi_supplier_payable",
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        title = strings.totalProducts,
                        value = DateTimeUtil.localizeDigits(metrics.totalProducts.toString(), bn),
                        icon = Icons.Outlined.Inventory2,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = onOpenInventory,
                        testTag = "kpi_total_products",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recent Customers Strip (Real Room DB Data)
        item {
            SectionHeader(
                title = strings.customersTitle,
                actionLabel = strings.filterAll,
                onActionClick = onOpenCustomers
            )
            Spacer(Modifier.height(6.dp))
            if (recentCustomers.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAddCustomer)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.emptyCustomersTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(strings.optionalEntryRule, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recentCustomers.take(8), key = { it.id }) { customer ->
                        val title = customer.name ?: customer.mobileNumber ?: customer.customerCode
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .width(136.dp)
                                .clickable { onOpenCustomerDetail(customer) }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                LocalImageOrInitials(
                                    imagePath = customer.photoPath,
                                    initialsText = title,
                                    contentDescription = title,
                                    size = 44.dp
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = customer.customerCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Offline / Local mode note
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        Icons.Outlined.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (bn) {
                            "সব মডিউল অফলাইনে আপনার ডিভাইসের সুরক্ষিত Room ডেটাবেসে চালু আছে। ক্লাউড সিঙ্ক ও ক্লাউড Gemini AI চালু করতে Firebase সংযুক্ত করুন।"
                        } else {
                            "All modules are active offline on your device's local Room database. Connect Firebase later to enable cloud sync and cloud Gemini AI."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (highlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
