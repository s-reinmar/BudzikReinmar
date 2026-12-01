package com.example.data.repository

import com.example.data.local.AlarmDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.domain.model.Alarm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface AlarmRepository {
    val alarms: Flow<List<Alarm>>
    suspend fun getById(id: Long): Alarm?
    suspend fun getEnabledAlarms(): List<Alarm>
    suspend fun upsert(alarm: Alarm): Long
    suspend fun setEnabled(id: Long, enabled: Boolean)
    suspend fun deleteById(id: Long)
}

class RoomAlarmRepository(
    private val alarmDao: AlarmDao
) : AlarmRepository {

    override val alarms: Flow<List<Alarm>> = alarmDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    override suspend fun getById(id: Long): Alarm? = alarmDao.getById(id)?.toDomain()

    override suspend fun getEnabledAlarms(): List<Alarm> =
        alarmDao.getEnabledAlarms().map { it.toDomain() }

    override suspend fun upsert(alarm: Alarm): Long {
        return if (alarm.id == 0L) {
            alarmDao.insert(alarm.toEntity())
        } else {
            alarmDao.update(alarm.toEntity())
            alarm.id
        }
    }

    override suspend fun setEnabled(id: Long, enabled: Boolean) {
        alarmDao.setEnabled(id, enabled)
    }

    override suspend fun deleteById(id: Long) {
        alarmDao.deleteById(id)
    }
}
