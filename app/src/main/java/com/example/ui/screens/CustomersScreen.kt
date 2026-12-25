package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.Strings
import com.example.core.security.SecurityUtil
import com.example.core.util.DateTimeUtil
import com.example.core.util.MoneyUtil
import com.example.data.local.CustomerEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalImageOrInitials
import com.example.ui.components.StatusPill

private enum class CustomerFilter { ALL, PHONE, NID, DUE }

@Composable
fun CustomersScreen(
    customers: List<CustomerEntity>,
    currencySymbol: String,
    strings: Strings,
    onAddCustomer: () -> Unit,
    onOpenCustomer: (CustomerEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(CustomerFilter.ALL) }

    val filtered by remember(customers, searchQuery, activeFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            customers.filter { c ->
                val matchesFilter = when (activeFilter) {
                    CustomerFilter.ALL -> true
                    CustomerFilter.PHONE -> !c.mobileNumber.isNullOrBlank()
                    CustomerFilter.NID -> !c.nidNumber.isNullOrBlank()
                    CustomerFilter.DUE -> c.currentDuePaisa > 0L
                }
                val matchesQuery = if (q.isEmpty()) true else {
                    c.name?.lowercase()?.contains(q) == true ||
                        c.mobileNumber?.lowercase()?.contains(q) == true ||
                        c.customerCode.lowercase().contains(q) ||
                        c.nidNumber?.lowercase()?.contains(q) == true
                }
                matchesFilter && matchesQuery
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header + Add Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
        ) {
            Column {
                Text(
                    text = strings.customersTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${DateTimeUtil.localizeDigits(customers.size.toString(), strings.isBengali)} ${strings.totalCustomers}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onAddCustomer,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.height(48.dp).testTag("add_customer_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.newCustomerBtn, style = MaterialTheme.typography.labelLarge)
            }
        }

        // Fast Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchCustomerHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("customer_search_input")
        )

        Spacer(Modifier.height(8.dp))

        // Filter Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            FilterChip(
                selected = activeFilter == CustomerFilter.ALL,
                onClick = { activeFilter = CustomerFilter.ALL },
                label = { Text(strings.filterAll) },
                modifier = Modifier.testTag("filter_all")
            )
            FilterChip(
                selected = activeFilter == CustomerFilter.PHONE,
                onClick = { activeFilter = CustomerFilter.PHONE },
                label = { Text(strings.filterWithPhone) },
                modifier = Modifier.testTag("filter_phone")
            )
            FilterChip(
                selected = activeFilter == CustomerFilter.NID,
                onClick = { activeFilter = CustomerFilter.NID },
                label = { Text(strings.filterWithNid) },
                modifier = Modifier.testTag("filter_nid")
            )
            FilterChip(
                selected = activeFilter == CustomerFilter.DUE,
                onClick = { activeFilter = CustomerFilter.DUE },
                label = { Text(strings.filterWithDue) },
                modifier = Modifier.testTag("filter_due")
            )
        }

        Spacer(Modifier.height(6.dp))

        if (filtered.isEmpty()) {
            EmptyStateView(
                imageRes = R.drawable.img_empty_customers,
                icon = null,
                title = if (customers.isEmpty()) strings.emptyCustomersTitle else strings.noSearchMatch,
                subtitle = if (customers.isEmpty()) strings.emptyCustomersSubtitle else strings.searchCustomerHint,
                actionLabel = if (customers.isEmpty()) strings.newCustomerBtn else null,
                onAction = if (customers.isEmpty()) onAddCustomer else null,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { customer ->
                    CustomerRowCard(
                        customer = customer,
                        currencySymbol = currencySymbol,
                        strings = strings,
                        onClick = { onOpenCustomer(customer) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerRowCard(
    customer: CustomerEntity,
    currencySymbol: String,
    strings: Strings,
    onClick: () -> Unit
) {
    val displayTitle = customer.name
        ?: customer.mobileNumber
        ?: customer.nidNumber?.let { "NID: ${SecurityUtil.maskNid(it)}" }
        ?: strings.unnamedCustomer

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("customer_card_${customer.customerCode}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            LocalImageOrInitials(
                imagePath = customer.photoPath,
                initialsText = displayTitle,
                contentDescription = displayTitle,
                size = 50.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StatusPill(
                        text = customer.customerCode,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!customer.mobileNumber.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = customer.mobileNumber,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    if (!customer.nidNumber.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = SecurityUtil.maskNid(customer.nidNumber),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = MoneyUtil.formatBdt(customer.currentDuePaisa, strings.isBengali, currencySymbol),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (customer.currentDuePaisa > 0L) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.currentDue,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
