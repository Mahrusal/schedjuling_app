package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ReminderContactEntity::class,
        TaskEntity::class,
        ScheduleEntity::class,
        ScheduleRecipientEntity::class,
        ReminderLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(DayFlowTypeConverters::class)
abstract class DayFlowDatabase : RoomDatabase() {
    abstract fun dayFlowDao(): DayFlowDao

    companion object {
        @Volatile
        private var INSTANCE: DayFlowDatabase? = null

        fun getInstance(context: Context): DayFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DayFlowDatabase::class.java,
                    "dayflow_database"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
