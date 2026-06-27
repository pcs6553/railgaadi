package com.example.railtrackindia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.railtrackindia.ui.navigation.Screen
import com.example.railtrackindia.ui.screens.HomeScreen
import com.example.railtrackindia.ui.screens.LiveTrainsScreen
import com.example.railtrackindia.ui.screens.MapScreen
import com.example.railtrackindia.ui.screens.GlobalMapScreen
import com.example.railtrackindia.ui.screens.TrainDetailScreen
import com.example.railtrackindia.ui.theme.RailTrackIndiaTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RailTrackIndiaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    
                    NavHost(navController = navController, startDestination = Screen.Home.route) {
                        composable(Screen.Home.route) {
                            HomeScreen(navController)
                        }
                        composable(Screen.LiveTrains.route) {
                            LiveTrainsScreen(navController)
                        }
                        composable(Screen.TrainDetail.route) { backStackEntry ->
                            val trainNumber = backStackEntry.arguments?.getString("trainNumber") ?: ""
                            TrainDetailScreen(navController, trainNumber)
                        }
                        composable(Screen.Map.route) { backStackEntry ->
                            val trainNumber = backStackEntry.arguments?.getString("trainNumber") ?: ""
                            MapScreen(navController, trainNumber)
                        }
                        composable(Screen.GlobalMap.route) {
                            GlobalMapScreen(navController)
                        }
                    }
                }
            }
        }
    }
}
