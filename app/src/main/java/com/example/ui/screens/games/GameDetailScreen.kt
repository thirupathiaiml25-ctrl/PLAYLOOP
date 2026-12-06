package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameMemberEntity
import com.example.ui.theme.CampusBorder
import com.example.ui.theme.CampusInk
import com.example.ui.theme.CampusPrimary
import com.example.ui.theme.CampusPrimaryTint
import com.example.ui.theme.CampusSurfaceLavender
import com.example.ui.theme.CampusTextMuted
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark
import com.example.ui.viewmodel.PlayLoopViewModel

@Composable
fun GameDetailScreen(
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    val game by viewModel.selectedGame.collectAsState()
    val members by viewModel.selectedGameMembers.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val allPlayers by viewModel.allPlayers.collectAsState()
    val notifications by viewModel.notifications.collectAsState()

    var showRatingDialogForMember by remember { mutableStateOf<GameMemberEntity?>(null) }
    var ratingStars by remember { mutableStateOf(5) }
    var ratingFeedback by remember { mutableStateOf("Great teammate, punctual and excellent sportsmanship!") }
    var showInviteDialog by remember { mutableStateOf(false) }

    if (game == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Game not found", color = MaterialTheme.colorScheme.onBackground)
        }
        return
    }

    val g = game!!
    val isCreator = currentUser?.id == g.creatorId
    val confirmedMembers = members.filter { it.requestStatus == "ACCEPTED" }
    val pendingRequests = members.filter { it.requestStatus == "PENDING" }
    val currentMemberRecord = members.find { it.userId == currentUser?.id }
    val isApprovedMember = isCreator || currentMemberRecord?.requestStatus == "ACCEPTED"

    val chatFlow = remember(g.id) { viewModel.getChatMessages(g.id) }
    val chatMessages by chatFlow.collectAsState()

    // Transparent cost splitting formula:
    // Integer paise calculations to avoid floating point issues
    val totalCostPaise = g.totalCostPaise
    val confirmedCount = confirmedMembers.size.coerceAtLeast(1)
    val splitPaisePerPlayer = totalCostPaise / confirmedCount
    val totalCostRupees = totalCostPaise / 100
    val splitRupeesPerPlayer = splitPaisePerPlayer / 100
    val remainderPaise = totalCostPaise % confirmedCount

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("game_detail_screen")
    ) {
        // Game Header Card
        Card(
            colors = CardDefaults.cardColors(containerColor = PlayNavy),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = g.title,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = PlayGreen, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(g.facilityName, fontSize = 13.sp, color = Color(0xFF94A3B8))
                        }
                    }

                    Surface(
                        color = when {
                            g.status == "COMPLETED" -> Color(0xFF38BDF8)
                            g.openPositions > 0 -> PlayGreen
                            else -> Color(0xFFF59E0B)
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = when {
                                g.status == "COMPLETED" -> "COMPLETED"
                                g.openPositions > 0 -> "${g.openPositions} SPOTS LEFT"
                                else -> "ROSTER FULL"
                            },
                            color = PlayNavyDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Date: ${g.date}", fontSize = 13.sp, color = Color.White)
                    Text("Time: ${g.startTime} - ${g.endTime}", fontSize = 13.sp, color = PlayGreen)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${g.sport} • Skill: ${g.skillLevel} • Captain: ${g.creatorName}",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = g.description,
                    fontSize = 13.sp,
                    color = Color(0xFFE2E8F0)
                )

                if (isApprovedMember) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.openGameChat(g.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_team_chat_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Team Chat (${chatMessages.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        if (g.openPositions > 0 && g.status != "COMPLETED") {
                            OutlinedButton(
                                onClick = { showInviteDialog = true },
                                border = BorderStroke(1.dp, PlayGreen),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("invite_teammate_button")
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = PlayGreen, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Invite", color = PlayGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Transparent Cost-Sharing Breakdown Card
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
                        Icon(Icons.Filled.Payments, contentDescription = null, tint = PlayGreenDark)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Transparent Cost Splitting",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Total ÷ Confirmed",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Total Ground Fee", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("₹$totalCostRupees", fontWeight = FontWeight.Black, fontSize = 18.sp, color = PlayNavy)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Confirmed Squad", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$confirmedCount / ${g.maxPlayers}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Share / Player", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("₹$splitRupeesPerPlayer", fontWeight = FontWeight.Black, fontSize = 18.sp, color = PlayGreenDark)
                    }
                }

                if (remainderPaise > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Note: Remaining ${remainderPaise} paise rounded down for equal split.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // SquadFill Banner when team needs more players
        if (g.openPositions > 0 && g.status != "COMPLETED") {
            Card(
                colors = CardDefaults.cardColors(containerColor = CampusSurfaceLavender),
                border = BorderStroke(1.dp, CampusBorder),
                shape = RoundedCornerShape(14.dp),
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
                            text = "SquadFill • ${g.openPositions} spot${if (g.openPositions == 1) "" else "s"} open",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = CampusPrimary
                        )
                        Text(
                            text = if (isApprovedMember) "Invite nearby athletes so the match can kick off with a full squad."
                            else "Spots available! Request to join or get invited by the captain.",
                            fontSize = 12.sp,
                            color = CampusTextMuted
                        )
                    }
                    if (isApprovedMember) {
                        Button(
                            onClick = { showInviteDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Invite", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // CampusX Friend-Request-Style Approval Panel (Pending Join Requests)
        if (isCreator && pendingRequests.isNotEmpty()) {
            Text(
                text = "Squad Join Requests (${pendingRequests.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = CampusInk
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pendingRequests.forEach { req ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CampusSurfaceLavender),
                        border = BorderStroke(1.dp, CampusBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(CampusPrimaryTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = req.userName.take(2).uppercase(),
                                        color = CampusPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.userName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CampusInk)
                                    Text(
                                        "Skill: ${req.skillLevel} • Wants to join squad",
                                        fontSize = 12.sp,
                                        color = CampusTextMuted
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.respondToJoinRequest(req.userId, accept = true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .testTag("accept_request_${req.userId}")
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Accept", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }

                                OutlinedButton(
                                    onClick = { viewModel.respondToJoinRequest(req.userId, accept = false) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CampusBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .testTag("decline_request_${req.userId}")
                                ) {
                                    Text("Decline", color = CampusTextMuted, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Confirmed Teammates List
        Text(
            text = "Confirmed Roster (${confirmedMembers.size}/${g.maxPlayers})",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            confirmedMembers.forEach { member ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (member.role == "CREATOR") CampusPrimary else PlayNavy),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = member.userName.firstOrNull()?.uppercase() ?: "P",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(member.userName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    if (member.role == "CREATOR") {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = CampusPrimaryTint,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                "CAPTAIN",
                                                color = CampusPrimary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "Skill: ${member.skillLevel} • Split: ₹$splitRupeesPerPlayer",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val isPaid = member.paymentStatus == "PAID"
                            Surface(
                                color = if (isPaid) PlayGreen.copy(alpha = 0.15f) else Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clickable {
                                    if (isCreator || member.userId == currentUser?.id) {
                                        viewModel.toggleMemberPaymentStatus(g.id, member.userId, isPaid)
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isPaid) Icons.Filled.CheckCircle else Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = if (isPaid) PlayGreenDark else Color(0xFF64748B),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isPaid) "Paid ₹$splitRupeesPerPlayer" else "Mark Paid",
                                        color = if (isPaid) PlayGreenDark else Color(0xFF64748B),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (member.userId != currentUser?.id) {
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(onClick = { showRatingDialogForMember = member }) {
                                    Icon(Icons.Filled.Star, contentDescription = "Rate", tint = Color(0xFFF59E0B), modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Action Buttons
        if (currentMemberRecord == null || currentMemberRecord.requestStatus == "REJECTED") {
            Button(
                onClick = { viewModel.requestJoinCurrentGame() },
                colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary),
                shape = RoundedCornerShape(12.dp),
                enabled = g.openPositions > 0 && g.status != "COMPLETED",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("request_join_button")
            ) {
                Text(
                    text = if (g.openPositions > 0) "Request to Join Squad (Split ₹$splitRupeesPerPlayer)" else "Game Roster Full",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 15.sp
                )
            }
        } else if (currentMemberRecord.requestStatus == "PENDING") {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Your squad request is pending approval from ${g.creatorName}. Team chat unlocks as soon as you're accepted!",
                    color = Color(0xFF92400E),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isCreator && g.status != "COMPLETED") {
                    Button(
                        onClick = { viewModel.completeCurrentGame() },
                        colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("complete_game_button")
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = PlayNavyDark, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mark Match Completed", color = PlayNavyDark, fontWeight = FontWeight.Bold)
                    }
                }

                if (currentMemberRecord.role != "CREATOR") {
                    OutlinedButton(
                        onClick = { viewModel.leaveGame() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("leave_game_button")
                    ) {
                        Text("Leave Game Team", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // Invite Player Dialog (with duplicate invite prevention)
    if (showInviteDialog) {
        val activeMemberIds = members.filter { it.requestStatus == "ACCEPTED" || it.requestStatus == "PENDING" }.map { it.userId }.toSet()
        val pendingInviteUserIds = notifications.filter {
            it.type == "INVITATION" && it.referenceId == g.id && it.requestStatus == "PENDING"
        }.map { it.userId }.toSet()
        val inviteCandidates = allPlayers.filter {
            it.id != currentUser?.id && it.role != "OWNER" && it.id !in activeMemberIds
        }
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            title = { Text("Invite Players to Squad", fontWeight = FontWeight.Bold) },
            text = {
                if (inviteCandidates.isEmpty()) {
                    Text("All registered players are already in this match or have pending requests.", fontSize = 13.sp, color = CampusTextMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        inviteCandidates.take(8).forEach { candidate ->
                            val alreadyInvited = candidate.id in pendingInviteUserIds
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CampusSurfaceLavender,
                                border = BorderStroke(1.dp, CampusBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(candidate.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CampusInk)
                                        Text("${candidate.preferredSports} • ${candidate.skillLevel} • ★ ${candidate.ratingAverage}", fontSize = 11.sp, color = CampusTextMuted)
                                    }
                                    if (alreadyInvited) {
                                        Surface(
                                            color = Color(0xFFFEF3C7),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                "Invited",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF92400E),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                viewModel.invitePlayerToGame(g.id, candidate.id)
                                                showInviteDialog = false
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Invite", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInviteDialog = false }) {
                    Text("Done")
                }
            }
        )
    }

    // Teammate Rating Dialog
    if (showRatingDialogForMember != null) {
        val target = showRatingDialogForMember!!
        AlertDialog(
            onDismissRequest = { showRatingDialogForMember = null },
            title = { Text("Rate Teammate: ${target.userName}", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select Skill & Sportsmanship Rating:")
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1..5).forEach { star ->
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= ratingStars) Color(0xFFF59E0B) else Color(0xFFCBD5E1),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable { ratingStars = star }
                                    .padding(4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = ratingFeedback,
                        onValueChange = { ratingFeedback = it },
                        label = { Text("Teammate Feedback") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitTeammateRating(
                            gameId = g.id,
                            toUserId = target.userId,
                            toUserName = target.userName,
                            skillStars = ratingStars,
                            punctualityStars = 5,
                            sportsmanshipStars = 5,
                            reviewText = ratingFeedback
                        )
                        showRatingDialogForMember = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PlayGreen)
                ) {
                    Text("Submit Review", color = PlayNavyDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRatingDialogForMember = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
