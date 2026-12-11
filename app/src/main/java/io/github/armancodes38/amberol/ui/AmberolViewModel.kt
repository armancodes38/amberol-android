package io.github.armancodes38.amberol.ui

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import io.github.armancodes38.amberol.AmberolApp
import io.github.armancodes38.amberol.data.LibraryScanner
import io.github.armancodes38.amberol.data.LibraryTab
import io.github.armancodes38.amberol.data.PlaylistStore
import io.github.armancodes38.amberol.data.RepeatState
import io.github.armancodes38.amberol.data.Song
import io.github.armancodes38.amberol.data.SortOption
import io.github.armancodes38.amberol.data.UserPlaylist
import io.github.armancodes38.amberol.downloader.DownloadUiState
import io.github.armancodes38.amberol.downloader.MusicDownloader
import io.github.armancodes38.amberol.playback.AmberolPlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PaletteColors(
    val top: Color = Color(0xFF4C392C),
    val mid: Color = Color(0xFF2F241D),
    val bottom: Color = Color(0xFF191513),
    val accent: Color = Color(0xFFF5A623),
)

class AmberolViewModel(application: Application) : AndroidViewModel(application) {

    private val playlistStore = PlaylistStore(application)
    private val downloader = MusicDownloader(application)
    private val prefs = application.getSharedPreferences(
        AmberolPlaybackService.PREFS_NAME,
        android.content.Context.MODE_PRIVATE,
    )

    private var controller: MediaController? = null

    private val _appVolume = MutableStateFlow(
        prefs.getFloat(AmberolPlaybackService.KEY_APP_VOLUME, 1.0f).coerceIn(0f, 1f),
    )
    val appVolume: StateFlow<Float> = _appVolume.asStateFlow()

    private val _allSongs = MutableStateFlow<List<Song>>(emptyList())
    val allSongs: StateFlow<List<Song>> = _allSongs.asStateFlow()

    private val _activeQueue = MutableStateFlow<List<Song>>(emptyList())
    val activeQueue: StateFlow<List<Song>> = _activeQueue.asStateFlow()

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _currentCoverBitmap = MutableStateFlow<Bitmap?>(null)
    val currentCoverBitmap: StateFlow<Bitmap?> = _currentCoverBitmap.asStateFlow()

    private val _paletteColors = MutableStateFlow(PaletteColors())
    val paletteColors: StateFlow<PaletteColors> = _paletteColors.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatState = MutableStateFlow(RepeatState.OFF)
    val repeatState: StateFlow<RepeatState> = _repeatState.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.TITLE_ASC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTab = MutableStateFlow(LibraryTab.ALL_SONGS)
    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()

    private val _selectedFolder = MutableStateFlow<String?>(null)
    val selectedFolder: StateFlow<String?> = _selectedFolder.asStateFlow()

