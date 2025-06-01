package com.lagradost.cloudstream3.ui.details

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    viewModel: DetailsViewModel
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold { paddingValues ->
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                uiState.error != null -> {
                    Text(
                        text = "Error: ${uiState.error}",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center).padding(16.dp)
                    )
                }
                uiState.details != null -> {
                    val details = uiState.details!!
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                    ) {
                        Image(
                            painter = rememberAsyncImagePainter(model = details.item.posterUrl),
                            contentDescription = details.item.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            contentScale = ContentScale.Crop
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(text = details.item.name, style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            details.year?.let {
                                Text(text = "Year: $it", style = MaterialTheme.typography.bodyLarge)
                            }
                            Text(text = "Genres: ${details.genres.joinToString()}", style = MaterialTheme.typography.bodyLarge)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = details.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        details.seasons?.let { seasons ->
                            if (seasons.isNotEmpty()) {
                                Text(text = "Seasons", style = MaterialTheme.typography.headlineSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                SeasonTabs(
                                    seasons = seasons,
                                    selectedSeasonNumber = uiState.selectedSeasonNumber,
                                    onSeasonSelected = { viewModel.selectSeason(it) }
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                val selectedSeason = seasons.find { it.seasonNumber == uiState.selectedSeasonNumber }
                                selectedSeason?.let {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1.f)
                                    ) {
                                        items(it.episodes) { episode ->
                                            EpisodeItem(episode = episode, onClick = {
                                                viewModel.playEpisode(episode.id, episode.title)
                                            })
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { viewModel.playFirstEpisode() },
                                // Display "Play Trailer" for movies, "Play First Episode" for TV shows
                                enabled = details.seasons.isNullOrEmpty() || details.seasons?.firstOrNull()?.episodes?.isNotEmpty() == true
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play")
                                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                Text(text = if (details.seasons.isNullOrEmpty()) "Play Movie" else "Play First Episode")
                            }

                            IconButton(onClick = { viewModel.toggleWatchlist() }) {
                                Icon(
                                    imageVector = if (uiState.isWatchlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Toggle Watchlist",
                                    tint = if (uiState.isWatchlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                         Spacer(modifier = Modifier.height(8.dp))
                        details.recommendations?.let { recommendations ->
                            if (recommendations.isNotEmpty()) {
                                Text(text = "Recommendations", style = MaterialTheme.typography.headlineSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyColumn(
                                     modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                ) {
                                    items(recommendations) { recommendation ->
                                        Text(
                                            text = recommendation.name,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .clickable {
                                                    // TODO: Handle click on recommendation
                                                    // (e.g. navigate to its details page)
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                     Text(
                        text = "No details available.",
                        modifier = Modifier.align(Alignment.Center).padding(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SeasonTabs(
    seasons: List<Season>,
    selectedSeasonNumber: Int,
    onSeasonSelected: (Int) -> Unit
) {
    ScrollableTabRow(
        selectedTabIndex = seasons.indexOfFirst { it.seasonNumber == selectedSeasonNumber }.coerceAtLeast(0),
        edgePadding = 0.dp
    ) {
        seasons.forEach { season ->
            Tab(
                selected = season.seasonNumber == selectedSeasonNumber,
                onClick = { onSeasonSelected(season.seasonNumber) },
                text = { Text(text = "Season ${season.seasonNumber}") }
            )
        }
    }
}

@Composable
fun EpisodeItem(episode: Episode, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = episode.title ?: "Episode ${episode.episodeNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                episode.description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2
                    )
                }
            }
        }
    }
}
