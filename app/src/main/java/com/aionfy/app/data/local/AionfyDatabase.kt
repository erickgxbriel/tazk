package com.aionfy.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        FocusSessionEntity::class,
        HabitEntity::class,
        HabitLogEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(AionfyConverters::class)
abstract class AionfyDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun habitDao(): HabitDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE tasks ADD COLUMN recurrenceRule TEXT NOT NULL DEFAULT 'NONE'"
                )
            }
        }

        fun build(context: Context): AionfyDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AionfyDatabase::class.java,
                "aionfy.db"
            )
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
