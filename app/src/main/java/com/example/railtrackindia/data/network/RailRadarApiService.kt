package com.example.railtrackindia.data.network

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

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
