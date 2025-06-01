package com.lagradost.cloudstream3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.viewinterop.AndroidView
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.framework.CastContext
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.rememberNavController

import com.google.accompanist.navigation.animation.rememberAnimatedNavController

import com.lagradost.cloudstream3.ui.AppNavigation
import com.lagradost.cloudstream3.ui.player.PlayerViewModel
import com.lagradost.cloudstream3.ui.Screen
import com.lagradost.cloudstream3.ui.bottomNavItems
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme

import android.os.Bundle // Ensure Bundle is imported
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity // Or ComponentActivity, depending on current base
// import com.lagradost.cloudstream3.ui.test.Material3TestScreen // Import the new test screen - REMOVED
import com.google.android.gms.cast.framework.CastContext // Required for CastContext
import com.google.android.gms.cast.framework.CastSession // Required for CastSession::class.java
import com.lagradost.cloudstream3.utils.CastSessionManagerListener // Import the listener

class MainActivity : ComponentActivity() { // Or AppCompatActivity, depending on current base
    private lateinit var castContext: CastContext // Make it a class member for easy access
    private val sessionManagerListener = CastSessionManagerListener()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        castContext = CastContext.getSharedInstance(this) // Initialize CastContext early
        setContent {
            // Material3TestScreen() // Display the test screen - REVERTED
            CloudstreamApp() // Original App Content
        }
    }

    override fun onResume() {
        super.onResume()
        // Initialize castContext before adding the listener
        if (!::castContext.isInitialized) {
            castContext = CastContext.getSharedInstance(this)
        }
        castContext.sessionManager.addSessionManagerListener(sessionManagerListener, CastSession::class.java)
    }

    override fun onPause() {
        super.onPause()
        // Ensure castContext is initialized before removing the listener
        if (::castContext.isInitialized) {
            castContext.sessionManager.removeSessionManagerListener(sessionManagerListener, CastSession::class.java)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudstreamApp() {
    CloudstreamTheme {
        val navController = rememberAnimatedNavController() // Using animated nav controller
        // val context = LocalContext.current // Not strictly needed here if castContext is handled in MainActivity

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Cloudstream") },
                    actions = {
                        AndroidView(factory = { ctx ->
                            MediaRouteButton(ctx)
                            // TODO: Apply tint or style if needed to match Material3
                        })
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = screen.label) },
                            label = { Text(screen.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    // Pop up to the start destination of the graph to
                                    // avoid building up a large stack of destinations
                                    // on the back stack as users select items
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    // Avoid multiple copies of the same destination when
                                    // reselecting the same item
                                    launchSingleTop = true
                                    // Restore state when reselecting a previously selected item
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            AppNavigation(navController = navController, modifier = Modifier.padding(innerPadding))
        }
    }
}

// Greeting and GreetingPreview can be removed or kept for scratch testing
// For now, let's remove Greeting and update GreetingPreview to show the full app structure.

/*
@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}
*/

@Preview(showBackground = true)
@Composable
fun DefaultPreview() { // Renamed from GreetingPreview
    CloudstreamApp()
}
