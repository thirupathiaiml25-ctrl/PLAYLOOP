package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.BookingEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.FacilityEntity
import com.example.data.model.GameEntity
import com.example.data.model.GameMemberEntity
import com.example.data.model.InAppNotificationEntity
import com.example.data.model.PlayerRatingEntity
import com.example.data.model.SlotEntity
import com.example.data.model.UserEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Database(
    entities = [
        UserEntity::class,
        FacilityEntity::class,
        SlotEntity::class,
        BookingEntity::class,
        GameEntity::class,
        GameMemberEntity::class,
        PlayerRatingEntity::class,
        InAppNotificationEntity::class,
        ChatMessageEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class PlayLoopDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun facilityDao(): FacilityDao
    abstract fun slotDao(): SlotDao
    abstract fun bookingDao(): BookingDao
    abstract fun gameDao(): GameDao
    abstract fun notificationDao(): NotificationDao
    abstract fun ratingDao(): RatingDao
    abstract fun chatDao(): ChatDao

    companion object {
        @Volatile
        private var INSTANCE: PlayLoopDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): PlayLoopDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PlayLoopDatabase::class.java,
                    "playloop_database"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            scope.launch(Dispatchers.IO) {
                                INSTANCE?.let { database ->
                                    seedStarterEcosystem(database)
                                }
                            }
                        }
                    })
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun seedStarterEcosystem(db: PlayLoopDatabase) {
            val userDao = db.userDao()
            val facilityDao = db.facilityDao()
            val slotDao = db.slotDao()
            val gameDao = db.gameDao()
            val chatDao = db.chatDao()

            // Demo Turf Owner
            val owner = UserEntity(
                id = "owner_skyline",
                email = "owner@skylinearena.in",
                username = "skyline_owner",
                displayName = "Vikram Mehta",
                role = "OWNER",
                preferredSports = "Football,Cricket",
                locationArea = "Indiranagar, Bangalore",
                latitude = 12.9784,
                longitude = 77.6408,
                locationSharingEnabled = false,
                password = "password123"
            )
            userDao.insertUser(owner)

            // Nearby Radar-Enabled Athletes
            val players = listOf(
                UserEntity(
                    id = "player_marcus",
                    email = "marcus@playloop.in",
                    username = "marcus_striker",
                    displayName = "Marcus Sterling",
                    role = "PLAYER",
                    preferredSports = "Football,Cricket",
                    skillLevel = "Advanced",
                    locationArea = "Indiranagar, Bangalore",
                    latitude = 12.9756,
                    longitude = 77.6066,
                    locationSharingEnabled = true,
                    gamesPlayed = 24,
                    attendancePercentage = 98,
                    ratingAverage = 4.9f,
                    ratingsCount = 19,
                    reliabilityScore = 96,
                    password = "password123"
                ),
                UserEntity(
                    id = "player_rohan",
                    email = "rohan@playloop.in",
                    username = "rohan_pace",
                    displayName = "Rohan Verma",
                    role = "PLAYER",
                    preferredSports = "Cricket,Badminton",
                    skillLevel = "Intermediate",
                    locationArea = "Koramangala, Bangalore",
                    latitude = 12.9612,
                    longitude = 77.6194,
                    locationSharingEnabled = true,
                    gamesPlayed = 15,
                    attendancePercentage = 95,
                    ratingAverage = 4.7f,
                    ratingsCount = 12,
                    reliabilityScore = 91,
                    password = "password123"
                ),
                UserEntity(
                    id = "player_ananya",
                    email = "ananya@playloop.in",
                    username = "ananya_smash",
                    displayName = "Ananya Rao",
                    role = "PLAYER",
                    preferredSports = "Badminton,Tennis",
                    skillLevel = "Semi-Pro",
                    locationArea = "Ulsoor, Bangalore",
                    latitude = 12.9817,
                    longitude = 77.6285,
                    locationSharingEnabled = true,
                    gamesPlayed = 31,
                    attendancePercentage = 99,
                    ratingAverage = 4.9f,
                    ratingsCount = 26,
                    reliabilityScore = 98,
                    password = "password123"
                )
            )
            players.forEach { userDao.insertUser(it) }

            // Starter Facilities
            val facilities = listOf(
                FacilityEntity(
                    id = "fac_skyline",
                    ownerId = owner.id,
                    name = "Skyline Turf Arena",
                    description = "FIFA-grade 7v7 shock-absorbent turf with LED floodlights, dugout seating, and chilled water stations.",
                    sports = "Football,Cricket",
                    address = "100 Feet Road, HAL 2nd Stage, Indiranagar",
                    area = "Indiranagar, Bangalore",
                    latitude = 12.9784,
                    longitude = 77.6408,
                    pricePerHourPaise = 120000L,
                    slotDurationMinutes = 60,
                    openTime = "06:00",
                    closeTime = "23:00",
                    amenities = "Floodlights,Parking,Changing Rooms,Showers,Drinking Water",
                    isIndoor = false,
                    rating = 4.9f,
                    reviewsCount = 64
                ),
                FacilityEntity(
                    id = "fac_apex",
                    ownerId = owner.id,
                    name = "Apex Box Cricket & Rooftop",
                    description = "Rooftop box cricket & 5v5 futsal turf with high safety netting and stadium lighting.",
                    sports = "Cricket,Football",
                    address = "80 Feet Road, 4th Block, Koramangala",
                    area = "Koramangala, Bangalore",
                    latitude = 12.9352,
                    longitude = 77.6245,
                    pricePerHourPaise = 90000L,
                    slotDurationMinutes = 60,
                    openTime = "07:00",
                    closeTime = "22:00",
                    amenities = "Floodlights,Equipment Rental,Cafeteria,Parking",
                    isIndoor = false,
                    rating = 4.7f,
                    reviewsCount = 42
                ),
                FacilityEntity(
                    id = "fac_smashzone",
                    ownerId = owner.id,
                    name = "SmashZone Indoor Courts",
                    description = "BWF-approved wooden & synthetic cushioned indoor courts with climate control.",
                    sports = "Badminton,Tennis,Basketball",
                    address = "Cambridge Layout, Ulsoor",
                    area = "Ulsoor, Bangalore",
                    latitude = 12.9749,
                    longitude = 77.6295,
                    pricePerHourPaise = 70000L,
                    slotDurationMinutes = 60,
                    openTime = "06:00",
                    closeTime = "22:00",
                    amenities = "AC Courts,Showers,Locker Facility,Equipment Rental",
                    isIndoor = true,
                    rating = 4.8f,
                    reviewsCount = 51
                )
            )
            facilityDao.insertFacilities(facilities)

            // Generate 7 days of slots for starter facilities
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dates = (0..6).map { offset ->
                Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }.time.let { dateFormat.format(it) }
            }
            val allSlots = mutableListOf<SlotEntity>()
            for (fac in facilities) {
                val openH = fac.openTime.substringBefore(":").toIntOrNull() ?: 6
                val closeH = fac.closeTime.substringBefore(":").toIntOrNull() ?: 23
                for (d in dates) {
                    for (hour in openH until closeH) {
                        val start = String.format(Locale.US, "%02d:00", hour)
                        val end = String.format(Locale.US, "%02d:00", hour + 1)
                        allSlots.add(
                            SlotEntity(
                                id = "${fac.id}_${d}_${start}",
                                facilityId = fac.id,
                                date = d,
                                startTime = start,
                                endTime = end,
                                pricePaise = fac.pricePerHourPaise,
                                isBooked = false,
                                isBlocked = false
                            )
                        )
                    }
                }
            }
            slotDao.insertSlots(allSlots)

            // Starter Open Community Match + Team Chat
            val today = dates.first()
            val sampleGameId = "game_weekend_7v7"
            gameDao.insertGame(
                GameEntity(
                    id = sampleGameId,
                    creatorId = "player_marcus",
                    creatorName = "Marcus Sterling",
                    facilityId = "fac_skyline",
                    facilityName = "Skyline Turf Arena",
                    sport = "Football",
                    title = "Evening Floodlit 7v7 Clash",
                    date = today,
                    startTime = "19:00",
                    endTime = "20:00",
                    maxPlayers = 10,
                    confirmedPlayersCount = 2,
                    openPositions = 8,
                    totalCostPaise = 120000L,
                    skillLevel = "Intermediate",
                    description = "Friendly 7v7 under lights. Bibs & match football provided. Split updates automatically as players join!",
                    status = "OPEN"
                )
            )
            gameDao.insertMember(
                GameMemberEntity(
                    id = "$sampleGameId-player_marcus",
                    gameId = sampleGameId,
                    userId = "player_marcus",
                    userName = "Marcus Sterling",
                    skillLevel = "Advanced",
                    role = "CREATOR",
                    requestStatus = "ACCEPTED",
                    paidPaise = 60000L,
                    paymentStatus = "PAID"
                )
            )
            gameDao.insertMember(
                GameMemberEntity(
                    id = "$sampleGameId-player_rohan",
                    gameId = sampleGameId,
                    userId = "player_rohan",
                    userName = "Rohan Verma",
                    skillLevel = "Intermediate",
                    role = "MEMBER",
                    requestStatus = "ACCEPTED",
                    paidPaise = 60000L,
                    paymentStatus = "PAID"
                )
            )
            chatDao.insertMessage(
                ChatMessageEntity(
                    id = "msg_seed_1",
                    gameId = sampleGameId,
                    senderId = "system",
                    senderName = "PlayLoop",
                    messageText = "⚽ Match room created for Evening Floodlit 7v7 Clash! Cost split updates live as squad members are approved.",
                    timestamp = System.currentTimeMillis() - 3600000L
                )
            )
            chatDao.insertMessage(
                ChatMessageEntity(
                    id = "msg_seed_2",
                    gameId = sampleGameId,
                    senderId = "player_marcus",
                    senderName = "Marcus Sterling",
                    messageText = "Hey squad! Turf is confirmed at 7 PM. Request to join and drop a message here!",
                    timestamp = System.currentTimeMillis() - 1800000L
                )
            )
        }
    }
}