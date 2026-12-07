package com.example.fridgewise.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.fridgewise.ui.screens.dashboard.DashboardScreen

private object Routes {
    const val DASHBOARD = "dashboard"
}

@Composable
fun FridgeWiseNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.DASHBOARD, modifier = modifier) {
        composable(Routes.DASHBOARD) {
            // Detail route (food/{id}) arrives with US-3.
            DashboardScreen(onItemClick = {})
        }
    }
}
