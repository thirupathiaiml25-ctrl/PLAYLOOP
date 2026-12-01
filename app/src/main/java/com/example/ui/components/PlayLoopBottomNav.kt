package com.example.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.ui.navigation.Screen
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark

data class NavItem(
    val screen: Screen,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun PlayLoopBottomNav(
    currentScreen: Screen,
    isOwner: Boolean,
    onNavigate: (Screen) -> Unit
) {
    val items = if (isOwner) {
        listOf(
            NavItem(Screen.OwnerDashboard, "Dashboard", Icons.Filled.Storefront, "nav_owner"),
            NavItem(Screen.ExploreGrounds, "Grounds", Icons.Filled.SportsCricket, "nav_grounds"),
            NavItem(Screen.FindGames, "Games", Icons.Filled.Groups, "nav_games"),
            NavItem(Screen.Notifications, "Alerts", Icons.Filled.ConfirmationNumber, "nav_alerts"),
            NavItem(Screen.PlayerProfile, "Profile", Icons.Filled.Person, "nav_profile")
        )
    } else {
        listOf(
            NavItem(Screen.Home, "Home", Icons.Filled.Home, "nav_home"),
            NavItem(Screen.ExploreGrounds, "Grounds", Icons.Filled.SportsCricket, "nav_grounds"),
            NavItem(Screen.FindGames, "Games", Icons.Filled.Groups, "nav_games"),
            NavItem(Screen.NearbyRadar, "Radar", Icons.Filled.Radar, "nav_radar"),
            NavItem(Screen.MyBookings, "Bookings", Icons.Filled.ConfirmationNumber, "nav_bookings"),
            NavItem(Screen.PlayerProfile, "Profile", Icons.Filled.Person, "nav_profile")
        )
    }

    NavigationBar(
        containerColor = PlayNavyDark,
        contentColor = Color.White,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("bottom_nav_bar")
    ) {
        items.forEach { item ->
            val isSelected = currentScreen == item.screen

            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigate(item.screen) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (isSelected) PlayNavyDark else Color(0xFF94A3B8)
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) PlayGreen else Color(0xFF94A3B8)
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = PlayGreen
                ),
                modifier = Modifier.testTag(item.testTag)
            )
        }
    }
}
