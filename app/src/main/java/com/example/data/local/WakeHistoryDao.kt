package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WakeHistoryDao {
    @Query("SELECT * FROM wake_history ORDER BY actualWakeTimeMillis DESC LIMIT 60")
    fun observeRecent(): Flow<List<WakeHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WakeHistoryEntity): Long

    @Query("DELETE FROM wake_history")
    suspend fun clearAll()
}
