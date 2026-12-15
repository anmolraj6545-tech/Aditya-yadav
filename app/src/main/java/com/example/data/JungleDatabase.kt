package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RunRecordEntity::class,
        AchievementEntity::class,
        UnlockEntity::class,
        UpgradeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class JungleDatabase : RoomDatabase() {
    abstract fun jungleDao(): JungleDao

    companion object {
        @Volatile
        private var INSTANCE: JungleDatabase? = null

        fun getInstance(context: Context): JungleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JungleDatabase::class.java,
                    "jungle_escape_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
