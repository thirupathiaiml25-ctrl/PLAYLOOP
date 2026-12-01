package com.example.ui.screens.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark
import com.example.ui.viewmodel.PlayLoopViewModel

@Composable
fun AddFacilityScreen(
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    val editingFac by viewModel.editingFacility.collectAsState()

    var name by remember(editingFac?.id) { mutableStateOf(editingFac?.name ?: "") }
    val availableSports = listOf("Football", "Cricket", "Badminton", "Basketball", "Tennis", "Volleyball")
    val selectedSports = remember(editingFac?.id) {
        mutableStateListOf<String>().apply {
            val initial = editingFac?.sports?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }
            if (!initial.isNullOrEmpty()) addAll(initial) else addAll(listOf("Football", "Cricket"))
        }
    }

    var address by remember(editingFac?.id) { mutableStateOf(editingFac?.address ?: "") }
    var area by remember(editingFac?.id) { mutableStateOf(editingFac?.area ?: "") }
    var priceStr by remember(editingFac?.id) {
        mutableStateOf(editingFac?.let { (it.pricePerHourPaise / 100).toString() } ?: "1200")
    }
    var openTime by remember(editingFac?.id) { mutableStateOf(editingFac?.openTime ?: "06:00") }
    var closeTime by remember(editingFac?.id) { mutableStateOf(editingFac?.closeTime ?: "23:00") }
    var contactPhone by remember(editingFac?.id) { mutableStateOf(editingFac?.contactPhone ?: "") }

    val availableAmenities = listOf("Floodlights", "Parking", "Changing Rooms", "Showers", "Equipment Rental", "Drinking Water", "Cafeteria", "Locker Facility")
    val selectedAmenities = remember(editingFac?.id) {
        mutableStateListOf<String>().apply {
            val initial = editingFac?.amenities?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }
            if (!initial.isNullOrEmpty()) addAll(initial) else addAll(listOf("Floodlights", "Parking", "Showers", "Drinking Water"))
        }
    }

    var isIndoor by remember(editingFac?.id) { mutableStateOf(editingFac?.isIndoor ?: false) }
    var description by remember(editingFac?.id) { mutableStateOf(editingFac?.description ?: "") }

    var formError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("add_facility_screen")
    ) {
        Text(
            text = if (editingFac != null) "Edit Sports Facility" else "Register Your Sports Facility",
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = if (editingFac != null) "Update venue pricing, supported sports, and amenities." else "Publish your sports ground on PlayLoop. Booking slots for the next 7 days will be automatically generated for players.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Name
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                formError = null
            },
            label = { Text("Ground / Turf Name *") },
            placeholder = { Text("e.g. Apex Arena or Urban Kick Turf") },
            leadingIcon = { Icon(Icons.Filled.Storefront, contentDescription = null, tint = PlayGreenDark) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("facility_name_input")
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Sports Chips
        Text(
            text = "SUPPORTED SPORTS *",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = PlayGreenDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableSports.forEach { sport ->
                val isSelected = selectedSports.contains(sport)
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        if (isSelected) {
                            if (selectedSports.size > 1) selectedSports.remove(sport)
                        } else {
                            selectedSports.add(sport)
                        }
                    },
                    label = { Text(sport) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlayNavy,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("sport_chip_$sport")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Area & Price
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = area,
                onValueChange = {
                    area = it
                    formError = null
                },
                label = { Text("Area / Locality *") },
                placeholder = { Text("e.g. Indiranagar, Bangalore") },
                modifier = Modifier.weight(1f).testTag("facility_area_input")
            )
            OutlinedTextField(
                value = priceStr,
                onValueChange = {
                    priceStr = it
                    formError = null
                },
                label = { Text("Price/Hour (₹) *") },
                placeholder = { Text("1200") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f).testTag("facility_price_input")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Address
        OutlinedTextField(
            value = address,
            onValueChange = {
                address = it
                formError = null
            },
            label = { Text("Street Address *") },
            placeholder = { Text("e.g. 100 Feet Road, 2nd Stage") },
            leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null, tint = PlayGreenDark) },
            modifier = Modifier.fillMaxWidth().testTag("facility_address_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Contact Phone
        OutlinedTextField(
            value = contactPhone,
            onValueChange = { contactPhone = it },
            label = { Text("Owner / Manager Phone") },
            placeholder = { Text("+91 98765 43210") },
            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = PlayGreenDark) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("facility_phone_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Operating Hours
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = openTime,
                onValueChange = { openTime = it },
                label = { Text("Open Time (HH:MM)") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = closeTime,
                onValueChange = { closeTime = it },
                label = { Text("Close Time (HH:MM)") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Amenities Multi-Select Chips
        Text(
            text = "FACILITY AMENITIES",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = PlayGreenDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableAmenities.forEach { amenity ->
                val isSelected = selectedAmenities.contains(amenity)
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        if (isSelected) selectedAmenities.remove(amenity)
                        else selectedAmenities.add(amenity)
                    },
                    label = { Text(amenity, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlayGreenDark,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Indoor / Outdoor Switch
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isIndoor) "Indoor AC Court / Arena" else "Outdoor Open-Air Turf",
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isIndoor) "Climate-controlled indoor facility" else "All-weather open-air turf ground",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isIndoor,
                    onCheckedChange = { isIndoor = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PlayNavyDark,
                        checkedTrackColor = PlayGreen
                    ),
                    modifier = Modifier.testTag("facility_indoor_switch")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Description
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description & Ground Details") },
            placeholder = { Text("e.g. FIFA-standard artificial grass turf with high-mast LED floodlights, spacious lockers, and parking.") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("facility_desc_input")
        )

        if (formError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = formError ?: "",
                color = Color(0xFFEF4444),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Register Button
        Button(
            onClick = {
                if (name.isBlank()) {
                    formError = "Please enter the turf / facility name."
                    return@Button
                }
                if (area.isBlank()) {
                    formError = "Please specify the area / locality."
                    return@Button
                }
                if (address.isBlank()) {
                    formError = "Please enter the full address."
                    return@Button
                }
                val price = priceStr.toLongOrNull()
                if (price == null || price <= 0) {
                    formError = "Please enter a valid price per hour."
                    return@Button
                }

                viewModel.saveFacility(
                    name = name.trim(),
                    sports = selectedSports.joinToString(","),
                    address = address.trim(),
                    area = area.trim(),
                    priceRupees = price,
                    slotDurationMinutes = 60,
                    openTime = openTime.trim(),
                    closeTime = closeTime.trim(),
                    amenities = selectedAmenities.joinToString(","),
                    isIndoor = isIndoor,
                    contactPhone = contactPhone.trim(),
                    description = description.ifBlank { "High-grade community sports venue with modern amenities." }
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_facility_button")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = PlayNavyDark)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (editingFac != null) "Save Facility Changes" else "Register & Generate Slots",
                color = PlayNavyDark,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
