# Design Document

## 1. System Architecture

### 1.1 High-Level Architecture

The RailTrack India application follows a clean MVVM (Model-View-ViewModel) architecture with clear separation of concerns:

```
┌─────────────────────────────────────────────────────────────┐
│                        UI Layer                              │
│         (Jetpack Compose + Material 3 Components)           │
│  HomeScreen | LiveTrainsScreen | TrainDetailScreen | MapScreen │
└──────────────────────┬──────────────────────────────────────┘
                       │
┌──────────────────────┴──────────────────────────────────────┐
│                    ViewModel Layer                           │
│      SearchViewModel | LiveTrainsViewModel | etc.           │
│          (State Management + Business Logic)                 │
└──────────────────────┬──────────────────────────────────────┘
                       │
┌──────────────────────┴──────────────────────────────────────┐
│                   Repository Layer                           │
│   TrainRepository (Mediates API + Cache + Rate Limiting)    │
└──────────┬─────────────────────────┬────────────────────────┘
           │                         │
┌──────────┴──────────┐   ┌─────────┴──────────┐
│   Network Layer     │   │   Data Layer       │
│  (Retrofit + API)   │   │  (Room Database)   │
│  - RailRadarApi     │   │  - TrainStatusDao  │
│  - RateLimiter      │   │  - StationDao      │
│  - ApiInterceptor   │   │  - RecentSearchDao │
└─────────────────────┘   └────────────────────┘
```

### 1.2 Architecture Layers

**Presentation Layer (UI)**
- Jetpack Compose screens
- Composable functions for reusable UI components
- Material 3 theme support (light/dark mode)
- Navigation with Compose Navigation

**ViewModel Layer**
- StateFlow/SharedFlow for reactive UI updates
- Coroutines for async operations
- Business logic for screen states (loading, success, error)

**Repository Layer**
- Single source of truth for data
- Coordinates between API and local cache
- Enforces rate limiting strategy
- Handles cache invalidation and TTL

**Network Layer**
- Retrofit service interfaces
- OkHttp client with interceptors
- kotlinx.serialization for JSON parsing
- Rate limiter component

**Data Layer**
- Room database for offline caching
- DAOs for database operations
- Entity classes with converters

**Dependency Injection**
- Hilt for DI across all layers
- Module definitions for network, database, and repository components

## 2. Component Design

### 2.1 Data Models

Based on the RailRadar API documentation, here are the strongly-typed Kotlin data classes:

**API Response Envelope**
```kotlin
@Serializable
data class ApiResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val error: ApiError? = null,
    val meta: ApiMeta
)

@Serializable
data class ApiMeta(
    val traceId: String,
    val timestamp: String,
    val executionTime: Int,
    val source: String // "database" | "hybrid" | "external"
)

@Serializable
data class ApiError(
    val code: String,
    val message: String
)
```

**Train Lookup**
```kotlin
// Response: Map<String, String> where key = train number, value = train name
typealias TrainLookupResponse = Map<String, String>
```

**Station Lookup**
```kotlin
// Response: Map<String, String> where key = station code, value = station name
typealias StationLookupResponse = Map<String, String>
```

