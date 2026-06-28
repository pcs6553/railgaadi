package com.example.railtrackindia.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.railtrackindia.ui.navigation.Screen
import com.example.railtrackindia.ui.theme.*
import com.example.railtrackindia.ui.viewmodels.LiveTrainsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveTrainsScreen(
    navController: NavController,
    viewModel: LiveTrainsViewModel = hiltViewModel()
) {
    val trains by viewModel.trains.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    Scaffold(
        containerColor = BgLightBlue
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Column {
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
                        Text(
                            text = "All Live Trains",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (isLoading && trains.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DarkBlue)
                    }
                } else if (errorMessage != null && trains.isEmpty()) {
                    Text(
                        text = errorMessage ?: "Unknown error",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(trains) { train ->
                            ListItem(
                                headlineContent = { Text(train.name, fontWeight = FontWeight.Bold, color = DarkBlue) },
                                supportingContent = { Text(train.number, color = Slate) },
                                modifier = Modifier.clickable {
                                    navController.navigate(Screen.TrainDetail.createRoute(train.number))
                                },
                                colors = ListItemDefaults.colors(containerColor = BgLightBlue)
                            )
                            HorizontalDivider(color = BorderBlue)
                        }
                    }
                }
            }
        }
    }
}
