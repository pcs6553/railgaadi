package com.example.railtrackindia.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.railtrackindia.ui.navigation.Screen
import com.example.railtrackindia.ui.theme.*
import com.example.railtrackindia.ui.viewmodels.TrainDetailViewModel
import com.example.railtrackindia.data.network.RouteStop

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainDetailScreen(
    navController: NavController,
    trainNumber: String,
    viewModel: TrainDetailViewModel = hiltViewModel()
) {
    val trainStatus by viewModel.trainStatus.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isCachedData by viewModel.isCachedData.collectAsState()

    Scaffold(
        containerColor = BgLightBlue
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            if (isLoading && trainStatus == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = DarkBlue)
            } else if (errorMessage != null && trainStatus == null) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = errorMessage ?: "Unknown error",
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.loadTrainStatus(forceRefresh = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBlue)
                    ) {
                        Text("Retry")
                    }
                }
            } else if (trainStatus != null) {
                val status = trainStatus!!
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkBlue)
                            .padding(top = 16.dp, bottom = 12.dp, start = 8.dp, end = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${status.trainNumber} ${status.trainName}",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${status.train.source.code} → ${status.train.destination.code} · ${if(isCachedData) "Cached" else "Live"}",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 12.sp
                                )
                            }
                            IconButton(onClick = { viewModel.loadTrainStatus(forceRefresh = true) }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                            }
                        }
                    }
                    
                    // Live Map Button Placeholder
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .background(BorderBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = { navController.navigate(Screen.Map.createRoute(trainNumber)) },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBlue)
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View on Live Map")
                        }
                    }

                    // Info Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderBlue),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DarkBlue)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = status.trainNumber, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                    Text(text = status.trainName, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val isLate = status.delayMinutes > 10
                                    val statusColor = if (isLate) ErrorRed else GreenText
                                    val statusText = if (isLate) "LATE ${status.delayMinutes} MIN" else "ON TIME"
                                    
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(statusColor)
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(text = statusText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (isLate) {
                                        Text(text = "Expected ${status.delayMinutes}m late", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                                    }
                                }
                            }
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetaChip(status.train.type)
                                MetaChip("${status.train.duration / 60}h ${status.train.duration % 60}m")
                                MetaChip(status.train.destination.code)
                            }
                        }
                    }

                    // Timeline
                    Text(
                        text = "🗺 Live Route · ${status.route.size} stations",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkBlue,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        itemsIndexed(status.route) { index, stop ->
                            val isLast = index == status.route.size - 1
                            val isPassed = stop.status == "departed" || stop.status == "arrived"
                            val isCurrent = stop.status == "arriving" || (index > 0 && status.route[index - 1].status == "departed" && stop.status == "upcoming")
                            
                            StationTimelineItem(
                                stop = stop,
                                isLast = isLast,
                                isPassed = isPassed,
                                isCurrent = isCurrent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetaChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(BgBlue)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Info, contentDescription = null, tint = Slate, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = text, color = DarkBlue2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun StationTimelineItem(stop: RouteStop, isLast: Boolean, isPassed: Boolean, isCurrent: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Timeline Graphics
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(28.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(Cyan, CircleShape)
                        .padding(4.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.White, CircleShape))
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(if (isPassed) DarkBlue else Color.White, CircleShape)
                        .border(2.5.dp, if (isPassed) DarkBlue else BorderBlue, CircleShape)
                )
            }
            
            if (!isLast) {
                Spacer(modifier = Modifier.height(4.dp))
                Canvas(modifier = Modifier.width(2.dp).weight(1f).defaultMinSize(minHeight = 40.dp)) {
                    drawLine(
                        color = if (isPassed && !isCurrent) DarkBlue else BorderBlue,
                        start = Offset(size.width / 2, 0f),
                        end = Offset(size.width / 2, size.height),
                        strokeWidth = size.width
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
        
        // Station Info
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
        ) {
            val nameColor = when {
                isCurrent -> Cyan2
                isPassed -> Slate
                else -> DarkBlue
            }
            Text(
                text = stop.stationName,
                color = nameColor,
                fontSize = 14.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
            )
            Text(
                text = "${stop.stationCode} · ${stop.distance} km",
                color = if (isCurrent) Cyan2 else Slate,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            
            Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (stop.scheduledArrival != null) {
                    Text(text = "Arr: ${stop.scheduledArrival.take(5)}", fontSize = 11.sp, color = DarkBlue2)
                }
                if (stop.scheduledDeparture != null) {
                    Text(text = "Dep: ${stop.scheduledDeparture.take(5)}", fontSize = 11.sp, color = DarkBlue2)
                }
                if (stop.platform != null) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(BgBlue).padding(horizontal = 7.dp, vertical = 2.dp)) {
                        Text(text = "Pf ${stop.platform}", fontSize = 10.sp, color = Slate, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
