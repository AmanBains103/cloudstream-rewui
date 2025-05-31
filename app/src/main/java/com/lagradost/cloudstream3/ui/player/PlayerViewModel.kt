package com.lagradost.cloudstream3.ui.player

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SubtitleTrack(val id: String, val language: String, val url: String, val mimeType: String)
data class QualityTrack(val id: String, val label: String, val bitrate: Int?) // Bitrate optional

data class PlayerControlsState(
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 60000L, // Default to 1 minute
    val availableSubtitles: List<SubtitleTrack> = emptyList(),
    val selectedSubtitleTrackId: String? = null,
    val availableQualities: List<QualityTrack> = emptyList(),
    val selectedQualityTrackId: String? = null,
    val title: String = "Loading...",
    val episodeTitle: String? = null, // For TV shows
    val isBuffering: Boolean = true,
    val showControls: Boolean = true,
    val error: String? = null
)

class PlayerViewModel(
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlayerControlsState())
    val uiState: StateFlow<PlayerControlsState> = _uiState.asStateFlow()

    private val contentId: String? = savedStateHandle.get<String>("contentId")
    private val episodeId: String? = savedStateHandle.get<String>("episodeId") // Optional

    private var playbackProgressJob: Job? = null
    private var hideControlsJob: Job? = null

    init {
        loadMedia()
        startControlsVisibilityTimer()
    }

    private fun loadMedia() {
        _uiState.value = _uiState.value.copy(
            isBuffering = true,
            title = "Loading content: ${contentId ?: "Unknown"}" + (episodeId?.let { " Ep: $it" } ?: ""),
            error = null
        )
        viewModelScope.launch {
            delay(1500) // Simulate loading video info

            // Placeholder data
            val subs = listOf(
                SubtitleTrack("sub1", "English", "url_en.srt", "application/x-subrip"),
                SubtitleTrack("sub2", "Spanish", "url_es.vtt", "text/vtt")
            )
            val qualities = listOf(
                QualityTrack("q1", "720p", 2000000),
                QualityTrack("q2", "480p", 1000000),
                QualityTrack("q3", "Auto", null)
            )

            _uiState.value = _uiState.value.copy(
                isBuffering = false,
                title = contentId ?: "Video Title",
                episodeTitle = episodeId?.let { "Episode $it" },
                durationMs = 180000L, // 3 minutes
                availableSubtitles = subs,
                availableQualities = qualities,
                selectedQualityTrackId = qualities.firstOrNull()?.id,
                isPlaying = true // Auto-play
            )
            startPlaybackProgress()
        }
    }

    fun togglePlayPause() {
        val newState = !_uiState.value.isPlaying
        _uiState.value = _uiState.value.copy(isPlaying = newState)
        if (newState) {
            startPlaybackProgress()
            startControlsVisibilityTimer() // Restart timer on interaction
        } else {
            playbackProgressJob?.cancel()
            cancelControlsVisibilityTimer() // Keep controls visible when paused
        }
    }

    fun seekTo(positionMs: Long) {
        _uiState.value = _uiState.value.copy(currentPositionMs = positionMs.coerceIn(0, _uiState.value.durationMs))
        startControlsVisibilityTimer()
    }

    fun selectSubtitle(trackId: String?) {
        _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = trackId)
        // Actual subtitle change logic would go here
        startControlsVisibilityTimer()
    }

    fun selectQuality(trackId: String?) {
        _uiState.value = _uiState.value.copy(selectedQualityTrackId = trackId)
        // Actual quality change logic would go here
        startControlsVisibilityTimer()
    }

    fun toggleControlsVisibility() {
        val newVisibility = !_uiState.value.showControls
        _uiState.value = _uiState.value.copy(showControls = newVisibility)
        if (newVisibility && _uiState.value.isPlaying) {
            startControlsVisibilityTimer()
        } else {
            cancelControlsVisibilityTimer()
        }
    }

    fun forceShowControls() {
        _uiState.value = _uiState.value.copy(showControls = true)
        if (_uiState.value.isPlaying) {
             startControlsVisibilityTimer()
        }
    }

    private fun startPlaybackProgress() {
        playbackProgressJob?.cancel()
        playbackProgressJob = viewModelScope.launch {
            while (isActive && _uiState.value.isPlaying) {
                delay(1000) // Update every second
                val newPosition = _uiState.value.currentPositionMs + 1000
                if (newPosition >= _uiState.value.durationMs) {
                    _uiState.value = _uiState.value.copy(currentPositionMs = _uiState.value.durationMs, isPlaying = false)
                    playbackProgressJob?.cancel()
                } else {
                    _uiState.value = _uiState.value.copy(currentPositionMs = newPosition)
                }
            }
        }
    }

    private fun startControlsVisibilityTimer() {
        hideControlsJob?.cancel()
        hideControlsJob = viewModelScope.launch {
            delay(5000) // Hide controls after 5 seconds of inactivity
            if (_uiState.value.isPlaying) { // Only hide if playing
                _uiState.value = _uiState.value.copy(showControls = false)
            }
        }
    }

    private fun cancelControlsVisibilityTimer() {
        hideControlsJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        playbackProgressJob?.cancel()
        hideControlsJob?.cancel()
    }
}
