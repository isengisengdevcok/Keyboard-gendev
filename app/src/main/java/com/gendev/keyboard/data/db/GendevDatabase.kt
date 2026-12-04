package com.gendev.keyboard.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ClipboardEntry::class, UserWordEntry::class],
    version = 1,
    exportSchema = false
)
abstract class GendevDatabase : RoomDatabase() {
    abstract fun clipboardDao(): ClipboardDao
    abstract fun userWordDao(): UserWordDao

    companion object {
        @Volatile
        private var INSTANCE: GendevDatabase? = null

        fun getInstance(context: Context): GendevDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GendevDatabase::class.java,
                    "gendev_keyboard.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
