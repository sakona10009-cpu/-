package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SupplicationEntity::class,
        SupplicationSectionEntity::class,
        ReaderEntity::class,
        AudioFileEntity::class,
        LocalProgressEntity::class,
        LocalReviewEntity::class,
        LocalAchievementEntity::class,
        LocalNotificationEntity::class,
        LocalPlaybackStateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RifqatDatabase : RoomDatabase() {
    abstract fun supplicationDao(): SupplicationDao
    abstract fun readerDao(): ReaderDao
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var INSTANCE: RifqatDatabase? = null

        fun getInstance(context: Context): RifqatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RifqatDatabase::class.java,
                    "rifqat_al_dhikr.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also {
                    INSTANCE = it
                }
            }
        }
    }
}
