package com.example.neuralbitev3.nutritionist

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

// ---------------------------------------------------------------------
// UserProfile persistence
// ---------------------------------------------------------------------

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val age: Int,
    val gender: String,
    val currentDisease: String,   // comma-separated -- see toDomain()/toEntity()
    val healthHistory: String,    // comma-separated
    val dietaryPreference: String,
    val budgetLevel: String,
    val durationDays: Int,
    val createdAt: Long = System.currentTimeMillis()
)

fun UserProfileEntity.toDomain(): UserProfile = UserProfile(
    age = age,
    gender = gender,
    currentDisease = currentDisease.split(",").map { it.trim() }.filter { it.isNotBlank() },
    healthHistory = healthHistory.split(",").map { it.trim() }.filter { it.isNotBlank() },
    dietaryPreference = dietaryPreference,
    budgetLevel = budgetLevel,
    durationDays = durationDays
)

fun UserProfile.toEntity(): UserProfileEntity = UserProfileEntity(
    age = age,
    gender = gender,
    currentDisease = currentDisease.joinToString(","),
    healthHistory = healthHistory.joinToString(","),
    dietaryPreference = dietaryPreference,
    budgetLevel = budgetLevel,
    durationDays = durationDays
)

@Dao
interface UserProfileDao {
    @Insert
    suspend fun insert(profile: UserProfileEntity): Long

    @Query("SELECT * FROM user_profiles ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatest(): UserProfileEntity?

    @Query("SELECT * FROM user_profiles ORDER BY createdAt DESC")
    fun getAll(): Flow<List<UserProfileEntity>>
}

// ---------------------------------------------------------------------
// Chat history persistence
// ---------------------------------------------------------------------

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface ChatMessageDao {
    @Insert
    suspend fun insert(message: ChatMessageEntity)

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAll(): Flow<List<ChatMessageEntity>>

    @Query("DELETE FROM chat_messages")
    suspend fun clear()
}

// ---------------------------------------------------------------------
// Database
// ---------------------------------------------------------------------

@Database(
    entities = [UserProfileEntity::class, ChatMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nutritionist.db"
                ).build().also { INSTANCE = it }
            }
    }
}
