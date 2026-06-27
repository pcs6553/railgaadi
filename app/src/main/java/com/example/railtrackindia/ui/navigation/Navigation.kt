package com.example.railtrackindia.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object LiveTrains : Screen("live_trains")
    object TrainDetail : Screen("train_detail/{trainNumber}") {
        fun createRoute(trainNumber: String) = "train_detail/$trainNumber"
    }
    object Map : Screen("map/{trainNumber}") {
        fun createRoute(trainNumber: String) = "map/$trainNumber"
    }
    object GlobalMap : Screen("global_map")
}
