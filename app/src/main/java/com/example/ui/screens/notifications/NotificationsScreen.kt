package com.example.ui.screens.notifications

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.InAppNotificationEntity
import com.example.ui.navigation.Screen
import com.example.ui.theme.CampusBackground
import com.example.ui.theme.CampusBorder
import com.example.ui.theme.CampusInk
import com.example.ui.theme.CampusPrimary
import com.example.ui.theme.CampusPrimaryTint
import com.example.ui.theme.CampusSurfaceLavender
import com.example.ui.theme.CampusTextMuted
import com.example.ui.theme.PlayGreenDark
import com.example.ui.viewmodel.PlayLoopViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsScreen(
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    val notifications by viewModel.notifications.collectAsState()
    val unreadCount by viewModel.unreadNotificationsCount.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val allPlayers by viewModel.allPlayers.collectAsState()
    val openGames by viewModel.openGames.collectAsState()
    var selectedFilter by remember { mutableStateOf("ALL") }
    var ratingDialogSessionRef by remember { mutableStateOf<String?>(null) }

    val rateablePlayers = remember(allPlayers, currentUser) {
        val playersOnly = allPlayers.filter { it.id != currentUser?.id && it.role != "OWNER" }
        playersOnly.ifEmpty { allPlayers.filter { it.id != currentUser?.id } }
    }

    LaunchedEffect(currentUser?.id) {
        if (currentUser != null) {
            while (true) {
                viewModel.refreshData(showMessage = false)
                delay(10_000L)
            }
        }
    }

    val uid = currentUser?.id ?: ""
    val incomingNotifications = remember(notifications, uid) {
        notifications.filter { it.userId == uid }
    }
    val outgoingInvitesAndRequests = remember(notifications, uid) {
        notifications.filter {
            it.senderId == uid &&
                it.userId != uid &&
                it.type in listOf("INVITATION", "JOIN_REQUEST")
        }
    }

    val filteredList = remember(incomingNotifications, outgoingInvitesAndRequests, notifications, selectedFilter) {
        when (selectedFilter) {
            "UNREAD" -> incomingNotifications.filter { !it.isRead }
            "INCOMING" -> incomingNotifications.filter {
                it.type in listOf("JOIN_REQUEST", "INVITATION") || (currentUser?.role == "OWNER" && it.type == "BOOKING")
            }
            "SENT" -> outgoingInvitesAndRequests
            "REQUESTS" -> (incomingNotifications.filter { it.type in listOf("JOIN_REQUEST", "INVITATION", "APPROVAL", "DECLINE") } + outgoingInvitesAndRequests).distinctBy { it.id }
            "BOOKING" -> incomingNotifications.filter { it.type == "BOOKING" }
            "PAYMENTS" -> incomingNotifications.filter { it.type in listOf("PAYMENT", "RATING_REMINDER") }
            else -> incomingNotifications
        }
    }

    // Group notifications into Instagram-style Activity sections
    val groupedSections = remember(filteredList, selectedFilter, uid) {
        if (selectedFilter == "SENT") {
            if (filteredList.isEmpty()) emptyList() else listOf("Sent Invitations & Requests" to filteredList)
        } else {
            val order = listOf("Incoming Requests & Invites", "Activity Updates", "Turf Bookings", "Cost Splits & Ratings", "System Updates")
            val map = filteredList.groupBy { notif ->
                when (notif.type) {
                    "JOIN_REQUEST", "INVITATION" -> "Incoming Requests & Invites"
                    "APPROVAL", "DECLINE" -> "Activity Updates"
                    "BOOKING" -> "Turf Bookings"
                    "PAYMENT", "RATING_REMINDER" -> "Cost Splits & Ratings"
                    else -> "System Updates"
                }
            }
            order.mapNotNull { title ->
                val items = map[title]
                if (items.isNullOrEmpty()) null else title to items
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CampusBackground)
            .padding(horizontal = 16.dp)
            .testTag("notifications_screen")
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // CampusX Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Notifications",
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    color = CampusInk
                )
                Text(
                    text = if (unreadCount > 0) "$unreadCount unread updates & requests" else "You're all caught up!",
                    fontSize = 12.sp,
                    color = if (unreadCount > 0) CampusPrimary else CampusTextMuted,
                    fontWeight = if (unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal
                )
            }

            if (unreadCount > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CampusPrimaryTint,
                    modifier = Modifier
                        .clickable { viewModel.markAllNotificationsAsRead() }
                        .testTag("mark_all_read_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.DoneAll,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = CampusPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Mark all read",
                            color = CampusPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Activity Pill Filter Chips
        val pendingIncomingCount = incomingNotifications.count {
            it.requestStatus == "PENDING" && (it.type in listOf("JOIN_REQUEST", "INVITATION") || (currentUser?.role == "OWNER" && it.type == "BOOKING"))
        }
        val filters = listOf(
            "ALL" to "All",
            "INCOMING" to if (pendingIncomingCount > 0) "Incoming ($pendingIncomingCount)" else "Incoming",
            "SENT" to if (outgoingInvitesAndRequests.isNotEmpty()) "Sent (${outgoingInvitesAndRequests.size})" else "Sent",
            "UNREAD" to "Unread",
            "REQUESTS" to "All Requests",
            "BOOKING" to "Bookings",
            "PAYMENTS" to "Ratings"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { (key, label) ->
                val isSelected = selectedFilter == key
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) CampusPrimary else Color.White,
                    border = BorderStroke(1.dp, if (isSelected) CampusPrimary else CampusBorder),
                    modifier = Modifier
                        .clickable { selectedFilter = key }
                        .testTag("filter_chip_$key")
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else CampusInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(CampusPrimaryTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = CampusPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No notifications here yet",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = CampusInk
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Squad join requests, team invites, turf bookings, and cost split updates appear here.",
                        fontSize = 13.sp,
                        color = CampusTextMuted,
                        modifier = Modifier.padding(horizontal = 32.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                groupedSections.forEach { (sectionTitle, sectionItems) ->
                    item(key = "header_$sectionTitle") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sectionTitle.uppercase(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CampusTextMuted,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "${sectionItems.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = CampusPrimary
                            )
                        }
                    }

                    items(sectionItems, key = { it.id }) { notif ->
                        val isOutgoing = notif.senderId == uid && notif.userId != uid
                        val linkedGame = openGames.find { it.id == notif.referenceId }
                        val recipientDisplayName = allPlayers.find { it.id == notif.userId }?.displayName
                        CampusXNotificationCard(
                            notification = notif,
                            isOwner = currentUser?.role == "OWNER",
                            isOutgoing = isOutgoing,
                            recipientName = recipientDisplayName,
                            gameContextText = linkedGame?.let { "${it.sport} • ${it.date} ${it.startTime} • ${it.confirmedPlayersCount}/${it.maxPlayers} squad" },
                            onCardClick = {
                                viewModel.markNotificationAsRead(notif.id)
                                when (notif.type) {
                                    "BOOKING" -> {
                                        if (currentUser?.role == "OWNER") {
                                            viewModel.navigateTo(Screen.OwnerDashboard)
                                        } else {
                                            viewModel.navigateTo(Screen.MyBookings)
                                        }
                                    }
                                    "JOIN_REQUEST", "INVITATION", "APPROVAL", "DECLINE", "PAYMENT" -> {
                                        if (!notif.referenceId.isNullOrBlank()) {
                                            viewModel.selectGame(notif.referenceId)
                                        } else {
                                            viewModel.navigateTo(Screen.FindGames)
                                        }
                                    }
                                    "RATING_REMINDER" -> {
                                        if (rateablePlayers.isNotEmpty()) {
                                            ratingDialogSessionRef = notif.referenceId ?: "session_${notif.id}"
                                        } else if (!notif.referenceId.isNullOrBlank()) {
                                            viewModel.selectGame(notif.referenceId)
                                        } else {
                                            viewModel.navigateTo(Screen.PlayerProfile)
                                        }
                                    }
                                    else -> {
                                        if (!notif.referenceId.isNullOrBlank()) {
                                            viewModel.selectGame(notif.referenceId)
                                        }
                                    }
                                }
                            },
                            onAccept = {
                                val refId = notif.referenceId ?: return@CampusXNotificationCard
                                if (notif.type == "BOOKING" && currentUser?.role == "OWNER") {
                                    viewModel.markNotificationAsRead(notif.id)
                                    viewModel.updateOwnerBookingStatus(refId, "CONFIRMED")
                                } else if (notif.type == "JOIN_REQUEST" && !notif.senderId.isNullOrBlank()) {
                                    viewModel.respondToJoinRequestFromNotification(
                                        notificationId = notif.id,
                                        gameId = refId,
                                        memberUserId = notif.senderId,
                                        accept = true
                                    )
                                } else if (notif.type == "INVITATION") {
                                    viewModel.respondToInvitation(notif.id, refId, true)
                                }
                            },
                            onDecline = {
                                val refId = notif.referenceId ?: return@CampusXNotificationCard
                                if (notif.type == "BOOKING" && currentUser?.role == "OWNER") {
                                    viewModel.markNotificationAsRead(notif.id)
                                    viewModel.updateOwnerBookingStatus(refId, "CANCELLED")
                                } else if (notif.type == "JOIN_REQUEST" && !notif.senderId.isNullOrBlank()) {
                                    viewModel.respondToJoinRequestFromNotification(
                                        notificationId = notif.id,
                                        gameId = refId,
                                        memberUserId = notif.senderId,
                                        accept = false
                                    )
                                } else if (notif.type == "INVITATION") {
                                    viewModel.respondToInvitation(notif.id, refId, false)
                                }
                            },
                            onOpenTeamChat = {
                                val gameId = notif.referenceId
                                if (!gameId.isNullOrBlank()) {
                                    viewModel.markNotificationAsRead(notif.id)
                                    viewModel.openGameChat(gameId)
                                }
                            },
                            onRatePlayers = {
                                viewModel.markNotificationAsRead(notif.id)
                                ratingDialogSessionRef = notif.referenceId ?: "session_${notif.id}"
                            }
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (ratingDialogSessionRef != null) {
        val sessionId = ratingDialogSessionRef!!
        var selectedPlayerId by remember(sessionId, rateablePlayers) {
            mutableStateOf(rateablePlayers.firstOrNull()?.id ?: "")
        }
        var skillStars by remember(sessionId) { mutableIntStateOf(5) }
        var punctualityStars by remember(sessionId) { mutableIntStateOf(5) }
        var sportsmanshipStars by remember(sessionId) { mutableIntStateOf(5) }
        var feedback by remember(sessionId) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { ratingDialogSessionRef = null },
            title = {
                Text("Rate Fellow Players ★", fontWeight = FontWeight.Bold)
            },
            text = {
                if (rateablePlayers.isEmpty()) {
                    Text(
                        text = "No other players available to rate yet.",
                        fontSize = 13.sp,
                        color = CampusTextMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Select a player to review so their reliability and skill profile improve:",
                            fontSize = 12.sp,
                            color = CampusTextMuted
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rateablePlayers.forEach { player ->
                                val isPicked = player.id == selectedPlayerId
                                Surface(
                                    color = if (isPicked) CampusPrimary else CampusPrimaryTint,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.clickable { selectedPlayerId = player.id }
                                ) {
                                    Text(
                                        text = player.displayName,
                                        color = if (isPicked) Color.White else CampusPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        RatingStarsRow("Skill Level", skillStars) { skillStars = it }
                        RatingStarsRow("Punctuality", punctualityStars) { punctualityStars = it }
                        RatingStarsRow("Sportsmanship", sportsmanshipStars) { sportsmanshipStars = it }

                        OutlinedTextField(
                            value = feedback,
                            onValueChange = { feedback = it },
                            label = { Text("Feedback (optional)", fontSize = 12.sp) },
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                val targetPlayer = rateablePlayers.find { it.id == selectedPlayerId }
                Button(
                    onClick = {
                        if (targetPlayer != null) {
                            viewModel.submitTeammateRating(
                                gameId = sessionId,
                                toUserId = targetPlayer.id,
                                toUserName = targetPlayer.displayName,
                                skillStars = skillStars,
                                punctualityStars = punctualityStars,
                                sportsmanshipStars = sportsmanshipStars,
                                reviewText = feedback.ifBlank { "Great sportsmanship on the field!" }
                            )
                            ratingDialogSessionRef = null
                        }
                    },
                    enabled = targetPlayer != null,
                    colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary)
                ) {
                    Text("Submit Rating", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { ratingDialogSessionRef = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun RatingStarsRow(
    label: String,
    stars: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CampusInk)
        Row(verticalAlignment = Alignment.CenterVertically) {
            (1..5).forEach { n ->
                IconButton(
                    onClick = { onSelect(n) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "$n stars",
                        tint = if (n <= stars) Color(0xFFF59E0B) else Color(0xFFCBD5E1),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CampusXNotificationCard(
    notification: InAppNotificationEntity,
    isOwner: Boolean = false,
    isOutgoing: Boolean = false,
    recipientName: String? = null,
    gameContextText: String? = null,
    onCardClick: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onOpenTeamChat: () -> Unit,
    onRatePlayers: () -> Unit
) {
    val isActionableRequest = !isOutgoing && (
        (notification.type == "JOIN_REQUEST" && !notification.senderId.isNullOrBlank() && !notification.referenceId.isNullOrBlank()) ||
            (notification.type == "INVITATION" && !notification.referenceId.isNullOrBlank()) ||
            (isOwner && notification.type == "BOOKING" && !notification.referenceId.isNullOrBlank())
        )

    val (icon, iconColor, bgColor) = when (notification.type) {
        "JOIN_REQUEST", "INVITATION" -> Triple(Icons.Filled.PersonAdd, CampusPrimary, CampusPrimaryTint)
        "APPROVAL" -> Triple(Icons.Filled.CheckCircle, Color(0xFF16A34A), Color(0xFFDCFCE7))
        "DECLINE" -> Triple(Icons.Filled.Close, Color(0xFFEF4444), Color(0xFFFEE2E2))
        "BOOKING" -> Triple(Icons.Filled.ConfirmationNumber, Color(0xFF059669), Color(0xFFD1FAE5))
        "PAYMENT" -> Triple(Icons.Filled.Payments, Color(0xFF0EA5E9), Color(0xFFE0F2FE))
        "RATING_REMINDER" -> Triple(Icons.Filled.Star, Color(0xFFF59E0B), Color(0xFFFEF3C7))
        else -> Triple(Icons.Filled.Groups, CampusPrimary, CampusSurfaceLavender)
    }

    val timeFormatted = remember(notification.createdAt) {
        val diffMins = (System.currentTimeMillis() - notification.createdAt) / 60000L
        when {
            diffMins < 1 -> "Just now"
            diffMins < 60 -> "${diffMins}m ago"
            diffMins < 1440 -> "${diffMins / 60}h ago"
            else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(notification.createdAt))
        }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (!notification.isRead) CampusSurfaceLavender else Color.White
        ),
        border = BorderStroke(
            width = if (!notification.isRead) 1.2.dp else 1.dp,
            color = if (!notification.isRead) CampusPrimary.copy(alpha = 0.35f) else CampusBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (!notification.isRead) 2.dp else 0.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
            .testTag("notification_card_${notification.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // CampusX Avatar / Icon Container with unread dot
                Box(modifier = Modifier.size(46.dp)) {
                    if (!notification.senderName.isNullOrBlank() &&
                        notification.type in listOf("JOIN_REQUEST", "INVITATION", "APPROVAL")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(CampusPrimaryTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = notification.senderName.take(2).uppercase(),
                                color = CampusPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (!notification.isRead) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(CampusPrimary)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = notification.title,
                            fontWeight = if (!notification.isRead) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = CampusInk,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = timeFormatted,
                            fontSize = 11.sp,
                            color = CampusTextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = notification.message,
                        fontSize = 12.5.sp,
                        color = CampusTextMuted,
                        lineHeight = 18.sp
                    )

                    if (!gameContextText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = CampusPrimaryTint.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = gameContextText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CampusPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (isOutgoing) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val targetLabel = if (!recipientName.isNullOrBlank()) "Sent to $recipientName" else "Sent Invitation"
                    Text(
                        text = targetLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CampusTextMuted
                    )
                    Surface(
                        color = when (notification.requestStatus) {
                            "ACCEPTED" -> Color(0xFFDCFCE7)
                            "DECLINED" -> Color(0xFFFEE2E2)
                            else -> Color(0xFFFEF3C7)
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = when (notification.requestStatus) {
                                "ACCEPTED" -> "✓ Accepted"
                                "DECLINED" -> "✕ Declined"
                                else -> "⏳ Pending"
                            },
                            color = when (notification.requestStatus) {
                                "ACCEPTED" -> PlayGreenDark
                                "DECLINED" -> Color(0xFF991B1B)
                                else -> Color(0xFF92400E)
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            } else if (isActionableRequest) {
                Spacer(modifier = Modifier.height(10.dp))
                when (notification.requestStatus) {
                    "PENDING" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onAccept,
                                colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("notif_accept_${notification.id}")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when (notification.type) {
                                        "INVITATION" -> "Accept & Join"
                                        "BOOKING" -> "Confirm Booking"
                                        else -> "Accept"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            OutlinedButton(
                                onClick = onDecline,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CampusBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("notif_decline_${notification.id}")
                            ) {
                                Text(
                                    text = "Decline",
                                    color = CampusTextMuted,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    "ACCEPTED" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color(0xFFDCFCE7),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "✓ Accepted • Added to Squad",
                                    color = PlayGreenDark,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            TextButton(onClick = onOpenTeamChat) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = null,
                                    tint = CampusPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Team Chat",
                                    color = CampusPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    "DECLINED" -> {
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Request Declined",
                                color = CampusTextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            } else if (notification.type == "RATING_REMINDER") {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onRatePlayers,
                        colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Rate Players",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else if (notification.type == "APPROVAL" && !notification.referenceId.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        color = CampusPrimaryTint,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clickable { onOpenTeamChat() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                tint = CampusPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Open Team Chat",
                                color = CampusPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
