package com.example.ui.screens.facility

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.SlotEntity
import com.example.ui.theme.PlayCyan
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark
import com.example.ui.viewmodel.PlayLoopViewModel

@Composable
fun FacilityDetailScreen(
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    val facility by viewModel.selectedFacility.collectAsState()
    val slots by viewModel.facilitySlots.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val selectedSlot by viewModel.selectedSlot.collectAsState()
    val dates = viewModel.availableDates

    var showConfirmDialog by remember { mutableStateOf(false) }

    if (facility == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Facility not found", color = MaterialTheme.colorScheme.onBackground)
        }
        return
    }

    val fac = facility!!

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("facility_detail_screen")
    ) {
        // Facility Header Banner
        Card(
            colors = CardDefaults.cardColors(containerColor = PlayNavy),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                if (fac.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = fac.imageUrl,
                        contentDescription = fac.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                if (!fac.isActive) {
                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "This venue is currently paused by the owner and unavailable for new bookings.",
                            color = Color(0xFF92400E),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fac.name,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = PlayGreen, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(fac.address, fontSize = 12.sp, color = Color(0xFF94A3B8))
                        }
                    }

                    Surface(color = PlayGreen, shape = RoundedCornerShape(8.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = PlayNavyDark, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("${fac.rating}", fontWeight = FontWeight.Bold, color = PlayNavyDark, fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = fac.description,
                    fontSize = 13.sp,
                    color = Color(0xFFCBD5E1),
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Amenities
                Text("AMENITIES & PERKS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlayGreen)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    fac.amenities.split(",").forEach { amenity ->
                        Surface(
                            color = PlayNavyDark,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = PlayGreen, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(amenity.trim(), fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Date Selector
        Text(
            text = "Select Date",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dates.forEach { date ->
                val isSelected = selectedDate == date
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.selectDate(date) },
                    label = { Text(date, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlayNavy,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("date_chip_$date")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Available Slots Grid Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Available Slots ($selectedDate)",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Legend
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(PlayGreen))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Free", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFEF4444)))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Booked", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Grid of slots
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val facilitySportsCount = remember(fac.sports) {
                fac.sports.split(",").map { it.trim() }.filter { it.isNotEmpty() }.size
            }
            slots.chunked(3).forEach { rowSlots ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSlots.forEach { slot ->
                        val isSelected = selectedSlot?.id == slot.id
                        val bookedCount = slot.bookedSports.split(",").map { it.trim() }.filter { it.isNotEmpty() }.size
                        val isBooked = slot.isBooked || (facilitySportsCount > 0 && bookedCount >= facilitySportsCount)
                        val isBlocked = slot.isBlocked

                        val containerColor = when {
                            isSelected -> PlayNavy
                            isBooked -> Color(0xFFFEE2E2)
                            isBlocked -> Color(0xFFF1F5F9)
                            else -> MaterialTheme.colorScheme.surface
                        }

                        val borderColor = when {
                            isSelected -> PlayGreen
                            isBooked -> Color(0xFFFCA5A5)
                            isBlocked -> Color(0xFFCBD5E1)
                            else -> PlayGreen.copy(alpha = 0.4f)
                        }

                        val textColor = when {
                            isSelected -> Color.White
                            isBooked -> Color(0xFF991B1B)
                            isBlocked -> Color(0xFF94A3B8)
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = containerColor),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
                                .clickable(enabled = !isBooked && !isBlocked) {
                                    viewModel.selectSlot(slot)
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp)
                                .testTag("slot_item_${slot.startTime}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${slot.startTime} - ${slot.endTime}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = textColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = when {
                                        isBooked -> "Booked"
                                        isBlocked -> "Closed"
                                        bookedCount > 0 && facilitySportsCount > 0 -> "$bookedCount/$facilitySportsCount booked • ₹${slot.pricePaise / 100}"
                                        else -> "₹${slot.pricePaise / 100}"
                                    },
                                    fontSize = 10.sp,
                                    color = if (isSelected) PlayGreen else textColor
                                )
                            }
                        }
                    }
                    if (rowSlots.size < 3) {
                        repeat(3 - rowSlots.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Selected Slot Bottom Confirmation Bar
        if (selectedSlot != null) {
            val slot = selectedSlot!!
            Card(
                colors = CardDefaults.cardColors(containerColor = PlayNavy),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Selected Slot: ${slot.startTime} - ${slot.endTime}",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Date: ${slot.date} • Total: ₹${slot.pricePaise / 100}",
                            color = PlayGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = { showConfirmDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("reserve_slot_button")
                    ) {
                        Text("Reserve Slot", color = PlayNavyDark, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    // Atomic Per-Sport Booking Confirmation Dialog
    if (showConfirmDialog && selectedSlot != null) {
        val slot = selectedSlot!!
        val facilitySports = remember(fac.sports) {
            fac.sports.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Sports") }
        }
        val bookedSportsSet = remember(slot.bookedSports) {
            slot.bookedSports.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        }
        val availableSports = facilitySports.filter { it.lowercase() !in bookedSportsSet }
        var chosenSport by remember(slot.id, slot.bookedSports) {
            mutableStateOf(availableSports.firstOrNull() ?: "")
        }

        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = {
                Text("Request Slot Reservation", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(fac.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("${fac.area} • ${fac.address}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Contact: ${fac.contactPhone}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(fac.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Date: ${slot.date} • ${slot.startTime} to ${slot.endTime}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Total Price: ₹${slot.pricePaise / 100}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Select Sport for this Slot:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        facilitySports.forEach { sportName ->
                            val alreadyBooked = sportName.lowercase() in bookedSportsSet
                            FilterChip(
                                selected = chosenSport.equals(sportName, ignoreCase = true) && !alreadyBooked,
                                onClick = { if (!alreadyBooked) chosenSport = sportName },
                                enabled = !alreadyBooked,
                                label = {
                                    Text(if (alreadyBooked) "$sportName (Booked)" else sportName, fontSize = 12.sp)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PlayNavy,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Text("Each sport can be booked once per slot; requests are confirmed by the ground owner.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (chosenSport.isNotBlank()) {
                            showConfirmDialog = false
                            viewModel.confirmBooking(slot, chosenSport)
                        }
                    },
                    enabled = chosenSport.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                    modifier = Modifier.testTag("dialog_confirm_button")
                ) {
                    Text("Confirm & Request", color = PlayNavyDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
