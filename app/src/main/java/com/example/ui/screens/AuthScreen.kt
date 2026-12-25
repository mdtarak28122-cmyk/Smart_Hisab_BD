package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.Strings
import com.example.core.util.DateTimeUtil
import com.example.data.local.UserRole
import com.example.data.repository.AuthErrorReason
import com.example.data.repository.AuthResult
import com.example.ui.components.DrawableArtBanner
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.StatusPill
import kotlinx.coroutines.delay

private enum class AuthMode { LOGIN, REGISTER, RESET }

@Composable
fun AuthScreen(
    strings: Strings,
    hasAnyUser: Boolean,
    isBusy: Boolean,
    onToggleLanguage: () -> Unit,
    onLogin: (String, String, Boolean, (AuthResult) -> Unit) -> Unit,
    onRegister: (String, String, String, String, String, String, Boolean, (AuthResult) -> Unit) -> Unit,
    onResetPassword: (String, String, String, String, (AuthResult) -> Unit) -> Unit
) {
    var mode by rememberSaveable { mutableStateOf(if (hasAnyUser) AuthMode.LOGIN else AuthMode.REGISTER) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var recoveryCode by rememberSaveable { mutableStateOf("") }
    var selectedRole by rememberSaveable { mutableStateOf(UserRole.SHOP_ADMIN) }
    var rememberLogin by rememberSaveable { mutableStateOf(true) }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    var errorText by remember { mutableStateOf<String?>(null) }
    var successText by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0L) {
            delay(1000L)
            lockoutSeconds = (lockoutSeconds - 1L).coerceAtLeast(0L)
        }
    }

    fun mapAuthError(res: AuthResult): String? = when (res) {
        is AuthResult.LockedOut -> {
            lockoutSeconds = res.remainingSeconds
            "${strings.lockoutPrefix} ${DateTimeUtil.localizeDigits(res.remainingSeconds.toString(), strings.isBengali)} ${strings.secondsUnit}"
        }
        is AuthResult.Error -> when (res.reason) {
            AuthErrorReason.EMPTY_FIELDS -> strings.errorEmptyFields
            AuthErrorReason.INVALID_CREDENTIALS -> strings.errorInvalidCredentials
            AuthErrorReason.DUPLICATE_USERNAME -> strings.errorDuplicateUsername
            AuthErrorReason.SHORT_PASSWORD -> strings.errorShortPassword
            AuthErrorReason.PASSWORD_MISMATCH -> strings.errorPasswordMismatch
            AuthErrorReason.INVALID_RECOVERY_CODE ->
                if (strings.isBengali) "রিকভারি কোড বা ইউজারনেম সঠিক নয়।" else "Invalid username or recovery code."
            AuthErrorReason.INVALID_PIN_FORMAT -> strings.errorPinFormat
        }
        is AuthResult.Success -> null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 500.dp).fillMaxWidth()) {
                // Header Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LanguageToggleChip(
                        isBengali = strings.isBengali,
                        onToggle = onToggleLanguage
                    )
                }

                Spacer(Modifier.height(14.dp))

                DrawableArtBanner(
                    resId = R.drawable.img_login_hero,
                    contentDescription = strings.tagline,
                    height = 152.dp
                )

                Spacer(Modifier.height(12.dp))

                StatusPill(
                    text = strings.localModeBadge,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    icon = Icons.Outlined.CloudOff
                )

                Spacer(Modifier.height(12.dp))

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = when (mode) {
                                AuthMode.LOGIN -> strings.loginTitle
                                AuthMode.REGISTER -> strings.registerTitle
                                AuthMode.RESET -> strings.resetPasswordTitle
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.localModeNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(16.dp))

                        AnimatedVisibility(visible = mode == AuthMode.REGISTER) {
                            Column {
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it; errorText = null },
                                    label = { Text(strings.fullName) },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth().testTag("auth_full_name_input")
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                        }

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it; errorText = null },
                            label = { Text(strings.usernameOrEmail) },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().testTag("auth_username_input")
                        )

                        AnimatedVisibility(visible = mode == AuthMode.REGISTER) {
                            Column {
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it; errorText = null },
                                    label = { Text(strings.emailOptional) },
                                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = strings.roleLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = selectedRole == UserRole.SHOP_ADMIN,
                                        onClick = { selectedRole = UserRole.SHOP_ADMIN },
                                        label = { Text(strings.roleShopAdmin) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Store, contentDescription = null, modifier = Modifier.size(18.dp))
                                        },
                                        modifier = Modifier.testTag("role_shop_admin_chip")
                                    )
                                    FilterChip(
                                        selected = selectedRole == UserRole.SUPER_ADMIN,
                                        onClick = { selectedRole = UserRole.SUPER_ADMIN },
                                        label = { Text(strings.roleSuperAdmin) },
                                        leadingIcon = {
                                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                        },
                                        modifier = Modifier.testTag("role_super_admin_chip")
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = mode == AuthMode.RESET) {
                            Column {
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = recoveryCode,
                                    onValueChange = { recoveryCode = it.uppercase(); errorText = null },
                                    label = { Text(strings.recoveryCode) },
                                    leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth().testTag("auth_recovery_code_input")
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; errorText = null },
                            label = { Text(if (mode == AuthMode.RESET) strings.newPassword else strings.password) },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                        )

                        AnimatedVisibility(visible = mode == AuthMode.REGISTER || mode == AuthMode.RESET) {
                            Column {
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = confirmPassword,
                                    onValueChange = { confirmPassword = it; errorText = null },
                                    label = { Text(strings.confirmPassword) },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth().testTag("auth_confirm_password_input")
                                )
                            }
                        }

                        if (mode != AuthMode.RESET) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = rememberLogin,
                                        onCheckedChange = { rememberLogin = it },
                                        modifier = Modifier.testTag("remember_login_checkbox")
                                    )
                                    Text(strings.rememberLogin, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (mode == AuthMode.LOGIN) {
                                    TextButton(
                                        onClick = { mode = AuthMode.RESET; errorText = null; successText = null },
                                        modifier = Modifier.testTag("forgot_password_button")
                                    ) {
                                        Text(strings.forgotPassword, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }

                        if (errorText != null) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorText!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (successText != null) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = successText!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Button(
                            enabled = !isBusy && lockoutSeconds == 0L,
                            onClick = {
                                errorText = null
                                successText = null
                                when (mode) {
                                    AuthMode.LOGIN -> onLogin(username, password, rememberLogin) { res ->
                                        errorText = mapAuthError(res)
                                    }
                                    AuthMode.REGISTER -> onRegister(
                                        fullName, username, email, password, confirmPassword, selectedRole, rememberLogin
                                    ) { res ->
                                        errorText = mapAuthError(res)
                                    }
                                    AuthMode.RESET -> onResetPassword(
                                        username, recoveryCode, password, confirmPassword
                                    ) { res ->
                                        if (res is AuthResult.Success) {
                                            successText = if (strings.isBengali)
                                                "পাসওয়ার্ড আপডেট হয়েছে। এখন লগইন করুন।"
                                            else "Password updated. You can now sign in."
                                            password = ""
                                            confirmPassword = ""
                                            recoveryCode = ""
                                            mode = AuthMode.LOGIN
                                        } else {
                                            errorText = mapAuthError(res)
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("auth_submit_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = when {
                                        lockoutSeconds > 0L -> "${DateTimeUtil.localizeDigits(lockoutSeconds.toString(), strings.isBengali)} ${strings.secondsUnit}"
                                        mode == AuthMode.LOGIN -> strings.loginBtn
                                        mode == AuthMode.REGISTER -> strings.registerBtn
                                        else -> strings.resetPasswordBtn
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                onClick = {
                                    errorText = null
                                    successText = null
                                    mode = if (mode == AuthMode.LOGIN) AuthMode.REGISTER else AuthMode.LOGIN
                                },
                                modifier = Modifier.testTag("auth_switch_mode_button")
                            ) {
                                Text(if (mode == AuthMode.LOGIN) strings.switchToRegister else strings.switchToLogin)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
