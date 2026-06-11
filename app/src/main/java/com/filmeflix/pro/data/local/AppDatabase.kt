package com.filmeflix.pro.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.filmeflix.pro.data.local.dao.MovieDao
import com.filmeflix.pro.data.local.dao.SyncQueueDao
import com.filmeflix.pro.data.local.dao.UserDao
import com.filmeflix.pro.data.local.entity.MovieEntity
import com.filmeflix.pro.data.local.entity.SyncQueueEntity
import com.filmeflix.pro.data.local.entity.UserEntity

@Database(
    entities = [MovieEntity::class, UserEntity::class, SyncQueueEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun movieDao(): MovieDao
    abstract fun userDao(): UserDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cinetrack_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
