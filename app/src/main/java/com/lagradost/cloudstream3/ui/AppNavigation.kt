@file:OptIn(ExperimentalFoundationApi::class) // Added file-level OptIn

package com.lagradost.cloudstream3.ui

// ... other imports (ensure PlayerViewModel is imported)
import android.util.Log // For logging
import androidx.compose.animation.*
import androidx.compose.animation.core.LinearEasing // Added import
import androidx.compose.animation.core.LinearOutSlowInEasing // Added import
import androidx.compose.animation.core.RepeatMode // Added import
import androidx.compose.animation.core.animateFloat // Added import
import androidx.compose.animation.core.animateFloatAsState // Added import
import androidx.compose.animation.core.infiniteRepeatable // Added import
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi // Added import
import androidx.compose.foundation.Image
import androidx.compose.foundation.background // Already present but good to confirm
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures // Added import
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.* // Already present, fillMaxSize might be here
import androidx.compose.foundation.lazy.LazyColumn // Already imported
import androidx.compose.foundation.lazy.LazyRow // Already imported
import androidx.compose.foundation.lazy.items // Already imported
import androidx.compose.foundation.selection.toggleable // For SettingItem
import androidx.compose.foundation.shape.RoundedCornerShape // Already imported via DetailsScreen
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.* // Import all filled icons for player
// Specific icons for SettingsScreen examples
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert // For an overflow menu icon
import androidx.compose.material.icons.filled.Refresh // Added import
import androidx.compose.material.icons.filled.WarningAmber // Added import
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberInfiniteTransition // Added import
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip // Already imported via DetailsScreen
import androidx.compose.ui.geometry.Offset // Added import
import androidx.compose.ui.graphics.Brush // Added import
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer // Added import
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput // Added import
import androidx.compose.ui.layout.ContentScale // Already imported
import androidx.compose.ui.platform.LocalContext // Already imported
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight // Already imported
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp // Already imported
import androidx.compose.ui.unit.sp // Already imported
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Already imported
import androidx.lifecycle.viewmodel.compose.viewModel // Already imported
import androidx.navigation.NavHostController
import androidx.navigation.NavType
// Removed NavHost, composable is now from accompanist
// import androidx.navigation.compose.NavHost
// import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.google.accompanist.navigation.animation.AnimatedNavHost
import com.google.accompanist.navigation.animation.composable // Import composable from accompanist
import coil.compose.AsyncImage // Added import
import coil.compose.AsyncImagePainter // Added import
import coil.request.ImageRequest // Already imported
import com.lagradost.cloudstream3.R // Already imported
import androidx.compose.ui.res.painterResource // Added import for error image
import com.lagradost.cloudstream3.ui.details.DetailsViewModel // Already imported
import com.lagradost.cloudstream3.ui.details.Episode // Already imported
import com.lagradost.cloudstream3.ui.home.ContentItem // Already imported
import com.lagradost.cloudstream3.ui.home.HomePageList // Already imported
import com.lagradost.cloudstream3.ui.home.HomeViewModel // Already imported
import com.lagradost.cloudstream3.ui.player.PlayerViewModel
import com.lagradost.cloudstream3.ui.search.SearchViewModel // Already imported
import com.lagradost.cloudstream3.utils.ShareUtils // Import new ShareUtils
import java.util.concurrent.TimeUnit