**Live Train Status**
```kotlin
@Serializable
data class LiveTrainStatus(
    val trainNumber: String,
    val trainName: String,
    val startDate: String,
    val lastUpdatedAt: String,
    val status: TrainStatus, // "running" | "not-started" | "completed" | "cancelled"
    val delayMinutes: Int,
    val train: TrainInfo,
    val currentLocation: CurrentLocation?,
    val previousHalt: HaltInfo?,
    val nextHalt: HaltInfo?,
    val exceptions: List<TrainException>,
    val route: List<RouteStop>,
    val isLive: Boolean
)

@Serializable
enum class TrainStatus {
    @SerialName("running") RUNNING,
    @SerialName("not-started") NOT_STARTED,
    @SerialName("completed") COMPLETED,
    @SerialName("cancelled") CANCELLED
}

@Serializable
data class TrainInfo(
    val number: String,
    val name: String,
    val type: String,
    val category: String,
    val source: StationRef,
    val destination: StationRef,
    val runDays: List<String>,
    val distance: Int,
    val duration: Int,
    val avgSpeed: Double,
    val maxSpeed: Int,
    val totalHalts: Int,
    val returnTrain: String?
)

@Serializable
data class StationRef(
    val code: String,
    val name: String
)

@Serializable
data class CurrentLocation(
    val stationCode: String,
    val sequence: Int,
    val status: String, // "departed" | "arrived" | "at-platform"
    val isHalt: Boolean,
    val isDiverted: Boolean,
    val isActualPosition: Boolean,
    val segmentProgress: Double, // 0.0 to 1.0 between previous and next station
    val speedKmh: Double?,
    val bearingDegrees: Int?
)

@Serializable
data class HaltInfo(
    val stationCode: String,
    val stationName: String,
    val sequence: Int,
    val distance: Int
)

@Serializable
data class TrainException(
    val type: String, // "DIVERTED" | "PARTIALLY_CANCELLED" | "RESCHEDULED"
    val message: String,
    val diverted: DivertedInfo?,
    val partiallyCancelled: Any?, // null in examples
    val rescheduled: Any? // null in examples
)

@Serializable
data class DivertedInfo(
    val from: StationSequence,
    val to: StationSequence,
    val divertedStations: List<DivertedStation>
)

@Serializable
data class StationSequence(
    val code: String,
    val name: String,
    val sequence: Int?
)

@Serializable
data class DivertedStation(
    val code: String,
    val name: String,
    val sequence: Int?
)

@Serializable
data class RouteStop(
    val sequence: Int,
    val stationCode: String,
    val stationName: String,
    val isHalt: Boolean,
    val lat: Double?,
    val lng: Double?,
    val scheduledArrival: String?,
    val scheduledDeparture: String?,
    val actualArrival: String?,
    val actualDeparture: String?,
    val delayArrival: Int?,
    val delayDeparture: Int?,
    val status: String, // "departed" | "upcoming" | "arrived"
    val distance: Int,
    val speedToNextStationKmph: Int?,
    val platform: String?
)
```

**Train Route Geometry**
```kotlin
@Serializable
data class TrainRouteGeometry(
    val trainNumber: String,
    val format: String, // "geojson" | "polyline" | "coordinates"
    val geojson: GeoJsonFeature?,
    val polyline: String?,
    val coordinates: List<List<Double>>?,
    val stops: List<RouteStopLocation>?
)

@Serializable
data class GeoJsonFeature(
    val type: String, // "Feature"
    val properties: GeoJsonProperties,
    val geometry: GeoJsonGeometry
)

@Serializable
data class GeoJsonProperties(
    val trainNumber: String
)

@Serializable
data class GeoJsonGeometry(
    val type: String, // "LineString"
    val coordinates: List<List<Double>> // [[lng, lat], ...]
)

@Serializable
data class RouteStopLocation(
    val sequence: Int,
    val code: String,
    val name: String,
    val lat: Double,
    val lng: Double
)
```

### 2.2 Room Database Entities

**TrainStatusEntity**
```kotlin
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
```

**StationEntity**
```kotlin
@Entity(tableName = "stations")
data class StationEntity(
    @PrimaryKey val code: String,
    val name: String,
    val cachedAt: Long
)
```

**TrainEntity**
```kotlin
@Entity(tableName = "trains")
data class TrainEntity(
    @PrimaryKey val number: String,
    val name: String,
    val cachedAt: Long
)
```

**RecentSearchEntity**
```kotlin
@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trainNumber: String,
    val trainName: String,
    val searchedAt: Long
)
```

**RouteGeometryEntity**
```kotlin
@Entity(tableName = "route_geometry")
data class RouteGeometryEntity(
    @PrimaryKey val trainNumber: String,
    val geoJsonData: String, // Serialized GeoJSON
    val cachedAt: Long
)
```

**AppPreferencesEntity**
```kotlin
@Entity(tableName = "app_preferences")
data class AppPreferencesEntity(
    @PrimaryKey val key: String,
    val value: String
)
```

### 2.3 DAOs

**TrainStatusDao**
```kotlin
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
```

**StationDao**
```kotlin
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
```

**TrainDao**
```kotlin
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
```

**RecentSearchDao**
```kotlin
@Dao
interface RecentSearchDao {
    @Query("SELECT * FROM recent_searches ORDER BY searchedAt DESC LIMIT 10")
    fun getRecentSearches(): Flow<List<RecentSearchEntity>>
    
    @Insert
    suspend fun insertSearch(search: RecentSearchEntity)
    
    @Query("DELETE FROM recent_searches WHERE id NOT IN (SELECT id FROM recent_searches ORDER BY searchedAt DESC LIMIT 10)")
    suspend fun deleteOldSearches()
}
```

