package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.AddBusiness
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.Strings
import com.example.core.security.BiometricHelper
import com.example.core.util.DateTimeUtil
import com.example.data.local.AuditLogEntity
import com.example.data.local.ShopEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.data.repository.AuthErrorReason
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.LocalImageOrInitials
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    user: UserEntity,
    activeShop: ShopEntity,
    userShops: List<ShopEntity>,
    allShopsForAdmin: List<ShopEntity>,
    auditLogs: List<AuditLogEntity>,
    language: AppLanguage,
    themeMode: ThemeMode,
    biometricEnabled: Boolean,
    strings: Strings,
    onEditShop: () -> Unit,
    onAddShop: () -> Unit,
    onSwitchShop: (String) -> Unit,
    onSetPin: (String, (Boolean, AuthErrorReason?) -> Unit) -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onOpenEmployees: () -> Unit = {},
    onOpenAlerts: () -> Unit = {},
    onOpenSuperAdmin: () -> Unit = {},
    onUpdateEmail: (String, (Result<String>) -> Unit) -> Unit = { _, _ -> },
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val biometricAvailable = remember { BiometricHelper.canUseBiometric(context) }

    var showSwitchShopDialog by remember { mutableStateOf(false) }
    var showAdminDirDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showEmailDialog by remember { mutableStateOf(false) }
    var showAuditDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        // Active User & Shop Summary Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    LocalImageOrInitials(
                        imagePath = activeShop.logoPath,
                        initialsText = activeShop.shopName,
                        contentDescription = activeShop.shopName,
                        size = 56.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeShop.shopName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${user.fullName} (@${user.username})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = user.email?.takeIf { it.isNotBlank() }
                                ?: (if (strings.isBengali) "ইমেইল যুক্ত নয়" else "No email linked"),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (!user.email.isNullOrBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = activeShop.shopCode,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            StatusPill(
                                text = if (user.role == UserRole.SUPER_ADMIN) strings.roleSuperAdmin else strings.roleShopAdmin,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Shop & Profile Section
        item {
            SectionHeader(title = strings.profileSection)
            Spacer(Modifier.height(6.dp))
            SettingsGroupCard {
                SettingsRowItem(
                    icon = Icons.Outlined.Edit,
                    title = strings.editShopTitle,
                    subtitle = activeShop.shopName,
                    onClick = onEditShop,
                    testTag = "settings_edit_shop"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsRowItem(
                    icon = Icons.Outlined.Email,
                    title = if (strings.isBengali) "অ্যাকাউন্ট ইমেইল" else "Account Email",
                    subtitle = user.email?.takeIf { it.isNotBlank() }
                        ?: (if (strings.isBengali) "পাসওয়ার্ড রিসেটের জন্য ইমেইল যোগ করুন" else "Add email for password reset"),
                    onClick = { showEmailDialog = true },
                    testTag = "settings_update_email"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsRowItem(
                    icon = Icons.Outlined.SwapHoriz,
                    title = strings.switchShop,
                    subtitle = "${DateTimeUtil.localizeDigits(userShops.size.toString(), strings.isBengali)} shops",
                    onClick = { showSwitchShopDialog = true },
                    testTag = "settings_switch_shop"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsRowItem(
                    icon = Icons.Outlined.AddBusiness,
                    title = strings.addNewShop,
                    onClick = onAddShop,
                    testTag = "settings_add_shop"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsRowItem(
                    icon = Icons.Outlined.Badge,
                    title = if (strings.isBengali) "কর্মচারী ব্যবস্থাপনা" else "Employees",
                    onClick = onOpenEmployees,
                    testTag = "settings_employees"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsRowItem(
                    icon = Icons.Outlined.Notifications,
                    title = if (strings.isBengali) "নোটিফিকেশন ও অ্যালার্ট" else "Alerts & Reminders",
                    onClick = onOpenAlerts,
                    testTag = "settings_alerts"
                )
            }
        }

        // Super Admin Control Panel & Directory
        if (user.role == UserRole.SUPER_ADMIN) {
            item {
                SectionHeader(title = strings.adminSection)
                Spacer(Modifier.height(6.dp))
                SettingsGroupCard {
                    SettingsRowItem(
                        icon = Icons.Outlined.AdminPanelSettings,
                        title = if (strings.isBengali) "সুপার অ্যাডমিন কন্ট্রোল প্যানেল" else "Super Admin Control Panel",
                        subtitle = if (strings.isBengali)
                            "ব্যবহারকারী অনুমোদন, দোকান নিয়ন্ত্রণ ও অ্যাক্টিভিটি লগ"
                        else
                            "User approvals, shop access control & activity logs",
                        onClick = onOpenSuperAdmin,
                        testTag = "settings_super_admin_panel"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettingsRowItem(
                        icon = Icons.Outlined.Store,
                        title = strings.superAdminDirectory,
                        subtitle = "${DateTimeUtil.localizeDigits(allShopsForAdmin.size.toString(), strings.isBengali)} registered",
                        onClick = { showAdminDirDialog = true },
                        testTag = "settings_super_admin_directory"
                    )
                }
            }
        }

        // Security Section
        item {
            SectionHeader(title = strings.securitySection)
            Spacer(Modifier.height(6.dp))
            SettingsGroupCard {
                SettingsRowItem(
                    icon = Icons.Outlined.Pin,
                    title = strings.managePin,
                    subtitle = if (!user.pinHash.isNullOrBlank()) strings.pinConfigured else strings.pinNotConfigured,
                    onClick = { showPinDialog = true },
                    testTag = "settings_manage_pin"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Outlined.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.biometricToggle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium))
                        Text(
                            text = if (biometricAvailable) {
                                if (biometricEnabled) strings.pinConfigured else strings.pinNotConfigured
                            } else strings.biometricUnavailable,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = biometricEnabled && biometricAvailable,
                        enabled = biometricAvailable,
                        onCheckedChange = onSetBiometric,
                        modifier = Modifier.testTag("settings_biometric_switch")
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingsRowItem(
                    icon = Icons.Outlined.History,
                    title = strings.viewAuditLogs,
                    subtitle = "${DateTimeUtil.localizeDigits(auditLogs.size.toString(), strings.isBengali)} events",
                    onClick = { showAuditDialog = true },
                    testTag = "settings_audit_logs"
                )
            }
        }

        // Preferences Section
        item {
            SectionHeader(title = strings.preferencesSection)
            Spacer(Modifier.height(6.dp))
            SettingsGroupCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { onSetLanguage(lang) },
                                label = { Text(lang.label) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(strings.themeLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.SYSTEM to strings.themeSystem,
                            ThemeMode.LIGHT to strings.themeLight,
                            ThemeMode.DARK to strings.themeDark
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_chip_${mode.name}")
                            )
                        }
                    }
                }
            }
        }

        // Logout Button
        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { showLogoutDialog = true },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("settings_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.logoutBtn)
            }
        }
    }

    if (showSwitchShopDialog) {
        AlertDialog(
            onDismissRequest = { showSwitchShopDialog = false },
            title = { Text(strings.switchShop) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    userShops.forEach { s ->
                        val isActive = s.shopId == activeShop.shopId
                        Surface(
                            onClick = {
                                onSwitchShop(s.shopId)
                                showSwitchShopDialog = false
                            },
                            shape = MaterialTheme.shapes.small,
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column {
                                    Text(s.shopName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text(s.shopCode, style = MaterialTheme.typography.labelSmall)
                                }
                                if (isActive) Icon(Icons.Outlined.Check, contentDescription = strings.activeBadge, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSwitchShopDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showAdminDirDialog) {
        AlertDialog(
            onDismissRequest = { showAdminDirDialog = false },
            title = { Text(strings.superAdminDirectory) },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(allShopsForAdmin, key = { it.shopId }) { s ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(Icons.Outlined.Store, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(s.shopName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text("${s.shopCode} • ${s.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAdminDirDialog = false }) { Text(strings.confirm) }
            }
        )
    }

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(strings.setPinTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) { pinInput = it; pinError = null } },
                        label = { Text(strings.enterPin) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("set_pin_input")
                    )
                    if (pinError != null) {
                        Text(pinError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetPin(pinInput) { ok, _ ->
                            if (ok) showPinDialog = false else pinError = strings.errorPinFormat
                        }
                    },
                    modifier = Modifier.testTag("save_pin_button")
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showAuditDialog) {
        AlertDialog(
            onDismissRequest = { showAuditDialog = false },
            title = { Text(strings.viewAuditLogs) },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.height(280.dp)
                ) {
                    items(auditLogs, key = { it.id }) { log ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(log.action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    DateTimeUtil.formatDateTime(log.createdAt, strings.isBengali),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAuditDialog = false }) { Text(strings.confirm) }
            }
        )
    }

    if (showEmailDialog) {
        var emailInput by remember(user.email) { mutableStateOf(user.email.orEmpty()) }
        var emailError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showEmailDialog = false },
            title = { Text(if (strings.isBengali) "অ্যাকাউন্ট ইমেইল আপডেট" else "Update Account Email") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (strings.isBengali)
                            "এই ইমেইলটি পাসওয়ার্ড রিসেট OTP, দোকানের প্রোফাইল ও ব্যাকআপে সংযুক্ত থাকবে।"
                        else
                            "This email is linked to password reset OTP, shop profile, and backups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it; emailError = null },
                        label = { Text(if (strings.isBengali) "ইমেইল ঠিকানা" else "Email address") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("update_email_input")
                    )
                    if (emailError != null) {
                        Text(emailError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = emailInput.trim()
                        if (trimmed.isBlank() || !trimmed.contains("@") || !trimmed.contains(".")) {
                            emailError = if (strings.isBengali) "সঠিক ইমেইল ঠিকানা লিখুন।" else "Please enter a valid email address."
                        } else {
                            onUpdateEmail(trimmed) { res ->
                                res.onSuccess { showEmailDialog = false }
                                    .onFailure { err -> emailError = err.localizedMessage ?: "Error" }
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_email_button")
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmailDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showLogoutDialog) {
        ConfirmActionDialog(
            title = strings.logoutConfirmTitle,
            message = strings.logoutConfirmMsg,
            confirmText = strings.logoutBtn,
            cancelText = strings.cancel,
            isDestructive = true,
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
        content = content
    )
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium))
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
