package com.example.cityexplorer.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.cityexplorer.CityDao
import com.example.cityexplorer.WalksHistoryDao

@Database(
    entities = [
        User::class,
        WalksHistory::class,
        City::class,
        TrackPoint::class,
        Street::class,
        StreetSection::class
    ],
    version = 6
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun walksHistoryDao(): WalksHistoryDao
    abstract fun cityDao(): CityDao
    abstract fun trackPointDao(): TrackPointDao
    abstract fun streetDao(): StreetDao
    abstract fun streetSectionDao(): StreetSectionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "city_explorer_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}