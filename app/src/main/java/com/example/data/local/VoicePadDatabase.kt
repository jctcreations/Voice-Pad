package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_items")
data class SavedItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val text: String,
    val category: String,
    val isPhraseboard: Boolean,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface SavedItemDao {
    @Query("SELECT * FROM saved_items ORDER BY isPinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<SavedItemEntity>>

    @Query("SELECT * FROM saved_items WHERE isPhraseboard = 1 AND isPinned = 1 ORDER BY createdAt DESC")
    fun observePinnedPhrases(): Flow<List<SavedItemEntity>>

    @Query("SELECT COUNT(*) FROM saved_items WHERE isPhraseboard = 1")
    suspend fun countPhraseboardItems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SavedItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SavedItemEntity>)

    @Query("UPDATE saved_items SET isPinned = :pinned WHERE id = :id")
    suspend fun updatePinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM saved_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_items WHERE isPhraseboard = 0")
    suspend fun clearHistory()
}

@Database(entities = [SavedItemEntity::class], version = 1, exportSchema = false)
abstract class VoicePadDatabase : RoomDatabase() {
    abstract fun savedItemDao(): SavedItemDao

    companion object {
        @Volatile
        private var INSTANCE: VoicePadDatabase? = null

        fun getInstance(context: Context): VoicePadDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoicePadDatabase::class.java,
                    "voicepad_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class SavedItemsRepository(private val dao: SavedItemDao) {
    val allItems: Flow<List<SavedItemEntity>> = dao.observeAll()
    val pinnedPhrases: Flow<List<SavedItemEntity>> = dao.observePinnedPhrases()

    suspend fun seedStarterPhrasesIfEmpty() {
        if (dao.countPhraseboardItems() == 0) {
            val now = System.currentTimeMillis()
            val starters = listOf(
                SavedItemEntity(
                    title = "Warm Greeting",
                    text = "Hello! Thanks for speaking with me today. How can I help you?",
                    category = "Everyday",
                    isPhraseboard = true,
                    isPinned = true,
                    createdAt = now - 5_000L
                ),
                SavedItemEntity(
                    title = "Moment Please",
                    text = "One moment please, I am typing my response right now.",
                    category = "Assistive",
                    isPhraseboard = true,
                    isPinned = true,
                    createdAt = now - 4_000L
                ),
                SavedItemEntity(
                    title = "Could You Repeat?",
                    text = "Excuse me, could you please repeat that a little more slowly?",
                    category = "Assistive",
                    isPhraseboard = true,
                    isPinned = true,
                    createdAt = now - 3_000L
                ),
                SavedItemEntity(
                    title = "Voice Clarity Check",
                    text = "Testing one, two, three. Adjusting speech rate and pitch for natural clarity.",
                    category = "Audio Check",
                    isPhraseboard = true,
                    isPinned = false,
                    createdAt = now - 2_000L
                ),
                SavedItemEntity(
                    title = "Presentation Intro",
                    text = "Welcome everyone. Today we will walk through our key highlights and next steps.",
                    category = "Stage & Notes",
                    isPhraseboard = true,
                    isPinned = false,
                    createdAt = now - 1_000L
                )
            )
            dao.insertAll(starters)
        }
    }

    suspend fun addPhrase(title: String, text: String, category: String, pinned: Boolean = true) {
        val cleanedText = text.trim()
        if (cleanedText.isEmpty()) return
        dao.insert(
            SavedItemEntity(
                title = title.trim().ifEmpty { cleanedText.take(28) },
                text = cleanedText,
                category = category.trim().ifEmpty { "Custom" },
                isPhraseboard = true,
                isPinned = pinned
            )
        )
    }

    suspend fun recordHistoryClip(text: String, category: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        dao.insert(
            SavedItemEntity(
                title = cleaned.take(36),
                text = cleaned,
                category = category,
                isPhraseboard = false,
                isPinned = false
            )
        )
    }

    suspend fun togglePinned(id: Long, currentlyPinned: Boolean) {
        dao.updatePinned(id, !currentlyPinned)
    }

    suspend fun deleteItem(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearTranscriptHistory() {
        dao.clearHistory()
    }
}
