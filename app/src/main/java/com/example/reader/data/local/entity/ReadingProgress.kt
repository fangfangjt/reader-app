package com.example.reader.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reading_progress")
data class ReadingProgress(
    @PrimaryKey val bookId: Long,
    val characterOffset: Int = 0,   // position within the parsed text
    val percentComplete: Float = 0f,
    val lastReadAt: Long = System.currentTimeMillis()
)
