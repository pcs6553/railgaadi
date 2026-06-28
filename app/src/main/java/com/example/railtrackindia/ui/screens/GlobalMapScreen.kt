package com.example.railtrackindia.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.railtrackindia.R
import com.example.railtrackindia.data.network.LiveTrainStatus
import com.example.railtrackindia.ui.navigation.Screen
import com.example.railtrackindia.ui.theme.*
import com.example.railtrackindia.ui.viewmodels.GlobalMapViewModel
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalMapScreen(
    navController: NavController,
    viewModel: GlobalMapViewModel = hiltViewModel()
) {
    val trainStatuses by viewModel.trainStatuses.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    
    val sheetState = rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded)
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = 120.dp,
        sheetContainerColor = Color.White,
        sheetContent = {
            CategorizedLiveTrainsList(trainStatuses, navController)
        }
    ) { paddingValues ->
        Scaffold(
            bottomBar = { BottomNavigationBar(navController) }
        ) { innerPadding ->
            val combinedPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                top = paddingValues.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                bottom = innerPadding.calculateBottomPadding() + 60.dp // Leave room for peek height
            )
            Box(modifier = Modifier.fillMaxSize().padding(combinedPadding)) {
            // Map Layer
            GlobalTrainMap(
                trainStatuses = trainStatuses,
                modifier = Modifier.fillMaxSize()
            ) { trainNo ->
                navController.navigate(Screen.TrainDetail.createRoute(trainNo))
            }

            // Top Bar Overlay
            Column {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp)
                        .background(Brush.linearGradient(listOf(DarkBlue, Cyan)))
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
                                Text("ALL TRAINS LIVE", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, letterSpacing = 1.sp)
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
                            .clickable { navController.navigate(Screen.Home.route) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Search another train or route...",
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
                    StatItem(trainStatuses.size.toString(), "TRAINS VISIBLE", Modifier.weight(1f))
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color.White.copy(alpha = 0.15f)))
                    StatItem("93%", "ON TIME TODAY", Modifier.weight(1f))
                }
            }

            if (isLoading && trainStatuses.isEmpty()) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = DarkBlue
                )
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
                    LegendItem(WarningOrange, "Slight Delay")
                    LegendItem(ErrorRed, "Late (30m+)")
                }
            }
        }
    }
}
}

@Composable
fun CategorizedLiveTrainsList(trainStatuses: List<LiveTrainStatus>, navController: NavController) {
    val groupedTrains = trainStatuses.groupBy { 
        when (it.trainNumber) {
            "12951", "12301", "22691", "12423" -> "Rajdhani"
            "12004", "12001", "12009" -> "Shatabdi"
            "12834", "12841" -> "Superfast"
            else -> "Mail/Express"
        }
    }

    Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f)) {
        Text(
            "Live Trains", 
            fontSize = 18.sp, 
            fontWeight = FontWeight.Bold, 
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        
        if (trainStatuses.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DarkBlue)
            }
        } else {
            androidx.compose.foundation.lazy.LazyColumn {
                groupedTrains.forEach { (category, trains) ->
                    item {
                        Text(
                            text = category.uppercase(),
                            color = DarkBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BorderBlue)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                    items(trains.size) { index ->
                        val status = trains[index]
                        ListItem(
                            headlineContent = { Text("${status.trainNumber} - ${status.trainName}", fontWeight = FontWeight.Bold) },
                            supportingContent = { 
                                val delayText = if (status.delayMinutes > 10) "Late by ${status.delayMinutes}m" else "On Time"
                                Text(delayText, color = if (status.delayMinutes > 10) ErrorRed else GreenText, fontWeight = FontWeight.Bold)
                            },
                            modifier = Modifier.clickable { navController.navigate(Screen.TrainDetail.createRoute(status.trainNumber)) },
                            colors = ListItemDefaults.colors(containerColor = Color.White)
                        )
                        HorizontalDivider(color = BorderBlue)
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalTrainMap(
    trainStatuses: List<LiveTrainStatus>,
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
    
    LaunchedEffect(trainStatuses) {
        mapView.overlays.clear()
        
        trainStatuses.forEach { trainStatus ->
            trainStatus.currentLocation?.let { location ->
                val trainStop = trainStatus.route.find { it.stationCode == location.stationCode }
                trainStop?.let {
                    if (it.lat != null && it.lng != null) {
                        val trainMarker = Marker(mapView)
                        trainMarker.position = GeoPoint(it.lat, it.lng)
                        trainMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        trainMarker.title = "Train ${trainStatus.trainNumber} - ${trainStatus.trainName}"
                        
                        val color = if (trainStatus.delayMinutes > 30) ErrorRed.toArgb() else if (trainStatus.delayMinutes > 10) WarningOrange.toArgb() else GreenText.toArgb()
                        val arrowDrawable = ContextCompat.getDrawable(context, R.drawable.ic_train_arrow)?.mutate()
                        arrowDrawable?.setTint(color)
                        trainMarker.icon = arrowDrawable
                        
                        location.bearingDegrees?.let { bearing ->
                            trainMarker.rotation = bearing.toFloat()
                        }
                        
                        trainMarker.setOnMarkerClickListener { _, _ ->
                            onMarkerTap(trainStatus.trainNumber)
                            true
                        }
                        
                        mapView.overlays.add(trainMarker)
                    }
                }
            }
        }
        
        if (!hasZoomed) {
            // Box for India
            val indiaBox = BoundingBox(35.0, 97.0, 8.0, 68.0)
            mapView.zoomToBoundingBox(indiaBox, true)
            hasZoomed = true
        }
        
        mapView.invalidate()
    }
    
    AndroidView(
        factory = { mapView },
        modifier = modifier
    )
}
