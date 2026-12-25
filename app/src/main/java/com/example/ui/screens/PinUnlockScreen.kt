package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.Strings
import com.example.core.security.BiometricHelper
import com.example.core.util.DateTimeUtil
import com.example.data.local.UserEntity
import com.example.data.repository.AuthResult
import kotlinx.coroutines.delay

@Composable
fun PinUnlockScreen(
    user: UserEntity,
    strings: Strings,
    biometricEnabled: Boolean,
    onUnlockWithPin: (String, (AuthResult) -> Unit) -> Unit,
    onBiometricSuccess: () -> Unit,
    onLogoutToPassword: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember { mutableLongStateOf(0L) }
    val canBiometric = remember { BiometricHelper.canUseBiometric(context) && biometricEnabled }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0L) {
            delay(1000L)
            lockoutSeconds = (lockoutSeconds - 1L).coerceAtLeast(0L)
        }
    }

    LaunchedEffect(canBiometric) {
        if (canBiometric) {
            BiometricHelper.authenticate(
                context = context,
                title = strings.appName,
                subtitle = strings.biometricLogin,
                negativeButtonText = strings.usePinInstead,
                onSuccess = onBiometricSuccess,
                onError = { errorText = it }
            )
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = strings.pinUnlockTitle,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = user.fullName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(22.dp))

            // PIN dots
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(6) { idx ->
                    val filled = idx < pin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }

            if (errorText != null) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(24.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("BIO", "0", "DEL")
            )
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    row.forEach { key ->
                        Surface(
                            onClick = {
                                errorText = null
                                when (key) {
                                    "DEL" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                    "BIO" -> if (canBiometric) {
                                        BiometricHelper.authenticate(
                                            context = context,
                                            title = strings.appName,
                                            subtitle = strings.biometricLogin,
                                            negativeButtonText = strings.usePinInstead,
                                            onSuccess = onBiometricSuccess,
                                            onError = { errorText = it }
                                        )
                                    }
                                    else -> if (pin.length < 6) pin += key
                                }
                            },
                            enabled = (key != "BIO" || canBiometric) && lockoutSeconds == 0L,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("pin_key_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when (key) {
                                    "DEL" -> Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace")
                                    "BIO" -> Icon(
                                        Icons.Default.Fingerprint,
                                        contentDescription = strings.biometricLogin,
                                        tint = if (canBiometric) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    else -> Text(
                                        text = DateTimeUtil.localizeDigits(key, strings.isBengali),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Button(
                enabled = pin.length in 4..6 && lockoutSeconds == 0L,
                onClick = {
                    onUnlockWithPin(pin) { res ->
                        when (res) {
                            is AuthResult.LockedOut -> {
                                lockoutSeconds = res.remainingSeconds
                                errorText = "${strings.lockoutPrefix} ${DateTimeUtil.localizeDigits(res.remainingSeconds.toString(), strings.isBengali)} ${strings.secondsUnit}"
                            }
                            else -> {
                                errorText = if (strings.isBengali) "ভুল PIN নম্বর।" else "Incorrect PIN."
                                pin = ""
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pin_unlock_submit")
            ) {
                Text(strings.unlockBtn)
            }

            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onLogoutToPassword, modifier = Modifier.testTag("pin_use_password_button")) {
                Text(strings.usePasswordInstead)
            }
        }
    }
}
