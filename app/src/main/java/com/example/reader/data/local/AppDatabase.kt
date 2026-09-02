package com.example.reader.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.reader.data.local.dao.BookDao
import com.example.reader.data.local.dao.ProgressDao
import com.example.reader.data.local.entity.Book
import com.example.reader.data.local.entity.ReadingProgress

@Database(
    entities = [Book::class, ReadingProgress::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun bookDao(): BookDao
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "reader.db"
                ).build().also { INSTANCE = it }
            }
    }
}
