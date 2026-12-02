package com.scell.moonlight.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Screen-facing side of playback and the library. One instance for the whole activity (see
 * [com.scell.moonlight.ui.activityViewModel]), so every tab sees the same list and the same player.
 * The player itself is the [PlayerController] singleton, because the service outlives the activity.
 */
class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    val player = PlayerController
    val playerState get() = PlayerController.state

    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _hasAccess = MutableStateFlow(LibraryScanner.hasPermission(app))
    val hasAccess: StateFlow<Boolean> = _hasAccess.asStateFlow()

    init {
        PlayerController.connect(app)
    }

    /** Re-reads the library. Safe to call often (resume, after granting access). */
    fun refresh() {
        val app = getApplication<Application>()
        _hasAccess.value = LibraryScanner.hasPermission(app)
        if (_scanning.value || !_hasAccess.value) return
        _scanning.value = true
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { LibraryScanner(app).scan() }
            _tracks.value = list
            PlayerController.setLibrary(list)
            _scanning.value = false
        }
    }

    fun play(track: Track) = PlayerController.play(_tracks.value.map { it.id }, track.id)
}
