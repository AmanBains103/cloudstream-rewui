package com.lagradost.cloudstream3.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Placeholder data structures
data class ContentItem(
    val id: String,
    val title: String,
    val posterUrl: String // Placeholder, ideally use a proper image loading library later
)

data class HomePageList(
    val title: String,
    val items: List<ContentItem>
)

data class HomeState(
    val isLoading: Boolean = true,
    val homeLists: List<HomePageList> = emptyList(),
    val error: String? = null
)

class HomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(HomeState())
    val uiState: StateFlow<HomeState> = _uiState.asStateFlow()

    init {
        loadHomeScreenData()
    }

    private fun loadHomeScreenData() {
        viewModelScope.launch {
            // Simulate network delay
            kotlinx.coroutines.delay(1000)

            // Placeholder data
            val placeholderLists = listOf(
                HomePageList(
                    "Trending Movies",
                    (1..10).map { ContentItem("movie$it", "Movie Title $it", "https://example.com/poster.jpg") }
                ),
                HomePageList(
                    "Popular TV Shows",
                    (1..10).map { ContentItem("tv$it", "TV Show Title $it", "https://example.com/poster.jpg") }
                ),
                HomePageList(
                    "Continue Watching",
                    (1..3).map { ContentItem("continue$it", "Continued Show $it", "https://example.com/poster.jpg") }
                )
            )
            _uiState.value = HomeState(isLoading = false, homeLists = placeholderLists)
        }
    }

    fun refresh() {
        _uiState.value = HomeState(isLoading = true)
        loadHomeScreenData()
    }
}
