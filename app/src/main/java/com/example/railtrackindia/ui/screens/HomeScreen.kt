package com.example.railtrackindia.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.railtrackindia.ui.navigation.Screen
import com.example.railtrackindia.ui.theme.*
import com.example.railtrackindia.ui.viewmodels.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val showDisclaimer by viewModel.showDisclaimer.collectAsState()

    var selectedTab by remember { mutableStateOf(1) } // 0: Route, 1: Train No., 2: Name
    val fromStation by viewModel.fromStationQuery.collectAsState()
    val toStation by viewModel.toStationQuery.collectAsState()
    val fromStationResults by viewModel.fromStationResults.collectAsState()
    val toStationResults by viewModel.toStationResults.collectAsState()
    val routeSearchResults by viewModel.routeSearchResults.collectAsState()

    if (showDisclaimer) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Disclaimer") },
            text = { Text("The train positions shown in this app are crowdsourced estimates. This app is independent and not affiliated with Indian Railways, IRCTC, or NTES.") },
            confirmButton = {
                TextButton(onClick = viewModel::dismissDisclaimer) {
                    Text("I Understand")
                }
            }
        )
    }

    Scaffold(
        bottomBar = { BottomNavigationBar(navController) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(DarkBlue, Cyan)))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Find Trains",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Search by route or train number",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 10.sp
                )
            }
        },
        containerColor = BgLightBlue
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tabs
            Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TabButton("🗺 By Route", selectedTab == 0) { selectedTab = 0 }
                TabButton("🔢 Train No.", selectedTab == 1) { selectedTab = 1 }
                TabButton("🔤 By Name", selectedTab == 2) { selectedTab = 2 }
            }

            // Input fields based on tab
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, BorderBlue),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column {
                    when (selectedTab) {
                        0 -> {
                            StationAutocompleteField(
                                query = fromStation,
                                onQueryChange = viewModel::onFromStationQueryChanged,
                                suggestions = fromStationResults,
                                onSuggestionSelect = viewModel::setFromStation,
                                placeholder = "From: New Delhi (NDLS)"
                            )
                            HorizontalDivider(color = BorderBlue)
                            StationAutocompleteField(
                                query = toStation,
                                onQueryChange = viewModel::onToStationQueryChanged,
                                suggestions = toStationResults,
                                onSuggestionSelect = viewModel::setToStation,
                                placeholder = "To: Mumbai CSMT (CSTM)"
                            )
                        }
                        1 -> {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = viewModel::onSearchQueryChanged,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                placeholder = { Text("Train number e.g. 12951", color = Color.Gray) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedBorderColor = Color.Transparent
                                ),
                                singleLine = true
                            )
                        }
                        2 -> {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = viewModel::onSearchQueryChanged,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                placeholder = { Text("Train name e.g. Rajdhani", color = Color.Gray) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedBorderColor = Color.Transparent
                                ),
                                singleLine = true
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Search Button
            Button(
                onClick = {
                    if (selectedTab == 0 && fromStation.isNotEmpty() && toStation.isNotEmpty()) {
                        viewModel.searchTrainsBetweenStations()
                    } else if (searchQuery.isNotEmpty() && searchResults.isNotEmpty()) {
                        val firstResult = searchResults.first()
                        viewModel.onTrainSelected(firstResult.number, firstResult.name)
                        navController.navigate(Screen.TrainDetail.createRoute(firstResult.number))
                    } else if (searchQuery.isNotEmpty()) {
                        viewModel.onTrainSelected(searchQuery, "Train $searchQuery")
                        navController.navigate(Screen.TrainDetail.createRoute(searchQuery))
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DarkBlue),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Search Trains", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            if (isSearching) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = DarkBlue)
                }
            } else if (selectedTab == 0 && routeSearchResults.isNotEmpty()) {
                val fromCode = fromStation.split(" - ").firstOrNull() ?: fromStation
                val toCode = toStation.split(" - ").firstOrNull() ?: toStation
                Text(
                    text = "Trains between $fromCode and $toCode", 
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), 
                    fontWeight = FontWeight.Bold, 
                    color = DarkBlue
                )
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(routeSearchResults) { result ->
                        ListItem(
                            headlineContent = { Text("${result.number} - ${result.name}", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.clickable {
                                viewModel.onTrainSelected(result.number, result.name)
                                navController.navigate(Screen.TrainDetail.createRoute(result.number))
                            },
                            colors = ListItemDefaults.colors(containerColor = CardWhite)
                        )
                        HorizontalDivider(color = BorderBlue)
                    }
                }
            } else if (searchQuery.isNotEmpty() && selectedTab != 0) {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(searchResults) { result ->
                        ListItem(
                            headlineContent = { Text("${result.number} - ${result.name}", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.clickable {
                                viewModel.onTrainSelected(result.number, result.name)
                                navController.navigate(Screen.TrainDetail.createRoute(result.number))
                            },
                            colors = ListItemDefaults.colors(containerColor = CardWhite)
                        )
                        HorizontalDivider(color = BorderBlue)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))

                // Popular Trains
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Popular Trains", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DarkBlue)
                    Text("See all", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Cyan, modifier = Modifier.clickable {})
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item { QuickChip("12951", "Mumbai Rajdhani", navController) }
                    item { QuickChip("12301", "Howrah Rajdhani", navController) }
                    item { QuickChip("22691", "Rajdhani Express", navController) }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Recent Searches
                if (recentSearches.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Searches", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DarkBlue)
                        Text("Clear", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Cyan, modifier = Modifier.clickable {})
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(recentSearches) { search ->
                            RecentSearchItem(search.trainNumber, search.trainName, navController)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RowScope.TabButton(text: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) DarkBlue else CardWhite)
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (active) Color.White else Slate,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationAutocompleteField(
    query: String,
    onQueryChange: (String) -> Unit,
    suggestions: List<com.example.railtrackindia.data.repository.StationSearchResult>,
    onSuggestionSelect: (com.example.railtrackindia.data.repository.StationSearchResult) -> Unit,
    placeholder: String
) {
    var expanded by remember { mutableStateOf(false) }
    
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        TextField(
            value = query,
            onValueChange = {
                onQueryChange(it)
                expanded = true
            },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            placeholder = { Text(placeholder, color = Color.Gray, fontSize = 13.sp) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            singleLine = true
        )
        
        if (suggestions.isNotEmpty()) {
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(Color.White)
            ) {
                suggestions.forEach { station ->
                    DropdownMenuItem(
                        text = { Text("${station.name} (${station.code})", color = DarkBlue) },
                        onClick = {
                            onSuggestionSelect(station)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun QuickChip(num: String, name: String, navController: NavController) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, BorderBlue),
        color = CardWhite,
        modifier = Modifier.clickable {
            navController.navigate(Screen.TrainDetail.createRoute(num))
        }
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)) {
            Text(num, color = DarkBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(name, color = Slate, fontSize = 11.sp)
        }
    }
}

@Composable
fun RecentSearchItem(num: String, name: String, navController: NavController) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { navController.navigate(Screen.TrainDetail.createRoute(num)) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BgBlue),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.History, contentDescription = null, tint = Slate, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, color = DarkBlue, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(num, color = Slate, fontSize = 12.sp)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(14.dp))
    }
    HorizontalDivider(color = BorderBlue)
}
