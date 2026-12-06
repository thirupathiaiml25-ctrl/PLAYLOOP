package com.example.ui.screens.chat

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChatMessageEntity
import com.example.ui.navigation.Screen
import com.example.ui.theme.CampusBackground
import com.example.ui.theme.CampusBorder
import com.example.ui.theme.CampusInk
import com.example.ui.theme.CampusPrimary
import com.example.ui.theme.CampusPrimaryDark
import com.example.ui.theme.CampusPrimaryTint
import com.example.ui.theme.CampusSurfaceLavender
import com.example.ui.theme.CampusTextMuted
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayNavyDark
import com.example.ui.viewmodel.PlayLoopViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GameChatScreen(
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    val activeGame by viewModel.activeChatGame.collectAsState()
    val members by viewModel.activeChatMembers.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val openGames by viewModel.openGames.collectAsState()
    val allGameMembers by viewModel.allGameMembers.collectAsState()
    val allChatMessages by viewModel.allChatMessages.collectAsState()

    LaunchedEffect(activeGame?.id) {
        while (true) {
            viewModel.refreshData(showMessage = false)
            delay(5_000L)
        }
    }

    val g = activeGame
    if (g == null) {
        val uid = currentUser?.id ?: ""
        val acceptedGameIds = remember(allGameMembers, uid) {
            allGameMembers
                .filter { it.userId == uid && it.requestStatus == "ACCEPTED" }
                .map { it.gameId }
                .toSet()
        }
        val myChatGames = remember(openGames, acceptedGameIds, uid) {
            openGames.filter { it.creatorId == uid || it.id in acceptedGameIds }
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(CampusBackground)
                .padding(horizontal = 16.dp)
                .testTag("chat_hub_screen")
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Squad Chats",
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                color = CampusInk
            )
            Text(
                text = "Team conversations for matches you've hosted or joined",
                fontSize = 12.sp,
                color = CampusTextMuted
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (myChatGames.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, CampusBorder),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(CampusPrimaryTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = null,
                                    tint = CampusPrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No Squad Chats Yet",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = CampusInk
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Host an open game or join a squad to unlock team chat and coordinate arrival & cost split.",
                                fontSize = 12.5.sp,
                                color = CampusTextMuted
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.navigateTo(Screen.FindGames) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Find Games", color = CampusPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Button(
                                    onClick = { viewModel.startCreateNewGame() },
                                    colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Create Match", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(myChatGames, key = { it.id }) { gameItem ->
                        val lastMsg = allChatMessages.firstOrNull { it.gameId == gameItem.id }
                        val timeText = remember(lastMsg?.timestamp) {
                            lastMsg?.let { SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.timestamp)) } ?: ""
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, CampusBorder),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openGameChat(gameItem.id) }
                                .testTag("chat_thread_${gameItem.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(CampusPrimaryTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.SportsScore,
                                        contentDescription = null,
                                        tint = CampusPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = gameItem.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = CampusInk,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (timeText.isNotBlank()) {
                                            Text(timeText, fontSize = 10.5.sp, color = CampusTextMuted)
                                        }
                                    }
                                    Text(
                                        text = "${gameItem.sport} • ${gameItem.facilityName} • ${gameItem.date}",
                                        fontSize = 11.sp,
                                        color = CampusPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = lastMsg?.let { "${it.senderName}: ${it.messageText}" }
                                            ?: "Tap to open squad chat (${gameItem.confirmedPlayersCount}/${gameItem.maxPlayers})",
                                        fontSize = 12.sp,
                                        color = CampusTextMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
        return
    }

    val chatFlow = remember(g.id) { viewModel.getChatMessages(g.id) }
    val messages by chatFlow.collectAsState()
    val listState = rememberLazyListState()
    var messageInput by remember { mutableStateOf("") }

    val confirmedMembers = members.filter { it.requestStatus == "ACCEPTED" }
    val isApprovedMember = currentUser?.id == g.creatorId ||
        confirmedMembers.any { it.userId == currentUser?.id }
    val splitRupees = g.totalCostPaise / confirmedMembers.size.coerceAtLeast(1) / 100

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CampusBackground)
            .testTag("game_chat_screen")
    ) {
        // CampusX-Style Match Squad Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(CampusPrimaryDark, CampusPrimary)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.closeActiveChatRoom() },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "All chats",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = g.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${g.facilityName} • ${g.date} ${g.startTime} • ${confirmedMembers.size}/${g.maxPlayers} Squad • ₹$splitRupees each",
                        color = Color(0xFFE7E2F6),
                        fontSize = 11.sp
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable { viewModel.selectGame(g.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Groups,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Roster",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (!isApprovedMember) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CampusBorder),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(CampusPrimaryTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = CampusPrimary)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Squad Chat is Members-Only",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = CampusInk
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Once your join request is approved by ${g.creatorName}, you can chat with teammates and coordinate arrival & split.",
                            fontSize = 13.sp,
                            color = CampusTextMuted
                        )
                    }
                }
            }
        } else {
            // Messages Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Spacer(modifier = Modifier.height(8.dp)) }

                items(messages, key = { it.id }) { msg ->
                    ChatBubbleItem(
                        message = msg,
                        isMine = msg.senderId == currentUser?.id
                    )
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }

            // Quick-Reply Chips
            val quickReplies = listOf(
                "On my way! 🏃",
                "Reached the turf 🏟️",
                "Split paid ✅",
                "Bringing gear ⚽"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickReplies.forEach { reply ->
                    Surface(
                        color = CampusSurfaceLavender,
                        border = BorderStroke(1.dp, CampusBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable {
                            viewModel.sendChatMessage(g.id, reply)
                        }
                    ) {
                        Text(
                            text = reply,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CampusPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Message Input Composer
            Surface(
                color = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        placeholder = { Text("Message your squad...", fontSize = 13.sp, color = CampusTextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CampusPrimary,
                            unfocusedBorderColor = CampusBorder,
                            focusedContainerColor = CampusBackground,
                            unfocusedContainerColor = CampusBackground
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (messageInput.isNotBlank()) {
                                viewModel.sendChatMessage(g.id, messageInput)
                                messageInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(CampusPrimary)
                            .testTag("chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessageEntity,
    isMine: Boolean
) {
    val timeStr = remember(message.timestamp) {
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(message.timestamp))
    }

    if (message.senderId == "system") {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = CampusSurfaceLavender,
                border = BorderStroke(1.dp, CampusBorder),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = message.messageText,
                    fontSize = 11.5.sp,
                    color = CampusPrimary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMine) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(CampusPrimaryTint),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = message.senderName.take(1).uppercase(),
                    color = CampusPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }

        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            if (!isMine) {
                Text(
                    text = message.senderName,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = CampusTextMuted,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )
            }

            Surface(
                color = if (isMine) CampusPrimary else Color.White,
                border = if (isMine) null else BorderStroke(1.dp, CampusBorder),
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isMine) 16.dp else 4.dp,
                    bottomEnd = if (isMine) 4.dp else 16.dp
                ),
                modifier = Modifier.widthIn(max = 270.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = message.messageText,
                        color = if (isMine) Color.White else CampusInk,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = timeStr,
                        color = if (isMine) Color.White.copy(alpha = 0.72f) else CampusTextMuted,
                        fontSize = 9.5.sp,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}
