package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole {
    PLAYER,
    OWNER
}

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val email: String,
    val username: String = "",
    val displayName: String,
    val role: String, // "PLAYER" or "OWNER"
    val avatarUrl: String = "",
    val preferredSports: String = "Cricket,Football",
    val skillLevel: String = "Intermediate",
    val locationArea: String = "Indiranagar, Bangalore",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val locationSharingEnabled: Boolean = true,
    val gamesPlayed: Int = 12,
    val attendancePercentage: Int = 96,
    val ratingAverage: Float = 4.8f,
    val ratingsCount: Int = 14,
    val reliabilityScore: Int = 94,
    val password: String = ""
)

@Entity(tableName = "facilities")
data class FacilityEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val name: String,
    val description: String,
    val sports: String, // comma separated: Cricket,Football,Badminton,Tennis,Basketball
    val address: String,
    val area: String,
    val latitude: Double,
    val longitude: Double,
    val pricePerHourPaise: Long, // e.g. 120000 = ₹1200
    val slotDurationMinutes: Int = 60,
    val openTime: String = "06:00",
    val closeTime: String = "23:00",
    val amenities: String = "Floodlights,Parking,Changing Rooms,Showers,Equipment Rental",
    val isIndoor: Boolean = false,
    val rating: Float = 4.7f,
    val reviewsCount: Int = 38,
    val contactPhone: String = "+91 98765 43210",
    val imageUrl: String = "",
    val isActive: Boolean = true
)

@Entity(tableName = "slots")
data class SlotEntity(
    @PrimaryKey val id: String, // e.g. "facilityId_2026-10-22_07:00"
    val facilityId: String,
    val date: String, // "YYYY-MM-DD"
    val startTime: String, // "06:00"
    val endTime: String, // "07:00"
    val pricePaise: Long,
    val isBooked: Boolean = false,
    val isBlocked: Boolean = false,
    val bookedSports: String = "",
    val bookedByUserId: String? = null,
    val bookingReference: String? = null
)

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val id: String,
    val bookingReference: String, // "PL-BK-10492"
    val facilityId: String,
    val facilityName: String,
    val userId: String,
    val userName: String,
    val sport: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val totalAmountPaise: Long,
    val status: String, // "CONFIRMED", "COMPLETED", "CANCELLED", "PENDING"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val id: String,
    val creatorId: String,
    val creatorName: String,
    val facilityId: String? = null,
    val facilityName: String,
    val bookingId: String? = null,
    val sport: String,
    val title: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val maxPlayers: Int,
    val confirmedPlayersCount: Int = 1,
    val openPositions: Int,
    val totalCostPaise: Long,
    val skillLevel: String,
    val description: String,
    val status: String = "OPEN", // "OPEN", "FULL", "COMPLETED", "CANCELLED"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_members")
data class GameMemberEntity(
    @PrimaryKey val id: String, // "$gameId-$userId"
    val gameId: String,
    val userId: String,
    val userName: String,
    val userAvatar: String = "",
    val skillLevel: String = "Intermediate",
    val role: String, // "CREATOR", "MEMBER"
    val requestStatus: String, // "ACCEPTED", "PENDING", "REJECTED"
    val paidPaise: Long = 0L,
    val paymentStatus: String = "UNPAID", // "UNPAID", "PAID"
    val requestedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "player_ratings")
data class PlayerRatingEntity(
    @PrimaryKey val id: String, // "$gameId-$fromUserId-$toUserId"
    val gameId: String,
    val fromUserId: String,
    val toUserId: String,
    val toUserName: String,
    val skillStars: Int,
    val punctualityStars: Int,
    val sportsmanshipStars: Int,
    val feedback: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class InAppNotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val type: String, // "JOIN_REQUEST", "INVITATION", "APPROVAL", "DECLINE", "BOOKING", "SYSTEM"
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val actionRoute: String? = null,
    val referenceId: String? = null, // gameId or memberId
    val senderId: String? = null,
    val senderName: String? = null,
    val senderAvatar: String? = null,
    val requestStatus: String = "PENDING" // "PENDING", "ACCEPTED", "DECLINED"
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val gameId: String,
    val senderId: String,
    val senderName: String,
    val senderAvatar: String = "",
    val messageText: String,
    val timestamp: Long = System.currentTimeMillis()
)
