package com.example.data.repository

import android.util.Log
import com.example.data.local.PlayLoopDatabase
import com.example.data.model.BookingEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.FacilityEntity
import com.example.data.model.GameEntity
import com.example.data.model.GameMemberEntity
import com.example.data.model.InAppNotificationEntity
import com.example.data.model.PlayerRatingEntity
import com.example.data.model.SlotEntity
import com.example.data.model.UserEntity
import com.example.data.remote.mongo.BookSlotRequest
import com.example.data.remote.mongo.CompleteGameRequest
import com.example.data.remote.mongo.InvitePlayerRequest
import com.example.data.remote.mongo.JoinGameRequest
import com.example.data.remote.mongo.LeaveGameRequest
import com.example.data.remote.mongo.MongoApiClient
import com.example.data.remote.mongo.MongoApiService
import com.example.data.remote.mongo.MongoCreateFacilityRequest
import com.example.data.remote.mongo.MongoCreateGameRequest
import com.example.data.remote.mongo.MongoLoginRequest
import com.example.data.remote.mongo.MongoRatingRequest
import com.example.data.remote.mongo.MongoRegisterRequest
import com.example.data.remote.mongo.MongoResetPasswordRequest
import com.example.data.remote.mongo.MongoToggleBlockRequest
import com.example.data.remote.mongo.MongoUpdateSlotRequest
import com.example.data.remote.mongo.MongoUpdateUserRequest
import com.example.data.remote.mongo.RespondInvitationBody
import com.example.data.remote.mongo.RespondJoinRequestBody
import com.example.data.remote.mongo.SendChatMessageRequest
import com.example.data.remote.mongo.UpdateBookingStatusRequest
import com.example.data.remote.mongo.UpdateLocationRequest
import com.example.data.remote.mongo.UpdatePaymentStatusRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import kotlin.random.Random