**RouteGeometryDao**
```kotlin
@Dao
interface RouteGeometryDao {
    @Query("SELECT * FROM route_geometry WHERE trainNumber = :trainNumber")
    suspend fun getRouteGeometry(trainNumber: String): RouteGeometryEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRouteGeometry(geometry: RouteGeometryEntity)
    
    @Query("DELETE FROM route_geometry WHERE cachedAt < :expiryTimestamp")
    suspend fun deleteExpiredGeometry(expiryTimestamp: Long)
}
```

**AppPreferencesDao**
```kotlin
@Dao
interface AppPreferencesDao {
    @Query("SELECT value FROM app_preferences WHERE key = :key")
    suspend fun getValue(key: String): String?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setValue(preference: AppPreferencesEntity)
}
```

### 2.4 Retrofit API Service

**RailRadarApiService**
```kotlin
interface RailRadarApiService {
    
    @GET("lookup/trains")
    suspend fun getTrainLookup(): ApiResponse<TrainLookupResponse>
    
    @GET("lookup/stations")
    suspend fun getStationLookup(): ApiResponse<StationLookupResponse>
    
    @GET("trains/{number}/live")
    suspend fun getLiveTrainStatus(
        @Path("number") trainNumber: String,
        @Query("date") date: String? = null,
        @Query("haltsOnly") haltsOnly: Boolean = false,
        @Query("geometry") geometry: Boolean = false,
        @Query("includeCoordinates") includeCoordinates: Boolean = true
    ): ApiResponse<LiveTrainStatus>
    
    @GET("trains/{number}/route")
    suspend fun getTrainRouteGeometry(
        @Path("number") trainNumber: String,
        @Query("format") format: String = "geojson",
        @Query("stops") stops: Boolean = true
    ): ApiResponse<TrainRouteGeometry>
}
```

### 2.5 Rate Limiter

The rate limiter enforces the 300 requests/day quota:

```kotlin
class RateLimiter @Inject constructor(
    private val preferencesDao: AppPreferencesDao
) {
    companion object {
        private const val KEY_REQUEST_COUNT = "api_request_count"
        private const val KEY_WINDOW_START = "api_window_start"
        private const val MAX_REQUESTS_PER_DAY = 300
        private const val WINDOW_DURATION_MS = 24 * 60 * 60 * 1000L // 24 hours
    }
    
    suspend fun canMakeRequest(): Boolean {
        val now = System.currentTimeMillis()
        val windowStart = preferencesDao.getValue(KEY_WINDOW_START)?.toLongOrNull() ?: 0L
        
        // Reset window if 24 hours have passed
        if (now - windowStart >= WINDOW_DURATION_MS) {
            resetWindow(now)
            return true
        }
        
        val requestCount = preferencesDao.getValue(KEY_REQUEST_COUNT)?.toIntOrNull() ?: 0
        return requestCount < MAX_REQUESTS_PER_DAY
    }
    
    suspend fun recordRequest() {
        val now = System.currentTimeMillis()
        val windowStart = preferencesDao.getValue(KEY_WINDOW_START)?.toLongOrNull() ?: now
        
        if (now - windowStart >= WINDOW_DURATION_MS) {
            resetWindow(now)
        }
        
        val currentCount = preferencesDao.getValue(KEY_REQUEST_COUNT)?.toIntOrNull() ?: 0
        preferencesDao.setValue(AppPreferencesEntity(KEY_REQUEST_COUNT, (currentCount + 1).toString()))
    }
    
    suspend fun getRemainingRequests(): Int {
        val now = System.currentTimeMillis()
        val windowStart = preferencesDao.getValue(KEY_WINDOW_START)?.toLongOrNull() ?: 0L
        
        if (now - windowStart >= WINDOW_DURATION_MS) {
            return MAX_REQUESTS_PER_DAY
        }
        
        val requestCount = preferencesDao.getValue(KEY_REQUEST_COUNT)?.toIntOrNull() ?: 0
        return MAX_REQUESTS_PER_DAY - requestCount
    }
    
    suspend fun getWindowResetTime(): Long {
        val windowStart = preferencesDao.getValue(KEY_WINDOW_START)?.toLongOrNull() ?: System.currentTimeMillis()
        return windowStart + WINDOW_DURATION_MS
    }
    
    private suspend fun resetWindow(now: Long) {
        preferencesDao.setValue(AppPreferencesEntity(KEY_WINDOW_START, now.toString()))
        preferencesDao.setValue(AppPreferencesEntity(KEY_REQUEST_COUNT, "0"))
    }
}
```

