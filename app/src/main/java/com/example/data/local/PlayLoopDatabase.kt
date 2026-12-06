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
    version = 6,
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
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}