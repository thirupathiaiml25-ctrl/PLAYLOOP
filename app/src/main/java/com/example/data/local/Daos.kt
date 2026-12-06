package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.BookingEntity
import com.example.data.model.FacilityEntity
import com.example.data.model.GameEntity
import com.example.data.model.GameMemberEntity
import com.example.data.model.InAppNotificationEntity
import com.example.data.model.PlayerRatingEntity
import com.example.data.model.SlotEntity
import com.example.data.model.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :id")
    fun getUserByIdFlow(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE role = 'PLAYER'")
    fun getAllPlayersFlow(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE role = 'PLAYER'")
    suspend fun getAllPlayers(): List<UserEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserEntity>)

    @Update
    suspend fun updateUser(user: UserEntity)
}

@Dao
interface FacilityDao {
    @Query("SELECT * FROM facilities ORDER BY rating DESC")
    fun getAllFacilities(): Flow<List<FacilityEntity>>

    @Query("SELECT * FROM facilities WHERE id = :id")
    fun getFacilityById(id: String): Flow<FacilityEntity?>

    @Query("SELECT * FROM facilities WHERE id = :id")
    suspend fun getFacilitySync(id: String): FacilityEntity?

    @Query("SELECT * FROM facilities WHERE ownerId = :ownerId")
    fun getFacilitiesByOwner(ownerId: String): Flow<List<FacilityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFacility(facility: FacilityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFacilities(facilities: List<FacilityEntity>)

    @Update
    suspend fun updateFacility(facility: FacilityEntity)

    @Query("DELETE FROM facilities WHERE id = :id")
    suspend fun deleteFacility(id: String)
}

@Dao
interface SlotDao {
    @Query("SELECT * FROM slots WHERE facilityId = :facilityId AND date = :date ORDER BY startTime ASC")
    fun getSlotsForFacilityAndDate(facilityId: String, date: String): Flow<List<SlotEntity>>

    @Query("SELECT * FROM slots WHERE facilityId = :facilityId AND date = :date ORDER BY startTime ASC")
    suspend fun getSlotsSync(facilityId: String, date: String): List<SlotEntity>

    @Query("SELECT * FROM slots WHERE id = :id")
    suspend fun getSlotById(id: String): SlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlots(slots: List<SlotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlot(slot: SlotEntity)

    @Update
    suspend fun updateSlot(slot: SlotEntity)

    @Query("DELETE FROM slots WHERE facilityId = :facilityId")
    suspend fun deleteSlotsForFacility(facilityId: String)
}

@Dao
interface BookingDao {
    @Query("SELECT * FROM bookings ORDER BY createdAt DESC")
    fun getAllBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE userId = :userId ORDER BY createdAt DESC")
    fun getBookingsByUser(userId: String): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE facilityId = :facilityId ORDER BY createdAt DESC")
    fun getBookingsForFacility(facilityId: String): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE facilityId IN (:facilityIds) ORDER BY createdAt DESC")
    fun getBookingsForFacilities(facilityIds: List<String>): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE id = :id")
    suspend fun getBookingById(id: String): BookingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: BookingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookings(bookings: List<BookingEntity>)

    @Update
    suspend fun updateBooking(booking: BookingEntity)
}

@Dao
interface GameDao {
    @Query("SELECT * FROM games WHERE status != 'CANCELLED' ORDER BY createdAt DESC")
    fun getAllOpenGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE id = :id")
    fun getGameById(id: String): Flow<GameEntity?>

    @Query("SELECT * FROM games WHERE id = :id")
    suspend fun getGameSync(id: String): GameEntity?

    @Query("SELECT * FROM games WHERE creatorId = :userId ORDER BY createdAt DESC")
    fun getGamesCreatedByUser(userId: String): Flow<List<GameEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGame(game: GameEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGames(games: List<GameEntity>)

    @Update
    suspend fun updateGame(game: GameEntity)

    @Query("SELECT * FROM game_members WHERE gameId = :gameId")
    fun getGameMembers(gameId: String): Flow<List<GameMemberEntity>>

    @Query("SELECT * FROM game_members")
    fun getAllGameMembers(): Flow<List<GameMemberEntity>>

    @Query("SELECT * FROM game_members WHERE gameId = :gameId")
    suspend fun getGameMembersSync(gameId: String): List<GameMemberEntity>

    @Query("SELECT * FROM game_members WHERE gameId = :gameId AND userId = :userId")
    suspend fun getMember(gameId: String, userId: String): GameMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: GameMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<GameMemberEntity>)

    @Update
    suspend fun updateMember(member: GameMemberEntity)

    @Query("DELETE FROM game_members WHERE gameId = :gameId AND userId = :userId")
    suspend fun deleteMember(gameId: String, userId: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId OR senderId = :userId ORDER BY createdAt DESC")
    fun getNotificationsForUser(userId: String): Flow<List<InAppNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: InAppNotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifications: List<InAppNotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllAsRead(userId: String)

    @Query("UPDATE notifications SET requestStatus = :status, isRead = 1 WHERE id = :id")
    suspend fun updateRequestStatus(id: String, status: String)

    @Query("UPDATE notifications SET requestStatus = :status, isRead = 1 WHERE referenceId = :referenceId AND senderId = :senderId AND type = :type")
    suspend fun updateRequestStatusByReference(referenceId: String, senderId: String, type: String, status: String)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteNotification(id: String)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC")
    fun getAllChatMessages(): Flow<List<com.example.data.model.ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE gameId = :gameId ORDER BY timestamp ASC")
    fun getChatMessagesForGame(gameId: String): Flow<List<com.example.data.model.ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: com.example.data.model.ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<com.example.data.model.ChatMessageEntity>)
}

@Dao
interface RatingDao {
    @Query("SELECT * FROM player_ratings WHERE toUserId = :toUserId ORDER BY createdAt DESC")
    fun getRatingsForUser(toUserId: String): Flow<List<PlayerRatingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRating(rating: PlayerRatingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRatings(ratings: List<PlayerRatingEntity>)
}