### 2.6 Repository

**TrainRepository**
```kotlin
class TrainRepository @Inject constructor(
    private val apiService: RailRadarApiService,
    private val trainStatusDao: TrainStatusDao,
    private val trainDao: TrainDao,
    private val stationDao: StationDao,
    private val recentSearchDao: RecentSearchDao,
    private val routeGeometryDao: RouteGeometryDao,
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
}

data class TrainSearchResult(
    val number: String,
    val name: String
)

class QuotaExhaustedException(message: String) : Exception(message)
```

## 3. Network Configuration

### 3.1 OkHttp Client with Interceptors

**AuthInterceptor**
```kotlin
class AuthInterceptor @Inject constructor() : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val authenticatedRequest = originalRequest.newBuilder()
            .header("Authorization", "Bearer ${BuildConfig.RAILRADAR_API_KEY}")
            .build()
        return chain.proceed(authenticatedRequest)
    }
}
```

**NetworkModule (Hilt)**
```kotlin
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    
    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
    
    @Provides
    @Singleton
    fun provideOkHttpClient(authInterceptor: AuthInterceptor): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }
    
    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.railradar.in/v1/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }
    
    @Provides
    @Singleton
    fun provideRailRadarApiService(retrofit: Retrofit): RailRadarApiService {
        return retrofit.create(RailRadarApiService::class.java)
    }
}
```

## 4. UI Design

### 4.1 Navigation Structure

```kotlin
sealed class Screen(val route: String) {
    object Home : Screen("home")
    object LiveTrains : Screen("live_trains")
    object TrainDetail : Screen("train_detail/{trainNumber}") {
        fun createRoute(trainNumber: String) = "train_detail/$trainNumber"
    }
    object Map : Screen("map/{trainNumber}") {
        fun createRoute(trainNumber: String) = "map/$trainNumber"
    }
}

@Composable
fun RailTrackNavigation() {
    val navController = rememberNavController()
    
    NavHost(navController = navController, startDestination = Screen.Home.route) {
        composable(Screen.Home.route) {
            HomeScreen(navController)
        }
        composable(Screen.LiveTrains.route) {
            LiveTrainsScreen(navController)
        }
        composable(Screen.TrainDetail.route) { backStackEntry ->
            val trainNumber = backStackEntry.arguments?.getString("trainNumber")
            TrainDetailScreen(navController, trainNumber!!)
        }
        composable(Screen.Map.route) { backStackEntry ->
            val trainNumber = backStackEntry.arguments?.getString("trainNumber")
            MapScreen(navController, trainNumber!!)
        }
    }
}
```

### 4.2 Screen ViewModels

**HomeViewModel**
```kotlin
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: TrainRepository
) : ViewModel() {
    
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    
    private val _searchResults = MutableStateFlow<List<TrainSearchResult>>(emptyList())
    val searchResults: StateFlow<List<TrainSearchResult>> = _searchResults.asStateFlow()
    
    val recentSearches: StateFlow<List<RecentSearchEntity>> = repository.getRecentSearches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    
    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        if (query.length >= 2) {
            searchTrains(query)
        } else {
            _searchResults.value = emptyList()
        }
    }
    
    private fun searchTrains(query: String) {
        viewModelScope.launch {
            _isSearching.value = true
            repository.searchTrains(query)
                .onSuccess { _searchResults.value = it }
                .onFailure { _errorMessage.value = it.message }
            _isSearching.value = false
        }
    }
    
    fun onTrainSelected(trainNumber: String, trainName: String) {
        viewModelScope.launch {
            repository.addRecentSearch(trainNumber, trainName)
        }
    }
}
```

