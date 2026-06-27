package com.example.railtrackindia.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrainStatusDao {
    @Query("SELECT * FROM train_status WHERE trainNumber = :trainNumber ORDER BY cachedAt DESC LIMIT 1")
    suspend fun getLatestTrainStatus(trainNumber: String): TrainStatusEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrainStatus(status: TrainStatusEntity)
    
    @Query("DELETE FROM train_status WHERE cachedAt < :expiryTimestamp")
    suspend fun deleteExpiredStatuses(expiryTimestamp: Long)
    
    @Query("SELECT * FROM train_status ORDER BY lastUpdatedAt DESC")
    fun getAllTrainStatuses(): Flow<List<TrainStatusEntity>>
}

@Dao
interface StationDao {
    @Query("SELECT * FROM stations")
    suspend fun getAllStations(): List<StationEntity>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stations: List<StationEntity>)
    
    @Query("SELECT * FROM stations WHERE code LIKE :query OR name LIKE :query LIMIT 10")
    suspend fun searchStations(query: String): List<StationEntity>
    
    @Query("DELETE FROM stations")
    suspend fun deleteAll()
}

@Dao
interface TrainDao {
    @Query("SELECT * FROM trains")
    suspend fun getAllTrains(): List<TrainEntity>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(trains: List<TrainEntity>)
    
    @Query("SELECT * FROM trains WHERE number LIKE :query OR name LIKE :query LIMIT 10")
    suspend fun searchTrains(query: String): List<TrainEntity>
    
    @Query("DELETE FROM trains")
    suspend fun deleteAll()
}

@Dao
interface RecentSearchDao {
    @Query("SELECT * FROM recent_searches ORDER BY searchedAt DESC LIMIT 10")
    fun getRecentSearches(): Flow<List<RecentSearchEntity>>
    
    @Insert
    suspend fun insertSearch(search: RecentSearchEntity)
    
    @Query("DELETE FROM recent_searches WHERE id NOT IN (SELECT id FROM recent_searches ORDER BY searchedAt DESC LIMIT 10)")
    suspend fun deleteOldSearches()
}

@Dao
interface RouteGeometryDao {
    @Query("SELECT * FROM route_geometry WHERE trainNumber = :trainNumber")
    suspend fun getRouteGeometry(trainNumber: String): RouteGeometryEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRouteGeometry(geometry: RouteGeometryEntity)
    
    @Query("DELETE FROM route_geometry WHERE cachedAt < :expiryTimestamp")
    suspend fun deleteExpiredGeometry(expiryTimestamp: Long)
}

@Dao
interface AppPreferencesDao {
    @Query("SELECT value FROM app_preferences WHERE `key` = :key")
    suspend fun getValue(key: String): String?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setValue(preference: AppPreferencesEntity)
}
