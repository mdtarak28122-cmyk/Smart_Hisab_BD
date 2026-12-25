package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.Strings

enum class MainTab(val route: String) {
    HOME("home"),
    CUSTOMERS("customers"),
    DATABASE("database"),
    MORE("more")
}

private data class NavItemSpec(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
fun SmartHisabBottomBar(
    currentTab: MainTab,
    strings: Strings,
    onSelectTab: (MainTab) -> Unit,
    onCenterAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val leftItems = listOf(
        NavItemSpec(MainTab.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        NavItemSpec(MainTab.CUSTOMERS, strings.navCustomers, Icons.Filled.People, Icons.Outlined.People, "nav_customers")
    )
    val rightItems = listOf(
        NavItemSpec(MainTab.DATABASE, strings.navDatabase, Icons.Filled.Storage, Icons.Outlined.Storage, "nav_database"),
        NavItemSpec(MainTab.MORE, strings.navMore, Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz, "nav_more")
    )

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(68.dp)
                    .padding(horizontal = 4.dp)
            ) {
                leftItems.forEach { item ->
                    BottomNavSlot(
                        item = item,
                        selected = currentTab == item.tab,
                        onClick = { onSelectTab(item.tab) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Spacer for prominent center FAB
                Spacer(Modifier.weight(1f))

                rightItems.forEach { item ->
                    BottomNavSlot(
                        item = item,
                        selected = currentTab == item.tab,
                        onClick = { onSelectTab(item.tab) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Prominent Center Action Button (Quick Add Customer / Shop Action)
        FloatingActionButton(
            onClick = onCenterAddClick,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-18).dp)
                .size(58.dp)
                .testTag("nav_center_add_button")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = strings.navAdd,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun BottomNavSlot(
    item: NavItemSpec,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .padding(horizontal = 3.dp, vertical = 6.dp)
            .height(52.dp)
            .testTag(item.tag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SmartHisabNavigationRail(
    currentTab: MainTab,
    strings: Strings,
    onSelectTab: (MainTab) -> Unit,
    onCenterAddClick: () -> Unit
) {
    NavigationRail(
        header = {
            FloatingActionButton(
                onClick = onCenterAddClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .testTag("rail_add_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.navAdd)
            }
        }
    ) {
        val items = listOf(
            NavItemSpec(MainTab.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "rail_home"),
            NavItemSpec(MainTab.CUSTOMERS, strings.navCustomers, Icons.Filled.People, Icons.Outlined.People, "rail_customers"),
            NavItemSpec(MainTab.DATABASE, strings.navDatabase, Icons.Filled.Storage, Icons.Outlined.Storage, "rail_database"),
            NavItemSpec(MainTab.MORE, strings.navMore, Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz, "rail_more")
        )
        items.forEach { item ->
            NavigationRailItem(
                selected = currentTab == item.tab,
                onClick = { onSelectTab(item.tab) },
                icon = {
                    Icon(
                        imageVector = if (currentTab == item.tab) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label
                    )
                },
                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(item.tag)
            )
        }
    }
}
