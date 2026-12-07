package com.example.fridgewise.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.fridgewise.ui.screens.detail.FoodDetailScreen
import com.example.fridgewise.ui.screens.dashboard.DashboardScreen
import com.example.fridgewise.ui.screens.form.FoodFormScreen

private object Routes {
    const val DASHBOARD = "dashboard"
    const val FOOD_NEW = "food/new"
    const val FOOD_DETAIL = "food/{id}"
    const val FOOD_EDIT = "food/{id}/edit"
    fun detail(id: Long) = "food/$id"
    fun edit(id: Long) = "food/$id/edit"
}

@Composable
fun FridgeWiseNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.DASHBOARD, modifier = modifier) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onItemClick = { id -> navController.navigate(Routes.detail(id)) { launchSingleTop = true } },
                onAddClick = { navController.navigate(Routes.FOOD_NEW) { launchSingleTop = true } },
            )
        }
        composable(Routes.FOOD_NEW) {
            FoodFormScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }
        composable(
            route = Routes.FOOD_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = requireNotNull(entry.arguments).getLong("id")
            FoodDetailScreen(
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.edit(id)) { launchSingleTop = true } },
                onDeleted = { navController.popBackStack() },
            )
        }
        composable(
            route = Routes.FOOD_EDIT,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) {
            FoodFormScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }
    }
}
