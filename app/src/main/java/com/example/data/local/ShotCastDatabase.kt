package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProjectEntity::class, PrismProfileEntity::class],
    version = 5,
    exportSchema = false
)
abstract class ShotCastDatabase : RoomDatabase() {
    abstract fun shotCastDao(): ShotCastDao

    companion object {
        @Volatile
        private var INSTANCE: ShotCastDatabase? = null

        fun getInstance(context: Context): ShotCastDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShotCastDatabase::class.java,
                    "shotcast_studio.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
