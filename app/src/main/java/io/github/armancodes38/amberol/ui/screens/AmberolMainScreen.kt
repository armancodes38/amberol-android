package io.github.armancodes38.amberol.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.armancodes38.amberol.data.RepeatState
import io.github.armancodes38.amberol.ui.AmberolViewModel
import io.github.armancodes38.amberol.ui.components.WaveformScrubber
import io.github.armancodes38.amberol.ui.components.formatTimeMs

@Composable
fun AmberolMainScreen(
    viewModel: AmberolViewModel,
    hasAudioPermission: Boolean,
    sharedUrl: String?,
    onClearSharedUrl: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    val allSongs by viewModel.allSongs.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val coverBitmap by viewModel.currentCoverBitmap.collectAsState()
    val palette by viewModel.paletteColors.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val positionMs by viewModel.positionMs.collectAsState()
    val durationMs by viewModel.durationMs.collectAsState()
    val shuffleEnabled by viewModel.shuffleEnabled.collectAsState()
    val repeatState by viewModel.repeatState.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()
    val downloadState by viewModel.downloadState.collectAsState()
    val downloaderReady by viewModel.downloaderReady.collectAsState()
    val downloaderError by viewModel.downloaderInitError.collectAsState()

    var showLibrary by remember { mutableStateOf(false) }
    var showDownloader by remember { mutableStateOf(false) }
    var downloaderInitialUrl by remember { mutableStateOf("") }
    var showAbout by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) {
            viewModel.refreshLibrary(showFeedback = false)
        }
    }

    LaunchedEffect(sharedUrl) {
        if (!sharedUrl.isNullOrBlank()) {
            downloaderInitialUrl = sharedUrl
            showDownloader = true
            onClearSharedUrl()
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val animatedTop by animateColorAsState(palette.top, tween(600), label = "bgTop")
    val animatedBottom by animateColorAsState(palette.bottom, tween(600), label = "bgBottom")

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(animatedTop, animatedBottom))),
        ) {
            if (!hasAudioPermission) {
                PermissionGate(
                    accentColor = palette.accent,
                    onRequestPermission = onRequestPermission,
                )
            } else {
                // Main Amberol Now Playing Screen
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Top Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { showLibrary = true }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "Open Library",
                                tint = Color.White,
                            )
                        }

                        Text(
                            text = "Amberol",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.8f),
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    downloaderInitialUrl = ""
                                    showDownloader = true
                                },
                            ) {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = "Music Downloader",
                                    tint = if (downloadState.isDownloading) palette.accent else Color.White,
                                )
                            }
                            IconButton(onClick = { showAbout = true }) {
                                Icon(
                                    Icons.Rounded.Info,
                                    contentDescription = "About Amberol",
                                    tint = Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.weight(0.6f))

                    if (currentSong == null) {
                        // Empty state (matching GNOME Amberol welcome view)
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.size(96.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(48.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = "Play music, nothing else",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Download tracks from YouTube / YouTube Music or refresh your local Music folder.",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(24.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = {
                                    downloaderInitialUrl = ""
                                    showDownloader = true
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = Color(0xFF141110),
                                ),
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text("Download Music", fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = { viewModel.refreshLibrary(showFeedback = true) },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White.copy(alpha = 0.16f),
                                    contentColor = Color.White,
                                ),
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Scan")
                            }
                        }
                    } else {
                        val song = currentSong!!

                        // 1:1 Square Center-Cropped Album Cover
                        Box(
                            modifier = Modifier
                                .widthIn(max = 310.dp)
                                .fillMaxWidth(0.84f)
                                .aspectRatio(1f)
                                .shadow(20.dp, RoundedCornerShape(18.dp))
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (coverBitmap != null) {
                                Image(
                                    bitmap = coverBitmap!!.asImageBitmap(),
                                    contentDescription = song.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(80.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(26.dp))

                        // Amberol Interactive Waveform Scrubber
                        val progress = if (durationMs > 0L) {
                            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        WaveformScrubber(
                            seedKey = song.id,
                            progress = progress,
                            onSeek = { frac -> viewModel.seekToFraction(frac) },
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = formatTimeMs(positionMs),
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                            val remaining = (durationMs - positionMs).coerceAtLeast(0L)
                            Text(
                                text = "-${formatTimeMs(remaining)}",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                        }

                        Spacer(Modifier.height(18.dp))

                        // Song Metadata
                        Text(
                            text = song.title,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = song.artist,
                            fontSize = 15.sp,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = song.album,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.58f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(24.dp))

                        // Main Transport Controls
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.size(52.dp),
                            ) {
                                IconButton(onClick = { viewModel.skipPrevious() }) {
                                    Icon(
                                        Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.24f),
                                modifier = Modifier.size(68.dp),
                            ) {
                                IconButton(onClick = { viewModel.togglePlayPause() }) {
                                    Icon(
                                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(38.dp),
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.size(52.dp),
                            ) {
                                IconButton(onClick = { viewModel.skipNext() }) {
                                    Icon(
                                        Icons.Rounded.SkipNext,
                                        contentDescription = "Next",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        // Bottom Amberol Action Row: Library | Shuffle | Repeat | Downloader
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.size(46.dp),
                            ) {
                                IconButton(onClick = { showLibrary = true }) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.QueueMusic,
                                        contentDescription = "Library",
                                        tint = Color.White,
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (shuffleEnabled) Color.White.copy(alpha = 0.28f)
                                else Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.size(46.dp),
                            ) {
                                IconButton(onClick = { viewModel.toggleShuffle() }) {
                                    Icon(
                                        Icons.Rounded.Shuffle,
                                        contentDescription = "Shuffle",
                                        tint = if (shuffleEnabled) palette.accent else Color.White.copy(alpha = 0.8f),
                                    )
                                }
                            }

                            val repeatActive = repeatState != RepeatState.OFF
                            Surface(
                                shape = CircleShape,
                                color = if (repeatActive) Color.White.copy(alpha = 0.28f)
                                else Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.size(46.dp),
                            ) {
                                IconButton(onClick = { viewModel.cycleRepeatMode() }) {
                                    Icon(
                                        imageVector = if (repeatState == RepeatState.ONE)
                                            Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        contentDescription = "Repeat mode",
                                        tint = if (repeatActive) palette.accent else Color.White.copy(alpha = 0.8f),
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (downloadState.isDownloading) palette.accent.copy(alpha = 0.28f)
                                else Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.size(46.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        downloaderInitialUrl = ""
                                        showDownloader = true
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.Download,
                                        contentDescription = "Download",
                                        tint = if (downloadState.isDownloading) palette.accent else Color.White,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(0.4f))
                }

                // Full Library Overlay (All Songs | Playlists | Artists)
                AnimatedVisibility(
                    visible = showLibrary,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(180)),
                ) {
                    LibraryScreen(
                        allSongs = allSongs,
                        currentSong = currentSong,
                        playlists = playlists,
                        selectedTab = selectedTab,
                        sortOption = sortOption,
                        searchQuery = searchQuery,
                        isRefreshing = isRefreshing,
                        palette = palette,
                        onSelectTab = viewModel::setSelectedTab,
                        onSelectSort = viewModel::setSortOption,
                        onSearchChange = viewModel::setSearchQuery,
                        onRefresh = { viewModel.refreshLibrary(showFeedback = true) },
                        onOpenDownloader = {
                            downloaderInitialUrl = ""
                            showDownloader = true
                        },
                        onCloseLibrary = { showLibrary = false },
                        onPlaySongs = { songs, idx ->
                            viewModel.playSongs(songs, idx)
                            showLibrary = false
                        },
                        onCreatePlaylist = viewModel::createPlaylist,
                        onDeletePlaylist = viewModel::deletePlaylist,
                        onAddSongsToPlaylist = viewModel::addSongsToPlaylist,
                        onRemoveSongFromPlaylist = viewModel::removeSongFromPlaylist,
                    )
                }
            }
        }
    }

    // Built-in yt-dlp Music Downloader Sheet
    if (showDownloader) {
        DownloaderSheet(
            initialUrl = downloaderInitialUrl,
            engineReady = downloaderReady,
            engineError = downloaderError,
            downloadState = downloadState,
            accentColor = palette.accent,
            onDismiss = { showDownloader = false },
            onStartDownload = viewModel::startDownload,
            onCancelDownload = viewModel::cancelDownload,
            onUpdateEngine = viewModel::updateYtDlp,
        )
    }

    // Clean About Dialog
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            containerColor = Color(0xFF241F1C),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.85f),
            title = { Text("Amberol for Android") },
            text = {
                Text(
                    "Amberol is a minimalist, adaptive music player inspired by GNOME Amberol (originally created by Emmanuele Bassi, GPL-3.0-or-later).\n\n" +
                        "Android edition maintained by Arman (@armancodes38) with built-in yt-dlp + FFmpeg audio downloading, custom playlists, and Artists A–Z browsing.",
                )
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) {
                    Text("Close", color = palette.accent)
                }
            },
        )
    }
}

@Composable
private fun PermissionGate(
    accentColor: Color,
    onRequestPermission: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Allow Audio Access",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Amberol needs permission to read your local music library and save downloaded songs to Music/Amberol.",
            fontSize = 14.sp,
            color = Color.White.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onRequestPermission,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.Black),
        ) {
            Text("Grant Permission", fontWeight = FontWeight.SemiBold)
        }
    }
}
