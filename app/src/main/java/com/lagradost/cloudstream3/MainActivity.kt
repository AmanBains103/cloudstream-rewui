package com.lagradost.cloudstream3

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.util.Log // Added for logging
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.rememberInfiniteTransition // Added for animations
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState // Added for collecting flows
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale // Added for Image ContentScale
import androidx.compose.ui.platform.LocalConfiguration // Added for observing configuration changes
// import androidx.compose.ui.platform.LocalContext // Not strictly needed for this setup if context is passed carefully
import androidx.compose.ui.res.stringResource // Added for string resources
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel // Added for ViewModel access
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Added for collecting lifecycle-aware flows
import androidx.mediarouter.app.MediaRouteButton
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.AsyncImage // Added for Coil image loading
import com.google.accompanist.navigation.animation.rememberAnimatedNavController
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.lagradost.cloudstream3.ui.AppNavigation
import com.lagradost.cloudstream3.ui.bottomNavItems
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme
import com.lagradost.cloudstream3.utils.CastSessionManagerListener
// Assuming AcraApplication and other utils will be imported specifically where used,
// but adding AcraApplication as it was mentioned for static key access.
import com.lagradost.cloudstream3.AcraApplication
// import com.lagradost.cloudstream3.utils.UIHelper // Example if UIHelper utils are needed

class MainActivity : ComponentActivity() {
    private lateinit var castContext: CastContext
    private val sessionManagerListener = CastSessionManagerListener()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        castContext = CastContext.getSharedInstance(this)
        setContent {
            CloudstreamApp()
        }
    }

    override fun onResume() {
        super.onResume()
        // It's important that CastSession::class.java is passed here
        castContext.sessionManager.addSessionManagerListener(sessionManagerListener, CastSession::class.java)
    }

    override fun onPause() {
        super.onPause()
        castContext.sessionManager.removeSessionManagerListener(sessionManagerListener, CastSession::class.java)
    }

    // Example of handling configuration changes if specific non-Compose logic is needed.
    // UI should adapt via recomposition using LocalConfiguration.current.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Log.d("MainActivity", "Configuration changed: $newConfig")
        // Add any specific logic here that isn't handled by Compose recomposition.
        // For example, if you need to manually update non-Compose resources or services.
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudstreamApp() {
    CloudstreamTheme {
        val navController = rememberAnimatedNavController()
        // val currentConfig = LocalConfiguration.current // Example of accessing configuration

        // Example: Obtain a ViewModel
        // val homeViewModel: HomeViewModel = viewModel()
        // val isCasting by castContext.sessionManager.currentCastSession?.let { /* flow logic */ }?.collectAsStateWithLifecycle(initialValue = false)


        Scaffold(
            topBar = {
                TopAppBar(
                    // title = { Text(stringResource(id = R.string.app_name)) }, // Example of using stringResource
                    title = { Text("Cloudstream") }, // Keeping original simple title
                    actions = {
                        AndroidView(factory = { ctx ->
                            MediaRouteButton(ctx).apply {
                                // Styling or tinting if necessary
                            }
                        })
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    bottomNavItems.forEach { screen -> // bottomNavItems would be defined elsewhere (e.g., ui.Screen)
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = screen.label) },
                            label = { Text(screen.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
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

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    CloudstreamApp()
}