**TrainDetailViewModel**
```kotlin
@HiltViewModel
class TrainDetailViewModel @Inject constructor(
    private val repository: TrainRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val trainNumber: String = savedStateHandle.get<String>("trainNumber")!!
    
    private val _trainStatus = MutableStateFlow<LiveTrainStatus?>(null)
    val trainStatus: StateFlow<LiveTrainStatus?> = _trainStatus.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    private val _isCachedData = MutableStateFlow(false)
    val isCachedData: StateFlow<Boolean> = _isCachedData.asStateFlow()
    
    init {
        loadTrainStatus()
    }
    
    fun loadTrainStatus(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            repository.getLiveTrainStatus(trainNumber, forceRefresh)
                .onSuccess { 
                    _trainStatus.value = it 
                    _isCachedData.value = false
                }
                .onFailure { 
                    if (it is QuotaExhaustedException) {
                        _isCachedData.value = true
                    }
                    _errorMessage.value = it.message 
                }
            _isLoading.value = false
        }
    }
}
```

**MapViewModel**
```kotlin
@HiltViewModel
class MapViewModel @Inject constructor(
    private val repository: TrainRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    private val trainNumber: String = savedStateHandle.get<String>("trainNumber")!!
    
    private val _trainStatus = MutableStateFlow<LiveTrainStatus?>(null)
    val trainStatus: StateFlow<LiveTrainStatus?> = _trainStatus.asStateFlow()
    
    private val _routeGeometry = MutableStateFlow<TrainRouteGeometry?>(null)
    val routeGeometry: StateFlow<TrainRouteGeometry?> = _routeGeometry.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    private var refreshJob: Job? = null
    
    init {
        loadMapData()
        startAutoRefresh()
    }
    
    private fun loadMapData() {
        viewModelScope.launch {
            _isLoading.value = true
            // Load route geometry
            repository.getTrainRouteGeometry(trainNumber)
                .onSuccess { _routeGeometry.value = it }
                .onFailure { _errorMessage.value = it.message }
            
            // Load train status
            repository.getLiveTrainStatus(trainNumber)
                .onSuccess { _trainStatus.value = it }
                .onFailure { _errorMessage.value = it.message }
            
            _isLoading.value = false
        }
    }
    
    private fun startAutoRefresh() {
        refreshJob = viewModelScope.launch {
            while (isActive) {
                delay(45_000L) // 45 seconds
                repository.getLiveTrainStatus(trainNumber, forceRefresh = false)
                    .onSuccess { _trainStatus.value = it }
            }
        }
    }
    
    fun stopAutoRefresh() {
        refreshJob?.cancel()
    }
    
    override fun onCleared() {
        super.onCleared()
        stopAutoRefresh()
    }
}
```

## 5. OpenStreetMap Integration

### 5.1 osmdroid Configuration

**MapConfiguration**
```kotlin
object MapConfiguration {
    fun initialize(context: Context) {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            tileFileSystemCacheMaxBytes = 100 * 1024 * 1024L // 100 MB
            osmdroidBasePath = context.filesDir
            osmdroidTileCache = File(context.cacheDir, "osmdroid")
        }
    }
}
```

### 5.2 Map Composable with AndroidView

