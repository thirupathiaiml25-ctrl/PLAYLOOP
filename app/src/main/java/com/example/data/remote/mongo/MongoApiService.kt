package com.example.data.remote.mongo

import com.example.data.model.BookingEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.FacilityEntity
import com.example.data.model.GameEntity
import com.example.data.model.GameMemberEntity
import com.example.data.model.InAppNotificationEntity
import com.example.data.model.PlayerRatingEntity
import com.example.data.model.SlotEntity
import com.example.data.model.UserEntity
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

data class CheckUsernameResponse(
    val available: Boolean,
    val username: String? = null
)

data class MongoLoginRequest(
    val identity: String,
    val password: String? = null,
    val passwordless: Boolean = false
)

data class MongoRegisterRequest(
    val id: String? = null,
    val name: String,
    val displayName: String = name,
    val username: String,
    val email: String,
    val role: String,
    val preferredSports: List<String>,
    val skillLevel: String,
    val locationArea: String = "Indiranagar, Bangalore",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val password: String = "",
    val emailVerified: Boolean = true
)

data class MongoResetPasswordRequest(
    val email: String,
    val newPassword: String
)

data class MongoUserResponse(
    val success: Boolean = false,
    val user: UserEntity? = null,
    val error: String? = null
)

data class MongoUpdateUserRequest(
    val displayName: String? = null,
    val locationArea: String? = null,
    val preferredSports: String? = null,
    val skillLevel: String? = null,
    val locationSharingEnabled: Boolean? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val avatarUrl: String? = null
)

data class MongoSyncResponse(
    val success: Boolean = false,
    val currentUser: UserEntity? = null,
    val players: List<UserEntity> = emptyList(),
    val facilities: List<FacilityEntity> = emptyList(),
    val slots: List<SlotEntity> = emptyList(),
    val bookings: List<BookingEntity> = emptyList(),
    val games: List<GameEntity> = emptyList(),
    val gameMembers: List<GameMemberEntity> = emptyList(),
    val notifications: List<InAppNotificationEntity> = emptyList(),
    val ratings: List<PlayerRatingEntity> = emptyList(),
    val chatMessages: List<ChatMessageEntity> = emptyList()
)

data class MongoRadarResponse(
    val success: Boolean,
    val data: MongoRadarData
)

data class MongoRadarData(
    val facilities: List<FacilityEntity>,
    val players: List<UserEntity>
)

data class UpdateLocationRequest(
    val userId: String,
    val latitude: Double,
    val longitude: Double,
    val area: String?,
    val enabled: Boolean
)

data class MongoCreateFacilityRequest(
    val facility: FacilityEntity,
    val dates: List<String>
)

data class MongoFacilityResponse(
    val success: Boolean = false,
    val facility: FacilityEntity? = null,
    val slots: List<SlotEntity> = emptyList()
)

data class MongoToggleBlockRequest(
    val blocked: Boolean
)

data class MongoUpdateSlotRequest(
    val isBlocked: Boolean? = null,
    val pricePaise: Long? = null
)

data class MongoSlotResponse(
    val success: Boolean = false,
    val slot: SlotEntity? = null
)

data class BookSlotRequest(
    val slotId: String,
    val userId: String,
    val userName: String = "Player",
    val sport: String = ""
)

data class MongoBookSlotResponse(
    val success: Boolean = false,
    val booking: BookingEntity? = null,
    val slot: SlotEntity? = null,
    val error: String? = null
)

data class MongoCreateGameRequest(
    val id: String? = null,
    val creatorId: String,
    val creatorName: String,
    val creatorAvatar: String = "",
    val creatorSkillLevel: String = "Intermediate",
    val facilityId: String? = null,
    val facilityName: String,
    val sport: String,
    val title: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val maxPlayers: Int,
    val totalCostPaise: Long,
    val skillLevel: String,
    val description: String
)

data class MongoCreateGameResponse(
    val success: Boolean = false,
    val game: GameEntity? = null,
    val member: GameMemberEntity? = null,
    val chatMessage: ChatMessageEntity? = null
)

data class InvitePlayerRequest(
    val gameId: String,
    val targetUserId: String,
    val inviterName: String,
    val inviterId: String? = null
)

data class JoinGameRequest(
    val userId: String,
    val userName: String,
    val userAvatar: String = "",
    val skillLevel: String = "Intermediate",
    val reliabilityScore: Int = 94
)

data class RespondJoinRequestBody(
    val accept: Boolean,
    val responderUserId: String
)

data class LeaveGameRequest(
    val userId: String
)

data class CompleteGameRequest(
    val requesterId: String
)

data class UpdatePaymentStatusRequest(
    val isPaid: Boolean
)

data class RespondInvitationBody(
    val userId: String,
    val userName: String,
    val userAvatar: String = "",
    val skillLevel: String = "Intermediate",
    val accept: Boolean,
    val gameId: String? = null
)

data class SendChatMessageRequest(
    val senderId: String,
    val senderName: String,
    val senderAvatar: String = "",
    val messageText: String
)

data class MongoChatMessageResponse(
    val success: Boolean = false,
    val message: ChatMessageEntity? = null,
    val messages: List<ChatMessageEntity> = emptyList()
)

data class MongoRatingRequest(
    val fromUserId: String,
    val toUserId: String,
    val toUserName: String,
    val skillStars: Int,
    val punctualityStars: Int,
    val sportsmanshipStars: Int,
    val feedback: String
)

data class MongoRatingResponse(
    val success: Boolean = false,
    val rating: PlayerRatingEntity? = null
)

data class UpdateBookingStatusRequest(
    val status: String,
    val ownerId: String
)

data class MongoSimpleResponse(
    val success: Boolean = false,
    val error: String? = null
)

interface MongoApiService {

