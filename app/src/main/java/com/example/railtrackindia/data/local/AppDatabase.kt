package com.example.railtrackindia.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrainStatusEntity::class,
        StationEntity::class,
        TrainEntity::class,
        RecentSearchEntity::class,
        RouteGeometryEntity::class,
        AppPreferencesEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trainStatusDao(): TrainStatusDao
    abstract fun stationDao(): StationDao
    abstract fun trainDao(): TrainDao
    abstract fun recentSearchDao(): RecentSearchDao
    abstract fun routeGeometryDao(): RouteGeometryDao
    abstract fun appPreferencesDao(): AppPreferencesDao
}
