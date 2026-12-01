package com.example.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.example.data.model.PlayerRatingEntity
import com.example.ui.theme.PlayCyan
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark
import com.example.ui.theme.PlayNavyLight
import com.example.ui.viewmodel.PlayLoopViewModel

@Composable
fun PlayerProfileScreen(
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val ratings by viewModel.userRatings.collectAsState()

    if (currentUser == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No profile loaded")
        }
        return
    }

    val user = currentUser!!

    // Documented Transparent Scoring Formula:
    // Reliability Score = (Attendance % * 40%) + (Teammate Rating / 5.0 * 40%) + (min(20, Games Played) * 1.0)
    val score = user.reliabilityScore
    val rankTier = when {
        score >= 95 -> "Elite Master"
        score >= 90 -> "Veteran MVP"
        score >= 80 -> "Reliable Pro"
        else -> "Rising Contender"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("player_profile_screen")
    ) {
        // Profile Header
        Card(
            colors = CardDefaults.cardColors(containerColor = PlayNavy),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(PlayGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.displayName.firstOrNull()?.uppercase() ?: "P",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        color = PlayNavyDark
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = user.displayName,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = Color.White
                )

                if (user.username.isNotBlank()) {
                    Text(
                        text = "@${user.username}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = PlayGreen
                    )
                }

                Text(
                    text = "${user.email} • ${user.locationArea}",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = PlayGreen.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = user.skillLevel,
                            color = PlayGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(color = Color(0xFF1E293B), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = rankTier,
                            color = Color(0xFFF59E0B),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                var showEditProfileDialog by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { showEditProfileDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("edit_profile_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = PlayGreen, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Profile & Sports", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                if (showEditProfileDialog) {
                    var editName by remember { mutableStateOf(user.displayName) }
                    var editArea by remember { mutableStateOf(user.locationArea) }
                    var editSports by remember { mutableStateOf(user.preferredSports) }
                    var editSkill by remember { mutableStateOf(user.skillLevel) }
                    AlertDialog(
                        onDismissRequest = { showEditProfileDialog = false },
                        title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                androidx.compose.material3.OutlinedTextField(
                                    value = editName,
                                    onValueChange = { editName = it },
                                    label = { Text("Display Name") },
                                    singleLine = true
                                )
                                androidx.compose.material3.OutlinedTextField(
                                    value = editArea,
                                    onValueChange = { editArea = it },
                                    label = { Text("Area / Locality") },
                                    singleLine = true
                                )
                                androidx.compose.material3.OutlinedTextField(
                                    value = editSports,
                                    onValueChange = { editSports = it },
                                    label = { Text("Preferred Sports (comma separated)") },
                                    singleLine = true
                                )
                                androidx.compose.material3.OutlinedTextField(
                                    value = editSkill,
                                    onValueChange = { editSkill = it },
                                    label = { Text("Skill Level (Beginner / Intermediate / Advanced)") },
                                    singleLine = true
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    viewModel.updateUserProfile(editName, editArea, editSports, editSkill)
                                    showEditProfileDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PlayGreen)
                            ) {
                                Text("Save", color = PlayNavyDark, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showEditProfileDialog = false }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Radar Discovery & Location Permission Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(2.dp),
            modifier = Modifier.fillMaxWidth().testTag("profile_radar_location_card")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = if (user.locationSharingEnabled) PlayGreen.copy(alpha = 0.2f) else Color(0xFF334155),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Radar,
                                    contentDescription = null,
                                    tint = if (user.locationSharingEnabled) PlayGreenDark else Color(0xFF94A3B8),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Show Profile on Radar",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (user.locationSharingEnabled) "Visible to nearby athletes & grounds" else "Hidden from all radar maps",
                                fontSize = 11.sp,
                                color = if (user.locationSharingEnabled) PlayGreenDark else Color(0xFF94A3B8)
                            )
                        }
                    }

                    Switch(
                        checked = user.locationSharingEnabled,
                        onCheckedChange = { viewModel.toggleLocationSharing(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = PlayGreenDark
                        ),
                        modifier = Modifier.testTag("profile_location_sharing_switch")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "If enabled, your profile picture and handle appear on the radar around nearby sports grounds so athletes can invite you to games. If disabled, your profile will never appear on the radar.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Transparent Scoring Formula Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = PlayGreenDark)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Transparent Reliability & Ranking",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "$score / 100",
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = PlayGreenDark
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Formula: (Attendance % × 40%) + (Teammates Rating × 40%) + (Games Played Exp × 20%)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PlayNavy
                )
                Text(
                    text = "Protects against no-shows and ensures fair, verified community matchmaking.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Stats Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Attendance", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${user.attendancePercentage}%", fontWeight = FontWeight.Black, fontSize = 16.sp, color = PlayGreenDark)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Teammate Rating", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(14.dp))
                            Text("${user.ratingAverage}", fontWeight = FontWeight.Black, fontSize = 16.sp)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Games Played", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${user.gamesPlayed}", fontWeight = FontWeight.Black, fontSize = 16.sp, color = PlayNavy)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Reviews", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${user.ratingsCount}", fontWeight = FontWeight.Black, fontSize = 16.sp, color = PlayNavy)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Teammate Reviews
        Text(
            text = "Teammate Reviews (${ratings.size})",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (ratings.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Complete your first game to receive verified ratings from teammates.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ratings.forEach { r ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "From Teammate",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row {
                                    repeat(r.skillStars) {
                                        Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "\"${r.feedback}\"",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Logout
        OutlinedButton(
            onClick = { viewModel.logout() },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("profile_logout_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Log Out", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Reset / Clear all data option
        var showPurgeDialog by remember { mutableStateOf(false) }
        TextButton(
            onClick = { showPurgeDialog = true },
            modifier = Modifier.fillMaxWidth().testTag("purge_all_data_button")
        ) {
            Text("Clear All App Data (Reset Grounds, Games & Users)", color = Color(0xFFF87171), fontSize = 12.sp)
        }

        if (showPurgeDialog) {
            AlertDialog(
                onDismissRequest = { showPurgeDialog = false },
                title = { Text("Delete All Data?", fontWeight = FontWeight.Bold) },
                text = { Text("This will permanently delete all registered turfs, grounds, games, bookings, and demo accounts from the app database.") },
                confirmButton = {
                    TextButton(onClick = {
                        showPurgeDialog = false
                        viewModel.clearAllData()
                    }) {
                        Text("Delete Everything", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPurgeDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
