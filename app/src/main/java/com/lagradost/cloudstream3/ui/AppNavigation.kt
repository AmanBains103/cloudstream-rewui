package com.lagradost.cloudstream3.ui

// ... other imports (ensure PlayerViewModel is imported)
import android.util.Log // For logging
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip // Already imported via DetailsScreen
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.font.FontWeight // Already imported
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp // Already imported
import androidx.compose.ui.unit.sp // Already imported
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.google.android.gms.cast.framework.CastContext
import com.lagradost.cloudstream3.PlayerViewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import coil.compose.rememberAsyncImagePainter // Already imported
import coil.request.ImageRequest // Already imported
import com.lagradost.cloudstream3.R // Already imported
import com.lagradost.cloudstream3.ui.details.DetailsViewModel // Already imported
import com.lagradost.cloudstream3.ui.details.Episode // Already imported
import com.lagradost.cloudstream3.ui.home.ContentItem // Already imported
import com.lagradost.cloudstream3.ui.home.HomePageList // Already imported
import com.lagradost.cloudstream3.ui.home.HomeViewModel // Already imported
import com.lagradost.cloudstream3.ui.player.PlayerViewModel
import com.lagradost.cloudstream3.ui.search.SearchViewModel
import com.lagradost.cloudstream3.utils.ShareUtils
import androidx.media3.common.C // For C.TIME_UNSET
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.StyledPlayerView
import java.util.concurrent.TimeUnit


