package com.example.railtrackindia.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "train_status")
data class TrainStatusEntity(
    @PrimaryKey val trainNumberWithDate: String, // "12919_2026-06-22"
    val trainNumber: String,
    val trainName: String,
    val status: String,
    val delayMinutes: Int,
    val lastUpdatedAt: Long, // timestamp in millis
    val jsonData: String, // Full LiveTrainStatus serialized as JSON
    val cachedAt: Long // timestamp when cached
)

@Entity(tableName = "stations")
data class StationEntity(
    @PrimaryKey val code: String,
    val name: String,
    val cachedAt: Long
)

@Entity(tableName = "trains")
data class TrainEntity(
    @PrimaryKey val number: String,
    val name: String,
    val cachedAt: Long
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trainNumber: String,
    val trainName: String,
    val searchedAt: Long
)

@Entity(tableName = "route_geometry")
data class RouteGeometryEntity(
    @PrimaryKey val trainNumber: String,
    val geoJsonData: String, // Serialized GeoJSON
    val cachedAt: Long
)

@Entity(tableName = "app_preferences")
data class AppPreferencesEntity(
    @PrimaryKey val key: String,
    val value: String
)
