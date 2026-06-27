package com.example.railtrackindia.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
    val source: String
)

@Serializable
data class ApiError(
    val code: String,
    val message: String
)

typealias TrainLookupResponse = Map<String, String>
typealias StationLookupResponse = Map<String, String>

@Serializable
data class LiveTrainStatus(
    val trainNumber: String = "",
    val trainName: String = "",
    val startDate: String = "",
    val lastUpdatedAt: String = "",
    val status: TrainStatus = TrainStatus.NOT_STARTED,
    val delayMinutes: Int = 0,
    val train: TrainInfo,
    val currentLocation: CurrentLocation? = null,
    val previousHalt: HaltInfo? = null,
    val nextHalt: HaltInfo? = null,
    val exceptions: List<TrainException> = emptyList(),
    val route: List<RouteStop> = emptyList(),
    val isLive: Boolean = false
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
    val number: String = "",
    val name: String = "",
    val type: String = "",
    val category: String = "",
    val source: StationRef,
    val destination: StationRef,
    val runDays: List<String> = emptyList(),
    val distance: Double = 0.0,
    val duration: Int = 0,
    val avgSpeed: Double = 0.0,
    val maxSpeed: Double = 0.0,
    val totalHalts: Int = 0,
    val returnTrain: String? = null
)

@Serializable
data class StationRef(
    val code: String = "",
    val name: String = ""
)

@Serializable
data class CurrentLocation(
    val stationCode: String = "",
    val sequence: Int = 0,
    val status: String = "",
    val isHalt: Boolean = false,
    val isDiverted: Boolean = false,
    val isActualPosition: Boolean = false,
    val segmentProgress: Double = 0.0,
    val speedKmh: Double? = null,
    val bearingDegrees: Int? = null
)

@Serializable
data class HaltInfo(
    val stationCode: String = "",
    val stationName: String = "",
    val sequence: Int = 0,
    val distance: Double = 0.0
)

@Serializable
data class TrainException(
    val type: String,
    val message: String,
    val diverted: DivertedInfo? = null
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
    val sequence: Int? = null
)

@Serializable
data class DivertedStation(
    val code: String,
    val name: String,
    val sequence: Int? = null
)

@Serializable
data class RouteStop(
    val sequence: Int = 0,
    val stationCode: String = "",
    val stationName: String = "",
    val isHalt: Boolean = false,
    val lat: Double? = null,
    val lng: Double? = null,
    val scheduledArrival: String? = null,
    val scheduledDeparture: String? = null,
    val actualArrival: String? = null,
    val actualDeparture: String? = null,
    val delayArrival: Int? = null,
    val delayDeparture: Int? = null,
    val status: String = "",
    val distance: Double = 0.0,
    val speedToNextStationKmph: Double? = null,
    val platform: String? = null
)

@Serializable
data class TrainRouteGeometry(
    val trainNumber: String,
    val format: String,
    val geojson: GeoJsonFeature? = null,
    val polyline: String? = null,
    val coordinates: List<List<Double>>? = null,
    val stops: List<RouteStopLocation>? = null
)

@Serializable
data class GeoJsonFeature(
    val type: String,
    val properties: GeoJsonProperties,
    val geometry: GeoJsonGeometry
)

@Serializable
data class GeoJsonProperties(
    val trainNumber: String
)

@Serializable
data class GeoJsonGeometry(
    val type: String,
    val coordinates: List<List<Double>>
)

@Serializable
data class RouteStopLocation(
    val sequence: Int,
    val code: String,
    val name: String,
    val lat: Double,
    val lng: Double
)
