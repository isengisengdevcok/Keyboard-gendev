package com.gendev.keyboard.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "clipboard_entries")
data class ClipboardEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "user_words",
    indices = [Index(value = ["word", "language"], unique = true)]
)
data class UserWordEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val word: String,
    val language: String,
    val frequency: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)
