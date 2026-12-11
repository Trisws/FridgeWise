package com.example.fridgewise.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.fridgewise.assistant.ParsedItem
import com.example.fridgewise.ui.screens.assistant.AssistantScreen
import com.example.fridgewise.ui.screens.detail.FoodDetailScreen
import com.example.fridgewise.ui.screens.dashboard.DashboardScreen
import com.example.fridgewise.ui.screens.form.FoodFormScreen
import com.example.fridgewise.ui.screens.settings.SettingsScreen
import com.example.fridgewise.ui.viewmodels.FoodFormViewModel

private object Routes {
    const val DASHBOARD = "dashboard"
    const val FOOD_NEW = "food/new"
    const val ASSISTANT = "assistant"

    /** FOOD_NEW with optional pre-fill args (assistant "add item"). */
    val FOOD_NEW_PATTERN = "$FOOD_NEW?${FoodFormViewModel.ARG_NAME}={${FoodFormViewModel.ARG_NAME}}" +
        "&${FoodFormViewModel.ARG_QTY}={${FoodFormViewModel.ARG_QTY}}" +
        "&${FoodFormViewModel.ARG_UNIT}={${FoodFormViewModel.ARG_UNIT}}" +
        "&${FoodFormViewModel.ARG_EXPIRY}={${FoodFormViewModel.ARG_EXPIRY}}" +
        "&${FoodFormViewModel.ARG_STORAGE}={${FoodFormViewModel.ARG_STORAGE}}"

    fun newPrefilled(item: ParsedItem): String = prefilledAddFormRoute(
        FOOD_NEW, item, FoodFormViewModel.ARG_NAME, FoodFormViewModel.ARG_QTY, FoodFormViewModel.ARG_UNIT,
        FoodFormViewModel.ARG_EXPIRY, FoodFormViewModel.ARG_STORAGE,
    )
    const val FOOD_DETAIL = "food/{id}"
    const val FOOD_EDIT = "food/{id}/edit"
    const val SETTINGS = "settings"
    fun detail(id: Long) = "food/$id"
    fun edit(id: Long) = "food/$id/edit"
}

@Composable
fun FridgeWiseNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    // Event-driven pops only apply while the emitting destination is still the resumed one.
    fun NavBackStackEntry.popIfResumed() {
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) navController.popBackStack()
    }
    NavHost(navController = navController, startDestination = Routes.DASHBOARD, modifier = modifier) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onItemClick = dropUnlessResumed1 { id -> navController.navigate(Routes.detail(id)) },
                onAddClick = dropUnlessResumed {
                    navController.navigate(Routes.FOOD_NEW) { launchSingleTop = true }
                },
                onSettingsClick = dropUnlessResumed {
                    navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                },
                onAssistantClick = dropUnlessResumed {
                    navController.navigate(Routes.ASSISTANT) { launchSingleTop = true }
                },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = dropUnlessResumed { navController.popBackStack() })
        }
        composable(Routes.ASSISTANT) {
            AssistantScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOpenAddForm = dropUnlessResumed1 { item: ParsedItem ->
                    navController.navigate(Routes.newPrefilled(item)) { launchSingleTop = true }
                },
            )
        }
        composable(
            route = Routes.FOOD_NEW_PATTERN,
            arguments = listOf(
                FoodFormViewModel.ARG_NAME, FoodFormViewModel.ARG_QTY, FoodFormViewModel.ARG_UNIT,
                FoodFormViewModel.ARG_EXPIRY, FoodFormViewModel.ARG_STORAGE,
            ).map { key ->
                navArgument(key) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            },
        ) { entry ->
            FoodFormScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onSaved = { entry.popIfResumed() },
            )
        }
        composable(
            route = Routes.FOOD_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = requireNotNull(entry.arguments).getLong("id")
            FoodDetailScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onEdit = dropUnlessResumed { navController.navigate(Routes.edit(id)) },
                onDeleted = { entry.popIfResumed() },
            )
        }
        composable(
            route = Routes.FOOD_EDIT,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            FoodFormScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onSaved = { entry.popIfResumed() },
            )
        }
    }
}

/** Single-argument variant of [dropUnlessResumed]. */
@Composable
private fun <T> dropUnlessResumed1(block: (T) -> Unit): (T) -> Unit {
    val owner = LocalLifecycleOwner.current
    return { value -> if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) block(value) }
}