    private val _playlists = MutableStateFlow<List<UserPlaylist>>(emptyList())
    val playlists: StateFlow<List<UserPlaylist>> = _playlists.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val downloadState: StateFlow<DownloadUiState> = downloader.state
    val downloaderReady: StateFlow<Boolean> = AmberolApp.downloaderReady
    val downloaderInitError: StateFlow<String?> = AmberolApp.downloaderInitError

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncCurrentTrackFromController()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncCurrentTrackFromController()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _shuffleEnabled.value = shuffleModeEnabled
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _repeatState.value = when (repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatState.ALL
                Player.REPEAT_MODE_ONE -> RepeatState.ONE
                else -> RepeatState.OFF
            }
        }
    }

    init {
        _playlists.value = playlistStore.load()
        connectMediaController()
        startPositionTicker()
    }

    private fun connectMediaController() {
        viewModelScope.launch {
            try {
                val token = SessionToken(
                    getApplication(),
                    ComponentName(getApplication(), AmberolPlaybackService::class.java),
                )
                val mc = MediaController.Builder(getApplication(), token).buildAsync().await()
                controller = mc
                mc.addListener(playerListener)
                mc.volume = AmberolPlaybackService.perceptualGain(_appVolume.value)
                _isPlaying.value = mc.isPlaying
                _shuffleEnabled.value = mc.shuffleModeEnabled
                _repeatState.value = when (mc.repeatMode) {
                    Player.REPEAT_MODE_ALL -> RepeatState.ALL
                    Player.REPEAT_MODE_ONE -> RepeatState.ONE
                    else -> RepeatState.OFF
                }
                syncCurrentTrackFromController()
            } catch (_: Exception) {
            }
        }
    }

    private fun startPositionTicker() {
        viewModelScope.launch {
            while (isActive) {
                controller?.let { mc ->
                    if (mc.isPlaying || mc.playbackState == Player.STATE_READY) {
                        _positionMs.value = mc.currentPosition.coerceAtLeast(0L)
                        val dur = mc.duration
                        if (dur > 0L) {
                            _durationMs.value = dur
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun refreshLibrary(showFeedback: Boolean = false) {
        viewModelScope.launch {
            _isRefreshing.value = true
            val beforeCount = _allSongs.value.size
            // Ensure Amberol download folder is indexed in MediaStore first
            LibraryScanner.scanFolderToMediaStore(getApplication(), LibraryScanner.defaultDownloadDir())
            val loaded = LibraryScanner.loadSongs(getApplication(), _selectedFolder.value)
            val sorted = applySort(loaded, _sortOption.value)
            _allSongs.value = sorted

            if (_activeQueue.value.isEmpty() && sorted.isNotEmpty()) {
                _activeQueue.value = sorted
            } else if (_activeQueue.value.isNotEmpty()) {
                // Append any newly discovered songs to the active queue without interrupting playback
                val existingUris = _activeQueue.value.map { it.uri }.toSet()
                val newSongs = sorted.filter { it.uri !in existingUris }
                if (newSongs.isNotEmpty()) {
                    _activeQueue.value = _activeQueue.value + newSongs
                    controller?.addMediaItems(newSongs.map { it.toMediaItem() })
                }
            }

            if (_currentSong.value == null && sorted.isNotEmpty()) {
                val first = sorted.first()
                _currentSong.value = first
                _durationMs.value = first.durationMs
                loadCoverAndPalette(first)
            }

            _isRefreshing.value = false
            if (showFeedback) {
                val diff = sorted.size - beforeCount
                _toastMessage.value = when {
                    diff > 0 -> "Added $diff new song(s)"
                    else -> "Library is up to date (${sorted.size} songs)"
                }
            }
        }
    }

    fun setSelectedTab(tab: LibraryTab) {
        _selectedTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFolderFilter(folder: String?) {
        _selectedFolder.value = folder
        refreshLibrary(showFeedback = false)
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
        _allSongs.value = applySort(_allSongs.value, option)
    }

    private fun applySort(list: List<Song>, option: SortOption): List<Song> = when (option) {
        SortOption.TITLE_ASC -> list.sortedBy { it.title.lowercase() }
        SortOption.TITLE_DESC -> list.sortedByDescending { it.title.lowercase() }
        SortOption.ARTIST_ASC -> list.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
        SortOption.ALBUM_ASC -> list.sortedWith(compareBy({ it.album.lowercase() }, { it.title.lowercase() }))
        SortOption.DURATION_ASC -> list.sortedBy { it.durationMs }
        SortOption.DURATION_DESC -> list.sortedByDescending { it.durationMs }
        SortOption.RECENT -> list.sortedByDescending { it.dateAddedSec }
    }

    fun setAppVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _appVolume.value = clamped
        prefs.edit().putFloat(AmberolPlaybackService.KEY_APP_VOLUME, clamped).apply()
        controller?.volume = AmberolPlaybackService.perceptualGain(clamped)
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        _activeQueue.value = songs
        val target = songs[safeIndex]
        _currentSong.value = target
        _durationMs.value = target.durationMs
        _positionMs.value = 0L
        loadCoverAndPalette(target)

        val mc = controller ?: return
        mc.volume = AmberolPlaybackService.perceptualGain(_appVolume.value)
        mc.setMediaItems(songs.map { it.toMediaItem() }, safeIndex, 0L)
        mc.prepare()
        mc.play()
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0 && _allSongs.value.isNotEmpty()) {
            playSongs(_allSongs.value, 0)
            return
        }
        if (mc.isPlaying) {
            mc.pause()
        } else {
            mc.play()
        }
    }

    fun skipNext() {
        controller?.let { mc ->
            if (mc.hasNextMediaItem()) {
                mc.seekToNextMediaItem()
            } else if (mc.mediaItemCount > 0) {
                mc.seekTo(0, 0L)
            }
        }
    }

    fun skipPrevious() {
        controller?.let { mc ->
            if (mc.currentPosition > 3_000L) {
                mc.seekTo(0L)
            } else if (mc.hasPreviousMediaItem()) {
                mc.seekToPreviousMediaItem()
            } else {
                mc.seekTo(0L)
            }
        }
    }

    fun seekToFraction(fraction: Float) {
        val dur = _durationMs.value
        if (dur <= 0L) return
        val target = (dur * fraction.coerceIn(0f, 1f)).toLong()
        _positionMs.value = target
        controller?.seekTo(target)
    }

    fun toggleShuffle() {
        controller?.let { mc ->
            mc.shuffleModeEnabled = !mc.shuffleModeEnabled
        }
    }

    fun cycleRepeatMode() {
        controller?.let { mc ->
            mc.repeatMode = when (mc.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    // --- Custom Playlists ---
    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        _playlists.value = playlistStore.create(name)
        _toastMessage.value = "Created playlist \"$name\""
    }

    fun deletePlaylist(playlistId: String) {
        _playlists.value = playlistStore.delete(playlistId)
    }

    fun addSongsToPlaylist(playlistId: String, songs: Collection<Song>) {
        if (songs.isEmpty()) return
        _playlists.value = playlistStore.addSongs(playlistId, songs.map { it.uri.toString() })
        _toastMessage.value = "Added ${songs.size} song(s) to playlist"
    }

    fun removeSongFromPlaylist(playlistId: String, song: Song) {
        _playlists.value = playlistStore.removeSong(playlistId, song.uri.toString())
    }

    // --- Built-in Downloader ---
    fun startDownload(url: String, allowPlaylist: Boolean) {
        viewModelScope.launch {
            val result = downloader.downloadAudio(url, allowPlaylist)
            if (result.isSuccess) {
                refreshLibrary(showFeedback = false)
            }
        }
    }

    fun cancelDownload() {
        downloader.cancelDownload()
    }

    fun updateYtDlp() {
        viewModelScope.launch {
            downloader.updateYtDlp()
        }
    }

    private fun syncCurrentTrackFromController() {
        val mc = controller ?: return
        val idx = mc.currentMediaItemIndex
        val queue = _activeQueue.value
        if (idx in queue.indices) {
            val song = queue[idx]
            if (_currentSong.value?.uri != song.uri) {
                _currentSong.value = song
                _durationMs.value = if (mc.duration > 0L) mc.duration else song.durationMs
                loadCoverAndPalette(song)
            }
        }
    }

    private fun loadCoverAndPalette(song: Song) {
        viewModelScope.launch {
            val bitmap = LibraryScanner.loadSquareCoverBitmap(getApplication(), song)
            _currentCoverBitmap.value = bitmap
            if (bitmap != null) {
                val colors = extractPaletteColors(bitmap)
                _paletteColors.value = colors
            } else {
                _paletteColors.value = PaletteColors()
            }
        }
    }

    private suspend fun extractPaletteColors(bitmap: Bitmap): PaletteColors =
        withContext(Dispatchers.Default) {
            val palette = Palette.from(bitmap).generate()
            val primarySwatch = palette.vibrantSwatch
                ?: palette.mutedSwatch
                ?: palette.dominantSwatch
                ?: palette.darkVibrantSwatch
                ?: palette.darkMutedSwatch

            val baseColor = primarySwatch?.rgb?.let { Color(it) } ?: Color(0xFF4C392C)
            val accentColor = (palette.lightVibrantSwatch ?: palette.vibrantSwatch)
                ?.rgb?.let { Color(it) }
                ?: Color(0xFFF5A623)

            // Keep luminance in a lush Amberol-like range (never crushed to pure black on B&W covers)
            val top = liftAndTone(baseColor, minLum = 0.22f, maxLum = 0.40f)
            val mid = liftAndTone(baseColor, minLum = 0.14f, maxLum = 0.25f)
            val bottom = liftAndTone(baseColor, minLum = 0.08f, maxLum = 0.14f)

            PaletteColors(top = top, mid = mid, bottom = bottom, accent = accentColor)
        }

    private fun liftAndTone(c: Color, minLum: Float, maxLum: Float): Color {
        val lum = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
        if (lum < 0.04f) {
            // Very dark / black artwork -> soft neutral charcoal-slate gradient (like macOS/Windows Amberol)
            return Color(minLum, minLum, (minLum * 1.04f).coerceAtMost(1f), 1f)
        }
        val targetLum = lum.coerceIn(minLum, maxLum)
        val scale = targetLum / lum
        return Color(
            red = (c.red * scale).coerceIn(0.06f, 0.72f),
            green = (c.green * scale).coerceIn(0.06f, 0.72f),
            blue = (c.blue * scale).coerceIn(0.06f, 0.72f),
            alpha = 1f,
        )
    }

    private fun Song.toMediaItem(): MediaItem {
        val meta = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(albumArtUri)
            .build()
        return MediaItem.Builder()
            .setUri(uri)
            .setMediaId(uri.toString())
            .setMediaMetadata(meta)
            .build()
    }

    override fun onCleared() {
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        super.onCleared()
    }
}
