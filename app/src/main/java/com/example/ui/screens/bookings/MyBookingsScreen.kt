package com.example.ui.screens.bookings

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingEntity
import com.example.ui.navigation.Screen
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark
import com.example.ui.viewmodel.PlayLoopViewModel

@Composable
fun MyBookingsScreen(
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    val bookings by viewModel.userBookings.collectAsState()
    var bookingToCancel by remember { mutableStateOf<BookingEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("my_bookings_screen")
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "My Bookings & Reservations",
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "View booking references, track reservation status, or create games for booked slots.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (bookings.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.ConfirmationNumber,
                        contentDescription = null,
                        tint = PlayNavyDark.copy(alpha = 0.3f),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No bookings yet", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "Browse sports turfs and reserve a time slot to play.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.navigateTo(Screen.ExploreGrounds) },
                        colors = ButtonDefaults.buttonColors(containerColor = PlayNavy),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Explore Turfs", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(bookings, key = { it.id }) { booking ->
                    BookingCard(
                        booking = booking,
                        onCancelClick = { bookingToCancel = booking },
                        onCreateGameForSlot = {
                            viewModel.startCreateGameFromBooking(booking)
                        }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    // Cancel Booking Dialog
    if (bookingToCancel != null) {
        val bk = bookingToCancel!!
        AlertDialog(
            onDismissRequest = { bookingToCancel = null },
            title = { Text("Cancel Reservation?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Are you sure you want to cancel ${bk.facilityName} (${bk.date} at ${bk.startTime})? The slot will immediately become available to other players.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelUserBooking(bk.id)
                        bookingToCancel = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("confirm_cancel_booking_button")
                ) {
                    Text("Yes, Cancel", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { bookingToCancel = null }) {
                    Text("Keep Reservation")
                }
            }
        )
    }
}

@Composable
fun BookingCard(
    booking: BookingEntity,
    onCancelClick: () -> Unit,
    onCreateGameForSlot: () -> Unit
) {
    val isPending = booking.status == "PENDING"
    val isConfirmed = booking.status == "CONFIRMED"
    val isCompleted = booking.status == "COMPLETED"
    val isRejected = booking.status == "REJECTED"
    val isCancelled = booking.status == "CANCELLED" || isRejected

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("booking_card_${booking.bookingReference}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = PlayNavyDark,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${booking.bookingReference} • ${booking.sport}",
                            color = PlayGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = booking.facilityName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    color = when {
                        isCancelled -> Color(0xFFFEE2E2)
                        isPending -> Color(0xFFFEF3C7)
                        isConfirmed || isCompleted -> Color(0xFFDCFCE7)
                        else -> Color(0xFFE2E8F0)
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isPending) "PENDING" else booking.status,
                        color = when {
                            isCancelled -> Color(0xFF991B1B)
                            isPending -> Color(0xFF92400E)
                            isConfirmed || isCompleted -> Color(0xFF166534)
                            else -> Color(0xFF475569)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (isPending) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Waiting for ground owner confirmation",
                    fontSize = 11.sp,
                    color = Color(0xFFB45309),
                    fontWeight = FontWeight.Medium
                )
            } else if (isRejected) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Booking request declined by ground owner",
                    fontSize = 11.sp,
                    color = Color(0xFF991B1B),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = PlayGreenDark, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${booking.date} • ${booking.startTime} - ${booking.endTime}", fontSize = 13.sp)
                }
                Text(
                    text = "₹${booking.totalAmountPaise / 100}",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = PlayNavy
                )
            }

            if (isPending) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onCancelClick,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("cancel_booking_button")
                    ) {
                        Text("Cancel Request", color = Color(0xFFEF4444), fontSize = 12.sp)
                    }
                }
            } else if (isConfirmed) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCreateGameForSlot,
                        colors = ButtonDefaults.buttonColors(containerColor = PlayGreen),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("create_game_for_slot_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = PlayNavyDark, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Recruit Teammates", color = PlayNavyDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = onCancelClick,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("cancel_booking_button")
                    ) {
                        Text("Cancel", color = Color(0xFFEF4444), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
