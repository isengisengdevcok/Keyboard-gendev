package com.gendev.keyboard.data.repository

import android.content.Context
import com.gendev.keyboard.data.db.ClipboardDao
import com.gendev.keyboard.data.db.ClipboardEntry
import com.gendev.keyboard.data.db.GendevDatabase
import kotlinx.coroutines.flow.Flow

class ClipboardRepository private constructor(
    private val dao: ClipboardDao
) {
    val entries: Flow<List<ClipboardEntry>> = dao.observeAll()

    suspend fun saveClip(rawText: String, maxHistoryLimit: Int) {
        val text = rawText.trim()
        if (text.isEmpty() || text.length > MAX_CLIP_LENGTH) return

        val existing = dao.findByText(text)
        val now = System.currentTimeMillis()
        if (existing != null) {
            dao.updateTimestamp(existing.id, now)
        } else {
            dao.insert(ClipboardEntry(text = text, isPinned = false, createdAt = now))
        }
        dao.pruneUnpinned(maxHistoryLimit.coerceIn(5, 50))
    }

    suspend fun togglePin(entry: ClipboardEntry) {
        dao.setPinned(entry.id, !entry.isPinned)
    }

    suspend fun deleteEntry(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearUnpinned() {
        dao.clearUnpinned()
    }

    suspend fun clearAll() {
        dao.clearAll()
    }

    suspend fun enforceLimit(maxHistoryLimit: Int) {
        dao.pruneUnpinned(maxHistoryLimit.coerceIn(5, 50))
    }

    companion object {
        private const val MAX_CLIP_LENGTH = 8192

        @Volatile
        private var INSTANCE: ClipboardRepository? = null

        fun getInstance(context: Context): ClipboardRepository {
            return INSTANCE ?: synchronized(this) {
                val db = GendevDatabase.getInstance(context)
                INSTANCE ?: ClipboardRepository(db.clipboardDao()).also { INSTANCE = it }
            }
        }
    }
}
