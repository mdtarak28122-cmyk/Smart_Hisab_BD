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
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Store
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.util.DateTimeUtil
import com.example.data.local.AccountStatus
import com.example.data.local.AuditLogEntity
import com.example.data.local.ShopAccessStatus
import com.example.data.local.ShopEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.ui.components.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminScreen(
    currentUser: UserEntity,
    allUsers: List<UserEntity>,
    allShops: List<ShopEntity>,
    allAuditLogs: List<AuditLogEntity>,
    isBengali: Boolean,
    onBack: () -> Unit,
    onSetUserAccessStatus: (targetUserId: String, status: String, (Result<Unit>) -> Unit) -> Unit,
    onSetUserRole: (targetUserId: String, role: String, (Result<Unit>) -> Unit) -> Unit,
    onCreateApprovedUser: (
        fullName: String,
        username: String,
        email: String,
        password: String,
        role: String,
        onDone: (Result<Pair<UserEntity, String>>) -> Unit
    ) -> Unit,
    onUpdateShopPermissions: (
        shopId: String,
        status: String,
        allowCustomReceipt: Boolean,
        maxProductsLimit: Int,
        onDone: (Result<Unit>) -> Unit
    ) -> Unit,
    onMessage: (String, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var createdRecoveryCode by remember { mutableStateOf<String?>(null) }
    var editingShopPolicy by remember { mutableStateOf<ShopEntity?>(null) }

    val pendingUsersCount = remember(allUsers) { allUsers.count { it.accessStatus == AccountStatus.PENDING } }
    val restrictedShopsCount = remember(allShops) { allShops.count { it.accessStatus != ShopAccessStatus.ACTIVE } }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isBengali) "সুপার অ্যাডমিন কন্ট্রোল" else "Super Admin Console",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("super_admin_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (selectedTab == 0) {
                        Button(
                            onClick = { showCreateUserDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.padding(end = 8.dp).height(48.dp).testTag("sa_create_user_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBengali) "অ্যাকাউন্ট" else "Add")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // Honest offline/local-mode notice
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBengali) {
                            "লোকাল অফলাইন মোড: এই ডিভাইসের সব অ্যাকাউন্ট ও দোকান নিয়ন্ত্রিত হয়। একাধিক ডিভাইসে রিমোট ব্লক ও ক্লাউড সিকিউরিটি রুলসের জন্য Firebase প্রয়োজন।"
                        } else {
                            "Local offline mode: Controls accounts & shops on this device. Remote cross-device blocking and server Security Rules require Firebase."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            // KPI Summary Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                AdminKpiChip(
                    label = if (isBengali) "ইউজার" else "Users",
                    value = DateTimeUtil.localizeDigits(allUsers.size.toString(), isBengali),
                    modifier = Modifier.weight(1f)
                )
                AdminKpiChip(
                    label = if (isBengali) "পেন্ডিং" else "Pending",
                    value = DateTimeUtil.localizeDigits(pendingUsersCount.toString(), isBengali),
                    highlight = pendingUsersCount > 0,
                    modifier = Modifier.weight(1f)
                )
                AdminKpiChip(
                    label = if (isBengali) "দোকান" else "Shops",
                    value = DateTimeUtil.localizeDigits(allShops.size.toString(), isBengali),
                    modifier = Modifier.weight(1f)
                )
                AdminKpiChip(
                    label = if (isBengali) "সীমাবদ্ধ" else "Blocked",
                    value = DateTimeUtil.localizeDigits(restrictedShopsCount.toString(), isBengali),
                    highlight = restrictedShopsCount > 0,
                    modifier = Modifier.weight(1f)
                )
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(if (isBengali) "ব্যবহারকারী" else "Users") },
                    icon = { Icon(Icons.Outlined.People, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("sa_tab_users")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(if (isBengali) "দোকানসমূহ" else "Shops") },
                    icon = { Icon(Icons.Outlined.Store, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("sa_tab_shops")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(if (isBengali) "অ্যাক্টিভিটি" else "Activity") },
                    icon = { Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("sa_tab_activity")
                )
            }

            when (selectedTab) {
                0 -> UsersTab(
                    currentUserId = currentUser.id,
                    users = allUsers,
                    isBengali = isBengali,
                    onSetStatus = { uid, st ->
                        onSetUserAccessStatus(uid, st) { res ->
                            res.onSuccess {
                                onMessage(if (isBengali) "অ্যাকাউন্ট স্ট্যাটাস আপডেট হয়েছে ($st)" else "User status updated ($st)", false)
                            }.onFailure {
                                onMessage(it.localizedMessage ?: "Failed", true)
                            }
                        }
                    },
                    onToggleRole = { user ->
                        val nextRole = if (user.role == UserRole.SUPER_ADMIN) UserRole.SHOP_ADMIN else UserRole.SUPER_ADMIN
                        onSetUserRole(user.id, nextRole) { res ->
                            res.onSuccess {
                                onMessage(if (isBengali) "রোল পরিবর্তন হয়েছে ($nextRole)" else "Role updated ($nextRole)", false)
                            }.onFailure {
                                onMessage(it.localizedMessage ?: "Failed", true)
                            }
                        }
                    }
                )
                1 -> ShopsTab(
                    shops = allShops,
                    isBengali = isBengali,
                    onConfigure = { editingShopPolicy = it }
                )
                2 -> ActivityTab(
                    logs = allAuditLogs,
                    isBengali = isBengali
                )
            }
        }
    }

    if (showCreateUserDialog) {
        CreateApprovedUserDialog(
            isBengali = isBengali,
            onDismiss = { showCreateUserDialog = false },
            onSubmit = { name, uname, email, pass, role ->
                onCreateApprovedUser(name, uname, email, pass, role) { res ->
                    res.onSuccess { (_, recCode) ->
                        showCreateUserDialog = false
                        createdRecoveryCode = recCode
                        onMessage(if (isBengali) "অনুমোদিত অ্যাকাউন্ট তৈরি হয়েছে" else "Approved user created", false)
                    }.onFailure {
                        onMessage(it.localizedMessage ?: "Could not create user", true)
                    }
                }
            }
        )
    }

    if (createdRecoveryCode != null) {
        AlertDialog(
            onDismissRequest = { createdRecoveryCode = null },
            title = { Text(if (isBengali) "নতুন অ্যাকাউন্ট রিকভারি কোড" else "New Account Recovery Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isBengali) "এই কোডটি ব্যবহারকারীকে নিরাপদে প্রদান করুন (পাসওয়ার্ড ভুলে গেলে লাগবে):"
                        else "Share this recovery code securely with the user:"
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = createdRecoveryCode!!,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { createdRecoveryCode = null }) {
                    Text(if (isBengali) "ঠিক আছে" else "Done")
                }
            }
        )
    }

    editingShopPolicy?.let { shop ->
        ShopPolicyDialog(
            shop = shop,
            isBengali = isBengali,
            onDismiss = { editingShopPolicy = null },
            onSave = { status, allowCustom, limit ->
                onUpdateShopPermissions(shop.shopId, status, allowCustom, limit) { res ->
                    res.onSuccess {
                        editingShopPolicy = null
                        onMessage(if (isBengali) "দোকানের অনুমতি আপডেট হয়েছে" else "Shop policy updated", false)
                    }.onFailure {
                        onMessage(it.localizedMessage ?: "Failed", true)
                    }
                }
            }
        )
    }
}

@Composable
private fun AdminKpiChip(label: String, value: String, highlight: Boolean = false, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (highlight) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (highlight) MaterialTheme.colorScheme.error.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun UsersTab(
    currentUserId: String,
    users: List<UserEntity>,
    isBengali: Boolean,
    onSetStatus: (String, String) -> Unit,
    onToggleRole: (UserEntity) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(users, key = { it.id }) { u ->
            val isSelf = u.id == currentUserId
            val (bg, fg) = when (u.accessStatus) {
                AccountStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                AccountStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                AccountStatus.SUSPENDED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                else -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${u.fullName}" + if (isSelf) (if (isBengali) " (আপনি)" else " (You)") else "",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                "@${u.username}" + (u.email?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(text = u.accessStatus, containerColor = bg, contentColor = fg)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            text = u.role,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        if (u.lastLoginAt != null) {
                            Text(
                                "${if (isBengali) "শেষ লগইন" else "Last login"}: ${DateTimeUtil.formatDateTime(u.lastLoginAt, isBengali)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!isSelf) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            if (u.accessStatus != AccountStatus.APPROVED) {
                                Button(
                                    onClick = { onSetStatus(u.id, AccountStatus.APPROVED) },
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.height(48.dp).testTag("sa_approve_${u.id}")
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBengali) "অনুমোদন" else "Approve")
                                }
                            }
                            if (u.accessStatus != AccountStatus.SUSPENDED) {
                                OutlinedButton(
                                    onClick = { onSetStatus(u.id, AccountStatus.SUSPENDED) },
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.height(48.dp).testTag("sa_suspend_${u.id}")
                                ) {
                                    Icon(Icons.Outlined.PauseCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBengali) "স্থগিত" else "Suspend")
                                }
                            }
                            if (u.accessStatus != AccountStatus.REVOKED) {
                                OutlinedButton(
                                    onClick = { onSetStatus(u.id, AccountStatus.REVOKED) },
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.height(48.dp).testTag("sa_revoke_${u.id}")
                                ) {
                                    Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBengali) "বাতিল" else "Revoke")
                                }
                            }
                            TextButton(
                                onClick = { onToggleRole(u) },
                                modifier = Modifier.height(48.dp).testTag("sa_role_${u.id}")
                            ) {
                                Text(
                                    if (u.role == UserRole.SUPER_ADMIN) {
                                        if (isBengali) "Shop Admin করুন" else "Make Shop Admin"
                                    } else {
                                        if (isBengali) "Super Admin করুন" else "Make Super Admin"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopsTab(
    shops: List<ShopEntity>,
    isBengali: Boolean,
    onConfigure: (ShopEntity) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = if (isBengali)
                    "নোট: প্রতিটি দোকানের আর্থিক হিসাব সম্পূর্ণ আলাদা ও গোপনীয়। সুপার অ্যাডমিন শুধু অ্যাক্সেস নীতি ও রসিদ অনুমতি নিয়ন্ত্রণ করেন।"
                else
                    "Note: Every shop's financial ledger is strictly isolated. Super Admin manages access policy and receipt permissions only.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(shops, key = { it.shopId }) { s ->
            val (bg, fg) = when (s.accessStatus) {
                ShopAccessStatus.ACTIVE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                ShopAccessStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                ShopAccessStatus.SUSPENDED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                else -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(s.shopName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "${s.shopCode} • ${s.customCategoryLabel?.takeIf { it.isNotBlank() } ?: s.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(text = s.accessStatus, containerColor = bg, contentColor = fg)
                            StatusPill(
                                text = if (s.allowCustomReceipt) {
                                    if (isBengali) "কাস্টম রসিদ: চালু" else "Custom Receipt: ON"
                                } else {
                                    if (isBengali) "কাস্টম রসিদ: বন্ধ" else "Custom Receipt: OFF"
                                },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    IconButton(onClick = { onConfigure(s) }, modifier = Modifier.testTag("sa_shop_policy_${s.shopId}")) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Configure shop policy", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityTab(logs: List<AuditLogEntity>, isBengali: Boolean) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(logs, key = { it.id }) { log ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(log.action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            DateTimeUtil.formatDateTime(log.createdAt, isBengali),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun CreateApprovedUserDialog(
    isBengali: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.SHOP_ADMIN) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBengali) "নতুন অনুমোদিত অ্যাকাউন্ট" else "Create Approved Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it; err = null }, label = { Text(if (isBengali) "পূর্ণ নাম *" else "Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = username, onValueChange = { username = it; err = null }, label = { Text(if (isBengali) "ইউজারনেম *" else "Username *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(if (isBengali) "ইমেইল (ঐচ্ছিক)" else "Email (optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; err = null },
                    label = { Text(if (isBengali) "পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর) *" else "Password (min 6 chars) *") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = role == UserRole.SHOP_ADMIN, onClick = { role = UserRole.SHOP_ADMIN }, label = { Text("SHOP_ADMIN") })
                    FilterChip(selected = role == UserRole.SUPER_ADMIN, onClick = { role = UserRole.SUPER_ADMIN }, label = { Text("SUPER_ADMIN") })
                }
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (fullName.isBlank() || username.isBlank() || password.length < 6) {
                    err = if (isBengali) "নাম, ইউজারনেম ও কমপক্ষে ৬ অক্ষরের পাসওয়ার্ড দিন" else "Enter name, username, and 6+ char password"
                } else {
                    onSubmit(fullName.trim(), username.trim(), email.trim(), password, role)
                }
            }) { Text(if (isBengali) "তৈরি করুন" else "Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isBengali) "বাতিল" else "Cancel") } }
    )
}

@Composable
private fun ShopPolicyDialog(
    shop: ShopEntity,
    isBengali: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Boolean, Int) -> Unit
) {
    var status by remember(shop.shopId) { mutableStateOf(shop.accessStatus) }
    var allowCustom by remember(shop.shopId) { mutableStateOf(shop.allowCustomReceipt) }
    var limitText by remember(shop.shopId) { mutableStateOf(shop.maxProductsLimit.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(shop.shopName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isBengali) "দোকানের অ্যাক্সেস অবস্থা:" else "Shop Access Status:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(
                        ShopAccessStatus.ACTIVE,
                        ShopAccessStatus.PENDING,
                        ShopAccessStatus.SUSPENDED,
                        ShopAccessStatus.BLOCKED
                    ).forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isBengali) "কাস্টম রসিদ টেমপ্লেট অনুমতি" else "Allow Custom Receipt Template", modifier = Modifier.weight(1f))
                    Switch(checked = allowCustom, onCheckedChange = { allowCustom = it })
                }
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() }) limitText = it },
                    label = { Text(if (isBengali) "সর্বোচ্চ পণ্য সীমা (0 = সীমাহীন)" else "Max Products Limit (0 = unlimited)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(status, allowCustom, limitText.toIntOrNull() ?: 0)
            }) { Text(if (isBengali) "সংরক্ষণ" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isBengali) "বাতিল" else "Cancel") } }
    )
}
