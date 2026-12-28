package com.wenbo.biblereading.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChapterEntity::class,
        VerseGroupEntity::class,
        ReadStatusEntity::class,
        NoteEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chapterDao(): ChapterDao
    abstract fun readStatusDao(): ReadStatusDao
    abstract fun noteDao(): NoteDao

    companion object {
        private const val DB_NAME = "bible_reading.db"

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME).build()
    }
}
