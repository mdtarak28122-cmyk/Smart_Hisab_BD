package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountStatus
import com.example.data.local.ShopAccessStatus
import com.example.data.local.UserEntity
import com.example.ui.components.StatusPill

@Composable
fun AccessRestrictedScreen(
    user: UserEntity,
    status: String,
    isShopBlocked: Boolean,
    isBengali: Boolean,
    onLogout: () -> Unit
) {
    val (icon, title, message, containerColor, contentColor) = when {
        status == AccountStatus.PENDING || status == ShopAccessStatus.PENDING -> RestrictionVisual(
            icon = Icons.Outlined.HourglassTop,
            title = if (isShopBlocked) {
                if (isBengali) "দোকানটি অনুমোদনের অপেক্ষায়" else "Shop Pending Approval"
            } else {
                if (isBengali) "অনুমোদনের অপেক্ষায়" else "Awaiting Approval"
            },
            message = if (isBengali) {
                "এই APK ইনস্টল করলেই অ্যাডমিন অ্যাক্সেস পাওয়া যায় না। আপনার অ্যাকাউন্ট বা দোকানটি সুপার অ্যাডমিনের অনুমোদনের অপেক্ষায় রয়েছে। অনুমোদনের পর পুনরায় লগইন করুন।"
            } else {
                "Installing this APK does not grant automatic Admin access. Your account or shop is waiting for Super Admin approval. Please sign in again after approval."
            },
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
        status == AccountStatus.SUSPENDED || status == ShopAccessStatus.SUSPENDED -> RestrictionVisual(
            icon = Icons.Outlined.PauseCircleOutline,
            title = if (isShopBlocked) {
                if (isBengali) "দোকানের অ্যাক্সেস স্থগিত" else "Shop Access Suspended"
            } else {
                if (isBengali) "অ্যাকাউন্ট সাময়িকভাবে স্থগিত" else "Account Suspended"
            },
            message = if (isBengali) {
                "সুপার অ্যাডমিন সাময়িকভাবে আপনার সফটওয়্যার ব্যবহারের অনুমতি স্থগিত করেছেন। বিস্তারিত জানতে সুপার অ্যাডমিনের সাথে যোগাযোগ করুন।"
            } else {
                "Super Admin has temporarily suspended access to this account or shop. Please contact the Super Admin for reactivation."
            },
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        )
        else -> RestrictionVisual(
            icon = Icons.Outlined.Block,
            title = if (isShopBlocked) {
                if (isBengali) "দোকানটি ব্লক করা হয়েছে" else "Shop Blocked"
            } else {
                if (isBengali) "অনুমতি বাতিল করা হয়েছে" else "Access Revoked"
            },
            message = if (isBengali) {
                "আপনার সফটওয়্যার ব্যবহারের অনুমতি বাতিল বা ব্লক করা হয়েছে। অনুগ্রহ করে সুপার অ্যাডমিনের সাথে যোগাযোগ করুন।"
            } else {
                "Access for this account or shop has been revoked or blocked by the Super Admin."
            },
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.error
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        containerColor.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = containerColor,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = contentColor,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                StatusPill(
                    text = status,
                    containerColor = containerColor,
                    contentColor = contentColor
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${user.fullName} (@${user.username})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isBengali) {
                                "নোট: বর্তমানে অ্যাপটি অফলাইন লোকাল ডেটাবেজে চলছে। একাধিক ডিভাইসে অনলাইন অনুমোদন ও তাৎক্ষণিক ব্লক কার্যকর করতে Firebase চালু করা প্রয়োজন।"
                            } else {
                                "Note: Currently running in local offline mode. Cross-device remote approval and server-enforced blocking require enabling Firebase."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onLogout,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("restricted_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBengali) "লগআউট করুন" else "Sign Out")
                }
            }
        }
    }
}

private data class RestrictionVisual(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val message: String,
    val containerColor: androidx.compose.ui.graphics.Color,
    val contentColor: androidx.compose.ui.graphics.Color
)
