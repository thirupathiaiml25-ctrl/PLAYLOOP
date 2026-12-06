package com.example.ui.screens.owner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark
import com.example.ui.viewmodel.PlayLoopViewModel
import java.io.ByteArrayOutputStream

@Composable
fun AddFacilityScreen(
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val editingFac by viewModel.editingFacility.collectAsState()

    var currentStep by remember(editingFac?.id) { mutableIntStateOf(0) }
    val stepTitles = listOf("Basics & Photo", "Location & Perks", "Hours, Pricing & Launch")

    var name by remember(editingFac?.id) { mutableStateOf(editingFac?.name ?: "") }
    val availableSports = listOf("Football", "Cricket", "Badminton", "Basketball", "Tennis", "Volleyball")
    val selectedSports = remember(editingFac?.id) {
        mutableStateListOf<String>().apply {
            val initial = editingFac?.sports?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }
            if (!initial.isNullOrEmpty()) addAll(initial) else addAll(listOf("Football", "Cricket"))
        }
    }
    var imageUrl by remember(editingFac?.id) { mutableStateOf(editingFac?.imageUrl ?: "") }
    var isIndoor by remember(editingFac?.id) { mutableStateOf(editingFac?.isIndoor ?: false) }
    var description by remember(editingFac?.id) { mutableStateOf(editingFac?.description ?: "") }

    var area by remember(editingFac?.id) { mutableStateOf(editingFac?.area ?: "") }
    var address by remember(editingFac?.id) { mutableStateOf(editingFac?.address ?: "") }
    var contactPhone by remember(editingFac?.id) { mutableStateOf(editingFac?.contactPhone ?: "") }
    val availableAmenities = listOf(
        "Floodlights", "Parking", "Changing Rooms", "Showers",
        "Equipment Rental", "Drinking Water", "Cafeteria", "Locker Facility"
    )
    val selectedAmenities = remember(editingFac?.id) {
        mutableStateListOf<String>().apply {
            val initial = editingFac?.amenities?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }
            if (!initial.isNullOrEmpty()) addAll(initial) else addAll(listOf("Floodlights", "Parking", "Showers", "Drinking Water"))
        }
    }

    var priceStr by remember(editingFac?.id) {
        mutableStateOf(editingFac?.let { (it.pricePerHourPaise / 100).toString() } ?: "1200")
    }
    var openTime by remember(editingFac?.id) { mutableStateOf(editingFac?.openTime ?: "06:00") }
    var closeTime by remember(editingFac?.id) { mutableStateOf(editingFac?.closeTime ?: "23:00") }
    var slotDuration by remember(editingFac?.id) { mutableIntStateOf(editingFac?.slotDurationMinutes ?: 60) }
    var isActive by remember(editingFac?.id) { mutableStateOf(editingFac?.isActive ?: true) }

    var formError by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val encoded = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val decoded = BitmapFactory.decodeStream(stream)
                    if (decoded != null) {
                        val maxWidth = 640
                        val ratio = if (decoded.width > maxWidth) maxWidth.toFloat() / decoded.width else 1f
                        val scaled = if (ratio < 1f) {
                            Bitmap.createScaledBitmap(
                                decoded,
                                maxWidth,
                                (decoded.height * ratio).toInt().coerceAtLeast(1),
                                true
                            )
                        } else decoded
                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
                        "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    } else null
                }
            }.getOrNull()
            if (!encoded.isNullOrBlank()) {
                imageUrl = encoded
                formError = null
            } else {
                formError = "Could not load selected image. Try pasting an image URL instead."
            }
        }
    }

    fun validateCurrentStep(): Boolean {
        formError = when (currentStep) {
            0 -> when {
                name.isBlank() -> "Please enter your turf / ground name."
                selectedSports.isEmpty() -> "Select at least one supported sport."
                else -> null
            }
            1 -> when {
                area.isBlank() -> "Please enter the area / locality."
                address.isBlank() -> "Please enter the full street address."
                else -> null
            }
            else -> {
                val price = priceStr.toLongOrNull()
                when {
                    price == null || price <= 0 -> "Please enter a valid hourly price (> ₹0)."
                    openTime.isBlank() || closeTime.isBlank() -> "Please specify opening and closing hours."
                    else -> null
                }
            }
        }
        return formError == null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("add_facility_screen")
    ) {
        // Header + Step Indicator
        Text(
            text = if (editingFac != null) "Edit Sports Ground" else "Register Sports Ground",
            fontWeight = FontWeight.Black,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Step ${currentStep + 1} of 3 • ${stepTitles[currentStep]}",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = PlayGreenDark
        )

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { (currentStep + 1) / 3f },
            color = PlayGreen,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            stepTitles.forEachIndexed { index, title ->
                val isCurrent = index == currentStep
                val isCompleted = index < currentStep
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isCurrent -> PlayNavy
                        isCompleted -> PlayGreen.copy(alpha = 0.16f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            if (index < currentStep || validateCurrentStep()) {
                                currentStep = index
                            }
                        }
                ) {
                    Text(
                        text = "${index + 1}. ${title.substringBefore(" ")}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isCurrent -> Color.White
                            isCompleted -> PlayGreenDark
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(
            targetState = currentStep,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "FacilityWizardStep"
        ) { step ->
            Column(modifier = Modifier.fillMaxWidth()) {
                when (step) {
                    0 -> {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; formError = null },
                            label = { Text("Ground / Turf Name *") },
                            placeholder = { Text("e.g. Apex Arena or CMRIT Turf") },
                            leadingIcon = { Icon(Icons.Filled.Storefront, contentDescription = null, tint = PlayGreenDark) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("facility_name_input")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text("SUPPORTED SPORTS *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlayGreenDark)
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

                        // Facility Photo Upload / Preview
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Image, contentDescription = null, tint = PlayGreenDark, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ground Photo", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (imageUrl.isNotBlank()) {
                                            IconButton(
                                                onClick = { imageUrl = "" },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = "Clear photo", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { imagePickerLauncher.launch("image/*") },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = PlayGreenDark, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Upload Photo", fontSize = 11.sp, color = PlayGreenDark, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                if (imageUrl.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    AsyncImage(
                                        model = imageUrl,
                                        contentDescription = "Facility preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = if (imageUrl.startsWith("data:image")) "(Uploaded Photo Attached)" else imageUrl,
                                    onValueChange = { if (!it.startsWith("(Uploaded Photo")) imageUrl = it },
                                    label = { Text("Or Paste Image URL") },
                                    placeholder = { Text("https://...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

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

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Ground Details & Description") },
                            placeholder = { Text("e.g. FIFA-grade artificial turf with floodlights and parking.") },
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("facility_desc_input")
                        )
                    }

                    1 -> {
                        OutlinedTextField(
                            value = area,
                            onValueChange = { area = it; formError = null },
                            label = { Text("Area / Locality *") },
                            placeholder = { Text("e.g. Kundalahalli, Bangalore") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("facility_area_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it; formError = null },
                            label = { Text("Street Address *") },
                            placeholder = { Text("e.g. #132 AECS Layout, IT Park Road") },
                            leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null, tint = PlayGreenDark) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("facility_address_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = contactPhone,
                            onValueChange = { contactPhone = it },
                            label = { Text("Manager Contact Phone") },
                            placeholder = { Text("+91 98765 43210") },
                            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = PlayGreenDark) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("facility_phone_input")
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text("FACILITY AMENITIES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlayGreenDark)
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
                    }

                    2 -> {
                        OutlinedTextField(
                            value = priceStr,
                            onValueChange = { priceStr = it.filter { ch -> ch.isDigit() }; formError = null },
                            label = { Text("Default Hourly Price (₹) *") },
                            placeholder = { Text("1200") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("facility_price_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = openTime,
                                onValueChange = { openTime = it },
                                label = { Text("Open Time (HH:MM)") },
                                leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null, tint = PlayGreenDark, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = closeTime,
                                onValueChange = { closeTime = it },
                                label = { Text("Close Time (HH:MM)") },
                                leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null, tint = PlayGreenDark, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text("SLOT DURATION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlayGreenDark)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30, 60, 90).forEach { mins ->
                                FilterChip(
                                    selected = slotDuration == mins,
                                    onClick = { slotDuration = mins },
                                    label = { Text("$mins mins") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PlayNavy,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isActive) "Facility Active & Open for Bookings" else "Facility Paused / Hidden",
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) PlayGreenDark else Color(0xFFB45309)
                                    )
                                    Text(
                                        text = if (isActive) "Players can discover this ground and request slots." else "Hidden from player discovery until reactivated.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = isActive,
                                    onCheckedChange = { isActive = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = PlayNavyDark,
                                        checkedTrackColor = PlayGreen
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Summary Preview Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = PlayNavy),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("SUMMARY PREVIEW", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlayGreen, letterSpacing = 1.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(name.ifBlank { "New Sports Ground" }, fontWeight = FontWeight.Black, fontSize = 17.sp, color = Color.White)
                                Text(
                                    "${area.ifBlank { "Area" }} • ₹${priceStr.ifBlank { "1200" }}/hr • $openTime–$closeTime (${slotDuration}m slots)",
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8)
                                )
                                Text(
                                    "Sports: ${selectedSports.joinToString(", ")}",
                                    fontSize = 12.sp,
                                    color = PlayGreen
                                )
                            }
                        }
                    }
                }
            }
        }

        if (formError != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = Color(0xFFFEE2E2),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = formError ?: "",
                    color = Color(0xFF991B1B),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Wizard Step Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (currentStep > 0) {
                OutlinedButton(
                    onClick = { currentStep -= 1; formError = null },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Back", fontWeight = FontWeight.Bold)
                }
            }

            if (currentStep < 2) {
                Button(
                    onClick = {
                        if (validateCurrentStep()) {
                            currentStep += 1
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PlayNavy),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Next", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = PlayGreen, modifier = Modifier.size(16.dp))
                }
            } else {
                Button(
                    onClick = {
                        if (!validateCurrentStep()) return@Button
                        val price = priceStr.toLongOrNull() ?: return@Button
                        viewModel.saveFacility(
                            name = name.trim(),
                            sports = selectedSports.joinToString(","),
                            address = address.trim(),
                            area = area.trim(),
                            priceRupees = price,
                            slotDurationMinutes = slotDuration,
                            openTime = openTime.trim(),
                            closeTime = closeTime.trim(),
                            amenities = selectedAmenities.joinToString(","),
                            isIndoor = isIndoor,
                            contactPhone = contactPhone.trim(),
                            description = description.ifBlank { "High-grade community sports venue with modern amenities." },
                            imageUrl = imageUrl.trim(),
                            isActive = isActive
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_facility_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = PlayNavyDark, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (editingFac != null) "Save Changes" else "Publish Ground",
                        color = PlayNavyDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
