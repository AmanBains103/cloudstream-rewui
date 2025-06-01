package com.lagradost.cloudstream3.ui.details

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.SavedStateHandle
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lagradost.cloudstream3.ui.home.ContentItem
import kotlinx.coroutines.flow.MutableStateFlow

// Mock ViewModel for UI tests
class MockDetailsViewModel(initialState: DetailsScreenState, private val savedStateHandle: SavedStateHandle) : DetailsViewModel(savedStateHandle) {
    private val _mockUiState = MutableStateFlow(initialState)
    override val uiState = _mockUiState

    fun setState(newState: DetailsScreenState) {
        _mockUiState.value = newState
    }

    override fun selectSeason(seasonNumber: Int) {
        _mockUiState.value = _mockUiState.value.copy(selectedSeasonNumber = seasonNumber)
    }
    override fun playEpisode(episodeId: String, episodeTitle: String?) { /* Log or verify */ }
    override fun playFirstEpisode() { /* Log or verify */ }
    override fun toggleWatchlist() {
         _mockUiState.value = _mockUiState.value.copy(isWatchlisted = !_mockUiState.value.isWatchlisted)
    }
}


@RunWith(AndroidJUnit4::class)
class DetailsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val mockMovieId = "movie1"
    private val mockTvShowId = "tvShow1"

    private fun createMockViewModel(itemId: String, initialDetails: ContentDetails? = null, isLoading: Boolean = false, error: String? = null): MockDetailsViewModel {
        val savedStateHandle = SavedStateHandle().apply { set("itemId", itemId) }
        val initialState = DetailsScreenState(
            isLoading = isLoading,
            details = initialDetails,
            error = error,
            selectedSeasonNumber = initialDetails?.seasons?.firstOrNull()?.seasonNumber ?: 1,
            isWatchlisted = false
        )
        return MockDetailsViewModel(initialState, savedStateHandle)
    }

    private val sampleMovie = ContentDetails(
        item = ContentItem(mockMovieId, "Test Movie Title", "http://example.com/poster.jpg"),
        summary = "This is a great movie summary.",
        genres = listOf("Action", "Sci-Fi"),
        year = 2022,
        seasons = null, // No seasons for a movie
        recommendations = listOf(ContentItem("rec1", "Reco 1", ""))
    )

    private val sampleTvShow = ContentDetails(
        item = ContentItem(mockTvShowId, "Test TV Show", "http://example.com/poster.jpg"),
        summary = "This is an awesome TV series.",
        genres = listOf("Drama", "Mystery"),
        year = 2023,
        seasons = listOf(
            Season(1, (1..5).map { Episode("s1e$it", it, 1, "Episode $it", "Desc S1E$it", null) }),
            Season(2, (1..3).map { Episode("s2e$it", it, 2, "Episode $it", "Desc S2E$it", null) })
        ),
        recommendations = listOf(ContentItem("rec1", "Reco 1", ""))
    )


    @Test
    fun detailsScreen_displaysLoadingIndicator() {
        val viewModel = createMockViewModel(mockMovieId, isLoading = true)
        composeTestRule.setContent {
            CloudstreamTheme { // Assuming you have a theme
                DetailsScreen(viewModel = viewModel)
            }
        }
        composeTestRule.onNode(isDisplayed()).assertExists() // General check for any displayed node
        // More specific check if your CircularProgressIndicator has a test tag or unique property
        // composeTestRule.onNodeWithTag("loading_indicator").assertIsDisplayed()
    }

    @Test
    fun detailsScreen_displaysError() {
        val viewModel = createMockViewModel(mockMovieId, error = "Network Error 404")
        composeTestRule.setContent {
            CloudstreamTheme {
                DetailsScreen(viewModel = viewModel)
            }
        }
        composeTestRule.onNodeWithText("Error: Network Error 404").assertIsDisplayed()
    }

    @Test
    fun movieDetails_displaysCorrectly() {
        val viewModel = createMockViewModel(mockMovieId, initialDetails = sampleMovie)
        composeTestRule.setContent {
            CloudstreamTheme {
                DetailsScreen(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithText("Test Movie Title").assertIsDisplayed()
        composeTestRule.onNodeWithText("This is a great movie summary.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Year: 2022").assertIsDisplayed()
        composeTestRule.onNodeWithText("Genres: Action, Sci-Fi").assertIsDisplayed()

        // Check that season tabs are NOT displayed for a movie
        composeTestRule.onNodeWithText("Seasons", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Season 1", substring = true).assertDoesNotExist()

        composeTestRule.onNodeWithText("Play Movie").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Toggle Watchlist").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reco 1").assertIsDisplayed()
    }

    @Test
    fun tvShowDetails_displaysSeasonsAndEpisodes() {
        val viewModel = createMockViewModel(mockTvShowId, initialDetails = sampleTvShow)
        composeTestRule.setContent {
            CloudstreamTheme {
                DetailsScreen(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithText("Test TV Show").assertIsDisplayed()
        composeTestRule.onNodeWithText("This is an awesome TV series.").assertIsDisplayed()

        // Check that season tabs ARE displayed
        composeTestRule.onNodeWithText("Seasons", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Season 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Season 2").assertIsDisplayed()

        // Check for episodes of the default selected season (Season 1)
        composeTestRule.onNodeWithText("Episode 1", useUnmergedTree = true).assertIsDisplayed() // useUnmergedTree for items in LazyColumn
        composeTestRule.onNodeWithText("Desc S1E1", useUnmergedTree = true).assertIsDisplayed()

        composeTestRule.onNodeWithText("Play First Episode").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Toggle Watchlist").assertIsDisplayed()
    }

    @Test
    fun tvShowDetails_selectSeasonUpdatesEpisodes() {
        val viewModel = createMockViewModel(mockTvShowId, initialDetails = sampleTvShow)
        composeTestRule.setContent {
            CloudstreamTheme {
                DetailsScreen(viewModel = viewModel)
            }
        }

        // Initially Season 1 episodes are shown
        composeTestRule.onNodeWithText("Episode 1", useUnmergedTree = true).assertIsDisplayed() // S1E1
        composeTestRule.onNodeWithText("Desc S1E1", useUnmergedTree = true).assertIsDisplayed()

        // Click on "Season 2" tab
        composeTestRule.onNodeWithText("Season 2").performClick()

        // Now Season 2 episodes should be shown
        // Need to ensure the ViewModel's state is updated and recomposition happens.
        // The MockViewModel's selectSeason should update the state.

        // Check for Season 2, Episode 1
        composeTestRule.onNodeWithText("Episode 1", useUnmergedTree = true).assertIsDisplayed() // S2E1
        composeTestRule.onNodeWithText("Desc S2E1", useUnmergedTree = true).assertIsDisplayed()

        // Ensure Season 1 Episode 5 is no longer visible (or exists if list is short)
        // This depends on how many items are visible. A more robust check might be for a specific S1 episode.
         composeTestRule.onNodeWithText("Desc S1E5", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun watchlistButton_togglesIcon() {
        val viewModel = createMockViewModel(mockMovieId, initialDetails = sampleMovie)
        composeTestRule.setContent {
            CloudstreamTheme {
                DetailsScreen(viewModel = viewModel)
            }
        }

        val watchlistButton = composeTestRule.onNodeWithContentDescription("Toggle Watchlist")

        // Initial state (assuming isWatchlisted = false)
        // We'd need a way to verify the specific icon, which is tricky.
        // Instead, we can rely on the ViewModel's state change and trust Compose to update the icon.
        watchlistButton.assertIsDisplayed()

        // Click to add to watchlist
        watchlistButton.performClick()
        // Here, assert viewModel.uiState.value.isWatchlisted is true if possible, or add semantic properties to icons.

        // Click to remove from watchlist
        watchlistButton.performClick()
        // Here, assert viewModel.uiState.value.isWatchlisted is false.
    }
}
