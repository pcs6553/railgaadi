package com.example.railtrackindia.data.repository

import com.example.railtrackindia.data.local.*
import com.example.railtrackindia.data.network.LiveTrainStatus
import com.example.railtrackindia.data.network.RailRadarApiService
import com.example.railtrackindia.data.network.TrainRouteGeometry
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

class TrainRepository @Inject constructor(
    private val apiService: RailRadarApiService,
    private val trainStatusDao: TrainStatusDao,
    private val trainDao: TrainDao,
    private val stationDao: StationDao,
    private val recentSearchDao: RecentSearchDao,
    private val routeGeometryDao: RouteGeometryDao,
    private val appPreferencesDao: AppPreferencesDao,
    private val rateLimiter: RateLimiter,
    private val json: Json
) {
    companion object {
        private const val CACHE_TTL_MS = 5 * 60 * 1000L // 5 minutes
        private const val LOOKUP_CACHE_TTL_MS = 24 * 60 * 60 * 1000L // 24 hours
    }
    
    // Search trains with autocomplete
    suspend fun searchTrains(query: String): Result<List<TrainSearchResult>> {
        // First, try local cache
        val localResults = trainDao.searchTrains("%$query%")
        
        if (localResults.isNotEmpty()) {
            return Result.success(localResults.map { TrainSearchResult(it.number, it.name) })
        }
        
        // If cache is empty or stale, fetch from API (respecting rate limit)
        if (rateLimiter.canMakeRequest()) {
            try {
                val response = apiService.getTrainLookup()
                if (response.success && response.data != null) {
                    rateLimiter.recordRequest()
                    // Cache all trains
                    val entities = response.data.map { (number, name) ->
                        TrainEntity(number, name, System.currentTimeMillis())
                    }
                    trainDao.insertAll(entities)
                    // Return filtered results
                    return Result.success(
                        entities.filter { it.number.contains(query, ignoreCase = true) || 
                                         it.name.contains(query, ignoreCase = true) }
                            .map { TrainSearchResult(it.number, it.name) }
                    )
                }
            } catch (e: Exception) {
                return Result.failure(e)
            }
        }
        
        // Quota exhausted or API failed, return cached results
        return Result.success(localResults.map { TrainSearchResult(it.number, it.name) })
    }
    
    // Search stations with autocomplete
    suspend fun searchStations(query: String): Result<List<StationSearchResult>> {
        val localResults = stationDao.searchStations("%$query%")
        
        if (localResults.isNotEmpty()) {
            return Result.success(localResults.map { StationSearchResult(it.code, it.name) })
        }
        
        if (rateLimiter.canMakeRequest()) {
            try {
                val response = apiService.getStationLookup()
                if (response.success && response.data != null) {
                    rateLimiter.recordRequest()
                    val entities = response.data.map { (code, name) ->
                        StationEntity(code, name, System.currentTimeMillis())
                    }
                    stationDao.insertAll(entities)
                    return Result.success(
                        entities.filter { it.code.contains(query, ignoreCase = true) || 
                                         it.name.contains(query, ignoreCase = true) }
                            .take(10)
                            .map { StationSearchResult(it.code, it.name) }
                    )
                }
            } catch (e: Exception) {
                return Result.failure(e)
            }
        }
        
        return Result.success(localResults.map { StationSearchResult(it.code, it.name) })
    }
    
    // Get live train status
    suspend fun getLiveTrainStatus(trainNumber: String, forceRefresh: Boolean = false): Result<LiveTrainStatus> {
        // Check cache first
        if (!forceRefresh) {
            val cached = trainStatusDao.getLatestTrainStatus(trainNumber)
            if (cached != null && System.currentTimeMillis() - cached.cachedAt < CACHE_TTL_MS) {
                // Cache is fresh, return cached data
                val liveStatus = json.decodeFromString<LiveTrainStatus>(cached.jsonData)
                return Result.success(liveStatus)
            }
        }
        
        // Cache miss or stale, fetch from API
        if (rateLimiter.canMakeRequest()) {
            try {
                val response = apiService.getLiveTrainStatus(trainNumber)
                if (response.success && response.data != null) {
                    rateLimiter.recordRequest()
                    val status = response.data
                    // Cache the response
                    val entity = TrainStatusEntity(
                        trainNumberWithDate = "${status.trainNumber}_${status.startDate}",
                        trainNumber = status.trainNumber,
                        trainName = status.trainName,
                        status = status.status.name,
                        delayMinutes = status.delayMinutes,
                        lastUpdatedAt = System.currentTimeMillis(),
                        jsonData = json.encodeToString(status),
                        cachedAt = System.currentTimeMillis()
                    )
                    trainStatusDao.insertTrainStatus(entity)
                    return Result.success(status)
                } else {
                    return Result.failure(Exception(response.error?.message ?: "Unknown error"))
                }
            } catch (e: Exception) {
                // Network error, try to return cached data
                val cached = trainStatusDao.getLatestTrainStatus(trainNumber)
                if (cached != null) {
                    val liveStatus = json.decodeFromString<LiveTrainStatus>(cached.jsonData)
                    return Result.success(liveStatus)
                }
                return Result.failure(e)
            }
        } else {
            // Quota exhausted, return cached data
            val cached = trainStatusDao.getLatestTrainStatus(trainNumber)
            if (cached != null) {
                val liveStatus = json.decodeFromString<LiveTrainStatus>(cached.jsonData)
                return Result.success(liveStatus)
            }
            return Result.failure(QuotaExhaustedException("API quota exhausted"))
        }
    }
    
    // Get train route geometry
    suspend fun getTrainRouteGeometry(trainNumber: String): Result<TrainRouteGeometry> {
        // Check cache
        val cached = routeGeometryDao.getRouteGeometry(trainNumber)
        if (cached != null && System.currentTimeMillis() - cached.cachedAt < LOOKUP_CACHE_TTL_MS) {
            val geometry = json.decodeFromString<TrainRouteGeometry>(cached.geoJsonData)
            return Result.success(geometry)
        }
        
        // Fetch from API
        if (rateLimiter.canMakeRequest()) {
            try {
                val response = apiService.getTrainRouteGeometry(trainNumber)
                if (response.success && response.data != null) {
                    rateLimiter.recordRequest()
                    val geometry = response.data
                    // Cache
                    val entity = RouteGeometryEntity(
                        trainNumber = trainNumber,
                        geoJsonData = json.encodeToString(geometry),
                        cachedAt = System.currentTimeMillis()
                    )
                    routeGeometryDao.insertRouteGeometry(entity)
                    return Result.success(geometry)
                } else {
                    return Result.failure(Exception(response.error?.message ?: "Unknown error"))
                }
            } catch (e: Exception) {
                if (cached != null) {
                    val geometry = json.decodeFromString<TrainRouteGeometry>(cached.geoJsonData)
                    return Result.success(geometry)
                }
                return Result.failure(e)
            }
        } else {
            if (cached != null) {
                val geometry = json.decodeFromString<TrainRouteGeometry>(cached.geoJsonData)
                return Result.success(geometry)
            }
            return Result.failure(QuotaExhaustedException("API quota exhausted"))
        }
    }
    
    // Get recent searches
    fun getRecentSearches(): Flow<List<RecentSearchEntity>> = recentSearchDao.getRecentSearches()
    
    // Add recent search
    suspend fun addRecentSearch(trainNumber: String, trainName: String) {
        val search = RecentSearchEntity(
            trainNumber = trainNumber,
            trainName = trainName,
            searchedAt = System.currentTimeMillis()
        )
        recentSearchDao.insertSearch(search)
        recentSearchDao.deleteOldSearches() // Keep only 10 most recent
    }
    
    // Get remaining API quota
    suspend fun getRemainingQuota(): Int = rateLimiter.getRemainingRequests()
    
    // Get quota reset time
    suspend fun getQuotaResetTime(): Long = rateLimiter.getWindowResetTime()
    
    // Disclaimer state
    suspend fun hasSeenDisclaimer(): Boolean {
        return appPreferencesDao.getValue("has_seen_disclaimer") == "true"
    }
    
    suspend fun setHasSeenDisclaimer() {
        appPreferencesDao.setValue(AppPreferencesEntity("has_seen_disclaimer", "true"))
    }
}

data class TrainSearchResult(
    val number: String,
    val name: String
)

data class StationSearchResult(
    val code: String,
    val name: String
)

class QuotaExhaustedException(message: String) : Exception(message)
