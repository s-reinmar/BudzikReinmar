package com.example.data.repository

import com.example.data.local.WakeHistoryDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.domain.model.WakeHistoryRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface WakeHistoryRepository {
    val recentHistory: Flow<List<WakeHistoryRecord>>
    suspend fun recordWakeUp(record: WakeHistoryRecord): Long
    suspend fun clearAll()
}

class RoomWakeHistoryRepository(
    private val wakeHistoryDao: WakeHistoryDao
) : WakeHistoryRepository {

    override val recentHistory: Flow<List<WakeHistoryRecord>> =
        wakeHistoryDao.observeRecent().map { list -> list.map { it.toDomain() } }

    override suspend fun recordWakeUp(record: WakeHistoryRecord): Long =
        wakeHistoryDao.insert(record.toEntity())

    override suspend fun clearAll() {
        wakeHistoryDao.clearAll()
    }
}
