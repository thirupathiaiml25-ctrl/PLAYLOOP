package com.example.ui.screens.radar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.FacilityEntity
import com.example.data.model.UserEntity
import com.example.ui.theme.CampusBackground
import com.example.ui.theme.CampusBorder
import com.example.ui.theme.CampusInk
import com.example.ui.theme.CampusPrimary
import com.example.ui.theme.CampusPrimaryDark
import com.example.ui.theme.CampusPrimaryLight
import com.example.ui.theme.CampusPrimaryTint
import com.example.ui.theme.CampusSurfaceLavender
import com.example.ui.theme.CampusTextMuted
import com.example.ui.theme.PlayCyan
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark
import com.example.ui.viewmodel.NearbyPlayerItem
import com.example.ui.viewmodel.PlayLoopViewModel
import com.example.ui.viewmodel.RadarGroundItem

/**
 * CampusX-resembled Radar & Discover Screen for PlayLoop.
 * Features:
 * - CampusX Mode Switcher: "Places" (Sports Turfs) vs "Friends" (Nearby Athletes)
 * - Search bar with instant sport filtering chips
 * - High-tech radar scanner with concentric range rings & animated rotating sweep beam
 * - Interactive blips with click-to-view
 * - Bottom slide-up card showing distance, live freshness ("LIVE" / "RECENT"), actions (Book Slot / Invite to Game)
 * - Location Sharing Privacy Switch & on-demand Radar Refresh
 */