    @GET("api/sync")
    suspend fun syncAll(
        @Query("userId") userId: String? = null
    ): Response<MongoSyncResponse>

    @GET("api/auth/check-username/{username}")
    suspend fun checkUsernameAvailability(
        @Path("username") username: String
    ): Response<CheckUsernameResponse>

    @POST("api/auth/login")
    suspend fun login(
        @Body request: MongoLoginRequest
    ): Response<MongoUserResponse>

    @POST("api/auth/register")
    suspend fun register(
        @Body request: MongoRegisterRequest
    ): Response<MongoUserResponse>

    @POST("api/auth/reset-password")
    suspend fun resetPassword(
        @Body request: MongoResetPasswordRequest
    ): Response<MongoSimpleResponse>

    @PUT("api/auth/users/{userId}")
    suspend fun updateUser(
        @Path("userId") userId: String,
        @Body request: MongoUpdateUserRequest
    ): Response<MongoUserResponse>

    @GET("api/facilities")
    suspend fun getFacilities(): Response<MongoFacilityResponse>

    @POST("api/facilities")
    suspend fun createFacility(
        @Body request: MongoCreateFacilityRequest
    ): Response<MongoFacilityResponse>

    @PUT("api/facilities/{facilityId}")
    suspend fun updateFacility(
        @Path("facilityId") facilityId: String,
        @Body facility: FacilityEntity
    ): Response<MongoFacilityResponse>

    @DELETE("api/facilities/{facilityId}")
    suspend fun deleteFacility(
        @Path("facilityId") facilityId: String
    ): Response<MongoSimpleResponse>

    @PATCH("api/facilities/slots/{slotId}/block")
    suspend fun toggleSlotBlock(
        @Path("slotId") slotId: String,
        @Body request: MongoToggleBlockRequest
    ): Response<MongoSlotResponse>

    @PATCH("api/facilities/slots/{slotId}")
    suspend fun updateSlot(
        @Path("slotId") slotId: String,
        @Body request: MongoUpdateSlotRequest
    ): Response<MongoSlotResponse>

    @POST("api/facilities/book")
    suspend fun bookSlot(
        @Body request: BookSlotRequest
    ): Response<MongoBookSlotResponse>

    @POST("api/facilities/bookings/{bookingId}/cancel")
    suspend fun cancelBooking(
        @Path("bookingId") bookingId: String
    ): Response<MongoSimpleResponse>

    @PATCH("api/facilities/bookings/{bookingId}/status")
    suspend fun updateBookingStatus(
        @Path("bookingId") bookingId: String,
        @Body request: UpdateBookingStatusRequest
    ): Response<MongoSimpleResponse>

    @GET("api/games")
    suspend fun getOpenGames(): Response<MongoSyncResponse>

    @POST("api/games")
    suspend fun createGame(
        @Body request: MongoCreateGameRequest
    ): Response<MongoCreateGameResponse>

    @POST("api/games/invite")
    suspend fun invitePlayer(
        @Body request: InvitePlayerRequest
    ): Response<MongoSimpleResponse>

    @POST("api/games/{gameId}/join")
    suspend fun requestJoinGame(
        @Path("gameId") gameId: String,
        @Body request: JoinGameRequest
    ): Response<MongoSimpleResponse>

    @POST("api/games/{gameId}/requests/{userId}/respond")
    suspend fun respondToJoinRequest(
        @Path("gameId") gameId: String,
        @Path("userId") memberUserId: String,
        @Body request: RespondJoinRequestBody
    ): Response<MongoSimpleResponse>

    @POST("api/games/{gameId}/leave")
    suspend fun leaveGame(
        @Path("gameId") gameId: String,
        @Body request: LeaveGameRequest
    ): Response<MongoSimpleResponse>

    @POST("api/games/{gameId}/complete")
    suspend fun completeGame(
        @Path("gameId") gameId: String,
        @Body request: CompleteGameRequest
    ): Response<MongoSimpleResponse>

    @PATCH("api/games/{gameId}/members/{userId}/payment")
    suspend fun updateMemberPayment(
        @Path("gameId") gameId: String,
        @Path("userId") userId: String,
        @Body request: UpdatePaymentStatusRequest
    ): Response<MongoSimpleResponse>

    @POST("api/games/invitations/{notificationId}/respond")
    suspend fun respondToInvitation(
        @Path("notificationId") notificationId: String,
        @Body request: RespondInvitationBody
    ): Response<MongoSimpleResponse>

    @GET("api/games/{gameId}/chat")
    suspend fun getGameChat(
        @Path("gameId") gameId: String
    ): Response<MongoChatMessageResponse>

    @POST("api/games/{gameId}/chat")
    suspend fun sendGameChatMessage(
        @Path("gameId") gameId: String,
        @Body request: SendChatMessageRequest
    ): Response<MongoChatMessageResponse>

    @POST("api/games/{gameId}/ratings")
    suspend fun submitRating(
        @Path("gameId") gameId: String,
        @Body request: MongoRatingRequest
    ): Response<MongoRatingResponse>

    @GET("api/notifications/{userId}")
    suspend fun getNotifications(
        @Path("userId") userId: String
    ): Response<MongoSyncResponse>

    @PATCH("api/notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") notificationId: String
    ): Response<MongoSimpleResponse>

    @PATCH("api/notifications/read-all/{userId}")
    suspend fun markAllNotificationsRead(
        @Path("userId") userId: String
    ): Response<MongoSimpleResponse>

    @GET("api/radar/nearby")
    suspend fun getNearbyRadar(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("maxDistance") maxDistance: Int = 5000
    ): Response<MongoRadarResponse>

    @POST("api/radar/location")
    suspend fun updateLocation(
        @Body request: UpdateLocationRequest
    ): Response<MongoUserResponse>
}