class PlayLoopRepository(
    private val db: PlayLoopDatabase,
    private val mongoApi: MongoApiService = MongoApiClient.apiService
) {
    private val userDao = db.userDao()
    private val facilityDao = db.facilityDao()
    private val slotDao = db.slotDao()
    private val bookingDao = db.bookingDao()
    private val gameDao = db.gameDao()
    private val notificationDao = db.notificationDao()
    private val ratingDao = db.ratingDao()
    private val chatDao = db.chatDao()

    private fun parseErrorMessage(raw: String?, fallback: String): String {
        if (raw.isNullOrBlank()) return fallback
        return runCatching {
            val json = JSONObject(raw)
            json.optString("error").ifBlank { fallback }
        }.getOrDefault(fallback)
    }

    /**
     * Pulls the latest MongoDB Atlas state via the Node.js/Express backend and caches it in Room.
     */
    suspend fun syncFromMongo(userId: String? = null): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = mongoApi.syncAll(userId?.takeIf { it.isNotBlank() })
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                return@withContext Result.failure(
                    Exception(parseErrorMessage(response.errorBody()?.string(), "Sync failed (${response.code()})"))
                )
            }

            if (body.players.isNotEmpty()) userDao.insertUsers(body.players)
            body.currentUser?.let { userDao.insertUser(it) }
            if (body.facilities.isNotEmpty()) facilityDao.insertFacilities(body.facilities)
            if (body.slots.isNotEmpty()) slotDao.insertSlots(body.slots)
            if (body.bookings.isNotEmpty()) bookingDao.insertBookings(body.bookings)
            if (body.games.isNotEmpty()) gameDao.insertGames(body.games)
            if (body.gameMembers.isNotEmpty()) gameDao.insertMembers(body.gameMembers)
            if (body.notifications.isNotEmpty()) notificationDao.insertNotifications(body.notifications)
            if (body.ratings.isNotEmpty()) ratingDao.insertRatings(body.ratings)
            if (body.chatMessages.isNotEmpty()) chatDao.insertMessages(body.chatMessages)

            Result.success(Unit)
        } catch (e: Exception) {
            Log.w("PlayLoopRepo", "Mongo sync skipped/offline: ${e.message}")
            Result.failure(e)
        }
    }

    // Users & Auth
    fun getUserFlow(userId: String): Flow<UserEntity?> = userDao.getUserByIdFlow(userId)
    suspend fun getUser(userId: String): UserEntity? = userDao.getUserById(userId)
    suspend fun getUserByEmail(email: String): UserEntity? = userDao.getUserByEmail(email)
    suspend fun getUserByUsername(username: String): UserEntity? = userDao.getUserByUsername(username)

    suspend fun isUsernameTaken(username: String): Boolean = withContext(Dispatchers.IO) {
        val trimmed = username.trim()
        if (trimmed.isBlank()) return@withContext false
        try {
            val res = mongoApi.checkUsernameAvailability(trimmed)
            val body = res.body()
            if (res.isSuccessful && body != null) {
                return@withContext !body.available
            }
        } catch (e: Exception) {
            Log.w("PlayLoopRepo", "Remote username check fallback to Room: ${e.message}")
        }
        userDao.getUserByUsername(trimmed) != null
    }

    suspend fun loginWithMongo(
        identity: String,
        password: String? = null,
        passwordless: Boolean = false
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        val trimmed = identity.trim()
        try {
            val res = mongoApi.login(
                MongoLoginRequest(
                    identity = trimmed,
                    password = password,
                    passwordless = passwordless
                )
            )
            if (res.isSuccessful) {
                val remoteUser = res.body()?.user
                if (remoteUser != null) {
                    userDao.insertUser(remoteUser)
                    syncFromMongo(remoteUser.id)
                    return@withContext Result.success(remoteUser)
                }
            } else {
                val msg = parseErrorMessage(
                    res.errorBody()?.string(),
                    "No account found with this email or username."
                )
                return@withContext Result.failure(Exception(msg))
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "Login offline fallback to Room: ${e.message}")
        } catch (e: Exception) {
            Log.w("PlayLoopRepo", "Login error fallback to Room: ${e.message}")
        }

        // Offline fallback to local Room
        val localUser = if (trimmed.contains("@")) {
            userDao.getUserByEmail(trimmed)
        } else {
            userDao.getUserByUsername(trimmed) ?: userDao.getUserByEmail(trimmed)
        } ?: return@withContext Result.failure(
            Exception("No account found with this email or username. Please switch to Create Account.")
        )

        if (!passwordless && localUser.password.isNotBlank() && password != null && localUser.password != password) {
            return@withContext Result.failure(Exception("Incorrect password. Please verify and try again."))
        }
        Result.success(localUser)
    }

    suspend fun registerWithMongo(user: UserEntity): Result<UserEntity> = withContext(Dispatchers.IO) {
        try {
            val res = mongoApi.register(
                MongoRegisterRequest(
                    id = user.id,
                    name = user.displayName,
                    displayName = user.displayName,
                    username = user.username,
                    email = user.email,
                    role = user.role,
                    preferredSports = user.preferredSports.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                    skillLevel = user.skillLevel,
                    locationArea = user.locationArea,
                    latitude = user.latitude,
                    longitude = user.longitude,
                    password = user.password,
                    emailVerified = true
                )
            )
            if (res.isSuccessful) {
                val created = res.body()?.user ?: user
                userDao.insertUser(created)
                syncFromMongo(created.id)
                return@withContext Result.success(created)
            } else {
                val msg = parseErrorMessage(res.errorBody()?.string(), "Registration failed")
                return@withContext Result.failure(Exception(msg))
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "Register offline fallback to Room: ${e.message}")
        } catch (e: Exception) {
            Log.w("PlayLoopRepo", "Register fallback to Room: ${e.message}")
        }

        userDao.insertUser(user)
        sendWelcomeNotificationsForNewUser(user)
        Result.success(user)
    }

    suspend fun resetPasswordWithMongo(email: String, newPass: String): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmed = email.trim()
        try {
            val res = mongoApi.resetPassword(MongoResetPasswordRequest(trimmed, newPass))
            if (res.isSuccessful) {
                userDao.getUserByEmail(trimmed)?.let { userDao.insertUser(it.copy(password = newPass)) }
                return@withContext Result.success(Unit)
            } else {
                return@withContext Result.failure(
                    Exception(parseErrorMessage(res.errorBody()?.string(), "No account found with this email"))
                )
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "Password reset offline fallback: ${e.message}")
        }

        val user = userDao.getUserByEmail(trimmed)
            ?: return@withContext Result.failure(Exception("No account found with this email"))
        userDao.insertUser(user.copy(password = newPass))
        Result.success(Unit)
    }

    fun getAllPlayersFlow(): Flow<List<UserEntity>> = userDao.getAllPlayersFlow()

    suspend fun saveUser(user: UserEntity) = withContext(Dispatchers.IO) {
        userDao.insertUser(user)
        runCatching {
            val updateRes = mongoApi.updateUser(
                user.id,
                MongoUpdateUserRequest(
                    displayName = user.displayName,
                    locationArea = user.locationArea,
                    preferredSports = user.preferredSports,
                    skillLevel = user.skillLevel,
                    locationSharingEnabled = user.locationSharingEnabled,
                    latitude = user.latitude,
                    longitude = user.longitude,
                    avatarUrl = user.avatarUrl
                )
            )
            if (updateRes.code() == 404) {
                mongoApi.register(
                    MongoRegisterRequest(
                        id = user.id,
                        name = user.displayName,
                        displayName = user.displayName,
                        username = user.username,
                        email = user.email,
                        role = user.role,
                        preferredSports = user.preferredSports.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        skillLevel = user.skillLevel,
                        locationArea = user.locationArea,
                        latitude = user.latitude,
                        longitude = user.longitude,
                        password = user.password
                    )
                )
            }
        }.onFailure { Log.w("PlayLoopRepo", "Remote saveUser skipped: ${it.message}") }
    }

    suspend fun updateRadarLocation(user: UserEntity, enabled: Boolean) = withContext(Dispatchers.IO) {
        val updated = user.copy(locationSharingEnabled = enabled)
        userDao.insertUser(updated)
        runCatching {
            mongoApi.updateLocation(
                UpdateLocationRequest(
                    userId = user.id,
                    latitude = user.latitude,
                    longitude = user.longitude,
                    area = user.locationArea,
                    enabled = enabled
                )
            )
        }.onFailure { Log.w("PlayLoopRepo", "Remote updateRadarLocation skipped: ${it.message}") }
    }

    // Facilities
    fun getAllFacilities(): Flow<List<FacilityEntity>> = facilityDao.getAllFacilities()
    fun getFacility(id: String): Flow<FacilityEntity?> = facilityDao.getFacilityById(id)
    suspend fun getFacilitySync(id: String): FacilityEntity? = facilityDao.getFacilitySync(id)
    fun getFacilitiesByOwner(ownerId: String): Flow<List<FacilityEntity>> = facilityDao.getFacilitiesByOwner(ownerId)
    suspend fun saveFacility(facility: FacilityEntity) = facilityDao.insertFacility(facility)

    suspend fun registerFacilityWithSlots(
        facility: FacilityEntity,
        dates: List<String>
    ) = withContext(Dispatchers.IO) {
        val remoteSaved = runCatching {
            val res = mongoApi.createFacility(MongoCreateFacilityRequest(facility, dates))
            val body = res.body()
            if (res.isSuccessful && body?.facility != null) {
                facilityDao.insertFacility(body.facility)
                if (body.slots.isNotEmpty()) {
                    slotDao.insertSlots(body.slots)
                }
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (remoteSaved) return@withContext

        facilityDao.insertFacility(facility)
        val slots = mutableListOf<SlotEntity>()
        val openHour = facility.openTime.substringBefore(":").toIntOrNull() ?: 6
        val closeHour = facility.closeTime.substringBefore(":").toIntOrNull() ?: 23
        val durationMin = facility.slotDurationMinutes.coerceAtLeast(30)

        for (d in dates) {
            var currentMinutes = openHour * 60
            val endMinutes = closeHour * 60
            while (currentMinutes + durationMin <= endMinutes) {
                val startH = currentMinutes / 60
                val startM = currentMinutes % 60
                val nextMinutes = currentMinutes + durationMin
                val endH = nextMinutes / 60
                val endM = nextMinutes % 60

                val startTimeStr = String.format(java.util.Locale.US, "%02d:%02d", startH, startM)
                val endTimeStr = String.format(java.util.Locale.US, "%02d:%02d", endH, endM)
                val slotId = "${facility.id}_${d}_${startTimeStr}"

                slots.add(
                    SlotEntity(
                        id = slotId,
                        facilityId = facility.id,
                        date = d,
                        startTime = startTimeStr,
                        endTime = endTimeStr,
                        pricePaise = facility.pricePerHourPaise,
                        isBooked = false,
                        isBlocked = false
                    )
                )
                currentMinutes = nextMinutes
            }
        }
        slotDao.insertSlots(slots)
    }

    suspend fun deleteFacility(id: String) = withContext(Dispatchers.IO) {
        slotDao.deleteSlotsForFacility(id)
        facilityDao.deleteFacility(id)
        runCatching { mongoApi.deleteFacility(id) }
            .onFailure { Log.w("PlayLoopRepo", "Remote deleteFacility skipped: ${it.message}") }
    }

    suspend fun updateFacilityDetails(facility: FacilityEntity) = withContext(Dispatchers.IO) {
        facilityDao.updateFacility(facility)
        runCatching { mongoApi.updateFacility(facility.id, facility) }
            .onFailure { Log.w("PlayLoopRepo", "Remote updateFacilityDetails skipped: ${it.message}") }
    }

    suspend fun updateBookingStatus(
        bookingId: String,
        newStatus: String,
        ownerId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = mongoApi.updateBookingStatus(
                bookingId,
                UpdateBookingStatusRequest(status = newStatus, ownerId = ownerId)
            )
            if (res.isSuccessful) {
                syncFromMongo(ownerId)
                return@withContext Result.success(Unit)
            } else {
                val msg = parseErrorMessage(res.errorBody()?.string(), "Failed to update booking")
                return@withContext Result.failure(Exception(msg))
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "updateBookingStatus offline fallback: ${e.message}")
        }

        val booking = bookingDao.getBookingById(bookingId)
            ?: return@withContext Result.failure(Exception("Booking not found"))

        if (newStatus == "CANCELLED" || newStatus == "REJECTED") {
            releaseSportFromSlotLocal(booking)
        }

        bookingDao.updateBooking(booking.copy(status = newStatus))

        val title = when (newStatus) {
            "CONFIRMED" -> "Booking Confirmed! ✅"
            "COMPLETED" -> "Slot Session Completed — Rate Players!"
            "REJECTED" -> "Booking Declined: ${booking.facilityName}"
            "CANCELLED" -> "Reservation Cancelled by Owner"
            else -> "Booking Status Updated"
        }
        val msg = when (newStatus) {
            "CONFIRMED" -> "Your ${booking.sport} reservation (Ref ${booking.bookingReference}) at ${booking.facilityName} on ${booking.date} (${booking.startTime}) is confirmed!"
            "COMPLETED" -> "Your ${booking.sport} session at ${booking.facilityName} (${booking.date}) is completed. Rate your fellow players to boost community profiles!"
            "REJECTED" -> "Your ${booking.sport} booking Ref ${booking.bookingReference} at ${booking.facilityName} was declined by the owner."
            "CANCELLED" -> "Your booking Ref ${booking.bookingReference} at ${booking.facilityName} was cancelled by the venue owner."
            else -> "Booking Ref ${booking.bookingReference} is now $newStatus."
        }
        val notifType = if (newStatus == "COMPLETED") "RATING_REMINDER" else "BOOKING"
        notificationDao.insertNotification(
            InAppNotificationEntity(
                id = "notif_${UUID.randomUUID()}",
                userId = booking.userId,
                title = title,
                message = msg,
                type = notifType,
                referenceId = booking.id,
                senderId = ownerId,
                senderName = booking.facilityName,
                requestStatus = newStatus
            )
        )
        Result.success(Unit)
    }

    // Slots
    fun getSlotsForFacilityAndDate(facilityId: String, date: String): Flow<List<SlotEntity>> =
        slotDao.getSlotsForFacilityAndDate(facilityId, date)

    suspend fun toggleSlotBlock(slotId: String, blocked: Boolean) = withContext(Dispatchers.IO) {
        updateSlotSettings(slotId = slotId, blocked = blocked, pricePaise = null)
    }

    suspend fun updateSlotSettings(
        slotId: String,
        blocked: Boolean? = null,
        pricePaise: Long? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = mongoApi.updateSlot(slotId, MongoUpdateSlotRequest(isBlocked = blocked, pricePaise = pricePaise))
            val updated = res.body()?.slot
            if (res.isSuccessful && updated != null) {
                slotDao.updateSlot(updated)
                return@withContext Result.success(Unit)
            } else if (!res.isSuccessful) {
                return@withContext Result.failure(
                    Exception(parseErrorMessage(res.errorBody()?.string(), "Failed to update slot"))
                )
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "updateSlotSettings offline fallback: ${e.message}")
        }

        val slot = slotDao.getSlotById(slotId)
            ?: return@withContext Result.failure(Exception("Slot not found"))
        slotDao.updateSlot(
            slot.copy(
                isBlocked = blocked ?: slot.isBlocked,
                pricePaise = pricePaise ?: slot.pricePaise
            )
        )
        Result.success(Unit)
    }

    // Atomic Booking with per-sport concurrency check to prevent duplicate bookings for the same sport
    suspend fun bookSlot(
        facilityId: String,
        date: String,
        startTime: String,
        endTime: String,
        userId: String,
        userName: String,
        sport: String = ""
    ): Result<BookingEntity> = withContext(Dispatchers.IO) {
        val slotId = "${facilityId}_${date}_${startTime}"

        try {
            val res = mongoApi.bookSlot(
                BookSlotRequest(slotId = slotId, userId = userId, userName = userName, sport = sport)
            )
            if (res.isSuccessful) {
                val body = res.body()
                if (body?.booking != null) {
                    body.slot?.let { slotDao.updateSlot(it) }
                    bookingDao.insertBooking(body.booking)
                    syncFromMongo(userId)
                    return@withContext Result.success(body.booking)
                }
            } else {
                val msg = parseErrorMessage(res.errorBody()?.string(), "Booking failed")
                return@withContext Result.failure(Exception(msg))
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "Booking offline fallback: ${e.message}")
        }

        val slot = slotDao.getSlotById(slotId)
            ?: return@withContext Result.failure(Exception("Slot not found for $date at $startTime"))

        if (slot.isBlocked) {
            return@withContext Result.failure(Exception("Slot is marked as unavailable by facility owner."))
        }

        val facility = facilityDao.getFacilitySync(facilityId)
            ?: return@withContext Result.failure(Exception("Facility not found"))

        if (!facility.isActive) {
            return@withContext Result.failure(Exception("This facility is currently deactivated by the owner."))
        }

        val facilitySports = facility.sports.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val chosenSport = sport.trim().ifBlank { facilitySports.firstOrNull() ?: "Sports" }
        val bookedSportsList = slot.bookedSports.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        if (bookedSportsList.any { it.equals(chosenSport, ignoreCase = true) }) {
            return@withContext Result.failure(Exception("$chosenSport is already booked for this slot. Select a different sport."))
        }

        val bookingRef = "PL-BK-${Random.nextInt(10000, 99999)}"
        val bookingId = "bk_${UUID.randomUUID()}"
        val updatedBooked = bookedSportsList + chosenSport
        val allSportsBooked = facilitySports.isNotEmpty() &&
            facilitySports.all { fs -> updatedBooked.any { bs -> bs.equals(fs, ignoreCase = true) } }

        slotDao.updateSlot(
            slot.copy(
                bookedSports = updatedBooked.joinToString(","),
                isBooked = allSportsBooked,
                bookedByUserId = userId,
                bookingReference = bookingRef
            )
        )

        val booking = BookingEntity(
            id = bookingId,
            bookingReference = bookingRef,
            facilityId = facilityId,
            facilityName = facility.name,
            userId = userId,
            userName = userName,
            sport = chosenSport,
            date = date,
            startTime = startTime,
            endTime = endTime,
            totalAmountPaise = slot.pricePaise,
            status = "PENDING"
        )
        bookingDao.insertBooking(booking)

        val priceInRupees = slot.pricePaise / 100
        notificationDao.insertNotification(
            InAppNotificationEntity(
                id = "notif_${UUID.randomUUID()}",
                userId = userId,
                title = "Booking Request Sent: ${facility.name}",
                message = "Request $bookingRef for $chosenSport on $date ($startTime - $endTime) is awaiting owner confirmation. Payable ₹$priceInRupees.",
                type = "BOOKING",
                referenceId = bookingId,
                senderId = facility.ownerId,
                senderName = facility.name,
                requestStatus = "PENDING"
            )
        )

        notificationDao.insertNotification(
            InAppNotificationEntity(
                id = "notif_${UUID.randomUUID()}",
                userId = facility.ownerId,
                title = "New Booking Request",
                message = "$userName requested $chosenSport on $date ($startTime - $endTime) at ${facility.name}. Ref: $bookingRef. Tap to confirm.",
                type = "BOOKING",
                referenceId = bookingId,
                senderId = userId,
                senderName = userName,
                requestStatus = "PENDING"
            )
        )

        Result.success(booking)
    }

    private suspend fun releaseSportFromSlotLocal(booking: BookingEntity) {
        val slotId = "${booking.facilityId}_${booking.date}_${booking.startTime}"
        val slot = slotDao.getSlotById(slotId) ?: return
        val remaining = slot.bookedSports
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(booking.sport, ignoreCase = true) }
        val facility = facilityDao.getFacilitySync(booking.facilityId)
        val facilitySports = facility?.sports.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val allBooked = facilitySports.isNotEmpty() &&
            facilitySports.all { fs -> remaining.any { bs -> bs.equals(fs, ignoreCase = true) } }
        slotDao.updateSlot(
            slot.copy(
                bookedSports = remaining.joinToString(","),
                isBooked = allBooked,
                bookedByUserId = if (remaining.isEmpty()) null else slot.bookedByUserId,
                bookingReference = if (remaining.isEmpty()) null else slot.bookingReference
            )
        )
    }

    // Cancel Booking
    suspend fun cancelBooking(bookingId: String, requestedByUserId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = mongoApi.cancelBooking(bookingId)
            if (res.isSuccessful) {
                syncFromMongo(requestedByUserId)
                return@withContext Result.success(Unit)
            } else {
                val msg = parseErrorMessage(res.errorBody()?.string(), "Failed to cancel booking")
                return@withContext Result.failure(Exception(msg))
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "cancelBooking offline fallback: ${e.message}")
        }

        val booking = bookingDao.getBookingById(bookingId)
            ?: return@withContext Result.failure(Exception("Booking not found"))

        releaseSportFromSlotLocal(booking)

        bookingDao.updateBooking(booking.copy(status = "CANCELLED"))

        notificationDao.insertNotification(
            InAppNotificationEntity(
                id = "notif_${UUID.randomUUID()}",
                userId = booking.userId,
                title = "Booking Cancelled",
                message = "Your booking Ref ${booking.bookingReference} for ${booking.facilityName} has been cancelled.",
                type = "BOOKING"
            )
        )

        Result.success(Unit)
    }

    // Bookings Flow
    fun getBookingsForUser(userId: String): Flow<List<BookingEntity>> = bookingDao.getBookingsByUser(userId)
    fun getBookingsForFacilities(facilityIds: List<String>): Flow<List<BookingEntity>> =
        bookingDao.getBookingsForFacilities(facilityIds)

    // Games
    fun getAllOpenGames(): Flow<List<GameEntity>> = gameDao.getAllOpenGames()
    fun getAllGameMembersFlow(): Flow<List<GameMemberEntity>> = gameDao.getAllGameMembers()
    fun getAllChatMessagesFlow(): Flow<List<ChatMessageEntity>> = chatDao.getAllChatMessages()
    fun getGameFlow(id: String): Flow<GameEntity?> = gameDao.getGameById(id)
    suspend fun getGameSync(id: String): GameEntity? = gameDao.getGameSync(id)
    fun getGameMembers(gameId: String): Flow<List<GameMemberEntity>> = gameDao.getGameMembers(gameId)

    suspend fun createGame(
        creator: UserEntity,
        sport: String,
        title: String,
        facilityId: String?,
        facilityName: String,
        date: String,
        startTime: String,
        endTime: String,
        maxPlayers: Int,
        totalCostPaise: Long,
        skillLevel: String,
        description: String
    ): Result<GameEntity> = withContext(Dispatchers.IO) {
        val gameId = "game_${UUID.randomUUID().toString().take(8)}"

        runCatching {
            val res = mongoApi.createGame(
                MongoCreateGameRequest(
                    id = gameId,
                    creatorId = creator.id,
                    creatorName = creator.displayName,
                    creatorAvatar = creator.avatarUrl,
                    creatorSkillLevel = creator.skillLevel,
                    facilityId = facilityId,
                    facilityName = facilityName,
                    sport = sport,
                    title = title,
                    date = date,
                    startTime = startTime,
                    endTime = endTime,
                    maxPlayers = maxPlayers,
                    totalCostPaise = totalCostPaise,
                    skillLevel = skillLevel,
                    description = description
                )
            )
            val body = res.body()
            if (res.isSuccessful && body?.game != null) {
                gameDao.insertGame(body.game)
                body.member?.let { gameDao.insertMember(it) }
                body.chatMessage?.let { chatDao.insertMessage(it) }
                syncFromMongo(creator.id)
                return@withContext Result.success(body.game)
            }
        }

        val game = GameEntity(
            id = gameId,
            creatorId = creator.id,
            creatorName = creator.displayName,
            facilityId = facilityId,
            facilityName = facilityName,
            sport = sport,
            title = title,
            date = date,
            startTime = startTime,
            endTime = endTime,
            maxPlayers = maxPlayers,
            confirmedPlayersCount = 1,
            openPositions = maxPlayers - 1,
            totalCostPaise = totalCostPaise,
            skillLevel = skillLevel,
            description = description,
            status = if (maxPlayers <= 1) "FULL" else "OPEN"
        )
        gameDao.insertGame(game)

        val member = GameMemberEntity(
            id = "${gameId}-${creator.id}",
            gameId = gameId,
            userId = creator.id,
            userName = creator.displayName,
            userAvatar = creator.avatarUrl,
            skillLevel = creator.skillLevel,
            role = "CREATOR",
            requestStatus = "ACCEPTED",
            paidPaise = totalCostPaise / maxPlayers,
            paymentStatus = "PAID"
        )
        gameDao.insertMember(member)

        notificationDao.insertNotification(
            InAppNotificationEntity(
                id = "notif_${UUID.randomUUID()}",
                userId = creator.id,
                title = "Game Created & Squad Chat Ready!",
                message = "Your '$title' game is live. Players can request to join & chat with your team.",
                type = "SYSTEM",
                referenceId = gameId,
                senderId = creator.id,
                senderName = creator.displayName,
                requestStatus = "ACCEPTED"
            )
        )

        chatDao.insertMessage(
            ChatMessageEntity(
                id = "msg_${UUID.randomUUID()}",
                gameId = gameId,
                senderId = "system",
                senderName = "PlayLoop",
                messageText = "⚽ Team room created for '$title' at $facilityName ($date, $startTime - $endTime). Say hi to your squad!"
            )
        )

        Result.success(game)
    }

    private suspend fun recalculateCostSplits(gameId: String, totalCostPaise: Long) {
        val members = gameDao.getGameMembersSync(gameId)
        val accepted = members.filter { it.requestStatus == "ACCEPTED" }
        val count = accepted.size.coerceAtLeast(1)
        val splitPaise = totalCostPaise / count
        accepted.forEach { member ->
            if (member.paidPaise != splitPaise) {
                gameDao.updateMember(member.copy(paidPaise = splitPaise))
            }
        }
    }

    suspend fun requestJoinGame(gameId: String, user: UserEntity): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = mongoApi.requestJoinGame(
                gameId,
                JoinGameRequest(
                    userId = user.id,
                    userName = user.displayName,
                    userAvatar = user.avatarUrl,
                    skillLevel = user.skillLevel,
                    reliabilityScore = user.reliabilityScore
                )
            )
            if (res.isSuccessful) {
                syncFromMongo(user.id)
                return@withContext Result.success(Unit)
            } else {
                return@withContext Result.failure(
                    Exception(parseErrorMessage(res.errorBody()?.string(), "Unable to request join"))
                )
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "requestJoinGame offline fallback: ${e.message}")
        }

        val game = gameDao.getGameSync(gameId)
            ?: return@withContext Result.failure(Exception("Game not found"))

        if (game.status == "FULL" || game.openPositions <= 0) {
            return@withContext Result.failure(Exception("Game is already full!"))
        }

        val existingMember = gameDao.getMember(gameId, user.id)
        if (existingMember != null) {
            if (existingMember.requestStatus == "PENDING") {
                return@withContext Result.failure(Exception("You have already sent a join request."))
            }
            if (existingMember.requestStatus == "ACCEPTED") {
                return@withContext Result.failure(Exception("You are already part of this game team."))
            }
        }

        val newMember = GameMemberEntity(
            id = "${gameId}-${user.id}",
            gameId = gameId,
            userId = user.id,
            userName = user.displayName,
            userAvatar = user.avatarUrl,
            skillLevel = user.skillLevel,
            role = "MEMBER",
            requestStatus = "PENDING"
        )
        gameDao.insertMember(newMember)

        notificationDao.insertNotification(
            InAppNotificationEntity(
                id = "notif_${UUID.randomUUID()}",
                userId = game.creatorId,
                title = "${user.displayName} requested to join '${game.title}'",
                message = "Skill: ${user.skillLevel} • Reliability ${user.reliabilityScore}% • ${game.sport} at ${game.facilityName}",
                type = "JOIN_REQUEST",
                referenceId = gameId,
                senderId = user.id,
                senderName = user.displayName,
                senderAvatar = user.avatarUrl,
                requestStatus = "PENDING"
            )
        )

        Result.success(Unit)
    }

    suspend fun respondToJoinRequest(
        gameId: String,
        memberUserId: String,
        accept: Boolean,
        responderUserId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = mongoApi.respondToJoinRequest(
                gameId,
                memberUserId,
                RespondJoinRequestBody(accept = accept, responderUserId = responderUserId)
            )
            if (res.isSuccessful) {
                syncFromMongo(responderUserId)
                return@withContext Result.success(Unit)
            } else {
                return@withContext Result.failure(
                    Exception(parseErrorMessage(res.errorBody()?.string(), "Failed to respond"))
                )
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "respondToJoinRequest offline fallback: ${e.message}")
        }

        val game = gameDao.getGameSync(gameId)
            ?: return@withContext Result.failure(Exception("Game not found"))

        if (game.creatorId != responderUserId) {
            return@withContext Result.failure(Exception("Unauthorized: Only the game creator can approve or reject requests."))
        }

        val member = gameDao.getMember(gameId, memberUserId)
            ?: return@withContext Result.failure(Exception("Request not found"))

        if (accept) {
            if (member.requestStatus == "ACCEPTED") {
                notificationDao.updateRequestStatusByReference(gameId, memberUserId, "JOIN_REQUEST", "ACCEPTED")
                return@withContext Result.success(Unit)
            }
            if (game.confirmedPlayersCount >= game.maxPlayers) {
                return@withContext Result.failure(Exception("Game is at maximum capacity."))
            }

            val newConfirmed = game.confirmedPlayersCount + 1
            val newOpen = (game.maxPlayers - newConfirmed).coerceAtLeast(0)
            val isFull = newOpen == 0

            gameDao.updateGame(
                game.copy(
                    confirmedPlayersCount = newConfirmed,
                    openPositions = newOpen,
                    status = if (isFull) "FULL" else "OPEN"
                )
            )

            val splitCostPaise = game.totalCostPaise / newConfirmed
            gameDao.updateMember(
                member.copy(
                    requestStatus = "ACCEPTED",
                    paidPaise = splitCostPaise
                )
            )
            recalculateCostSplits(gameId, game.totalCostPaise)

            notificationDao.updateRequestStatusByReference(gameId, memberUserId, "JOIN_REQUEST", "ACCEPTED")

            notificationDao.insertNotification(
                InAppNotificationEntity(
                    id = "notif_${UUID.randomUUID()}",
                    userId = memberUserId,
                    title = "Squad Request Accepted! 🎉",
                    message = "${game.creatorName} approved you for '${game.title}'. Share: ₹${splitCostPaise / 100}. Team chat is now unlocked!",
                    type = "APPROVAL",
                    referenceId = gameId,
                    senderId = game.creatorId,
                    senderName = game.creatorName,
                    requestStatus = "ACCEPTED"
                )
            )

            chatDao.insertMessage(
                ChatMessageEntity(
                    id = "msg_${UUID.randomUUID()}",
                    gameId = gameId,
                    senderId = "system",
                    senderName = "PlayLoop",
                    messageText = "🎉 ${member.userName} was approved to join the team! Updated split is ₹${splitCostPaise / 100}/player."
                )
            )
        } else {
            gameDao.updateMember(member.copy(requestStatus = "REJECTED"))
            notificationDao.updateRequestStatusByReference(gameId, memberUserId, "JOIN_REQUEST", "DECLINED")
            notificationDao.insertNotification(
                InAppNotificationEntity(
                    id = "notif_${UUID.randomUUID()}",
                    userId = memberUserId,
                    title = "Join Request Declined",
                    message = "Your request to join '${game.title}' was declined by ${game.creatorName}.",
                    type = "DECLINE",
                    referenceId = gameId,
                    senderId = game.creatorId,
                    senderName = game.creatorName,
                    requestStatus = "DECLINED"
                )
            )
        }
        Result.success(Unit)
    }

    suspend fun leaveGame(gameId: String, userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = mongoApi.leaveGame(gameId, LeaveGameRequest(userId))
            if (res.isSuccessful) {
                gameDao.deleteMember(gameId, userId)
                syncFromMongo(userId)
                return@withContext Result.success(Unit)
            } else {
                return@withContext Result.failure(
                    Exception(parseErrorMessage(res.errorBody()?.string(), "Failed to leave game"))
                )
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "leaveGame offline fallback: ${e.message}")
        }

        val game = gameDao.getGameSync(gameId)
            ?: return@withContext Result.failure(Exception("Game not found"))

        val member = gameDao.getMember(gameId, userId)
            ?: return@withContext Result.failure(Exception("Member record not found"))

        if (member.role == "CREATOR") {
            return@withContext Result.failure(Exception("Game creator cannot leave. Cancel game instead."))
        }

        val wasAccepted = member.requestStatus == "ACCEPTED"
        gameDao.deleteMember(gameId, userId)

        if (wasAccepted) {
            val newConfirmed = (game.confirmedPlayersCount - 1).coerceAtLeast(1)
            val newOpen = (game.maxPlayers - newConfirmed).coerceAtLeast(0)
            gameDao.updateGame(
                game.copy(
                    confirmedPlayersCount = newConfirmed,
                    openPositions = newOpen,
                    status = "OPEN"
                )
            )
            recalculateCostSplits(gameId, game.totalCostPaise)
            val newSplit = game.totalCostPaise / newConfirmed
            chatDao.insertMessage(
                ChatMessageEntity(
                    id = "msg_${UUID.randomUUID()}",
                    gameId = gameId,
                    senderId = "system",
                    senderName = "PlayLoop",
                    messageText = "ℹ️ ${member.userName} left the squad. Updated split is ₹${newSplit / 100}/player."
                )
            )
        }

        Result.success(Unit)
    }

    suspend fun sendGameInvitation(
        gameId: String,
        targetUserId: String,
        inviterName: String,
        inviterId: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = mongoApi.invitePlayer(
                InvitePlayerRequest(
                    gameId = gameId,
                    targetUserId = targetUserId,
                    inviterName = inviterName,
                    inviterId = inviterId
                )
            )
            if (res.isSuccessful) {
                if (inviterId.isNotBlank()) syncFromMongo(inviterId)
                return@withContext Result.success(Unit)
            } else {
                return@withContext Result.failure(
                    Exception(parseErrorMessage(res.errorBody()?.string(), "Invite failed"))
                )
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "sendGameInvitation offline fallback: ${e.message}")
        }

        val game = gameDao.getGameSync(gameId)
            ?: return@withContext Result.failure(Exception("Game not found"))

        notificationDao.insertNotification(
            InAppNotificationEntity(
                id = "notif_${UUID.randomUUID()}",
                userId = targetUserId,
                title = "Game Invitation! ⚽",
                message = "$inviterName invited you to join '${game.title}' at ${game.facilityName} on ${game.date} (${game.startTime}).",
                type = "INVITATION",
                referenceId = gameId,
                senderId = inviterId,
                senderName = inviterName,
                requestStatus = "PENDING"
            )
        )
        Result.success(Unit)
    }

    suspend fun respondToGameInvitation(
        notificationId: String,
        gameId: String,
        user: UserEntity,
        accept: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = mongoApi.respondToInvitation(
                notificationId,
                RespondInvitationBody(
                    userId = user.id,
                    userName = user.displayName,
                    userAvatar = user.avatarUrl,
                    skillLevel = user.skillLevel,
                    accept = accept,
                    gameId = gameId
                )
            )
            if (res.isSuccessful) {
                syncFromMongo(user.id)
                return@withContext Result.success(Unit)
            } else {
                return@withContext Result.failure(
                    Exception(parseErrorMessage(res.errorBody()?.string(), "Failed to respond"))
                )
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "respondToGameInvitation offline fallback: ${e.message}")
        }

        val game = gameDao.getGameSync(gameId)
            ?: return@withContext Result.failure(Exception("Game not found"))

        if (accept) {
            val existing = gameDao.getMember(gameId, user.id)
            if (existing != null && existing.requestStatus == "ACCEPTED") {
                notificationDao.updateRequestStatus(notificationId, "ACCEPTED")
                return@withContext Result.success(Unit)
            }
            if (game.confirmedPlayersCount >= game.maxPlayers) {
                return@withContext Result.failure(Exception("Game is already full!"))
            }

            val newConfirmed = game.confirmedPlayersCount + 1
            val newOpen = (game.maxPlayers - newConfirmed).coerceAtLeast(0)
            val isFull = newOpen == 0

            gameDao.updateGame(
                game.copy(
                    confirmedPlayersCount = newConfirmed,
                    openPositions = newOpen,
                    status = if (isFull) "FULL" else "OPEN"
                )
            )

            val splitCostPaise = game.totalCostPaise / newConfirmed
            val newMember = GameMemberEntity(
                id = "${gameId}-${user.id}",
                gameId = gameId,
                userId = user.id,
                userName = user.displayName,
                userAvatar = user.avatarUrl,
                skillLevel = user.skillLevel,
                role = "MEMBER",
                requestStatus = "ACCEPTED",
                paidPaise = splitCostPaise,
                paymentStatus = "UNPAID"
            )
            gameDao.insertMember(newMember)
            recalculateCostSplits(gameId, game.totalCostPaise)

            notificationDao.updateRequestStatus(notificationId, "ACCEPTED")

            notificationDao.insertNotification(
                InAppNotificationEntity(
                    id = "notif_${UUID.randomUUID()}",
                    userId = game.creatorId,
                    title = "Player Joined!",
                    message = "${user.displayName} accepted your invite and joined '${game.title}'!",
                    type = "APPROVAL",
                    referenceId = gameId,
                    senderId = user.id,
                    senderName = user.displayName,
                    requestStatus = "ACCEPTED"
                )
            )

            chatDao.insertMessage(
                ChatMessageEntity(
                    id = "msg_${UUID.randomUUID()}",
                    gameId = gameId,
                    senderId = "system",
                    senderName = "PlayLoop",
                    messageText = "🎉 ${user.displayName} joined the squad! Team split updated to ₹${splitCostPaise / 100} each."
                )
            )
        } else {
            notificationDao.updateRequestStatus(notificationId, "DECLINED")
        }

        Result.success(Unit)
    }

    suspend fun completeGame(gameId: String, requesterId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = mongoApi.completeGame(gameId, CompleteGameRequest(requesterId))
            if (res.isSuccessful) {
                syncFromMongo(requesterId)
                return@withContext Result.success(Unit)
            } else {
                return@withContext Result.failure(
                    Exception(parseErrorMessage(res.errorBody()?.string(), "Failed to complete game"))
                )
            }
        } catch (e: IOException) {
            Log.w("PlayLoopRepo", "completeGame offline fallback: ${e.message}")
        }

        val game = gameDao.getGameSync(gameId)
            ?: return@withContext Result.failure(Exception("Game not found"))
        if (game.creatorId != requesterId) {
            return@withContext Result.failure(Exception("Only the organizer can mark this game completed"))
        }

        gameDao.updateGame(game.copy(status = "COMPLETED"))

        val members = gameDao.getGameMembersSync(gameId).filter { it.requestStatus == "ACCEPTED" }
        members.forEach { m ->
            val u = userDao.getUserById(m.userId)
            if (u != null) {
                val newPlayed = u.gamesPlayed + 1
                val newRel = calculateReliability(u.attendancePercentage, u.ratingAverage, newPlayed)
                userDao.updateUser(u.copy(gamesPlayed = newPlayed, reliabilityScore = newRel))
            }
            if (m.userId != requesterId) {
                notificationDao.insertNotification(
                    InAppNotificationEntity(
                        id = "notif_${UUID.randomUUID()}",
                        userId = m.userId,
                        title = "Match Completed — Rate Teammates!",
                        message = "'${game.title}' is complete. Tap to review teammates and boost reliability scores.",
                        type = "RATING_REMINDER",
                        referenceId = gameId,
                        senderId = game.creatorId,
                        senderName = game.creatorName
                    )
                )
            }
        }

        chatDao.insertMessage(
            ChatMessageEntity(
                id = "msg_${UUID.randomUUID()}",
                gameId = gameId,
                senderId = "system",
                senderName = "PlayLoop",
                messageText = "🏁 Match marked as COMPLETED! Great game everyone — remember to rate your teammates."
            )
        )

        Result.success(Unit)
    }

    suspend fun sendWelcomeNotificationsForNewUser(user: UserEntity) = withContext(Dispatchers.IO) {
        notificationDao.insertNotification(
            InAppNotificationEntity(
                id = "notif_${UUID.randomUUID()}",
                userId = user.id,
                title = "Welcome to PlayLoop, ${user.displayName}!",
                message = if (user.role == "OWNER") {
                    "Register your sports arena in Owner Portal to generate 7-day booking slots and accept reservations."
                } else {
                    "Discover nearby turfs, invite radar teammates, and split booking costs seamlessly."
                },
                type = "SYSTEM"
            )
        )

        if (user.role == "PLAYER") {
            val sampleGame = gameDao.getGameSync("game_weekend_7v7")
            if (sampleGame != null && sampleGame.status == "OPEN") {
                notificationDao.insertNotification(
                    InAppNotificationEntity(
                        id = "notif_${UUID.randomUUID()}",
                        userId = user.id,
                        title = "Squad Invitation from ${sampleGame.creatorName}",
                        message = "Join '${sampleGame.title}' at ${sampleGame.facilityName} (${sampleGame.date}, ${sampleGame.startTime}).",
                        type = "INVITATION",
                        referenceId = sampleGame.id,
                        senderId = sampleGame.creatorId,
                        senderName = sampleGame.creatorName,
                        requestStatus = "PENDING"
                    )
                )
            }
        }
    }

    // Team Match Chat Methods
    fun getGameChatMessages(gameId: String): Flow<List<ChatMessageEntity>> =
        chatDao.getChatMessagesForGame(gameId)

    suspend fun sendChatMessage(
        gameId: String,
        senderId: String,
        senderName: String,
        senderAvatar: String = "",
        messageText: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmed = messageText.trim()
        if (trimmed.isBlank()) return@withContext Result.failure(Exception("Message cannot be empty"))

        runCatching {
            val res = mongoApi.sendGameChatMessage(
                gameId,
                SendChatMessageRequest(
                    senderId = senderId,
                    senderName = senderName,
                    senderAvatar = senderAvatar,
                    messageText = trimmed
                )
            )
            val saved = res.body()?.message
            if (res.isSuccessful && saved != null) {
                chatDao.insertMessage(saved)
                return@withContext Result.success(Unit)
            }
        }.onFailure { Log.w("PlayLoopRepo", "sendChatMessage offline fallback: ${it.message}") }

        val message = ChatMessageEntity(
            id = "msg_${UUID.randomUUID()}",
            gameId = gameId,
            senderId = senderId,
            senderName = senderName,
            senderAvatar = senderAvatar,
            messageText = trimmed,
            timestamp = System.currentTimeMillis()
        )
        chatDao.insertMessage(message)
        Result.success(Unit)
    }

    suspend fun updateMemberPayment(gameId: String, userId: String, isPaid: Boolean) = withContext(Dispatchers.IO) {
        val member = gameDao.getMember(gameId, userId)
        if (member != null) {
            gameDao.updateMember(member.copy(paymentStatus = if (isPaid) "PAID" else "UNPAID"))
        }

        val remoteOk = runCatching {
            mongoApi.updateMemberPayment(gameId, userId, UpdatePaymentStatusRequest(isPaid)).isSuccessful
        }.getOrDefault(false)

        if (!remoteOk && isPaid && member != null) {
            val game = gameDao.getGameSync(gameId)
            if (game != null && game.creatorId != userId) {
                notificationDao.insertNotification(
                    InAppNotificationEntity(
                        id = "notif_${UUID.randomUUID()}",
                        userId = game.creatorId,
                        title = "Split Share Paid! 💸",
                        message = "${member.userName} marked their ₹${member.paidPaise / 100} share as PAID for '${game.title}'.",
                        type = "PAYMENT",
                        referenceId = gameId,
                        senderId = userId,
                        senderName = member.userName
                    )
                )
            }
        }
    }

    // Ratings & Scoring Formula
    fun getPlayerRatings(userId: String): Flow<List<PlayerRatingEntity>> = ratingDao.getRatingsForUser(userId)

    suspend fun submitRating(
        gameId: String,
        fromUserId: String,
        toUserId: String,
        toUserName: String,
        skillStars: Int,
        punctualityStars: Int,
        sportsmanshipStars: Int,
        feedback: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val res = mongoApi.submitRating(
                gameId,
                MongoRatingRequest(
                    fromUserId = fromUserId,
                    toUserId = toUserId,
                    toUserName = toUserName,
                    skillStars = skillStars,
                    punctualityStars = punctualityStars,
                    sportsmanshipStars = sportsmanshipStars,
                    feedback = feedback
                )
            )
            val saved = res.body()?.rating
            if (res.isSuccessful && saved != null) {
                ratingDao.insertRating(saved)
                syncFromMongo(fromUserId)
                return@withContext Result.success(Unit)
            }
        }.onFailure { Log.w("PlayLoopRepo", "submitRating offline fallback: ${it.message}") }

        val rating = PlayerRatingEntity(
            id = "${gameId}_${fromUserId}_${toUserId}",
            gameId = gameId,
            fromUserId = fromUserId,
            toUserId = toUserId,
            toUserName = toUserName,
            skillStars = skillStars,
            punctualityStars = punctualityStars,
            sportsmanshipStars = sportsmanshipStars,
            feedback = feedback
        )
        ratingDao.insertRating(rating)

        val targetUser = userDao.getUserById(toUserId)
        if (targetUser != null) {
            val newCount = targetUser.ratingsCount + 1
            val newAvg = ((targetUser.ratingAverage * targetUser.ratingsCount) + skillStars) / newCount
            val newReliability = calculateReliability(
                targetUser.attendancePercentage,
                newAvg,
                targetUser.gamesPlayed
            )
            userDao.updateUser(
                targetUser.copy(
                    ratingAverage = (newAvg * 10).toInt() / 10f,
                    ratingsCount = newCount,
                    reliabilityScore = newReliability
                )
            )
        }

        notificationDao.insertNotification(
            InAppNotificationEntity(
                id = "notif_${UUID.randomUUID()}",
                userId = toUserId,
                title = "New Teammate Review",
                message = "You received a $skillStars-star rating from your recent game! Reliability updated.",
                type = "RATING_REMINDER"
            )
        )

        Result.success(Unit)
    }

    // Notifications
    fun getNotificationsForUser(userId: String): Flow<List<InAppNotificationEntity>> =
        notificationDao.getNotificationsForUser(userId)

    suspend fun markNotificationAsRead(id: String) = withContext(Dispatchers.IO) {
        notificationDao.markAsRead(id)
        runCatching { mongoApi.markNotificationRead(id) }
            .onFailure { Log.w("PlayLoopRepo", "Remote markNotificationRead skipped: ${it.message}") }
    }

    suspend fun markAllNotificationsAsRead(userId: String) = withContext(Dispatchers.IO) {
        notificationDao.markAllAsRead(userId)
        runCatching { mongoApi.markAllNotificationsRead(userId) }
            .onFailure { Log.w("PlayLoopRepo", "Remote markAllNotificationsRead skipped: ${it.message}") }
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        db.clearAllTables()
    }

    companion object {
        fun calculateReliability(attendancePercent: Int, ratingAvg: Float, gamesPlayed: Int): Int {
            // Documented Transparent Formula:
            // 40% Attendance weight + 40% Teammate Rating weight + 20% Experience weight
            val attendanceFactor = (attendancePercent * 0.40).toInt()
            val ratingFactor = ((ratingAvg / 5.0f) * 40).toInt()
            val experienceFactor = (gamesPlayed.coerceAtMost(20) * 1.0).toInt()
            return (attendanceFactor + ratingFactor + experienceFactor).coerceIn(40, 100)
        }
    }
}
