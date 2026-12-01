package com.example.ui.screens.games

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
fun CreateGameScreen(
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    val facilities by viewModel.allFacilities.collectAsState()
    val draftBooking by viewModel.draftGameBooking.collectAsState()
    val dates = viewModel.availableDates

    var title by remember(draftBooking) {
        mutableStateOf(
            draftBooking?.let { "${it.sport} Squad at ${it.facilityName}" } ?: "Evening Box Cricket Friendly"
        )
    }
    var sport by remember(draftBooking) { mutableStateOf(draftBooking?.sport ?: "Cricket") }
    var selectedFacilityName by remember(draftBooking, facilities) {
        mutableStateOf(draftBooking?.facilityName ?: facilities.firstOrNull()?.name ?: "Skyline Turf Arena")
    }
    var selectedFacilityId by remember(draftBooking, facilities) {
        mutableStateOf(draftBooking?.facilityId ?: facilities.firstOrNull()?.id)
    }
    var date by remember(draftBooking) { mutableStateOf(draftBooking?.date ?: dates.firstOrNull() ?: "2026-12-01") }
    var startTime by remember(draftBooking) { mutableStateOf(draftBooking?.startTime ?: "18:00") }
    var endTime by remember(draftBooking) { mutableStateOf(draftBooking?.endTime ?: "19:00") }
    var maxPlayersStr by remember { mutableStateOf("6") }
    var totalCostStr by remember(draftBooking) {
        mutableStateOf(
            draftBooking?.let { (it.totalAmountPaise / 100).toString() } ?: "1200"
        )
    }
    var skillLevel by remember { mutableStateOf("Intermediate") }
    var description by remember { mutableStateOf("Friendly match under lights. Match ball provided. Looking to split ground fee equally!") }

    val sportsList = listOf("Cricket", "Football", "Badminton", "Basketball", "Tennis", "Volleyball")
    val skillLevels = listOf("Beginner", "Intermediate", "Advanced", "Semi-Pro")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("create_game_screen")
    ) {
        Text(
            text = "Create a New Game",
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Specify game requirements, recruit teammates, and split the booking fee.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Sport Selector
        Text("SPORT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlayGreenDark)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sportsList.forEach { s ->
                val isSelected = sport == s
                FilterChip(
                    selected = isSelected,
                    onClick = { sport = s },
                    label = { Text(s) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlayNavy,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Title
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Game Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("game_title_input")
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Venue / Facility Picker
        Text("VENUE / GROUND", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlayGreenDark)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            facilities.forEach { fac ->
                val isSelected = selectedFacilityId == fac.id
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedFacilityId = fac.id
                        selectedFacilityName = fac.name
                        totalCostStr = (fac.pricePerHourPaise / 100).toString()
                    },
                    label = { Text(fac.name, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlayNavy,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Date & Times
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text("Date (YYYY-MM-DD)") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = startTime,
                onValueChange = { startTime = it },
                label = { Text("Start Time") },
                modifier = Modifier.weight(0.5f)
            )
            OutlinedTextField(
                value = endTime,
                onValueChange = { endTime = it },
                label = { Text("End Time") },
                modifier = Modifier.weight(0.5f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Players & Total Cost in INR
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = maxPlayersStr,
                onValueChange = { maxPlayersStr = it },
                label = { Text("Max Players") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f).testTag("max_players_input")
            )
            OutlinedTextField(
                value = totalCostStr,
                onValueChange = { totalCostStr = it },
                label = { Text("Ground Fee (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f).testTag("total_cost_input")
            )
        }

        // Live calculation display
        val maxPlayers = maxPlayersStr.toIntOrNull() ?: 1
        val totalCost = totalCostStr.toLongOrNull() ?: 0L
        val estimatedPerPlayer = if (maxPlayers > 0) totalCost / maxPlayers else 0L

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Equal Cost Sharing: ₹$estimatedPerPlayer / player when full (Formula: Total Cost ÷ Confirmed Players)",
            fontSize = 12.sp,
            color = PlayGreenDark,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Skill Level
        Text("REQUIRED SKILL LEVEL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlayGreenDark)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            skillLevels.forEach { lvl ->
                val isSelected = skillLevel == lvl
                FilterChip(
                    selected = isSelected,
                    onClick = { skillLevel = lvl },
                    label = { Text(lvl) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PlayNavy,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Description
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Participation Notes / Requirements") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                viewModel.createGame(
                    sport = sport,
                    title = title,
                    facilityId = selectedFacilityId,
                    facilityName = selectedFacilityName,
                    date = date,
                    startTime = startTime,
                    endTime = endTime,
                    maxPlayers = maxPlayers.coerceAtLeast(2),
                    totalCostRupees = totalCost,
                    skillLevel = skillLevel,
                    description = description
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("publish_game_button")
        ) {
            Text("Publish Game & Invite Players", color = PlayNavyDark, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
