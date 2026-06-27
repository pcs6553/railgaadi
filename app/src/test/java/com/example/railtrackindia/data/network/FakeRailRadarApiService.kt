package com.example.railtrackindia.data.network

class FakeRailRadarApiService : RailRadarApiService {
    var shouldReturnError = false

    override suspend fun getTrainLookup(): ApiResponse<TrainLookupResponse> {
        if (shouldReturnError) throw RuntimeException("API Error")
        return ApiResponse(
            success = true, 
            data = mapOf("12345" to "TEST EXPRESS"), 
            meta = ApiMeta("test", "test", 0, "test")
        )
    }
    
    override suspend fun getStationLookup(): ApiResponse<StationLookupResponse> {
        if (shouldReturnError) throw RuntimeException("API Error")
        return ApiResponse(
            success = true, 
            data = mapOf(), 
            meta = ApiMeta("test", "test", 0, "test")
        )
    }

    override suspend fun getLiveTrainStatus(
        trainNumber: String,
        date: String?,
        haltsOnly: Boolean,
        geometry: Boolean,
        includeCoordinates: Boolean
    ): ApiResponse<LiveTrainStatus> {
        if (shouldReturnError) throw RuntimeException("API Error")
        return ApiResponse(
            success = true,
            data = LiveTrainStatus(
                trainNumber = trainNumber,
                trainName = "TEST EXPRESS",
                isLive = true,
                status = TrainStatus.RUNNING,
                delayMinutes = 0,
                startDate = "2024-01-01",
                lastUpdatedAt = "2024-01-01T00:00:00Z",
                train = TrainInfo("12345", "TEST EXPRESS", "Express", "Category", StationRef("SRC", "Source"), StationRef("DST", "Dest"), listOf("Mon"), 100.0, 100, 50.0, 100.0, 5),
            ),
            meta = ApiMeta("test", "test", 0, "test")
        )
    }

    override suspend fun getTrainRouteGeometry(
        trainNumber: String,
        format: String,
        stops: Boolean
    ): ApiResponse<TrainRouteGeometry> {
        if (shouldReturnError) throw RuntimeException("API Error")
        return ApiResponse(
            success = true,
            data = TrainRouteGeometry(
                trainNumber = trainNumber,
                format = format,
            ),
            meta = ApiMeta("test", "test", 0, "test")
        )
    }
}