// AppNavigation NavHost definition
@Composable
fun AppNavigation(navController: NavHostController, modifier: Modifier = Modifier) {
    AnimatedNavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier,
        enterTransition = { slideInHorizontally(initialOffsetX = { 1000 }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
        exitTransition = { slideOutHorizontally(targetOffsetX = { -1000 }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) },
        popEnterTransition = { slideInHorizontally(initialOffsetX = { -1000 }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
        popExitTransition = { slideOutHorizontally(targetOffsetX = { 1000 }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(onContentClick = { item ->
                navController.navigate(Screen.Details.createDetailsRoute(item.id))
            })
        }
        composable(Screen.Search.route) {
            SearchScreen(onContentClick = { item ->
                navController.navigate(Screen.Details.createDetailsRoute(item.id))
            })
        }
        composable(Screen.Library.route) { LibraryScreen() }
        composable(Screen.Settings.route) { SettingsScreen() }

        composable(
            route = Screen.Details.route,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
            // Individual transitions can be overridden here if needed, but default is fine for now
        ) {
            DetailsScreen(
                onNavigateBack = { navController.popBackStack() },
                onPlayEpisode = { contentId, episodeId ->
                    navController.navigate(Screen.Player.createPlayerRoute(contentId, episodeId))
                },
                onPlayMovie = { contentId ->
                     navController.navigate(Screen.Player.createPlayerRoute(contentId))
                }
            )
        }
        composable(
            route = Screen.Player.route,
            arguments = listOf(
                navArgument("contentId") { type = NavType.StringType },
                navArgument("episodeId") { type = NavType.StringType; nullable = true }
            )
        ) {
            PlayerScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel = viewModel(),
    onContentClick: (ContentItem) -> Unit
) {
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Cloudstream") })
        }
    ) { paddingValues ->
        if (homeState.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (homeState.error != null) {
            FullScreenErrorState(
                errorMessage = homeState.error ?: "An unknown error occurred.",
                onRetry = { /* TODO: Implement retry in HomeViewModel */ },
                modifier = Modifier.fillMaxSize().padding(paddingValues)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(homeState.homeLists, key = { it.title }) { list -> // Added key
                    HomePageCategory(
                        homePageList = list,
                        onContentClick = onContentClick,
                        modifier = Modifier.animateItemPlacement( // Added modifier
                            animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun HomePageCategory(
    homePageList: HomePageList,
    onContentClick: (ContentItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(vertical = 8.dp)) {
        Text(
            text = homePageList.title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(homePageList.items, key = { it.id }) { item -> // Added key
                ContentCard(
                    item = item,
                    onClick = { onContentClick(item) },
                    modifier = Modifier.animateItemPlacement( // Added modifier
                        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                    )
                )
            }
        }
    }
}

@Composable
fun ContentCard(
    item: ContentItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier // Keep modifier from call site (e.g., for animateItemPlacement)
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100), // Quick animation
        label = "ContentCardScale"
    )

    Card(
        onClick = onClick, // Keep the original onClick for semantics and accessibility
        modifier = modifier // Apply external modifiers first
            .width(150.dp) // Example width
            .graphicsLayer { // Apply scale using graphicsLayer for performance
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    }
                )
            }
    ) {
        Column {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(item.posterUrl)
                    .crossfade(true)
                    .error(R.drawable.default_cover)
                    .build(),
                contentDescription = item.title,
                modifier = Modifier
                    .height(200.dp)
                    .fillMaxWidth(),
                contentScale = ContentScale.Crop
            ) { state ->
                when (state) {
                    is AsyncImagePainter.State.Loading -> {
                        ShimmerPlaceholder(modifier = Modifier.fillMaxSize())
                    }
                    is AsyncImagePainter.State.Error -> {
                        Image(
                            painter = painterResource(id = R.drawable.default_cover),
                            contentDescription = item.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    else -> { // AsyncImagePainter.State.Success or AsyncImagePainter.State.Empty
                        Image(
                             painter = state.painter,
                             contentDescription = item.title,
                             modifier = Modifier.fillMaxSize(),
                             contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            Text(
                text = item.title,
                modifier = Modifier.padding(8.dp),
                maxLines = 2,
                style = MaterialTheme.typography.bodyMedium // Ensure themed style
            )
        }
    }
}

// ShimmerPlaceholder Composable
@Composable
fun ShimmerPlaceholder(modifier: Modifier = Modifier) {
    // Use theme colors for better adaptability
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val shimmerColors = listOf(
        baseColor.copy(alpha = 0.9f), // Slightly more opaque
        baseColor.copy(alpha = 0.2f), // More transparent
        baseColor.copy(alpha = 0.9f)
    )

    val transition = rememberInfiniteTransition(label = "ShimmerTransition")
    val translateAnimation = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f, // Adjust this value based on the size of the shimmered items
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ShimmerTranslateAnimation"
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnimation.value - 500f, translateAnimation.value - 500f), // Adjust start/end for desired shimmer angle/speed
        end = Offset(translateAnimation.value + 500f, translateAnimation.value + 500f)
    )

    Box(modifier = modifier.background(brush))
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    searchViewModel: SearchViewModel = viewModel(),
    onContentClick: (ContentItem) -> Unit = { /* TODO */ }
) {
    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Search") })
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = searchState.searchQuery,
                onValueChange = { searchViewModel.onSearchQueryChanged(it) },
                label = { Text("Search movies, TV shows...") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search Icon") },
                trailingIcon = {
                    if (searchState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchViewModel.clearSearch() }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear Search")
                        }
                    }
                },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (searchState.searchQuery.isNotEmpty() && searchState.relevantSuggestions.isNotEmpty() && searchState.searchResults.isEmpty() && !searchState.isLoading) {
                Text("Suggestions:", style = MaterialTheme.typography.titleSmall)
                LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                    items(searchState.relevantSuggestions) { suggestion ->
                        Text(
                            text = suggestion,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { searchViewModel.onSearchQueryChanged(suggestion) }
                                .padding(vertical = 8.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (searchState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (searchState.error != null) {
                FullScreenErrorState(
                    errorMessage = searchState.error ?: "Failed to perform search.",
                    onRetry = { /* TODO: Implement retry in SearchViewModel */ },
                    modifier = Modifier.fillMaxSize().padding(paddingValues) // Applied paddingValues from Scaffold
                )
            } else if (searchState.searchQuery.isNotEmpty() && searchState.searchResults.isEmpty() && searchState.relevantSuggestions.isEmpty()) {
                 Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No results found for \"${searchState.searchQuery}\"")
                }
            }
            else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(searchState.searchResults, key = { it.id }) { item -> // Added key
                        ContentCard(
                            item = item,
                            onClick = { onContentClick(item) },
                            modifier = Modifier.animateItemPlacement( // Added modifier
                                animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Library Screen")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    var isDarkMode by remember { mutableStateOf(true) }
    var selectedLanguage by remember { mutableStateOf("English") }
    var showLanguageDialog by remember { mutableStateOf(false) }
    val languages = listOf("English", "Spanish", "French", "German")

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings") })
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(vertical = 8.dp)
        ) {
            item {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            item(key = "dark_mode_setting") { // Added key
                SettingItem(
                    icon = Icons.Filled.Brightness6,
                    title = "Dark Mode",
                    modifier = Modifier.animateItemPlacement( // Added modifier
                        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                    ),
                    subtitle = if (isDarkMode) "Enabled" else "Disabled",
                    control = {
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { isDarkMode = it }
                        )
                    },
                    onClick = { isDarkMode = !isDarkMode }
                )
            }
            item(key = "language_setting") { // Added key
                SettingItem(
                    icon = Icons.Filled.Language,
                    title = "Language",
                    subtitle = selectedLanguage,
                    onClick = { showLanguageDialog = true },
                    modifier = Modifier.animateItemPlacement( // Added modifier
                        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                    )
                )
            }
            item(key = "divider_settings") { Divider(modifier = Modifier.padding(vertical = 8.dp).animateItemPlacement(animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing))) } // Added modifier
             item(key = "about_header") { // Added key
                Text(
                    text = "About",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).animateItemPlacement(animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)) // Added modifier
                )
            }
             item(key = "app_version_setting") { // Added key
                SettingItem(
                    icon = null,
                    title = "App Version",
                    subtitle = "1.0.0-M3 (Placeholder)",
                    onClick = { },
                    modifier = Modifier.animateItemPlacement( // Added modifier
                        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                    )
                )
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("Select Language") },
            text = {
                LazyColumn {
                    items(languages) { lang ->
                        Text(
                            text = lang,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedLanguage = lang
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SettingItem(
    icon: ImageVector?,
    title: String,
    subtitle: String? = null,
    control: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.toggleable(
                value = false,
                role = Role.Button,
                onValueChange = { onClick() }
            ) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = onClick ?: {}
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(end = 16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            control?.let {
                Box(modifier = Modifier.padding(start = 16.dp)) {
                    it()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    detailsViewModel: DetailsViewModel = viewModel(),
    onNavigateBack: () -> Unit,
    onPlayEpisode: (contentId: String, episodeId: String) -> Unit,
    onPlayMovie: (contentId: String) -> Unit
) {
    val state by detailsViewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.details?.item?.title ?: "Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    var showMenu by remember { mutableStateOf(false) }
                    val context = LocalContext.current
                    val currentContentUrl = state.details?.item?.posterUrl // Example URL

                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Copy Link (Example)") },
                            onClick = {
                                if (currentContentUrl != null) {
                                    ShareUtils.copyToClipboard(context, "Content Link", currentContentUrl)
                                }
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Open in Browser (Example)") },
                            onClick = {
                                if (currentContentUrl != null) {
                                    ShareUtils.openInBrowser(context, currentContentUrl)
                                }
                                showMenu = false
                            }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        when {
            state.isLoading -> { Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            state.error != null -> {
                FullScreenErrorState(
                    errorMessage = state.error ?: "Could not load details.",
                    onRetry = { /* TODO: Implement retry in DetailsViewModel */ },
                    modifier = Modifier.fillMaxSize().padding(paddingValues)
                )
            }
            state.details != null -> {
                val details = state.details!!
                LazyColumn(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal=16.dp)) {
                    item {
                        Row(
                            modifier = Modifier.padding(vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter(
                                    ImageRequest.Builder(LocalContext.current)
                                        .data(details.item.posterUrl)
                                        .placeholder(R.drawable.default_cover)
                                        .error(R.drawable.default_cover)
                                        .crossfade(true)
                                        .build()
                                ),
                                contentDescription = details.item.title,
                                modifier = Modifier
                                    .width(150.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column {
                                Text(details.item.title, style = MaterialTheme.typography.headlineSmall)
                                details.year?.let { Text("Year: $it", style = MaterialTheme.typography.bodyMedium) }
                                Text("Genres: ${details.genres.joinToString()}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    item {
                        Text("Summary", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                        Text(details.summary, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                            Button(onClick = {
                                if (details.seasons.isNullOrEmpty()) {
                                    onPlayMovie(details.item.id)
                                } else {
                                    val season = details.seasons.find { it.seasonNumber == state.selectedSeasonNumber }
                                    season?.episodes?.firstOrNull()?.let { firstEpisode ->
                                        onPlayEpisode(details.item.id, firstEpisode.id)
                                    }
                                }
                            }) { Text("Play") }
                            OutlinedButton(onClick = { /* TODO: Add to library */ }) { Text("Add to Library") }
                        }
                    }
                    details.seasons?.let { seasons ->
                        item {
                            Text("Seasons:", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(seasons) { season ->
                                    Button(
                                        onClick = { detailsViewModel.selectSeason(season.seasonNumber) },
                                        colors = if (season.seasonNumber == state.selectedSeasonNumber) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        Text("Season ${season.seasonNumber}")
                                    }
                                }
                            }
                        }
                        val selectedSeason = seasons.find { it.seasonNumber == state.selectedSeasonNumber }
                        selectedSeason?.episodes?.let { episodes ->
                            items(episodes, key = { it.id }) { episode -> // Added key
                                EpisodeItem(
                                    episode = episode,
                                    onClick = { onPlayEpisode(details.item.id, episode.id) },
                                    modifier = Modifier.animateItemPlacement( // Added modifier
                                        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                                    )
                                )
                            }
                        }
                    }
                    details.recommendations?.let { recommendations ->
                         item(key = "recommendations_header") { // Added key for the header (optional but good practice)
                            Text("Recommendations", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp).animateItemPlacement(animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)))
                        }
                        item(key = "recommendations_list") { // Added key for the LazyRow container
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.animateItemPlacement(animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing))) {
                                items(recommendations, key = { it.id }) { recommendation -> // Added key
                                    ContentCard(
                                        item = recommendation,
                                        onClick = {
                                            // navController.navigate(Screen.Details.createDetailsRoute(recommendation.id))
                                        },
                                        modifier = Modifier.animateItemPlacement( // Added modifier
                                            animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
             else -> { /* Handle case where details is null but not loading and no error */ }
        }
    }
}

// FullScreenErrorState Composable
@Composable
fun FullScreenErrorState(
    errorMessage: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.WarningAmber,
            contentDescription = "Error Icon",
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant // A less prominent color for the message itself
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Please check your connection or try again.", // Generic sub-message
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRetry) {
            Icon(Icons.Filled.Refresh, contentDescription = "Retry Icon", modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text("Retry")
        }
    }
}

@Composable
fun EpisodeItem(episode: Episode, onClick: () -> Unit, modifier: Modifier = Modifier) { // Added modifier param
    Card(
        modifier = modifier // Applied modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("E${episode.episodeNumber}: ${episode.title ?: "Episode ${episode.episodeNumber}"}", style = MaterialTheme.typography.titleSmall)
                episode.description?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 2) }
            }
            var showEpisodeMenu by remember { mutableStateOf(false) }
            val context = LocalContext.current
            val exampleStreamUrl = "http://example.com/stream_s${episode.seasonNumber}e${episode.episodeNumber}.mp4"

            IconButton(onClick = { showEpisodeMenu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More options for episode")
            }
            DropdownMenu(
                expanded = showEpisodeMenu,
                onDismissRequest = { showEpisodeMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Copy Stream Link") },
                    onClick = {
                        ShareUtils.copyToClipboard(context, "Stream Link", exampleStreamUrl)
                        showEpisodeMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Open Stream with...") },
                    onClick = {
                        ShareUtils.openInExternalPlayer(context, exampleStreamUrl)
                        showEpisodeMenu = false
                    }
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    playerViewModel: PlayerViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val state by playerViewModel.uiState.collectAsStateWithLifecycle()
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                playerViewModel.toggleControlsVisibility()
            }
    ) {
        Text(
            text = "Video Surface for\n${state.title}" + (state.episodeTitle?.let { "\n$it" } ?: ""),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center)
        )

        AnimatedVisibility(
            visible = state.showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text(state.title, color = MaterialTheme.colorScheme.onSurface, maxLines = 1) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    },
                    actions = {
                        IconButton(onClick = { /* TODO: Show subtitle selection */ }) {
                            Icon(Icons.Filled.ClosedCaption, contentDescription = "Subtitles", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = { /* TODO: Show quality selection */ }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        var showPlayerMenu by remember { mutableStateOf(false) }
                        val context = LocalContext.current
                        val currentPlayingUrl = "http://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"

                        IconButton(onClick = { showPlayerMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        DropdownMenu(
                            expanded = showPlayerMenu,
                            onDismissRequest = { showPlayerMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Copy Stream Link") },
                                onClick = {
                                    ShareUtils.copyToClipboard(context, "Current Stream", currentPlayingUrl)
                                    showPlayerMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Open Stream with...") },
                                onClick = {
                                    ShareUtils.openInExternalPlayer(context, currentPlayingUrl)
                                    showPlayerMenu = false
                                }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { playerViewModel.seekTo(state.currentPositionMs - 10000) }) {
                        Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10s", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(48.dp))
                    }
                    IconButton(onClick = { playerViewModel.togglePlayPause() }) {
                        Icon(
                            if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                    IconButton(onClick = { playerViewModel.seekTo(state.currentPositionMs + 30000) }) {
                        Icon(Icons.Filled.Forward30, contentDescription = "Forward 30s", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(48.dp))
                    }
                }

                if(state.isBuffering && state.error.isNullOrBlank()) {
                     CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Slider(
                        value = state.currentPositionMs.toFloat(),
                        onValueChange = { playerViewModel.seekTo(it.toLong()) },
                        valueRange = 0f..(state.durationMs.toFloat().coerceAtLeast(1f)),
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.onSurface, activeTrackColor = MaterialTheme.colorScheme.onSurface, inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(state.currentPositionMs), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                        Text(formatDuration(state.durationMs), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        state.error?.let {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
            }
        }
    }
}

fun formatDuration(ms: Long): String {
    val hours = TimeUnit.MILLISECONDS.toHours(ms)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms) % TimeUnit.HOURS.toMinutes(1)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % TimeUnit.MINUTES.toSeconds(1)
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