```kotlin
@Composable
fun TrainMap(
    trainStatus: LiveTrainStatus?,
    routeGeometry: TrainRouteGeometry?,
    modifier: Modifier = Modifier,
    onMarkerTap: (String) -> Unit
) {
    val context = LocalContext.current
    val mapView = remember { MapView(context) }
    
    DisposableEffect(Unit) {
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        onDispose {
            mapView.onDetach()
        }
    }
    
    LaunchedEffect(routeGeometry, trainStatus) {
        mapView.overlays.clear()
        
        // Draw route polyline
        routeGeometry?.geojson?.geometry?.coordinates?.let { coords ->
            val polyline = Polyline(mapView)
            polyline.setPoints(coords.map { GeoPoint(it[1], it[0]) }) // [lng, lat] -> GeoPoint(lat, lng)
            polyline.outlinePaint.color = Color.Blue.toArgb()
            polyline.outlinePaint.strokeWidth = 8f
            mapView.overlays.add(polyline)
        }
        
        // Add station markers
        routeGeometry?.stops?.forEach { stop ->
            val marker = Marker(mapView)
            marker.position = GeoPoint(stop.lat, stop.lng)
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            marker.title = stop.name
            marker.setOnMarkerClickListener { _, _ ->
                onMarkerTap(stop.code)
                true
            }
            mapView.overlays.add(marker)
        }
        
        // Add train marker
        trainStatus?.currentLocation?.let { location ->
            val trainStop = trainStatus.route.find { it.stationCode == location.stationCode }
            trainStop?.let {
                if (it.lat != null && it.lng != null) {
                    val trainMarker = Marker(mapView)
                    trainMarker.position = GeoPoint(it.lat, it.lng)
                    trainMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    trainMarker.title = "Train ${trainStatus.trainNumber}"
                    // Color based on delay
                    val color = if (trainStatus.delayMinutes > 10) Color.Red else Color.Green
                    trainMarker.icon = createTrainIcon(context, color)
                    mapView.overlays.add(trainMarker)
                }
            }
        }
        
        // Auto-zoom to fit route
        val boundingBox = calculateBoundingBox(routeGeometry)
        boundingBox?.let {
            mapView.zoomToBoundingBox(it, true)
        }
        
        mapView.invalidate()
    }
    
    AndroidView(
        factory = { mapView },
        modifier = modifier
    )
}

private fun calculateBoundingBox(geometry: TrainRouteGeometry?): BoundingBox? {
    val coords = geometry?.geojson?.geometry?.coordinates ?: return null
    if (coords.isEmpty()) return null
    
    val minLat = coords.minOf { it[1] }
    val maxLat = coords.maxOf { it[1] }
    val minLng = coords.minOf { it[0] }
    val maxLng = coords.maxOf { it[0] }
    
    return BoundingBox(maxLat, maxLng, minLat, minLng)
}

private fun createTrainIcon(context: Context, color: Color): Drawable {
    // Create a colored train icon drawable programmatically
    // or use a vector drawable with tint
    return ColorDrawable(color.toArgb())
}
```

## 6. Material 3 Theming

### 6.1 Theme Configuration

**Theme.kt**
```kotlin
@Composable
fun RailTrackIndiaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme(
            primary = Color(0xFF90CAF9),
            secondary = Color(0xFFCE93D8),
            tertiary = Color(0xFFA5D6A7)
        )
        else -> lightColorScheme(
            primary = Color(0xFF1976D2),
            secondary = Color(0xFF9C27B0),
            tertiary = Color(0xFF388E3C)
        )
    }
    
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
```

## 7. Error Handling Strategy

### 7.1 Sealed Result Types

```kotlin
sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T, val isCached: Boolean = false) : UiState<T>()
    data class Error(val message: String, val cachedData: Any? = null) : UiState<Nothing>()
}
```

### 7.2 Error Messages

- **Network Error**: "No internet connection. Showing last known data."
- **Quota Exhausted**: "Daily API limit reached (300 requests). Resets in X hours. Showing cached data."
- **Not Found**: "Train [number] not found."
- **Timeout**: "Request timed out. Please try again."
- **Generic Error**: "Something went wrong. Please try again."

## 8. Offline Support Strategy

1. **Cache TTL**: 5 minutes for live status, 24 hours for static data (lookups, geometry)
2. **Stale-While-Revalidate**: Show cached data immediately, refresh in background if quota allows
3. **Offline Indicator**: Display "Last updated: [timestamp]" badge when showing cached data
4. **Background Sync**: Clean up expired cache entries on app start

## 9. Build Configuration

### 9.1 gradle.properties
```properties
android.useAndroidX=true
android.enableJetifier=true
kotlin.code.style=official
```

### 9.2 local.properties.template
```properties
# RailRadar API Key
# Get your free API key from https://railradar.in/developers
RAILRADAR_API_KEY=your_key_here
```

### 9.3 build.gradle (app module)
```kotlin
android {
    compileSdk = 34
    
    defaultConfig {
        minSdk = 26
        targetSdk = 34
        
        // Load API key from local.properties
        val properties = Properties()
        properties.load(project.rootProject.file("local.properties").inputStream())
        buildConfigField("String", "RAILRADAR_API_KEY", "\"${properties.getProperty("RAILRADAR_API_KEY")}\"")
    }
    
    buildFeatures {
        compose = true
        buildConfig = true
    }
    
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.3"
    }
}

dependencies {
    // Jetpack Compose
    implementation("androidx.compose.ui:ui:1.5.4")
    implementation("androidx.compose.material3:material3:1.1.2")
    implementation("androidx.compose.ui:ui-tooling-preview:1.5.4")
    implementation("androidx.activity:activity-compose:1.8.1")
    implementation("androidx.navigation:navigation-compose:2.7.5")
    
    // Lifecycle & ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.6.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.6.2")
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    
    // Retrofit & Networking
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.jakewharton.retrofit:retrofit2-kotlinx-serialization-converter:1.0.0")
    
    // kotlinx.serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.0")
    
    // Hilt
    implementation("com.google.dagger:hilt-android:2.48")
    kapt("com.google.dagger:hilt-compiler:2.48")
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")
    
    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")
    
    // osmdroid (OpenStreetMap)
    implementation("org.osmdroid:osmdroid-android:6.1.17")
    
    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    testImplementation("io.mockk:mockk:1.13.8")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.5.4")
}
```

