package com.lagradost.cloudstream3.ui.details

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.lagradost.cloudstream3.ui.home.ContentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@ExperimentalCoroutinesApi
@RunWith(RobolectricTestRunner::class) // Robolectric is optional for ViewModel tests but can be useful
@Config(manifest = Config.NONE, sdk = [28]) // Configure Robolectric if used
class DetailsViewModelTest {

    // Rule for main dispatcher
    // This rule is not strictly necessary for JUnit4 but good practice for coroutines testing.
    // For JUnit 5, use `RegisterExtension`.
    // For this environment, we might not have TestCoroutineDispatcher easily, so we'll use a standard one.
    private val testDispatcher = UnconfinedTestDispatcher() // StandardTestDispatcher() can also be used

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(itemId: String): DetailsViewModel {
        val savedStateHandle = SavedStateHandle().apply {
            set("itemId", itemId)
        }
        return DetailsViewModel(savedStateHandle)
    }

    @Test
    fun `initial state is loading`() = runTest {
        val viewModel = createViewModel("anyId")
        assertEquals(true, viewModel.uiState.value.isLoading)
    }

    @Test
    fun `loadContentDetails success for movie`() = runTest {
        val viewModel = createViewModel("movie1") // Assuming "movie1" results in a movie
        viewModel.uiState.test {
            // Initial loading state
            var emission = awaitItem()
            assertTrue(emission.isLoading)

            // Wait for data to load (adjust delay if tests are flaky)
            // Advance time by more than the delay in viewmodel
            advanceUntilIdle()
            emission = viewModel.uiState.value // get current value after delay

            assertFalse(emission.isLoading)
            assertNull(emission.error)
            assertNotNull(emission.details)
            assertEquals("Detailed Title for movie1", emission.details?.item?.name)
            assertNull(emission.details?.seasons) // Movie should not have seasons
            assertTrue(emission.details?.genres?.contains("Sci-Fi Movie") ?: false)
        }
    }

    @Test
    fun `loadContentDetails success for TV show`() = runTest {
        val viewModel = createViewModel("tvShow123") // Assuming this ID maps to a TV show
        viewModel.uiState.test {
            var emission = awaitItem()
            assertTrue(emission.isLoading)

            advanceUntilIdle()
            emission = viewModel.uiState.value

            assertFalse(emission.isLoading)
            assertNull(emission.error)
            assertNotNull(emission.details)
            assertEquals("Detailed Title for tvShow123", emission.details?.item?.name)
            assertNotNull(emission.details?.seasons)
            assertTrue(emission.details?.seasons?.isNotEmpty() ?: false)
            assertEquals(1, emission.selectedSeasonNumber) // Default selected season
             assertTrue(emission.details?.genres?.contains("Sci-Fi Series") ?: false)
        }
    }

    @Test
    fun `loadContentDetails error state`() = runTest {
        val viewModel = createViewModel("errorCase")
        viewModel.uiState.test {
            var emission = awaitItem()
            assertTrue(emission.isLoading)

            advanceUntilIdle()
            emission = viewModel.uiState.value

            assertFalse(emission.isLoading)
            assertNotNull(emission.error)
            assertEquals("Failed to load details for ID: errorCase", emission.error)
            assertNull(emission.details)
        }
    }

    @Test
    fun `selectSeason updates selectedSeasonNumber`() = runTest {
        val viewModel = createViewModel("tvShowWithSeasons")
        viewModel.uiState.test {
            awaitItem() // Initial state
            advanceUntilIdle() // Load finishes

            viewModel.selectSeason(2)
            val emission = awaitItem() // State update due to season selection
            assertEquals(2, emission.selectedSeasonNumber)

            viewModel.selectSeason(3)
            val emission2 = awaitItem()
            assertEquals(3, emission2.selectedSeasonNumber)
        }
    }

    @Test
    fun `toggleWatchlist updates isWatchlisted`() = runTest {
        val viewModel = createViewModel("item1")
        viewModel.uiState.test {
            awaitItem() // Initial state
            advanceUntilIdle() // Load finishes

            val initialWatchlistStatus = viewModel.uiState.value.isWatchlisted

            viewModel.toggleWatchlist()
            var emission = awaitItem()
            assertEquals(!initialWatchlistStatus, emission.isWatchlisted)

            viewModel.toggleWatchlist()
            emission = awaitItem()
            assertEquals(initialWatchlistStatus, emission.isWatchlisted)
        }
    }
}
