package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.UserEntity
import com.example.ui.navigation.Screen
import com.example.ui.theme.PlayCyan
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark

@Composable
fun PlayLoopTopBar(
    currentScreen: Screen,
    currentUser: UserEntity?,
    unreadCount: Int,
    onNavigateBack: () -> Unit,
    onOpenNotifications: () -> Unit,
    onLogout: () -> Unit,
    isChatHub: Boolean = false
) {
    var showUserMenu by remember { mutableStateOf(false) }

    Surface(
        color = PlayNavyDark,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isRootScreen = currentScreen in listOf(
                Screen.Home,
                Screen.ExploreGrounds,
                Screen.FindGames,
                Screen.NearbyRadar,
                Screen.MyBookings,
                Screen.PlayerProfile,
                Screen.OwnerDashboard
            ) || (currentScreen == Screen.GameChat && isChatHub)

            if (!isRootScreen) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("topbar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            } else {
                // Logo Icon & Brand Title
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PlayGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "PL",
                        color = PlayNavyDark,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (currentScreen) {
                        Screen.Home -> "PlayLoop"
                        Screen.ExploreGrounds -> "Explore Grounds"
                        Screen.FacilityDetail -> "Ground Details"
                        Screen.FindGames -> "Find Games"
                        Screen.GameDetail -> "Game Roster"
                        Screen.CreateGame -> "Create Game"
                        Screen.NearbyRadar -> "Teammate Radar"
                        Screen.MyBookings -> "My Bookings"
                        Screen.Notifications -> "Notification Center"
                        Screen.PlayerProfile -> "Player Profile"
                        Screen.OwnerDashboard -> "Turf Owner Portal"
                        Screen.AddEditFacility -> "Manage Ground"
                        Screen.GameChat -> if (isChatHub) "Squad Chats" else "Team Match Chat"
                        Screen.Auth -> "Login to PlayLoop"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                if (currentUser != null && isRootScreen) {
                    Text(
                        text = "${currentUser.displayName} • ${if (currentUser.role == "OWNER") "Turf Owner" else "Player"}",
                        color = if (currentUser.role == "OWNER") PlayCyan else PlayGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Notification Bell with Badge
            BadgedBox(
                badge = {
                    if (unreadCount > 0) {
                        Badge(
                            containerColor = Color(0xFFEF4444),
                            contentColor = Color.White
                        ) {
                            Text(text = if (unreadCount > 9) "9+" else unreadCount.toString())
                        }
                    }
                },
                modifier = Modifier.testTag("notification_bell_button")
            ) {
                IconButton(onClick = onOpenNotifications) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Notifications",
                        tint = if (unreadCount > 0) PlayGreen else Color.White
                    )
                }
            }

            // Profile Button
            IconButton(
                onClick = { showUserMenu = true },
                modifier = Modifier.testTag("user_menu_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (currentUser?.role == "OWNER") PlayCyan else PlayGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentUser?.displayName?.firstOrNull()?.uppercase() ?: "P",
                        color = PlayNavyDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }

    // Account Profile Dialog (No fake demo switches)
    if (showUserMenu) {
        Dialog(
            onDismissRequest = { showUserMenu = false },
            properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PlayNavy),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (currentUser?.role == "OWNER") PlayCyan else PlayGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentUser?.displayName?.firstOrNull()?.uppercase() ?: "P",
                            color = PlayNavyDark,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = currentUser?.displayName ?: "User",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )

                    Text(
                        text = currentUser?.email ?: "",
                        fontSize = 13.sp,
                        color = Color(0xFF94A3B8)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        color = if (currentUser?.role == "OWNER") PlayCyan.copy(alpha = 0.2f) else PlayGreen.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (currentUser?.role == "OWNER") "FACILITY OWNER ACCOUNT" else "REGISTERED PLAYER ACCOUNT",
                            color = if (currentUser?.role == "OWNER") PlayCyan else PlayGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedButton(
                        onClick = {
                            showUserMenu = false
                            onLogout()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("logout_dialog_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Out", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(onClick = { showUserMenu = false }) {
                        Text("Close", color = Color(0xFF94A3B8))
                    }
                }
            }
        }
    }
}
