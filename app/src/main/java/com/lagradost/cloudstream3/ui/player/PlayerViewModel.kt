package com.lagradost.cloudstream3.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.ExoPlayer
import com.google.android.gms.cast.MediaError
import com.google.android.gms.cast.MediaSeekOptions
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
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
    val showControls: Boolean = true, // Player controls visibility
    val error: String? = null,
    val isFullscreen: Boolean = false // State for fullscreen mode
)

class PlayerViewModel(
    application: Application, // Still needed for ExoPlayer context
    savedStateHandle: SavedStateHandle,
    private val castContext: CastContext? // Nullable if Cast is unavailable/failed
) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(PlayerControlsState())
    val uiState: StateFlow<PlayerControlsState> = _uiState.asStateFlow()

    private val _isCasting = MutableStateFlow(false)
    val isCasting: StateFlow<Boolean> = _isCasting.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    private var castSession: CastSession? = null
    private var remoteMediaClient: RemoteMediaClient? = null
    private var sessionManagerListener: SessionManagerListener<CastSession>? = null
    private var remoteMediaClientCallback: RemoteMediaClient.Callback? = null


    private val contentId: String? = savedStateHandle.get<String>("contentId")
    private val episodeId: String? = savedStateHandle.get<String>("episodeId") // Optional

    private var playbackProgressJob: Job? = null
    private var hideControlsJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            if (isPlaying) {
                startPlaybackProgress()
                startControlsVisibilityTimer()
            } else {
                playbackProgressJob?.cancel()
                cancelControlsVisibilityTimer() // Keep controls visible when paused
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _uiState.value = _uiState.value.copy(
                isBuffering = playbackState == Player.STATE_BUFFERING,
                // Consider other states like STATE_ENDED if needed
            )
            if (playbackState == Player.STATE_READY) {
                _uiState.value = _uiState.value.copy(durationMs = exoPlayer?.duration ?: 0L)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _uiState.value = _uiState.value.copy(error = error.message ?: "Unknown player error")
        }

        override fun onTracksChanged(tracks: Tracks) {
            if (_isCasting.value) return // Do not process local tracks if casting

            val newSubtitleTracks = mutableListOf<SubtitleTrack>()
            var currentSelectedSubtitleId: String? = null
            val newQualityTracks = mutableListOf<QualityTrack>()
            var currentSelectedQualityId: String? = null

            tracks.groups.forEach { trackGroupInfo ->
                val trackType = trackGroupInfo.type
                for (i in 0 until trackGroupInfo.length) {
                    val format = trackGroupInfo.getTrackFormat(i)
                    val trackId = format.id ?: "${trackGroupInfo.type}_${i}" // Fallback ID

                    if (trackType == C.TRACK_TYPE_TEXT) {
                        newSubtitleTracks.add(
                            SubtitleTrack(
                                id = trackId,
                                language = format.language ?: format.label ?: "Unknown", // Prioritize language code
                                url = "", // Not directly relevant for selection here
                                mimeType = format.sampleMimeType ?: ""
                            )
                        )
                        if (trackGroupInfo.isTrackSelected(i)) {
                            currentSelectedSubtitleId = trackId
                        }
                    } else if (trackType == C.TRACK_TYPE_VIDEO) {
                        newQualityTracks.add(
                            QualityTrack(
                                id = trackId,
                                label = format.label ?: "${format.height}p", // Use label or height
                                bitrate = format.bitrate
                            )
                        )
                        if (trackGroupInfo.isTrackSelected(i)) {
                            currentSelectedQualityId = trackId
                        }
                    }
                }
            }

            // Ensure "Off" option for subtitles
            if (newSubtitleTracks.isNotEmpty()) {
                 newSubtitleTracks.add(0, SubtitleTrack(id = "off", language = "Off", url = "", mimeType = ""))
                 if (currentSelectedSubtitleId == null && newSubtitleTracks.all { !it.id.startsWith("auto") }) { // If nothing is selected and no auto exists
                    currentSelectedSubtitleId = "off" // Default to "Off" if no subtitle is auto-selected
                 }
            }


            _uiState.value = _uiState.value.copy(
                availableSubtitles = newSubtitleTracks.distinctBy { it.id }, // Ensure distinct IDs
                selectedSubtitleTrackId = currentSelectedSubtitleId ?: _uiState.value.selectedSubtitleTrackId,
                availableQualities = newQualityTracks.distinctBy { it.id },
                selectedQualityTrackId = currentSelectedQualityId ?: _uiState.value.selectedQualityTrackId
            )
        }
    }

    init {
        initializePlayer()
        setupCastListener()
        loadMedia() // loadMedia will now check isCasting
        startControlsVisibilityTimer()
    }

    private fun setupCastListener() {
        if (castContext == null) {
            _isCasting.value = false
            return
        }
        sessionManagerListener = object : SessionManagerListener<CastSession> {
            override fun onSessionStarted(session: CastSession, sessionId: String) {
                _isCasting.value = true
                castSession = session
                remoteMediaClient = session.remoteMediaClient
                registerRemoteMediaClientCallback()
                exoPlayer?.pause()
                playbackProgressJob?.cancel() // Stop local progress updates
                loadMedia()
            }

            override fun onSessionEnded(session: CastSession, error: Int) {
                _isCasting.value = false
                unregisterRemoteMediaClientCallback()
                remoteMediaClient = null
                castSession = null
                // Reset player state to reflect local context or stop state
                 _uiState.value = _uiState.value.copy(isPlaying = false, isBuffering = false, currentPositionMs = 0L)
                // Potentially resume local playback if desired, or wait for user action
            }

            override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
                _isCasting.value = true
                castSession = session
                remoteMediaClient = session.remoteMediaClient
                registerRemoteMediaClientCallback()
                exoPlayer?.pause()
                playbackProgressJob?.cancel()
                loadMedia()
            }

            override fun onSessionStarting(session: CastSession) {
                _isCasting.value = true
                // No remoteMediaClient yet
            }
            override fun onSessionStartFailed(session: CastSession, error: Int) {
                _isCasting.value = false
                unregisterRemoteMediaClientCallback()
                remoteMediaClient = null
                castSession = null
            }
            override fun onSessionSuspended(session: CastSession, reason: Int) {
                // Still casting, but suspended. UI should reflect this.
                // Depending on desired UX, _isCasting could be true or a new state like isSuspended might be needed.
                // For now, keep it simple:
                 _isCasting.value = true // Or false if a more granular state is not used
                 _uiState.value = _uiState.value.copy(isPlaying = false, isBuffering = false)

            }
            override fun onSessionResuming(session: CastSession, sessionId: String) {
                _isCasting.value = true
            }
            override fun onSessionResumeFailed(session: CastSession, error: Int) {
                _isCasting.value = false
                unregisterRemoteMediaClientCallback()
                remoteMediaClient = null
                castSession = null
            }
            override fun onSessionEnding(session: CastSession) {
                // About to end, UI might want to show this.
                _isCasting.value = true // Or a specific "ending" state
                _uiState.value = _uiState.value.copy(isPlaying = false, isBuffering = false)
            }
        }
        castContext.sessionManager.addSessionManagerListener(sessionManagerListener!!, CastSession::class.java)

        // Initial state
        castSession = castContext.sessionManager.currentCastSession
        remoteMediaClient = castSession?.remoteMediaClient
        _isCasting.value = castSession != null && remoteMediaClient != null
        if (_isCasting.value) {
            registerRemoteMediaClientCallback()
            exoPlayer?.pause()
            playbackProgressJob?.cancel()
        }
    }

    private fun registerRemoteMediaClientCallback() {
        if (remoteMediaClient == null) return
        remoteMediaClientCallback = object : RemoteMediaClient.Callback() {
            override fun onStatusUpdated() {
                val mediaStatus = remoteMediaClient?.mediaStatus ?: return
                _uiState.value = _uiState.value.copy(
                    isPlaying = mediaStatus.playerState == MediaStatus.PLAYER_STATE_PLAYING,
                    currentPositionMs = mediaStatus.streamPosition,
                    durationMs = mediaStatus.mediaInfo?.streamDuration ?: _uiState.value.durationMs, // Keep old duration if new one is 0
                    isBuffering = mediaStatus.playerState == MediaStatus.PLAYER_STATE_BUFFERING,
                    error = null // Clear previous errors on status update
                )
                if (mediaStatus.playerState == MediaStatus.PLAYER_STATE_PLAYING) {
                    startControlsVisibilityTimer()
                } else {
                    cancelControlsVisibilityTimer()
                    forceShowControls() // Keep controls visible if paused or stopped
                }
            }

            override fun onMediaError(mediaError: MediaError) {
                _uiState.value = _uiState.value.copy(
                    error = "Cast Error: ${mediaError.reason} - ${mediaError.detailedErrorCode}",
                    isPlaying = false,
                    isBuffering = false
                )
            }
        }
        remoteMediaClient?.registerCallback(remoteMediaClientCallback!!)
        // Request initial status update
        remoteMediaClient?.requestStatus()
    }

    private fun unregisterRemoteMediaClientCallback() {
        remoteMediaClientCallback?.let { remoteMediaClient?.unregisterCallback(it) }
        remoteMediaClientCallback = null
    }

    private fun initializePlayer() {
        if (exoPlayer == null) {
            exoPlayer = ExoPlayer.Builder(getApplication<Application>().applicationContext).build()
            exoPlayer?.addListener(playerListener)
        }
    }

    fun getExoPlayerInstance(): ExoPlayer? = exoPlayer

    private fun loadMedia() {
        _uiState.value = _uiState.value.copy(
            isBuffering = true,
            title = "Loading content: ${contentId ?: "Unknown"}" + (episodeId?.let { " Ep: $it" } ?: ""),
            error = null
        )
        viewModelScope.launch {
            // This URL should ideally come from the loaded content, not hardcoded
            val currentVideoUrl = "http://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"

            if (_isCasting.value && castSession != null) {
                val movieMetadata = com.google.android.gms.cast.MediaMetadata(com.google.android.gms.cast.MediaMetadata.MEDIA_TYPE_MOVIE)
                movieMetadata.putString(com.google.android.gms.cast.MediaMetadata.KEY_TITLE, _uiState.value.title)
                movieMetadata.putString(com.google.android.gms.cast.MediaMetadata.KEY_SUBTITLE, _uiState.value.episodeTitle ?: contentId ?: "Video")


                val mediaInfo = com.google.android.gms.cast.MediaInfo.Builder(currentVideoUrl)
                    .setStreamType(com.google.android.gms.cast.MediaInfo.STREAM_TYPE_BUFFERED)
                    .setContentType("videos/mp4") // Adjust as necessary
                    .setMetadata(movieMetadata)
                    .build()

                val remoteMediaClient = castSession?.remoteMediaClient
                if (remoteMediaClient == null) {
                    _uiState.value = _uiState.value.copy(error = "Cast remote media client is not available.")
                    return@launch
                }
                remoteMediaClient.load(
                    com.google.android.gms.cast.MediaLoadRequestData.Builder().setMediaInfo(mediaInfo).setAutoplay(true).build()
                )
                _uiState.value = _uiState.value.copy(isBuffering = false) // Handled by cast device
                exoPlayer?.pause() // Pause local player
            } else {
                // Local playback
                _uiState.value = _uiState.value.copy(
                    title = contentId ?: "Video Title",
                    episodeTitle = episodeId?.let { epId -> "Episode $epId" },
                )
                val mediaItem = MediaItem.fromUri(currentVideoUrl)
                exoPlayer?.setMediaItem(mediaItem)
                exoPlayer?.prepare()
                exoPlayer?.playWhenReady = true // Auto-play
            }
        }
    }


    fun togglePlayPause() {
        if (_isCasting.value && remoteMediaClient != null) {
            remoteMediaClient!!.togglePlayback() // This will trigger onStatusUpdated eventually
        } else if (exoPlayer != null) {
            if (exoPlayer!!.isPlaying) {
                exoPlayer!!.pause()
            } else {
                exoPlayer!!.play()
            }
            // Local player listener will update UI state.
             if (exoPlayer?.isPlaying == true) startControlsVisibilityTimer() else cancelControlsVisibilityTimer()
        }
    }

    fun seekTo(positionMs: Long) {
        if (_isCasting.value && remoteMediaClient != null) {
            val options = MediaSeekOptions.Builder().setPosition(positionMs).build()
            remoteMediaClient!!.seek(options)
        } else if (exoPlayer != null) {
            exoPlayer!!.seekTo(positionMs.coerceIn(0, exoPlayer?.duration ?: 0L))
        }
        // For local, progress job or listener updates UI. For cast, onStatusUpdated will.
        startControlsVisibilityTimer() // User interaction, so show controls
    }

    fun selectSubtitleTrack(trackId: String?) {
        if (_isCasting.value || exoPlayer == null) return

        val textGroup = exoPlayer?.currentTracks?.groups?.find { it.type == C.TRACK_TYPE_TEXT }
        if (textGroup == null) {
            _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = null) // No text tracks
            return
        }

        val newParametersBuilder = exoPlayer!!.trackSelectionParameters.buildUpon()
        if (trackId == null || trackId == "off") {
            newParametersBuilder.setTrackSelectionOverrides(newParametersBuilder.trackSelectionOverrides.buildUpon().remove(textGroup.mediaTrackGroup).build())
            newParametersBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
             _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = "off")
        } else {
            var foundOverride: TrackSelectionOverride? = null
            for (i in 0 until textGroup.length) {
                val formatId = textGroup.getTrackFormat(i).id ?: "${textGroup.type}_${i}"
                if (formatId == trackId) {
                    foundOverride = TrackSelectionOverride(textGroup.mediaTrackGroup, i)
                    break
                }
            }
            if(foundOverride != null) {
                newParametersBuilder.setTrackSelectionOverrides(
                    newParametersBuilder.trackSelectionOverrides.buildUpon().add(foundOverride).build()
                )
                newParametersBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = trackId)
            } else {
                 // Track ID not found, perhaps log an error or do nothing
                _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = _uiState.value.selectedSubtitleTrackId) //Revert to current
            }
        }
        exoPlayer?.trackSelectionParameters = newParametersBuilder.build()
        startControlsVisibilityTimer()
    }

    fun selectVideoQuality(trackId: String?) {
        if (_isCasting.value || exoPlayer == null) return

        val videoGroup = exoPlayer?.currentTracks?.groups?.find { it.type == C.TRACK_TYPE_VIDEO }
        if (videoGroup == null) {
             _uiState.value = _uiState.value.copy(selectedQualityTrackId = null)
            return
        }

        val newParametersBuilder = exoPlayer!!.trackSelectionParameters.buildUpon()
        if (trackId == null) { // Auto or default
            newParametersBuilder.setTrackSelectionOverrides(newParametersBuilder.trackSelectionOverrides.buildUpon().remove(videoGroup.mediaTrackGroup).build())
            _uiState.value = _uiState.value.copy(selectedQualityTrackId = null) // Represent 'auto' or 'default'
        } else {
            var foundOverride: TrackSelectionOverride? = null
            var trackIndexToSelect = -1
            for (i in 0 until videoGroup.length) {
                val formatId = videoGroup.getTrackFormat(i).id ?: "${videoGroup.type}_${i}"
                if (formatId == trackId) {
                    trackIndexToSelect = i
                    break
                }
            }

            if(trackIndexToSelect != -1) {
                 foundOverride = TrackSelectionOverride(videoGroup.mediaTrackGroup, trackIndexToSelect)
                 newParametersBuilder.setTrackSelectionOverrides(
                    newParametersBuilder.trackSelectionOverrides.buildUpon().clear().add(foundOverride).build() // Clear others for video, usually only one active
                )
                _uiState.value = _uiState.value.copy(selectedQualityTrackId = trackId)
            } else {
                 // Track ID not found
                _uiState.value = _uiState.value.copy(selectedQualityTrackId = _uiState.value.selectedQualityTrackId)
            }
        }
        exoPlayer?.trackSelectionParameters = newParametersBuilder.build()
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
        if (_isCasting.value) { // Do not run if casting
            playbackProgressJob?.cancel()
            return
        }
        playbackProgressJob?.cancel()
        playbackProgressJob = viewModelScope.launch {
            while (isActive && _uiState.value.isPlaying && !_isCasting.value) { // Check isCasting here too
                delay(1000) // Update every second
                val currentPosition = exoPlayer?.currentPosition ?: _uiState.value.currentPositionMs
                _uiState.value = _uiState.value.copy(currentPositionMs = currentPosition)
                // ExoPlayer handles its own ended state, which playerListener will pick up.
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

    // Placeholder for fullscreen logic
    fun toggleFullscreen() {
        val newFullscreenState = !_uiState.value.isFullscreen
        _uiState.value = _uiState.value.copy(isFullscreen = newFullscreenState)
        // Actual system UI changes for fullscreen would be handled by the Activity/Composable observing this
    }

    private fun releasePlayer() {
        exoPlayer?.removeListener(playerListener)
        exoPlayer?.release()
        exoPlayer = null
    }

    override fun onCleared() {
        super.onCleared()
        playbackProgressJob?.cancel()
        hideControlsJob?.cancel()
        releasePlayer() // Releases local ExoPlayer
        unregisterRemoteMediaClientCallback()
        sessionManagerListener?.let {
            castContext?.sessionManager?.removeSessionManagerListener(it, CastSession::class.java)
        }
        remoteMediaClient = null
        castSession = null
    }
}
