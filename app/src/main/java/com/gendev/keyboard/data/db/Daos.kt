package com.gendev.keyboard.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<ClipboardEntry>>

    @Query("SELECT * FROM clipboard_entries WHERE text = :text LIMIT 1")
    suspend fun findByText(text: String): ClipboardEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ClipboardEntry): Long

    @Query("UPDATE clipboard_entries SET createdAt = :timestamp WHERE id = :id")
    suspend fun updateTimestamp(id: Long, timestamp: Long)

    @Query("UPDATE clipboard_entries SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM clipboard_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_entries WHERE isPinned = 0")
    suspend fun clearUnpinned()

    @Query("DELETE FROM clipboard_entries")
    suspend fun clearAll()

    @Query(
        """
        DELETE FROM clipboard_entries 
        WHERE isPinned = 0 AND id NOT IN (
            SELECT id FROM clipboard_entries WHERE isPinned = 0 ORDER BY createdAt DESC LIMIT :maxUnpinned
        )
        """
    )
    suspend fun pruneUnpinned(maxUnpinned: Int)
}

@Dao
interface UserWordDao {
    @Query("SELECT * FROM user_words ORDER BY frequency DESC, lastUsedAt DESC")
    fun observeAll(): Flow<List<UserWordEntry>>

    @Query("SELECT * FROM user_words WHERE language = :language ORDER BY frequency DESC, lastUsedAt DESC")
    fun observeByLanguage(language: String): Flow<List<UserWordEntry>>

    @Query("SELECT * FROM user_words WHERE word = :word AND language = :language LIMIT 1")
    suspend fun findWord(word: String, language: String): UserWordEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: UserWordEntry): Long

    @Query("UPDATE user_words SET frequency = frequency + 1, lastUsedAt = :timestamp WHERE id = :id")
    suspend fun incrementFrequency(id: Long, timestamp: Long)

    @Query("DELETE FROM user_words WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM user_words")
    suspend fun clearAll()
}