## 10. Testing Strategy

### 10.1 Unit Tests

**Repository Tests**
- Test cache hit/miss scenarios
- Test rate limiting behavior
- Test offline fallback
- Mock API responses

**ViewModel Tests**
- Test state transitions (Loading → Success/Error)
- Test user interactions
- Test coroutine cancellation

**RateLimiter Tests**
- Test quota enforcement
- Test window reset
- Test concurrent requests

### 10.2 Fake Implementations

```kotlin
class FakeRailRadarApiService : RailRadarApiService {
    var shouldFail = false
    var trainLookupData = mapOf("12919" to "Malwa Express")
    
    override suspend fun getTrainLookup(): ApiResponse<TrainLookupResponse> {
        if (shouldFail) throw IOException("Network error")
        return ApiResponse(
            success = true,
            data = trainLookupData,
            meta = ApiMeta("test-trace-id", "2026-06-22T12:00:00+05:30", 10, "database")
        )
    }
    
    // Implement other methods similarly
}
```

## 11. Accessibility Considerations

1. **Content Descriptions**: All icons, buttons, and markers have meaningful descriptions
2. **Color Contrast**: WCAG AA compliance for text and interactive elements
3. **Text Scaling**: Support system font size settings
4. **Alternative Indicators**: Delay status uses text + color (not color alone)
5. **Focus Order**: Logical navigation order for screen readers
6. **Touch Targets**: Minimum 48dp for all interactive elements

## 12. Security Considerations

1. **API Key**: Never committed to version control, stored in local.properties
2. **HTTPS Only**: All API communication over HTTPS
3. **Input Validation**: Validate train numbers before API calls
4. **ProGuard/R8**: Obfuscate release builds
5. **Certificate Pinning**: Optional for production (not in initial release)

## 13. Performance Optimizations

1. **Lazy Loading**: Compose LazyColumn for long lists
2. **Image Caching**: Cache map tiles using osmdroid's built-in caching
3. **Database Indexing**: Index train numbers and station codes
4. **Background Processing**: Heavy operations on IO dispatcher
5. **Memory Management**: Proper lifecycle handling for MapView
6. **Pagination**: Limit query results to prevent large data loads

## 14. App Permissions

**AndroidManifest.xml**
```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE"
    android:maxSdkVersion="28" />
```

## 15. API Change Notes

Based on the live RailRadar API documentation review, the following differences from the original brief were noted:

1. **Authentication Header**: Changed from `X-API-Key` to `Authorization: Bearer <token>` format
2. **Base URL**: Confirmed as `https://api.railradar.in/v1/`
3. **Response Envelope**: All responses wrapped in `{ success, data, meta }` structure
4. **Live Status Endpoint**: Includes rich data like `segmentProgress`, `speedKmh`, `bearingDegrees`
5. **Route Geometry**: Supports multiple formats (geojson, polyline, coordinates) via query param
6. **Lookup Endpoints**: Return simple Map<String, String> for trains and stations

All data models in this design document are derived from the actual API documentation and example responses.

## 16. Implementation Notes

1. **Start with API layer**: Verify actual JSON responses match models before building UI
2. **Test rate limiter early**: Critical for respecting quota
3. **Cache strategy**: Implement before any UI to ensure offline works from day one
4. **Map integration**: osmdroid requires proper lifecycle management in Compose
5. **GeoJSON parsing**: Test with real API responses to ensure coordinate ordering (lng, lat) is handled correctly
6. **Material 3**: Use dynamic theming where available (Android 12+)
7. **Error states**: Design UI mockups for all error scenarios before implementation

## 17. Future Enhancements (Out of Scope)

- PNR status lookup
- Seat availability checking
- "Trains near me" feature (requires location permission)
- Push notifications for delays
- Journey planning between stations
- Favorite trains
- Widget support
