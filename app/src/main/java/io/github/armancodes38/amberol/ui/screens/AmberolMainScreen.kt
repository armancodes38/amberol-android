package io.github.armancodes38.amberol.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreHoriz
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.armancodes38.amberol.data.RepeatState
import io.github.armancodes38.amberol.ui.AmberolViewModel
import io.github.armancodes38.amberol.ui.components.IosVolumeHud
import io.github.armancodes38.amberol.ui.components.WaveformScrubber
import io.github.armancodes38.amberol.ui.components.applySystemMusicVolume
import io.github.armancodes38.amberol.ui.components.formatTimeMs
import io.github.armancodes38.amberol.ui.components.iosBounceClick
import io.github.armancodes38.amberol.ui.components.readSystemMusicVolume
import kotlinx.coroutines.delay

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

    // iOS-style left-edge volume HUD triggered by vertical swipe on the right side of the banner
    val context = LocalContext.current
    var volumeHudVisible by remember { mutableStateOf(false) }
    var isVolumeDragging by remember { mutableStateOf(false) }
    var volumeFraction by remember { mutableFloatStateOf(readSystemMusicVolume(context)) }
    var volumeTouchTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(volumeHudVisible, isVolumeDragging, volumeTouchTick) {
        if (volumeHudVisible && !isVolumeDragging) {
            delay(1400L)
            volumeHudVisible = false
        }
    }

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

    val animatedTop by animateColorAsState(palette.top, tween(700), label = "bgTop")
    val animatedMid by animateColorAsState(palette.mid, tween(700), label = "bgMid")
    val animatedBottom by animateColorAsState(palette.bottom, tween(700), label = "bgBottom")

    // Apple Music / iOS spring scale on cover art: gently expands while playing, relaxes when paused
    val coverScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "coverScale",
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to animatedTop,
                        0.52f to animatedMid,
                        1.0f to animatedBottom,
                    ),
                ),
        ) {
            // Subtle ambient radial glow behind the album art (Windows Amberol / macOS atmosphere)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                            radius = 900f,
                        ),
                    ),
            )

            if (!hasAudioPermission) {
                PermissionGate(
                    accentColor = palette.accent,
                    onRequestPermission = onRequestPermission,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 26.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Ultra-minimal top bar (no duplicate Library / Download buttons)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                    ) {
                        Text(
                            text = "Amberol",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.6.sp,
                            color = Color.White.copy(alpha = 0.58f),
                            modifier = Modifier.align(Alignment.Center),
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .iosBounceClick { showAbout = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.MoreHoriz,
                                contentDescription = "About Amberol",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Spacer(Modifier.weight(0.55f))

                    if (currentSong == null) {
                        // Clean minimal welcome view
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.size(92.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        Text(
                            text = "Play music, nothing else",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Download tracks from YouTube / YouTube Music or scan your local Music folder.",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.68f),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(26.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = {
                                    downloaderInitialUrl = ""
                                    showDownloader = true
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = Color(0xFF141110),
                                ),
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Download Music", fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = { viewModel.refreshLibrary(showFeedback = true) },
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White.copy(alpha = 0.14f),
                                    contentColor = Color.White,
                                ),
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan")
                            }
                        }
                        Spacer(Modifier.weight(1f))
                    } else {
                        val song = currentSong!!

                        // 1:1 Square Center-Cropped Album Cover + Right-Side Vertical Volume Swipe Zone
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(316.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 310.dp)
                                    .fillMaxWidth(0.86f)
                                    .aspectRatio(1f)
                                    .graphicsLayer {
                                        scaleX = coverScale
                                        scaleY = coverScale
                                    }
                                    .shadow(
                                        elevation = if (isPlaying) 28.dp else 14.dp,
                                        shape = RoundedCornerShape(22.dp),
                                        ambientColor = Color.Black.copy(alpha = 0.55f),
                                        spotColor = Color.Black.copy(alpha = 0.65f),
                                    )
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(22.dp)),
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
                                        modifier = Modifier.size(76.dp),
                                    )
                                }
                            }

                            // Invisible right-side vertical swipe zone beside/over right half of banner
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxWidth(0.50f)
                                    .fillMaxHeight()
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                volumeFraction = readSystemMusicVolume(context)
                                                isVolumeDragging = true
                                                volumeHudVisible = true
                                                volumeTouchTick++
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                val delta = -dragAmount / (size.height.toFloat() * 0.85f)
                                                volumeFraction = (volumeFraction + delta).coerceIn(0f, 1f)
                                                applySystemMusicVolume(context, volumeFraction)
                                                volumeTouchTick++
                                            },
                                            onDragEnd = {
                                                isVolumeDragging = false
                                                volumeTouchTick++
                                            },
                                            onDragCancel = {
                                                isVolumeDragging = false
                                                volumeTouchTick++
                                            },
                                        )
                                    },
                            )

                            // iOS-style floating volume slider sliding smoothly from the left edge
                            IosVolumeHud(
                                visible = volumeHudVisible,
                                volumeFraction = volumeFraction,
                                onVolumeDrag = { delta ->
                                    isVolumeDragging = true
                                    volumeHudVisible = true
                                    volumeFraction = (volumeFraction + delta).coerceIn(0f, 1f)
                                    applySystemMusicVolume(context, volumeFraction)
                                    volumeTouchTick++
                                },
                                onDragFinished = {
                                    isVolumeDragging = false
                                    volumeTouchTick++
                                },
                                modifier = Modifier.align(Alignment.CenterStart),
                            )
                        }

                        Spacer(Modifier.height(28.dp))

                        // Fine Windows-Amberol-style Interactive Waveform Scrubber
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
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = formatTimeMs(positionMs),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.65f),
                            )
                            val remaining = (durationMs - positionMs).coerceAtLeast(0L)
                            Text(
                                text = "-${formatTimeMs(remaining)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.65f),
                            )
                        }

                        Spacer(Modifier.height(20.dp))

                        // Song Metadata (hide duplicate Album if identical to Title)
                        Text(
                            text = song.title,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = song.artist,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        if (song.album.isNotBlank() && !song.album.equals(song.title, ignoreCase = true)) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = song.album,
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.52f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }

                        Spacer(Modifier.height(26.dp))

                        // Tactile macOS/iOS Transport Controls
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(26.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlassCircleButton(
                                size = 54.dp,
                                fillAlpha = 0.11f,
                                onClick = { viewModel.skipPrevious() },
                            ) {
                                Icon(
                                    Icons.Rounded.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = Color.White.copy(alpha = 0.95f),
                                    modifier = Modifier.size(30.dp),
                                )
                            }

                            GlassCircleButton(
                                size = 70.dp,
                                fillAlpha = 0.22f,
                                borderAlpha = 0.24f,
                                onClick = { viewModel.togglePlayPause() },
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp),
                                )
                            }

                            GlassCircleButton(
                                size = 54.dp,
                                fillAlpha = 0.11f,
                                onClick = { viewModel.skipNext() },
                            ) {
                                Icon(
                                    Icons.Rounded.SkipNext,
                                    contentDescription = "Next",
                                    tint = Color.White.copy(alpha = 0.95f),
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }

                        Spacer(Modifier.weight(1f))
                    }

                    // macOS / iOS Floating Glass Dock (single clean bar, zero duplicate buttons!)
                    FloatingGlassDock(
                        shuffleEnabled = shuffleEnabled,
                        repeatState = repeatState,
                        isDownloading = downloadState.isDownloading,
                        accentColor = palette.accent,
                        onOpenLibrary = { showLibrary = true },
                        onToggleShuffle = { viewModel.toggleShuffle() },
                        onCycleRepeat = { viewModel.cycleRepeatMode() },
                        onOpenDownloader = {
                            downloaderInitialUrl = ""
                            showDownloader = true
                        },
                    )

                    Spacer(Modifier.height(8.dp))
                }

                // Silky iOS Slide-Up Library Overlay
                AnimatedVisibility(
                    visible = showLibrary,
                    enter = slideInVertically(
                        initialOffsetY = { it / 5 },
                        animationSpec = spring(
                            dampingRatio = 0.88f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ) + fadeIn(tween(220)),
                    exit = slideOutVertically(
                        targetOffsetY = { it / 5 },
                        animationSpec = tween(200),
                    ) + fadeOut(tween(180)),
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
            containerColor = Color(0xFF221E1C),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.85f),
            title = { Text("Amberol for Android") },
            text = {
                Text(
                    "Created and maintained by Arman (@armancodes38).\n\n" +
                        "A minimalist, adaptive music player for Android inspired by GNOME Amberol, built with Kotlin, Jetpack Compose, Media3, and a built-in yt-dlp + FFmpeg audio downloader.",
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
private fun GlassCircleButton(
    size: androidx.compose.ui.unit.Dp,
    fillAlpha: Float = 0.12f,
    borderAlpha: Float = 0.16f,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = fillAlpha))
            .border(0.85.dp, Color.White.copy(alpha = borderAlpha), CircleShape)
            .iosBounceClick(pressedScale = 0.88f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun FloatingGlassDock(
    shuffleEnabled: Boolean,
    repeatState: RepeatState,
    isDownloading: Boolean,
    accentColor: Color,
    onOpenLibrary: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenDownloader: () -> Unit,
) {
    val dockShape = RoundedCornerShape(32.dp)
    Row(
        modifier = Modifier
            .widthIn(max = 310.dp)
            .fillMaxWidth()
            .shadow(
                elevation = 18.dp,
                shape = dockShape,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.55f),
            )
            .clip(dockShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.08f),
                    ),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), dockShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DockIconButton(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            contentDescription = "Library",
            active = false,
            accentColor = accentColor,
            onClick = onOpenLibrary,
        )

        DockIconButton(
            icon = Icons.Rounded.Shuffle,
            contentDescription = "Shuffle",
            active = shuffleEnabled,
            accentColor = accentColor,
            onClick = onToggleShuffle,
        )

        DockIconButton(
            icon = if (repeatState == RepeatState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = "Repeat",
            active = repeatState != RepeatState.OFF,
            accentColor = accentColor,
            onClick = onCycleRepeat,
        )

        // Downloader dock icon with live subtle spinner while downloading
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    if (isDownloading) accentColor.copy(alpha = 0.22f)
                    else Color.Transparent,
                )
                .iosBounceClick(pressedScale = 0.86f, onClick = onOpenDownloader),
            contentAlignment = Alignment.Center,
        ) {
            if (isDownloading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(36.dp),
                    strokeWidth = 2.dp,
                    color = accentColor,
                )
            }
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = "Music Downloader",
                tint = if (isDownloading) accentColor else Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (active) Color.White.copy(alpha = 0.22f) else Color.Transparent,
        animationSpec = tween(220),
        label = "dockBg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (active) accentColor else Color.White.copy(alpha = 0.88f),
        animationSpec = tween(220),
        label = "dockTint",
    )

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bgColor)
            .iosBounceClick(pressedScale = 0.86f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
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
