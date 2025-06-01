package com.oxygenupdater.ui.main

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.oxygenupdater.ui.search.SearchScreen // This will be from the library module
import com.oxygenupdater.ui.theme.AppTheme // This will be from the library module
import androidx.navigation.NavController // Added for HomeScreen

// Define Screen objects for navigation routes
sealed class Screen(val route: String) {
    object Home : Screen("home_screen")
    object Search : Screen("search_screen")
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Screen.Home.route) {
        composable(Screen.Home.route) {
            // Assuming HomeScreen is defined elsewhere and takes NavController
            HomeScreen(navController = navController)
        }
        composable(Screen.Search.route) {
            SearchScreen() // SearchScreen from library module
        }
    }
}

// Placeholder HomeScreen - this will be created in the next step
// For now, to make the file compile, a dummy HomeScreen can be defined here
// or ensure HomeScreen.kt is created before this file is processed by a compiler.
// For the sake of this tool, we'll assume HomeScreen.kt will be created next.
// If this were a real IDE, it would show an error until HomeScreen.kt is created.

// @Composable
// fun HomeScreen(navController: NavController) {
//     AppTheme {
//         // Dummy content, real HomeScreen will be in its own file
//         Text("Temporary Home Screen Placeholder")
//     }
// }
