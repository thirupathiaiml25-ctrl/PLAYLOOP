package com.example.ui.screens.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.BookingEntity
import com.example.data.model.FacilityEntity
import com.example.data.model.SlotEntity
import com.example.ui.navigation.Screen
import com.example.ui.theme.PlayAmber
import com.example.ui.theme.PlayCyan
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark
import com.example.ui.theme.PlayRed
import com.example.ui.viewmodel.PlayLoopViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OwnerDashboardScreen(
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val ownerFacilities by viewModel.ownerFacilities.collectAsState()
    val ownerBookings by viewModel.ownerBookings.collectAsState()
    val slots by viewModel.facilitySlots.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val dates = viewModel.availableDates

    var activeSection by remember { mutableIntStateOf(0) } // 0: Overview, 1: Grounds, 2: Slots, 3: Bookings
    var bookingFilter by remember { mutableStateOf("ALL") }
    var selectedFacilityId by remember(ownerFacilities) {
        mutableStateOf(ownerFacilities.firstOrNull()?.id)
    }
    var facilityToDelete by remember { mutableStateOf<FacilityEntity?>(null) }
    var slotToEditPrice by remember { mutableStateOf<SlotEntity?>(null) }

    val currentSelectedFacility = ownerFacilities.find { it.id == selectedFacilityId }
        ?: ownerFacilities.firstOrNull()

    LaunchedEffect(currentSelectedFacility?.id) {
        currentSelectedFacility?.id?.let { facId ->
            viewModel.setOwnerManagedFacility(facId)
        }
    }

    LaunchedEffect(currentUser?.id) {
        if (currentUser != null) {
            while (true) {
                viewModel.refreshData(showMessage = false)
                delay(10_000L)
            }
        }
    }

    val actualTodayStr = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    val sortedOwnerBookings = remember(ownerBookings) {
        ownerBookings.sortedWith(
            compareBy<BookingEntity> {
                when (it.status) {
                    "PENDING" -> 0
                    "CONFIRMED" -> 1
                    "COMPLETED" -> 2
                    "REJECTED" -> 3
                    else -> 4
                }
            }.thenByDescending { it.createdAt }
        )
    }

    val pendingBookings = sortedOwnerBookings.filter { it.status == "PENDING" }
    val confirmedBookings = sortedOwnerBookings.filter { it.status == "CONFIRMED" }
    val completedBookings = sortedOwnerBookings.filter { it.status == "COMPLETED" }
    val rejectedBookings = sortedOwnerBookings.filter { it.status == "REJECTED" }
    val cancelledBookings = sortedOwnerBookings.filter { it.status == "CANCELLED" }

    val todayBookingsCount = sortedOwnerBookings.count { it.date == actualTodayStr && it.status != "CANCELLED" && it.status != "REJECTED" }
    val upcomingBookingsCount = sortedOwnerBookings.count { it.date > actualTodayStr && it.status in listOf("PENDING", "CONFIRMED") }
    val totalRevenueRupees = sortedOwnerBookings
        .filter { it.status == "CONFIRMED" || it.status == "COMPLETED" }
        .sumOf { it.totalAmountPaise } / 100

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("owner_dashboard_screen")
    ) {
        // Owner Header Banner
        Card(
            colors = CardDefaults.cardColors(containerColor = PlayNavy),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Turf Owner Portal",
                        fontWeight = FontWeight.Black,
                        fontSize = 19.sp,
                        color = Color.White
                    )
                    Text(
                        text = "${currentUser?.displayName ?: "Owner"} • ${ownerFacilities.count { it.isActive }}/${ownerFacilities.size} Live Grounds",
                        fontSize = 12.sp,
                        color = PlayGreen
                    )
                }

                IconButton(
                    onClick = { viewModel.refreshData(showMessage = true) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = "Refresh bookings",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Button(
                    onClick = { viewModel.startAddFacility() },
                    colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("add_facility_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = PlayNavyDark, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Ground", color = PlayNavyDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Intuitive 4-Tab Owner Navigation Bar
        val sectionTabs = listOf(
            Triple(0, "Overview", Icons.Filled.Dashboard),
            Triple(1, "Grounds (${ownerFacilities.size})", Icons.Filled.Storefront),
            Triple(2, "Slots", Icons.Filled.Schedule),
            Triple(3, if (pendingBookings.isNotEmpty()) "Bookings (${pendingBookings.size})" else "Bookings", Icons.Filled.ConfirmationNumber)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sectionTabs.forEach { (idx, title, icon) ->
                val isSelected = activeSection == idx
                FilterChip(
                    selected = isSelected,
                    onClick = { activeSection = idx },
                    label = { Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) },
                    leadingIcon = {
                        Icon(
                            icon,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (isSelected) Color.White else PlayGreenDark
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlayNavy,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (ownerFacilities.isEmpty() && activeSection != 3) {
            OwnerEmptyGroundsCard(onRegister = { viewModel.startAddFacility() })
        } else {
            when (activeSection) {
                // SECTION 0: OVERVIEW DASHBOARD
                0 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OwnerKpiCard(
                            title = "Total Grounds",
                            value = "${ownerFacilities.size}",
                            subtitle = "${ownerFacilities.count { it.isActive }} Active",
                            accent = Color.White,
                            modifier = Modifier.weight(1f).clickable { activeSection = 1 }
                        )
                        OwnerKpiCard(
                            title = "Today's Bookings",
                            value = "$todayBookingsCount",
                            subtitle = actualTodayStr,
                            accent = PlayCyan,
                            modifier = Modifier.weight(1f).clickable { activeSection = 3; bookingFilter = "ALL" }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OwnerKpiCard(
                            title = "Pending Requests",
                            value = "${pendingBookings.size}",
                            subtitle = if (pendingBookings.isNotEmpty()) "Needs action" else "All clear",
                            accent = PlayAmber,
                            modifier = Modifier.weight(1f).clickable { activeSection = 3; bookingFilter = "PENDING" }
                        )
                        OwnerKpiCard(
                            title = "Upcoming",
                            value = "$upcomingBookingsCount",
                            subtitle = "Scheduled",
                            accent = PlayGreen,
                            modifier = Modifier.weight(1f).clickable { activeSection = 3; bookingFilter = "CONFIRMED" }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OwnerKpiCard(
                            title = "Completed",
                            value = "${completedBookings.size}",
                            subtitle = "Sessions finished",
                            accent = PlayCyan,
                            modifier = Modifier.weight(1f).clickable { activeSection = 3; bookingFilter = "COMPLETED" }
                        )
                        OwnerKpiCard(
                            title = "Earnings",
                            value = "₹$totalRevenueRupees",
                            subtitle = "Confirmed & Completed",
                            accent = PlayGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (pendingBookings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.PendingActions, contentDescription = null, tint = PlayAmber, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Pending Confirmations (${pendingBookings.size})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            TextButton(onClick = { activeSection = 3; bookingFilter = "PENDING" }) {
                                Text("Manage all", color = PlayGreenDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            pendingBookings.take(3).forEach { bk ->
                                OwnerBookingCard(
                                    booking = bk,
                                    onUpdateStatus = { newStatus -> viewModel.updateOwnerBookingStatus(bk.id, newStatus) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Quick Owner Actions",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { activeSection = 2 },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = PlayGreenDark, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Manage Slots", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { viewModel.navigateTo(Screen.Notifications) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = PlayGreenDark, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Alerts Center", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // SECTION 1: FACILITY MANAGEMENT
                1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Your Sports Facilities (${ownerFacilities.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(onClick = { viewModel.startAddFacility() }) {
                            Text("+ New Ground", color = PlayGreenDark, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ownerFacilities.forEach { fac ->
                            val isSelected = fac.id == currentSelectedFacility?.id
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                shape = RoundedCornerShape(14.dp),
                                border = if (isSelected) BorderStroke(1.5.dp, PlayGreen) else null,
                                elevation = CardDefaults.cardElevation(2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedFacilityId = fac.id
                                        viewModel.setOwnerManagedFacility(fac.id)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    if (fac.imageUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = fac.imageUrl,
                                            contentDescription = fac.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(110.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(fac.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    color = if (fac.isActive) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = if (fac.isActive) "LIVE" else "PAUSED",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (fac.isActive) Color(0xFF166534) else Color(0xFF92400E),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${fac.area} • ₹${fac.pricePerHourPaise / 100}/hr • ${fac.openTime}–${fac.closeTime}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = fac.sports,
                                                fontSize = 11.sp,
                                                color = PlayGreenDark,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Switch(
                                            checked = fac.isActive,
                                            onCheckedChange = { viewModel.toggleFacilityActive(fac, it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = PlayNavyDark,
                                                checkedTrackColor = PlayGreen
                                            )
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                selectedFacilityId = fac.id
                                                viewModel.setOwnerManagedFacility(fac.id)
                                                activeSection = 2
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Slots", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.selectFacility(fac.id) },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Filled.Visibility, contentDescription = "Preview", tint = PlayNavy, modifier = Modifier.size(16.dp))
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.startEditFacility(fac.id) },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = PlayGreenDark, modifier = Modifier.size(16.dp))
                                        }
                                        OutlinedButton(
                                            onClick = { facilityToDelete = fac },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = PlayRed, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 2: SLOT & AVAILABILITY MANAGEMENT
                2 -> {
                    if (currentSelectedFacility != null) {
                        if (ownerFacilities.size > 1) {
                            Text("SELECT GROUND", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlayGreenDark)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ownerFacilities.forEach { fac ->
                                    FilterChip(
                                        selected = fac.id == currentSelectedFacility.id,
                                        onClick = {
                                            selectedFacilityId = fac.id
                                            viewModel.setOwnerManagedFacility(fac.id)
                                        },
                                        label = { Text(fac.name, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PlayNavy,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Text(
                            text = "Slots & Pricing (${currentSelectedFacility.name})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Block open slots for maintenance or tap ₹ to set custom peak/off-peak pricing.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            dates.forEach { d ->
                                FilterChip(
                                    selected = selectedDate == d,
                                    onClick = { viewModel.selectDate(d) },
                                    label = { Text(d, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PlayNavy,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val selectedDateActiveBookings = sortedOwnerBookings.filter {
                            it.date == selectedDate && it.status != "CANCELLED" && it.status != "REJECTED"
                        }
                        val currentFacilitySlots = slots.filter { it.facilityId == currentSelectedFacility.id }
                        val facSportsCount = currentSelectedFacility.sports.split(",").map { it.trim() }.filter { it.isNotEmpty() }.size

                        if (currentFacilitySlots.isEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No slots generated for $selectedDate.",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                currentFacilitySlots.forEach { slot ->
                                    val isBlocked = slot.isBlocked
                                    val slotBookings = selectedDateActiveBookings.filter {
                                        it.facilityId == slot.facilityId && it.startTime == slot.startTime
                                    }
                                    val bookedSportsList = slot.bookedSports.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                    val hasAnyBooking = slot.isBooked || bookedSportsList.isNotEmpty() || slotBookings.isNotEmpty()
                                    val hasPending = slotBookings.any { it.status == "PENDING" }
                                    val isFullyBooked = slot.isBooked || (facSportsCount > 0 && bookedSportsList.size >= facSportsCount)
                                    val sportsLabel = bookedSportsList.ifEmpty { slotBookings.map { it.sport }.distinct() }.joinToString(", ")
                                    val bookedCountForSlot = maxOf(bookedSportsList.size, slotBookings.size)

                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = when {
                                                isBlocked -> Color(0xFFF1F5F9)
                                                hasPending -> Color(0xFFFFFBEB)
                                                hasAnyBooking -> Color(0xFFFEF2F2)
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${slot.startTime} - ${slot.endTime} • ₹${slot.pricePaise / 100}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = when {
                                                        hasAnyBooking -> {
                                                            val prefix = if (hasPending) "Pending" else "Booked"
                                                            val sportsDetail = if (sportsLabel.isNotBlank()) " ($sportsLabel)" else ""
                                                            val countDetail = if (facSportsCount > 1) "$bookedCountForSlot/$facSportsCount " else ""
                                                            "$countDetail$prefix$sportsDetail"
                                                        }
                                                        isBlocked -> "Closed / Under Maintenance"
                                                        else -> "Available for booking"
                                                    },
                                                    fontSize = 11.sp,
                                                    color = when {
                                                        hasPending -> Color(0xFFB45309)
                                                        hasAnyBooking -> Color(0xFF991B1B)
                                                        isBlocked -> Color(0xFF64748B)
                                                        else -> PlayGreenDark
                                                    }
                                                )
                                            }

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (!hasAnyBooking) {
                                                    IconButton(
                                                        onClick = { slotToEditPrice = slot },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(Icons.Filled.Payments, contentDescription = "Edit slot price", tint = PlayNavy, modifier = Modifier.size(18.dp))
                                                    }
                                                    OutlinedButton(
                                                        onClick = { viewModel.toggleSlotMaintenance(slot.id, isBlocked) },
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.testTag("toggle_slot_${slot.startTime}")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isBlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp),
                                                            tint = if (isBlocked) PlayGreenDark else PlayRed
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = if (isBlocked) "Unlock" else "Block",
                                                            fontSize = 11.sp,
                                                            color = if (isBlocked) PlayGreenDark else PlayRed
                                                        )
                                                    }
                                                } else {
                                                    Surface(
                                                        color = if (hasPending) Color(0xFFFEF3C7) else Color(0xFFDCFCE7),
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = when {
                                                                hasPending -> "PENDING"
                                                                isFullyBooked -> "BOOKED"
                                                                else -> "PARTIAL"
                                                            },
                                                            color = if (hasPending) Color(0xFF92400E) else Color(0xFF166534),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 3: BOOKING MANAGEMENT
                else -> {
                    val bookingTabs = listOf(
                        "ALL" to "All (${sortedOwnerBookings.size})",
                        "PENDING" to "Requests (${pendingBookings.size})",
                        "CONFIRMED" to "Confirmed (${confirmedBookings.size})",
                        "COMPLETED" to "Completed (${completedBookings.size})",
                        "REJECTED" to "Rejected (${rejectedBookings.size})",
                        "CANCELLED" to "Cancelled (${cancelledBookings.size})"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bookingTabs.forEach { (key, label) ->
                            FilterChip(
                                selected = bookingFilter == key,
                                onClick = { bookingFilter = key },
                                label = { Text(label, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PlayNavy,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val filteredBookings = when (bookingFilter) {
                        "PENDING" -> pendingBookings
                        "CONFIRMED" -> confirmedBookings
                        "COMPLETED" -> completedBookings
                        "REJECTED" -> rejectedBookings
                        "CANCELLED" -> cancelledBookings
                        else -> sortedOwnerBookings
                    }

                    if (filteredBookings.isEmpty()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No bookings under this filter yet.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredBookings.forEach { bk ->
                                OwnerBookingCard(
                                    booking = bk,
                                    onUpdateStatus = { newStatus -> viewModel.updateOwnerBookingStatus(bk.id, newStatus) }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (facilityToDelete != null) {
        val targetFac = facilityToDelete!!
        AlertDialog(
            onDismissRequest = { facilityToDelete = null },
            title = { Text("Remove Facility?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove '${targetFac.name}' and all its slot listings? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteFacility(targetFac.id)
                        facilityToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PlayRed)
                ) {
                    Text("Remove", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { facilityToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (slotToEditPrice != null) {
        val targetSlot = slotToEditPrice!!
        var priceText by remember(targetSlot.id) { mutableStateOf((targetSlot.pricePaise / 100).toString()) }
        AlertDialog(
            onDismissRequest = { slotToEditPrice = null },
            title = { Text("Update Slot Price", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "${targetSlot.date} • ${targetSlot.startTime} - ${targetSlot.endTime}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Slot Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val parsed = priceText.toLongOrNull() ?: 0L
                Button(
                    onClick = {
                        if (parsed > 0) {
                            viewModel.updateOwnerSlotSettings(targetSlot.id, priceRupees = parsed)
                            slotToEditPrice = null
                        }
                    },
                    enabled = parsed > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = PlayGreen)
                ) {
                    Text("Save Price", color = PlayNavyDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { slotToEditPrice = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun OwnerKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PlayNavyDark),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontSize = 11.sp, color = Color(0xFF94A3B8))
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, fontWeight = FontWeight.Black, fontSize = 20.sp, color = accent)
            Text(subtitle, fontSize = 10.sp, color = Color(0xFF64748B))
        }
    }
}

@Composable
private fun OwnerBookingCard(
    booking: BookingEntity,
    onUpdateStatus: (String) -> Unit
) {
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
                    text = booking.facilityName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Surface(color = PlayNavyDark, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "${booking.bookingReference} • ${booking.status}",
                        color = when (booking.status) {
                            "CANCELLED", "REJECTED" -> Color(0xFFF87171)
                            "PENDING" -> PlayAmber
                            else -> PlayGreen
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${booking.sport} • ${booking.userName} • ${booking.date} (${booking.startTime} - ${booking.endTime})",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "₹${booking.totalAmountPaise / 100}",
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    color = PlayGreenDark
                )
            }

            if (booking.status == "PENDING") {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onUpdateStatus("CONFIRMED") },
                        colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = PlayNavyDark, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Confirm Booking", color = PlayNavyDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onUpdateStatus("REJECTED") },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = PlayRed, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reject", color = PlayRed, fontSize = 11.sp)
                    }
                }
            } else if (booking.status == "CONFIRMED") {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onUpdateStatus("COMPLETED") },
                        colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = PlayNavyDark, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mark Completed", color = PlayNavyDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onUpdateStatus("CANCELLED") },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Cancel Slot", color = PlayRed, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerEmptyGroundsCard(onRegister: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(PlayGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Storefront,
                    contentDescription = null,
                    tint = PlayGreenDark,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "No Facilities Registered Yet",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Register your sports facility in 3 quick steps to start accepting reservations and managing slots.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onRegister,
                colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("empty_state_register_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = PlayNavyDark)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Register Your First Ground", color = PlayNavyDark, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}
