package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserEntity
import com.example.ui.navigation.Screen
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayNavyDark

@Composable
fun PlayLoopNavigationRail(
    currentScreen: Screen,
    isOwner: Boolean,
    currentUser: UserEntity?,
    onNavigate: (Screen) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = if (isOwner) {
        listOf(
            NavItem(Screen.OwnerDashboard, "Dashboard", Icons.Filled.Storefront, "rail_nav_owner"),
            NavItem(Screen.ExploreGrounds, "Grounds", Icons.Filled.SportsCricket, "rail_nav_grounds"),
            NavItem(Screen.FindGames, "Games", Icons.Filled.Groups, "rail_nav_games"),
            NavItem(Screen.Notifications, "Alerts", Icons.Filled.ConfirmationNumber, "rail_nav_alerts"),
            NavItem(Screen.PlayerProfile, "Profile", Icons.Filled.Person, "rail_nav_profile")
        )
    } else {
        listOf(
            NavItem(Screen.Home, "Home", Icons.Filled.Home, "rail_nav_home"),
            NavItem(Screen.ExploreGrounds, "Grounds", Icons.Filled.SportsCricket, "rail_nav_grounds"),
            NavItem(Screen.FindGames, "Games", Icons.Filled.Groups, "rail_nav_games"),
            NavItem(Screen.NearbyRadar, "Radar", Icons.Filled.Radar, "rail_nav_radar"),
            NavItem(Screen.MyBookings, "Bookings", Icons.Filled.ConfirmationNumber, "rail_nav_bookings"),
            NavItem(Screen.GameChat, "Chat", Icons.AutoMirrored.Filled.Chat, "rail_nav_chat"),
            NavItem(Screen.PlayerProfile, "Profile", Icons.Filled.Person, "rail_nav_profile")
        )
    }

    NavigationRail(
        containerColor = PlayNavyDark,
        contentColor = Color.White,
        header = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
            ) {
                Surface(
                    color = PlayGreen,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.SportsScore,
                            contentDescription = "PlayLoop Logo",
                            tint = PlayNavyDark,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "PlayLoop",
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    color = Color.White
                )
            }
        },
        modifier = modifier.fillMaxHeight().testTag("navigation_rail")
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items.forEach { item ->
                    val isSelected = currentScreen == item.screen
                    NavigationRailItem(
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
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) PlayGreen else Color(0xFF94A3B8)
                            )
                        },
                        colors = NavigationRailItemDefaults.colors(
                            indicatorColor = PlayGreen
                        ),
                        modifier = Modifier.testTag(item.testTag)
                    )
                }
            }

            // Bottom Profile Avatar & Quick Logout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                if (currentUser != null) {
                    Surface(
                        shape = CircleShape,
                        color = PlayGreen.copy(alpha = 0.2f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = currentUser.displayName.firstOrNull()?.uppercase() ?: "P",
                                fontWeight = FontWeight.Bold,
                                color = PlayGreen,
                                fontSize = 14.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (currentUser.username.isNotBlank()) "@${currentUser.username.take(6)}" else currentUser.displayName.substringBefore(" ").take(6),
                        fontSize = 9.sp,
                        color = Color(0xFF94A3B8),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                IconButton(
                    onClick = onLogout,
                    modifier = Modifier.size(32.dp).testTag("rail_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Log Out",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