@Composable
fun NearbyRadarScreen(
    viewModel: PlayLoopViewModel,
    onNavigateToFacility: (String) -> Unit = {},
    onNavigateToCreateGame: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val radarPlayers by viewModel.nearbyRadarPlayers.collectAsState()
    val radarGrounds by viewModel.radarGrounds.collectAsState()
    val openGames by viewModel.openGames.collectAsState()
    val isScanning by viewModel.isRadarScanning.collectAsState()

    // CampusX Mode Switcher: "places" (Turfs) vs "friends" (Teammates)
    var activeMode by remember { mutableStateOf<RadarMode>(RadarMode.PLACES) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSportFilter by remember { mutableStateOf("All") }
    var inviteTargetPlayer by remember { mutableStateOf<UserEntity?>(null) }
    var viewProfilePlayer by remember { mutableStateOf<UserEntity?>(null) }

    // Selected item for bottom card sheet
    var selectedGroundItem by remember { mutableStateOf<RadarGroundItem?>(null) }
    var selectedPlayerItem by remember { mutableStateOf<NearbyPlayerItem?>(null) }

    // Rotating Radar Beam Animation
    val infiniteTransition = rememberInfiniteTransition(label = "RadarSweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SweepAngle"
    )

    // Filter players and grounds by search & sport
    val filteredGrounds = remember(radarGrounds, searchQuery, selectedSportFilter) {
        radarGrounds.filter { item ->
            val matchQuery = searchQuery.isBlank() ||
                item.facility.name.contains(searchQuery, ignoreCase = true) ||
                item.facility.address.contains(searchQuery, ignoreCase = true)
            val matchSport = selectedSportFilter == "All" ||
                item.facility.sports.contains(selectedSportFilter, ignoreCase = true)
            matchQuery && matchSport
        }
    }

    val filteredPlayers = remember(radarPlayers, searchQuery, selectedSportFilter) {
        radarPlayers.filter { item ->
            val matchQuery = searchQuery.isBlank() ||
                item.user.displayName.contains(searchQuery, ignoreCase = true) ||
                item.user.username.contains(searchQuery, ignoreCase = true)
            val matchSport = selectedSportFilter == "All" ||
                item.user.preferredSports.contains(selectedSportFilter, ignoreCase = true)
            matchQuery && matchSport
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CampusBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // 1. Top Header with CampusX-style Mode Switcher & Location Privacy
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Title
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CampusPrimaryTint,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.Radar,
                                contentDescription = null,
                                tint = CampusPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Discover Radar",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = CampusInk
                        )
                        Text(
                            text = if (currentUser?.locationSharingEnabled == true) "Location Sharing ON" else "Location Hidden",
                            fontSize = 11.sp,
                            color = if (currentUser?.locationSharingEnabled == true) PlayGreen else Color(0xFFEF4444)
                        )
                    }
                }

                // Controls: Refresh & Location Toggle
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.triggerRadarScan() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = "Refresh Radar",
                            tint = CampusPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Switch(
                        checked = currentUser?.locationSharingEnabled ?: true,
                        onCheckedChange = { viewModel.toggleLocationSharing(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = CampusPrimary,
                            uncheckedThumbColor = CampusTextMuted,
                            uncheckedTrackColor = CampusBorder
                        ),
                        modifier = Modifier.testTag("location_sharing_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. CampusX Dual-Mode Pill Toggle: "Places" vs "Friends"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CampusSurfaceLavender)
                    .padding(3.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            activeMode = RadarMode.PLACES
                            selectedPlayerItem = null
                        },
                    color = if (activeMode == RadarMode.PLACES) Color.White else Color.Transparent,
                    shadowElevation = if (activeMode == RadarMode.PLACES) 1.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Stadium,
                            contentDescription = null,
                            tint = if (activeMode == RadarMode.PLACES) CampusPrimary else CampusTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Turfs & Grounds (${filteredGrounds.size})",
                            fontSize = 12.sp,
                            fontWeight = if (activeMode == RadarMode.PLACES) FontWeight.Bold else FontWeight.Medium,
                            color = if (activeMode == RadarMode.PLACES) CampusPrimary else CampusTextMuted
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            activeMode = RadarMode.FRIENDS
                            selectedGroundItem = null
                        },
                    color = if (activeMode == RadarMode.FRIENDS) Color.White else Color.Transparent,
                    shadowElevation = if (activeMode == RadarMode.FRIENDS) 1.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = null,
                            tint = if (activeMode == RadarMode.FRIENDS) CampusPrimary else CampusTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Teammates (${filteredPlayers.size})",
                            fontSize = 12.sp,
                            fontWeight = if (activeMode == RadarMode.FRIENDS) FontWeight.Bold else FontWeight.Medium,
                            color = if (activeMode == RadarMode.FRIENDS) CampusPrimary else CampusTextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Search Bar with Instant Query
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = if (activeMode == RadarMode.PLACES) "Search sports turfs or areas..." else "Search players by name...",
                        color = CampusTextMuted,
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = CampusPrimary, modifier = Modifier.size(18.dp))
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = CampusTextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CampusPrimary,
                    unfocusedBorderColor = CampusBorder,
                    focusedTextColor = CampusInk,
                    unfocusedTextColor = CampusInk,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 4. Sport Filter Chips (CampusX style)
            val sportsList = listOf("All", "Football", "Cricket", "Badminton", "Basketball", "Tennis")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sportsList.forEach { sport ->
                    val isSelected = selectedSportFilter == sport
                    Surface(
                        modifier = Modifier.clickable { selectedSportFilter = sport },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) CampusPrimary else Color.White,
                        border = BorderStroke(1.dp, if (isSelected) CampusPrimary else CampusBorder)
                    ) {
                        Text(
                            text = sport,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else CampusInk,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5. Radar Visualizer & Scanning Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                // High-Tech Radar Canvas with Concentric Rings
                Canvas(
                    modifier = Modifier
                        .size(280.dp)
                        .clip(CircleShape)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = size.width / 2f

                    // Deep background circular gradient
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF1E1B4B), Color(0xFF0F0E23)),
                            center = center,
                            radius = maxRadius
                        ),
                        radius = maxRadius,
                        center = center
                    )

                    // Concentric Range Rings (500m, 1km, 2km, 5km)
                    val ringSteps = listOf(0.25f, 0.5f, 0.75f, 1.0f)
                    ringSteps.forEach { step ->
                        drawCircle(
                            color = Color(0xFF6338F2).copy(alpha = 0.35f),
                            radius = maxRadius * step,
                            center = center,
                            style = Stroke(width = 1.5f)
                        )
                    }

                    // Crosshair Axes
                    drawLine(
                        color = Color(0xFF6338F2).copy(alpha = 0.3f),
                        start = Offset(center.x, 0f),
                        end = Offset(center.x, size.height),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = Color(0xFF6338F2).copy(alpha = 0.3f),
                        start = Offset(0f, center.y),
                        end = Offset(size.width, center.y),
                        strokeWidth = 1f
                    )

                    // Rotating Radar Sweep Line
                    val sweepRad = Math.toRadians(sweepAngle.toDouble())
                    val sweepEnd = Offset(
                        x = (center.x + maxRadius * Math.cos(sweepRad)).toFloat(),
                        y = (center.y + maxRadius * Math.sin(sweepRad)).toFloat()
                    )
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF6338F2).copy(alpha = 0.9f), Color(0xFF38BDF8)),
                            start = center,
                            end = sweepEnd
                        ),
                        start = center,
                        end = sweepEnd,
                        strokeWidth = 3f
                    )

                    // Center User Blip (Home Anchor)
                    drawCircle(color = Color(0xFF6338F2), radius = 6.dp.toPx(), center = center)
                    drawCircle(color = Color.White, radius = 3.dp.toPx(), center = center)
                }

                // Interactive Overlaid Blips
                if (activeMode == RadarMode.PLACES) {
                    filteredGrounds.forEach { groundItem ->
                        val (xOffset, yOffset) = calculateBlipOffsets(
                            distanceKm = groundItem.distanceKm,
                            angleDegrees = groundItem.angleDegrees,
                            maxRadiusDp = 125f
                        )
                        Box(
                            modifier = Modifier
                                .offset(x = xOffset.dp, y = yOffset.dp)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (selectedGroundItem?.facility?.id == groundItem.facility.id) CampusPrimary else Color(0xFF10B981))
                                .border(1.5.dp, Color.White, CircleShape)
                                .clickable {
                                    selectedGroundItem = groundItem
                                    selectedPlayerItem = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Stadium,
                                contentDescription = groundItem.facility.name,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                } else {
                    filteredPlayers.forEach { playerItem ->
                        val (xOffset, yOffset) = calculateBlipOffsets(
                            distanceKm = playerItem.distanceKm,
                            angleDegrees = playerItem.angleDegrees,
                            maxRadiusDp = 125f
                        )
                        Box(
                            modifier = Modifier
                                .offset(x = xOffset.dp, y = yOffset.dp)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (selectedPlayerItem?.user?.id == playerItem.user.id) CampusPrimary else Color(0xFF38BDF8))
                                .border(1.5.dp, Color.White, CircleShape)
                                .clickable {
                                    selectedPlayerItem = playerItem
                                    selectedGroundItem = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = playerItem.user.displayName.take(1).uppercase(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Radar Legend Pills
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CampusInk.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, CampusBorder.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "Radius: 5 km • 360° Scan",
                                fontSize = 10.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 6. CampusX-Style Bottom Sliding Detail Card (When a Blip is Tapped)
            AnimatedVisibility(visible = selectedGroundItem != null || selectedPlayerItem != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CampusBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (selectedGroundItem != null) {
                            val ground = selectedGroundItem!!.facility
                            val dist = "%.1f km away".format(selectedGroundItem!!.distanceKm)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = CampusPrimaryTint,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Filled.Stadium,
                                                contentDescription = null,
                                                tint = CampusPrimary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = ground.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = CampusInk
                                        )
                                        Text(
                                            text = "${ground.sports} • $dist",
                                            fontSize = 12.sp,
                                            color = CampusTextMuted
                                        )
                                    }
                                }

                                Text(
                                    text = "₹${ground.pricePerHourPaise / 100}/hr",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = CampusPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onNavigateToFacility(ground.id) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary)
                                ) {
                                    Text("Book Slot", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                TextButton(
                                    onClick = { selectedGroundItem = null },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Dismiss", color = CampusTextMuted)
                                }
                            }
                        } else if (selectedPlayerItem != null) {
                            val player = selectedPlayerItem!!.user
                            val dist = "%.1f km away".format(selectedPlayerItem!!.distanceKm)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = CampusPrimaryTint,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = player.displayName.take(2).uppercase(),
                                                fontWeight = FontWeight.Bold,
                                                color = CampusPrimary,
                                                fontSize = 16.sp
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = player.displayName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = CampusInk
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0xFFEAFBF0)
                                            ) {
                                                Text(
                                                    text = "LIVE",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF22C55E),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "@${player.username} • ${player.preferredSports} • $dist",
                                            fontSize = 12.sp,
                                            color = CampusTextMuted
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewProfilePlayer = player
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CampusPrimaryTint,
                                        contentColor = CampusPrimary
                                    )
                                ) {
                                    Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("View Profile", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                Button(
                                    onClick = {
                                        inviteTargetPlayer = player
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary)
                                ) {
                                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Invite", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Player Profile Dialog from Radar
        if (viewProfilePlayer != null) {
            val target = viewProfilePlayer!!
            AlertDialog(
                onDismissRequest = { viewProfilePlayer = null },
                title = {
                    Column {
                        Text(target.displayName, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("@${target.username}", fontSize = 12.sp, color = CampusPrimary)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Area: ${target.locationArea}", fontSize = 13.sp)
                        Text("Preferred Sports: ${target.preferredSports}", fontSize = 13.sp)
                        Text("Skill Level: ${target.skillLevel}", fontSize = 13.sp)
                        Text("Games Played: ${target.gamesPlayed}", fontSize = 13.sp)
                        Text("Attendance: ${target.attendancePercentage}%", fontSize = 13.sp)
                        Text("Rating: ★ ${target.ratingAverage} (${target.ratingsCount} reviews)", fontSize = 13.sp)
                        Text("Reliability Score: ${target.reliabilityScore}%", fontWeight = FontWeight.Bold, color = PlayGreen, fontSize = 14.sp)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewProfilePlayer = null
                            inviteTargetPlayer = target
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary)
                    ) {
                        Text("Invite to Match", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewProfilePlayer = null }) {
                        Text("Close")
                    }
                }
            )
        }

        // Game Selection Dialog for Inviting Nearby Player
        if (inviteTargetPlayer != null) {
            val target = inviteTargetPlayer!!
            AlertDialog(
                onDismissRequest = { inviteTargetPlayer = null },
                title = { Text("Invite ${target.displayName}", fontWeight = FontWeight.Bold) },
                text = {
                    val activeOpen = openGames.filter { it.openPositions > 0 && it.status != "COMPLETED" && it.status != "CANCELLED" }
                    if (activeOpen.isEmpty()) {
                        Text(
                            "No open games with spots left right now. Create a match first to send a squad invitation!",
                            fontSize = 13.sp,
                            color = CampusTextMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Choose a match to invite @${target.username}:", fontSize = 13.sp, color = CampusTextMuted)
                            activeOpen.take(5).forEach { game ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CampusSurfaceLavender,
                                    border = BorderStroke(1.dp, CampusBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.invitePlayerToGame(game.id, target.id)
                                            inviteTargetPlayer = null
                                            selectedPlayerItem = null
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(game.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CampusInk)
                                        Text(
                                            "${game.sport} • ${game.facilityName} • ${game.date} ${game.startTime} • ${game.openPositions} spots left",
                                            fontSize = 11.sp,
                                            color = CampusTextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    if (openGames.none { it.openPositions > 0 && it.status != "COMPLETED" && it.status != "CANCELLED" }) {
                        Button(
                            onClick = {
                                inviteTargetPlayer = null
                                onNavigateToCreateGame("")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary)
                        ) {
                            Text("Create Match", fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { inviteTargetPlayer = null }) {
                        Text("Close")
                    }
                }
            )
        }
    }
}

enum class RadarMode {
    PLACES,
    FRIENDS
}

/**
 * Calculates (x, y) displacement in dp from center based on polar distance and angle.
 */
private fun calculateBlipOffsets(
    distanceKm: Double,
    angleDegrees: Float,
    maxRadiusDp: Float,
    maxDistanceKm: Double = 5.0
): Pair<Float, Float> {
    val normalizedRadius = (distanceKm / maxDistanceKm).coerceIn(0.15, 0.95).toFloat() * maxRadiusDp
    val radians = Math.toRadians(angleDegrees.toDouble())
    val x = (normalizedRadius * Math.cos(radians)).toFloat()
    val y = (normalizedRadius * Math.sin(radians)).toFloat()
    return Pair(x, y)
}
