package com.example.reader.data.repository

import com.example.reader.data.local.dao.ProgressDao
import com.example.reader.data.local.entity.ReadingProgress

class ProgressRepository(private val progressDao: ProgressDao) {

    suspend fun getProgress(bookId: Long): ReadingProgress? = progressDao.get(bookId)

    suspend fun saveProgress(bookId: Long, characterOffset: Int, percentComplete: Float) {
        progressDao.upsert(
            ReadingProgress(
                bookId = bookId,
                characterOffset = characterOffset,
                percentComplete = percentComplete
            )
        )
    }
}
