package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wake_history")
data class WakeHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val alarmId: Long,
    val alarmLabel: String,
    val scheduledTimeMillis: Long,
    val actualWakeTimeMillis: Long,
    val minutesEarly: Int,
    val triggerReason: String,
    val peakMotionScore: Float
)
