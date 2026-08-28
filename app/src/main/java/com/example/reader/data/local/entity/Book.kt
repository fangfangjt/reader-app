package com.example.reader.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String? = null,
    val filePath: String,       // absolute path or content:// URI string
    val format: String,         // "txt", "epub", "pdf", etc.
    val coverPath: String? = null,
    val addedAt: Long = System.currentTimeMillis()
)
