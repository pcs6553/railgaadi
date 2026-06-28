package com.example.railtrackindia.ui.screens

import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import com.example.railtrackindia.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.railtrackindia.data.network.LiveTrainStatus
import com.example.railtrackindia.data.network.TrainRouteGeometry
import com.example.railtrackindia.ui.navigation.Screen
import com.example.railtrackindia.ui.theme.*
import com.example.railtrackindia.ui.viewmodels.MapViewModel
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    navController: NavController,
    trainNumber: String,
    viewModel: MapViewModel = hiltViewModel()
) {
    val trainStatus by viewModel.trainStatus.collectAsState()
    val routeGeometry by viewModel.routeGeometry.collectAsState()

    Scaffold(
        bottomBar = {
            BottomNavigationBar(navController)
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            // Map Layer
            TrainMap(
                trainStatus = trainStatus,
                routeGeometry = routeGeometry,
                modifier = Modifier.fillMaxSize(),
                onMarkerTap = { stationCode -> }
            )

            // Top Bar Overlay
            Column {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp)
                        .background(DarkBlue)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Cyan, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🚂", fontSize = 18.sp)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("RailGaadi", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                Text("LIVE TRAIN TRACKER", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, letterSpacing = 1.sp)
                            }
                        }
                        
                        Box(
                            modifier = Modifier
                                .background(GreenText, RoundedCornerShape(20.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(6.dp).background(Color.White, CircleShape))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Search Bar Overlay
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                            .clickable { navController.popBackStack() }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (trainNumber == "all") "Search trains or stations..." else "Train $trainNumber - Search another",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 14.sp
                        )
                    }
                }
                
                // Stats Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkBlue)
                        .padding(vertical = 8.dp)
                ) {
                    StatItem("847", "TRAINS LIVE", Modifier.weight(1f))
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color.White.copy(alpha = 0.15f)))
                    StatItem("12", "ON YOUR ROUTE", Modifier.weight(1f))
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color.White.copy(alpha = 0.15f)))
                    StatItem("93%", "ON TIME TODAY", Modifier.weight(1f))
                }
            }

            // Legend Overlay
            Card(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("TRAIN STATUS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Slate, letterSpacing = 0.5.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    LegendItem(GreenText, "On Time")
                    LegendItem(Cyan, "Slight Delay")
                    LegendItem(ErrorRed, "Late (30m+)")
                }
            }
        }
    }
}

@Composable
fun StatItem(num: String, lbl: String, modifier: Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(num, color = Cyan, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Text(lbl, color = Color.White.copy(alpha = 0.7f), fontSize = 9.sp, letterSpacing = 0.5.sp)
    }
}

@Composable
fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
        Box(modifier = Modifier.size(10.dp).background(color, CircleShape))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text, fontSize = 11.sp, color = DarkBlue)
    }
}

@Composable
fun BottomNavigationBar(navController: NavController) {
    NavigationBar(
        containerColor = Color.White,
        contentColor = DarkBlue,
        tonalElevation = 8.dp
    ) {
        NavigationBarItem(
            icon = { Icon(Icons.Default.Map, contentDescription = "Map") },
            label = { Text("Map", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            selected = true,
            onClick = { 
                if (navController.currentDestination?.route != Screen.GlobalMap.route) {
                    navController.navigate(Screen.GlobalMap.route) 
                }
            },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = DarkBlue, selectedTextColor = DarkBlue, indicatorColor = Color.Transparent)
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            label = { Text("Search", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            selected = false,
            onClick = { navController.popBackStack() },
            colors = NavigationBarItemDefaults.colors(unselectedIconColor = Color.LightGray, unselectedTextColor = Color.LightGray, indicatorColor = Color.Transparent)
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Notifications, contentDescription = "Alerts") },
            label = { Text("Alerts", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            selected = false,
            onClick = { },
            colors = NavigationBarItemDefaults.colors(unselectedIconColor = Color.LightGray, unselectedTextColor = Color.LightGray, indicatorColor = Color.Transparent)
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
            label = { Text("Profile", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
            selected = false,
            onClick = { },
            colors = NavigationBarItemDefaults.colors(unselectedIconColor = Color.LightGray, unselectedTextColor = Color.LightGray, indicatorColor = Color.Transparent)
        )
    }
}

@Composable
fun TrainMap(
    trainStatus: LiveTrainStatus?,
    routeGeometry: TrainRouteGeometry?,
    modifier: Modifier = Modifier,
    onMarkerTap: (String) -> Unit
) {
    val context = LocalContext.current
    val mapView = remember { MapView(context) }
    var hasZoomed by remember { mutableStateOf(false) }
    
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
            polyline.setPoints(coords.map { GeoPoint(it[1], it[0]) })
            polyline.outlinePaint.color = Color(0xFF1565C0).toArgb() // A deep blue for the route
            polyline.outlinePaint.strokeWidth = 8f
            mapView.overlays.add(polyline)
        }
        
        // Add station markers
        routeGeometry?.stops?.forEach { stop ->
            val marker = Marker(mapView)
            marker.position = GeoPoint(stop.lat, stop.lng)
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            marker.title = stop.name
            
            // Color based on delay
            val trainStop = trainStatus?.route?.find { it.stationCode == stop.code }
            val delay = trainStop?.delayArrival ?: trainStop?.delayDeparture ?: 0
            val statusColor = if (delay > 30) ErrorRed.toArgb() else if (delay > 10) Cyan.toArgb() else GreenText.toArgb()
            
            val dotDrawable = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(statusColor)
                setStroke(3, android.graphics.Color.WHITE)
                setSize(30, 30)
            }
            marker.icon = dotDrawable
            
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
                    trainMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    trainMarker.title = "Train ${trainStatus.trainNumber}"
                    
                    val color = if (trainStatus.delayMinutes > 30) ErrorRed.toArgb() else if (trainStatus.delayMinutes > 10) Cyan.toArgb() else GreenText.toArgb()
                    val arrowDrawable = ContextCompat.getDrawable(context, R.drawable.ic_train_arrow)?.mutate()
                    arrowDrawable?.setTint(color)
                    trainMarker.icon = arrowDrawable
                    
                    location.bearingDegrees?.let { bearing ->
                        trainMarker.rotation = bearing.toFloat()
                    }
                    
                    mapView.overlays.add(trainMarker)
                }
            }
        }
        
        if (!hasZoomed) {
            val boundingBox = calculateBoundingBox(routeGeometry)
            boundingBox?.let {
                mapView.zoomToBoundingBox(it, true)
                hasZoomed = true
            }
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
