package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AlarmEntity::class, WakeHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BudzikDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun wakeHistoryDao(): WakeHistoryDao

    companion object {
        @Volatile
        private var instance: BudzikDatabase? = null

        fun getInstance(context: Context): BudzikDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BudzikDatabase::class.java,
                    "budzik_alarms.db"
                ).build().also { instance = it }
            }
    }
}