// AppNavigation NavHost definition
@Composable
fun AppNavigation(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(navController = navController, startDestination = Screen.Home.route, modifier = modifier) {
        composable(Screen.Home.route) {
            HomeScreen(onContentClick = { item ->
                navController.navigate(Screen.Details.createDetailsRoute(item.id)) // Corrected to createDetailsRoute
            })
        }
        composable(Screen.Search.route) {
            SearchScreen(onContentClick = { item ->
                navController.navigate(Screen.Details.createDetailsRoute(item.id)) // Corrected to createDetailsRoute
            })
        }
        composable(Screen.Library.route) { LibraryScreen() }
        composable(Screen.Settings.route) { SettingsScreen() }

        composable(
            route = Screen.Details.route,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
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

@Composable
fun ErrorStateView(
    modifier: Modifier = Modifier,
    errorMessage: String,
    onRetry: (() -> Unit)? = null
) {
    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Error Icon",
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.error
            )
            onRetry?.let {
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = it) {
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    modifier: Modifier = Modifier,
    message: String,
    icon: ImageVector? = null
) {
    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = "Empty State Icon",
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
            ErrorStateView(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                errorMessage = homeState.error!!, // Should not be null here
                onRetry = homeViewModel::loadHomeScreen // Assuming this function exists and refreshes
            )
        } else if (homeState.homeLists.isEmpty()) {
            EmptyStateView(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                message = "No content available at the moment.",
                icon = Icons.Filled.MovieFilter
            )
        }
        else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(homeState.homeLists) { list ->
                    HomePageCategory(homePageList = list, onContentClick = onContentClick)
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
            items(homePageList.items) { item ->
                ContentCard(item = item, onClick = { onContentClick(item) })
            }
        }
    }
}

@Composable
fun ContentCard(
    item: ContentItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(150.dp) // Example width
            .clickable(onClick = onClick)
    ) {
        Column {
            Image(
                painter = rememberAsyncImagePainter(
                    ImageRequest.Builder(LocalContext.current)
                        .data(item.posterUrl)
                        .placeholder(R.drawable.default_cover)
                        .error(R.drawable.default_cover)
                        .crossfade(true)
                        .build()
                ),
                contentDescription = item.title,
                modifier = Modifier
                    .height(200.dp)
                    .fillMaxWidth(),
                contentScale = ContentScale.Crop
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(8.dp),
                maxLines = 2
            )
        }
    }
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
                ErrorStateView(
                    modifier = Modifier.fillMaxSize(),
                    errorMessage = searchState.error!!,
                    onRetry = { searchViewModel.onSearchQueryChanged(searchState.searchQuery) } // Re-submit current query
                )
            } else if (searchState.searchQuery.isNotEmpty() && searchState.searchResults.isEmpty() && !searchState.isLoading && searchState.relevantSuggestions.isEmpty()) { // Ensure not loading
                EmptyStateView(
                    modifier = Modifier.fillMaxSize(),
                    message = "No results found for \"${searchState.searchQuery}\"",
                    icon = Icons.Filled.SearchOff
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(searchState.searchResults) { item ->
                        ContentCard(item = item, onClick = { onContentClick(item) })
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen() {
    // Assuming LibraryScreen would have its own ViewModel and state in a full implementation
    // For now, directly using EmptyStateView as per instructions
    EmptyStateView(
        modifier = Modifier.fillMaxSize(),
        message = "Your library is empty. Add some of your favorite shows and movies!",
        icon = Icons.Filled.VideoLibrary
    )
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
            item {
                SettingItem(
                    icon = Icons.Filled.Brightness6,
                    title = "Dark Mode",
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
            item {
                SettingItem(
                    icon = Icons.Filled.Language,
                    title = "Language",
                    subtitle = selectedLanguage,
                    onClick = { showLanguageDialog = true }
                )
            }
            item { Divider(modifier = Modifier.padding(vertical = 8.dp)) }
             item {
                Text(
                    text = "About",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
             item {
                SettingItem(
                    icon = null,
                    title = "App Version",
                    subtitle = "1.0.0-M3 (Placeholder)",
                    onClick = { }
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
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.error != null -> {
                ErrorStateView(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    errorMessage = state.error!!,
                    // Assuming DetailsViewModel has a method to retry loading the current item's details.
                    // This might require itemId to be passed or for the ViewModel to store it.
                    onRetry = detailsViewModel::loadDetails // Or a specific retry function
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
                            items(episodes) { episode ->
                                EpisodeItem(episode = episode, onClick = {
                                    onPlayEpisode(details.item.id, episode.id)
                                })
                            }
                        }
                    }
                    details.recommendations?.let { recommendations ->
                         item {
                            Text("Recommendations", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(recommendations) { recommendation ->
                                    ContentCard(item = recommendation, onClick = {
                                        // navController.navigate(Screen.Details.createDetailsRoute(recommendation.id))
                                    })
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

@Composable
fun EpisodeItem(episode: Episode, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "E${episode.episodeNumber}: ${episode.title ?: "Episode ${episode.episodeNumber}"}",
                    style = MaterialTheme.typography.titleSmall
                )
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
    savedStateHandle: SavedStateHandle, // Needs to be passed for the factory
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val castContext = remember { CastContext.getSharedInstance(context.applicationContext) }
    val playerViewModel: PlayerViewModel = viewModel(
        factory = PlayerViewModelFactory(
            context.applicationContext as android.app.Application,
            savedStateHandle,
            castContext
        )
    )
    val state by playerViewModel.uiState.collectAsStateWithLifecycle()
    val isCasting by playerViewModel.isCasting.collectAsStateWithLifecycle()
    val interactionSource = remember { MutableInteractionSource() }

    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val exoPlayer = remember(playerViewModel) { playerViewModel.getExoPlayerInstance() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = playerViewModel::toggleControlsVisibility
            )
    ) {
        DisposableEffect(exoPlayer, isCasting) { // Add isCasting to dependencies
            val lifecycleObserver = LifecycleEventObserver { _, event ->
                if (!isCasting) { // Only control local player if not casting
                    when (event) {
                        Lifecycle.Event.ON_START -> exoPlayer?.play()
                        Lifecycle.Event.ON_STOP -> exoPlayer?.pause()
                        else -> {}
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            }
        }

        if (isCasting) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.CastConnected,
                        contentDescription = "Casting",
                        tint = Color.White,
                        modifier = Modifier.size(100.dp)
                    )
                    Text(
                        text = "Casting to ${castContext?.sessionManager?.currentCastSession?.castDevice?.friendlyName ?: "Unknown Device"}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White, // On black background, white is fine
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        } else if (exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    StyledPlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false // We use our custom Compose controls
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // This case should ideally not happen if local player is expected or casting state is clear
            // Or it's the case when isCasting is true, and local player is not needed.
            if (!isCasting) { // Only show "Player initializing" if not casting
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Player initializing or error...", color = Color.White, fontSize = 18.sp)
                }
            }
        }


        AnimatedVisibility(
            }
        }


        AnimatedVisibility(
            visible = state.showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text(state.title, color = Color.White, maxLines = 1) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            if (!isCasting) showSubtitleDialog = true
                            else Log.d("PlayerScreen", "Subtitle selection disabled while casting.")
                        }) {
                            Icon(Icons.Filled.ClosedCaption, contentDescription = "Subtitles", tint = Color.White)
                        }
                        IconButton(onClick = {
                            if (!isCasting) showQualityDialog = true
                            else Log.d("PlayerScreen", "Quality selection disabled while casting.")
                        }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                        var showPlayerMenu by remember { mutableStateOf(false) }
                        val context = LocalContext.current
                        val currentPlayingUrl = "http://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"

                        IconButton(onClick = { showPlayerMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = Color.White)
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
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.5f))
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { playerViewModel.seekTo(state.currentPositionMs - 10000) }) {
                        Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(48.dp))
                    }
                    IconButton(onClick = { playerViewModel.togglePlayPause() }) {
                        Icon(
                            if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                    IconButton(onClick = { playerViewModel.seekTo(state.currentPositionMs + 30000) }) {
                        Icon(Icons.Filled.Forward30, contentDescription = "Forward 30s", tint = Color.White, modifier = Modifier.size(48.dp))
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
                        // Using M3 defaults, but on a black background, custom white/gray might be preferred.
                        // For this review, let's try M3 defaults. If it looks bad, it indicates a need for a specific dark theme variant for player controls.
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary, // Or onPrimaryContainer for better contrast on primary if slider is on primary
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(state.currentPositionMs), color = Color.White)
                        Text(formatDuration(state.durationMs), color = Color.White)
                    }
                }
            }
        }
        state.error?.let {
            ErrorStateView(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f)), // Darker background for contrast
                errorMessage = it,
                onRetry = playerViewModel::loadMedia
            )
            // The error view will overlay other controls if showControls is true, which is fine.
            // If error occurs, showControls might be forced true or error displayed differently.
            // For now, this will show error over the control layer if controls are visible.
        }

        if (showSubtitleDialog && !isCasting) {
            val subtitleItems = state.availableSubtitles.map { sub ->
                sub.id to (sub.language ?: "Unknown")
            }
            SelectionDialog(
                title = "Select Subtitle",
                items = subtitleItems,
                selectedItemId = state.selectedSubtitleTrackId,
                onItemSelected = { trackId ->
                    playerViewModel.selectSubtitleTrack(trackId)
                    showSubtitleDialog = false
                },
                onDismissRequest = { showSubtitleDialog = false }
            )
        }

        if (showQualityDialog && !isCasting) {
            val qualityItems = mutableListOf<Pair<String, String>>()
            // Assuming null trackId in selectVideoQuality means "Auto"
            qualityItems.add("auto" to "Auto")
            qualityItems.addAll(state.availableQualities.map { q ->
                q.id to q.label
            })

            SelectionDialog(
                title = "Select Quality",
                items = qualityItems,
                selectedItemId = state.selectedQualityTrackId ?: "auto",
                onItemSelected = { trackId ->
                    if (trackId == "auto") playerViewModel.selectVideoQuality(null)
                    else playerViewModel.selectVideoQuality(trackId)
                    showQualityDialog = false
                },
                onDismissRequest = { showQualityDialog = false }
            )
        }
    }
}

@Composable
fun SelectionDialog(
    title: String,
    items: List<Pair<String, String>>, // Pair of ID and display name
    selectedItemId: String?,
    onItemSelected: (String) -> Unit,
    onDismissRequest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(title) },
        text = {
            LazyColumn {
                items(items) { (id, name) ->
                    Text(
                        text = name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onItemSelected(id) }
                            .padding(vertical = 12.dp),
                        color = if (id == selectedItemId) MaterialTheme.colorScheme.primary else Color.Unspecified,
                        fontWeight = if (id == selectedItemId) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        }
    )
}


fun formatDuration(ms: Long): String {
    if (ms == C.TIME_UNSET || ms < 0) return "00:00" // Handle unset or invalid time
    val hours = TimeUnit.MILLISECONDS.toHours(ms)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms) % TimeUnit.HOURS.toMinutes(1)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % TimeUnit.MINUTES.toSeconds(1)
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
