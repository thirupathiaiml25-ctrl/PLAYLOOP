package com.example.ui.screens.owner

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.FacilityEntity
import com.example.ui.theme.PlayCyan
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark
import com.example.ui.viewmodel.PlayLoopViewModel
import kotlinx.coroutines.delay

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

    var selectedFacilityId by remember(ownerFacilities) {
        mutableStateOf(ownerFacilities.firstOrNull()?.id)
    }
    var facilityToDelete by remember { mutableStateOf<FacilityEntity?>(null) }

    val currentSelectedFacility = ownerFacilities.find { it.id == selectedFacilityId }
        ?: ownerFacilities.firstOrNull()

    // Ensure ViewModel loads slots for the selected owner facility right here
    LaunchedEffect(currentSelectedFacility?.id) {
        currentSelectedFacility?.id?.let { facId ->
            viewModel.setOwnerManagedFacility(facId)
        }
    }

    // Automatically refresh owner grounds, slots, and player bookings on entry & every 10s
    LaunchedEffect(currentUser?.id) {
        if (currentUser != null) {
            while (true) {
                viewModel.refreshData(showMessage = false)
                delay(10_000L)
            }
        }
    }

    val sortedOwnerBookings = remember(ownerBookings) {
        ownerBookings.sortedWith(
            compareBy<com.example.data.model.BookingEntity> {
                when (it.status) {
                    "PENDING" -> 0
                    "CONFIRMED" -> 1
                    "COMPLETED" -> 2
                    else -> 3
                }
            }.thenByDescending { it.createdAt }
        )
    }
    val totalPendingBookingsCount = sortedOwnerBookings.count { it.status == "PENDING" }

    val totalRevenuePaise = sortedOwnerBookings
        .filter { it.status == "CONFIRMED" || it.status == "COMPLETED" }
        .sumOf { it.totalAmountPaise }
    val totalRevenueRupees = totalRevenuePaise / 100
    val selectedDateActiveBookings = sortedOwnerBookings.filter { it.date == selectedDate && it.status != "CANCELLED" }
    val currentFacBookedSlotCount = slots.count { slot ->
        slot.isBooked ||
            slot.bookedSports.isNotBlank() ||
            selectedDateActiveBookings.any { b -> b.facilityId == slot.facilityId && b.startTime == slot.startTime }
    }
    val todayBookingsCount = maxOf(selectedDateActiveBookings.size, currentFacBookedSlotCount)
    val todayPendingCount = selectedDateActiveBookings.count { it.status == "PENDING" }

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
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Turf Owner Portal",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Manager: ${currentUser?.displayName ?: "Owner"}",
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

                    Button(
                        onClick = { viewModel.startAddFacility() },
                        colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("add_facility_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = PlayNavyDark, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Register Turf", color = PlayNavyDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PlayNavyDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Total Revenue", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text("₹$totalRevenueRupees", fontWeight = FontWeight.Black, fontSize = 17.sp, color = PlayGreen)
                            Text("${ownerBookings.count { it.status != "CANCELLED" }} active", fontSize = 10.sp, color = Color(0xFF64748B))
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = PlayNavyDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Your Grounds", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text("${ownerFacilities.size}", fontWeight = FontWeight.Black, fontSize = 17.sp, color = Color.White)
                            Text("Active venues", fontSize = 10.sp, color = Color(0xFF64748B))
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = PlayNavyDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Today's Slots", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text("$todayBookingsCount Booked", fontWeight = FontWeight.Black, fontSize = 16.sp, color = PlayCyan)
                            Text(
                                text = when {
                                    todayPendingCount > 0 -> "$todayPendingCount pending • $selectedDate"
                                    totalPendingBookingsCount > 0 -> "$totalPendingBookingsCount pending overall"
                                    else -> selectedDate
                                },
                                fontSize = 10.sp,
                                color = if (todayPendingCount > 0 || totalPendingBookingsCount > 0) Color(0xFFFBBF24) else Color(0xFF64748B)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (ownerFacilities.isEmpty()) {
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
                        text = "Register your sports facility, cricket box, or turf arena to start accepting reservations, managing slots, and receiving revenue.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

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

                    Button(
                        onClick = { viewModel.startAddFacility() },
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
        } else {
            // Manage Registered Facilities List
            Text(
                text = "Your Sports Grounds (${ownerFacilities.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Tap a ground to manage its slots below, or edit/preview it.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ownerFacilities.forEach { fac ->
                    val isSelected = fac.id == currentSelectedFacility?.id
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) PlayNavy.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, PlayGreen) else null,
                        elevation = CardDefaults.cardElevation(1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedFacilityId = fac.id
                                viewModel.setOwnerManagedFacility(fac.id)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fac.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    "${fac.area} • ₹${fac.pricePerHourPaise / 100}/hr • ${fac.sports}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.selectFacility(fac.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.Visibility, contentDescription = "Preview", tint = PlayNavy, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { viewModel.startEditFacility(fac.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = PlayGreenDark, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { facilityToDelete = fac },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Slot Maintenance for Selected Facility
            if (currentSelectedFacility != null) {
                Text(
                    text = "Slot Availability & Maintenance (${currentSelectedFacility.name})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tap to block or unblock slots for private games, maintenance, or rain delays.",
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
                        val isDateSelected = selectedDate == d
                        FilterChip(
                            selected = isDateSelected,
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

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val currentFacilitySlots = slots.filter { it.facilityId == currentSelectedFacility.id }
                    val facSportsCount = currentSelectedFacility.sports.split(",").map { it.trim() }.filter { it.isNotEmpty() }.size
                    if (currentFacilitySlots.isEmpty()) {
                        Text(
                            text = "No slots generated for this date.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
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
                                shape = RoundedCornerShape(10.dp),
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
                                            text = "${slot.startTime} - ${slot.endTime}",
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
                                                else -> "Available (₹${slot.pricePaise / 100})"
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

                                    if (!hasAnyBooking) {
                                        OutlinedButton(
                                            onClick = { viewModel.toggleSlotMaintenance(slot.id, isBlocked) },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.testTag("toggle_slot_${slot.startTime}")
                                        ) {
                                            Icon(
                                                imageVector = if (isBlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                                tint = if (isBlocked) PlayGreenDark else Color(0xFFEF4444)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isBlocked) "Unlock" else "Block",
                                                fontSize = 11.sp,
                                                color = if (isBlocked) PlayGreenDark else Color(0xFFEF4444)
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

            Spacer(modifier = Modifier.height(18.dp))

            // Customer Bookings & Reservations with Owner Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Customer Bookings & Reservations (${sortedOwnerBookings.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (totalPendingBookingsCount > 0) {
                    Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "$totalPendingBookingsCount Pending",
                            color = Color(0xFF92400E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (sortedOwnerBookings.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No bookings received yet. As players reserve slots on your grounds, details will appear here.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sortedOwnerBookings.forEach { bk ->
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
                                        text = bk.facilityName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Surface(color = PlayNavyDark, shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = "${bk.bookingReference} • ${bk.status}",
                                            color = when (bk.status) {
                                                "CANCELLED" -> Color(0xFFF87171)
                                                "PENDING" -> Color(0xFFFBBF24)
                                                else -> PlayGreen
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${bk.sport} • ${bk.userName} • ${bk.date} (${bk.startTime} - ${bk.endTime})",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "₹${bk.totalAmountPaise / 100}",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                        color = PlayGreenDark
                                    )
                                }

                                if (bk.status == "PENDING") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { viewModel.updateOwnerBookingStatus(bk.id, "CONFIRMED") },
                                            colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = PlayNavyDark, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Confirm Booking", color = PlayNavyDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.updateOwnerBookingStatus(bk.id, "CANCELLED") },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Decline", color = Color(0xFFEF4444), fontSize = 11.sp)
                                        }
                                    }
                                } else if (bk.status == "CONFIRMED") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { viewModel.updateOwnerBookingStatus(bk.id, "COMPLETED") },
                                            colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = PlayNavyDark, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Mark Completed", color = PlayNavyDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.updateOwnerBookingStatus(bk.id, "CANCELLED") },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Cancel Slot", color = Color(0xFFEF4444), fontSize = 11.sp)
                                        }
                                    }
                                }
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
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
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
}
