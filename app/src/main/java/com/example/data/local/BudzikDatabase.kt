package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [AlarmEntity::class, WakeHistoryEntity::class],
    version = 2,
    exportSchema = false
)
abstract class BudzikDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun wakeHistoryDao(): WakeHistoryDao

    companion object {
        @Volatile
        private var instance: BudzikDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE alarms ADD COLUMN wakeMissionType TEXT NOT NULL DEFAULT 'NONE'"
                )
                db.execSQL(
                    "ALTER TABLE alarms ADD COLUMN mathDifficulty TEXT NOT NULL DEFAULT 'MEDIUM'"
                )
                db.execSQL(
                    "ALTER TABLE alarms ADD COLUMN shakeTargetCount INTEGER NOT NULL DEFAULT 10"
                )
            }
        }

        fun getInstance(context: Context): BudzikDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BudzikDatabase::class.java,
                    "budzik_alarms.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
