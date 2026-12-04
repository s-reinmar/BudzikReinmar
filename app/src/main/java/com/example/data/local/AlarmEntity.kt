package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val hour: Int,
    val minute: Int,
    val label: String,
    val isEnabled: Boolean,
    val repeatDaysMask: Int,
    val smartWakeEnabled: Boolean,
    val smartWindowMinutes: Int,
    val smartSensitivity: String,
    val fadeInSeconds: Int,
    val vibrate: Boolean,
    val snoozeMinutes: Int,
    val ringtoneUri: String?,
    val ringtoneTitle: String,
    val wakeMissionType: String = "NONE",
    val mathDifficulty: String = "MEDIUM",
    val shakeTargetCount: Int = 10,
    val createdAtMillis: Long
)
