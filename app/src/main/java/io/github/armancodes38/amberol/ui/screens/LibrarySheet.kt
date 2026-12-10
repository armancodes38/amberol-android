package io.github.armancodes38.amberol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.armancodes38.amberol.data.LibraryTab
import io.github.armancodes38.amberol.data.Song
import io.github.armancodes38.amberol.data.SortOption
import io.github.armancodes38.amberol.data.UserPlaylist
import io.github.armancodes38.amberol.ui.PaletteColors
import io.github.armancodes38.amberol.ui.components.formatTimeMs
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(
    allSongs: List<Song>,
    currentSong: Song?,
    playlists: List<UserPlaylist>,
    selectedTab: LibraryTab,
    sortOption: SortOption,
    searchQuery: String,
    isRefreshing: Boolean,
    palette: PaletteColors,
    onSelectTab: (LibraryTab) -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenDownloader: () -> Unit,
    onCloseLibrary: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddSongsToPlaylist: (String, Collection<Song>) -> Unit,
    onRemoveSongFromPlaylist: (String, Song) -> Unit,
) {
    var showSearch by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var selectedArtistName by remember { mutableStateOf<String?>(null) }
    var songToAddToPlaylist by remember { mutableStateOf<Song?>(null) }
    var playlistForSongPicker by remember { mutableStateOf<UserPlaylist?>(null) }

    // Hoisted LazyListState so returning from an artist's songs preserves exact scroll position!
    val artistsListState = rememberLazyListState()

    val filteredSongs = remember(allSongs, searchQuery) {
        if (searchQuery.isBlank()) allSongs
        else {
            val q = searchQuery.trim().lowercase()
            allSongs.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(palette.top, palette.bottom)),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onCloseLibrary) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to player",
                        tint = Color.White,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Library",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "${allSongs.size} songs",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }

                // Refresh button
                IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Refresh folder",
                        tint = Color.White,
                    )
                }

                // Sort menu
                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort",
                            tint = Color.White,
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = Color(0xFF26211E),
                    ) {
                        SortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = opt.label,
                                        color = if (opt == sortOption) palette.accent else Color.White,
                                        fontWeight = if (opt == sortOption) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                trailingIcon = {
                                    if (opt == sortOption) {
                                        Icon(Icons.Rounded.Check, null, tint = palette.accent)
                                    }
                                },
                                onClick = {
                                    onSelectSort(opt)
                                    showSortMenu = false
                                },
                            )
                        }
                    }
                }

                // Search toggle
                IconButton(onClick = {
                    showSearch = !showSearch
                    if (!showSearch) onSearchChange("")
                }) {
                    Icon(
                        if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = Color.White,
                    )
                }

                // Downloader button
                IconButton(onClick = onOpenDownloader) {
                    Icon(
                        Icons.Rounded.Download,
                        contentDescription = "Download Music",
                        tint = palette.accent,
                    )
                }
            }

            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text("Search songs, artists, albums...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                    ),
                )
            }

            // 3-Tab Pill Switcher: All Songs | Playlists | Artists
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LibraryTab.entries.forEach { tab ->
                    val active = tab == selectedTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable {
                                onSelectTab(tab)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) Color.White else Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
            }

            // Content per tab
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    LibraryTab.ALL_SONGS -> {
                        if (filteredSongs.isEmpty()) {
                            EmptyLibraryView(
                                title = if (allSongs.isEmpty()) "No Music Found" else "No Matches",
                                subtitle = if (allSongs.isEmpty())
                                    "Tap Download to add songs from YouTube / YouTube Music, or place audio files in your Music folder and tap Refresh."
                                else "Try a different search query.",
                                actionLabel = if (allSongs.isEmpty()) "Open Music Downloader" else null,
                                accentColor = palette.accent,
                                onAction = onOpenDownloader,
                            )
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                itemsIndexed(filteredSongs, key = { _, s -> s.id }) { idx, song ->
                                    SongRowItem(
                                        song = song,
                                        isCurrent = currentSong?.uri == song.uri,
                                        accentColor = palette.accent,
                                        onClick = { onPlaySongs(filteredSongs, idx) },
                                        trailingAction = {
                                            IconButton(onClick = { songToAddToPlaylist = song }) {
                                                Icon(
                                                    Icons.Rounded.PlaylistAdd,
                                                    contentDescription = "Add to playlist",
                                                    tint = Color.White.copy(alpha = 0.7f),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    LibraryTab.PLAYLISTS -> {
                        val activePlaylist = playlists.find { it.id == selectedPlaylistId }
                        if (activePlaylist != null) {
                            val songByUri = remember(allSongs) { allSongs.associateBy { it.uri.toString() } }
                            val plSongs = remember(activePlaylist, songByUri) {
                                activePlaylist.songUris.mapNotNull { songByUri[it] }
                            }
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(onClick = { selectedPlaylistId = null }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activePlaylist.name,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${plSongs.size} songs",
                                            fontSize = 12.sp,
                                            color = Color.White.copy(alpha = 0.65f),
                                        )
                                    }
                                    if (plSongs.isNotEmpty()) {
                                        IconButton(onClick = { onPlaySongs(plSongs, 0) }) {
                                            Icon(Icons.Rounded.PlayArrow, "Play playlist", tint = palette.accent)
                                        }
                                    }
                                    IconButton(onClick = { playlistForSongPicker = activePlaylist }) {
                                        Icon(Icons.Rounded.Add, "Add songs", tint = Color.White)
                                    }
                                    IconButton(onClick = {
                                        onDeletePlaylist(activePlaylist.id)
                                        selectedPlaylistId = null
                                    }) {
                                        Icon(Icons.Rounded.Delete, "Delete playlist", tint = Color(0xFFFF8A80))
                                    }
                                }

                                if (plSongs.isEmpty()) {
                                    EmptyLibraryView(
                                        title = "Playlist is Empty",
                                        subtitle = "Add songs from your library to start listening.",
                                        actionLabel = "Add Songs",
                                        accentColor = palette.accent,
                                        onAction = { playlistForSongPicker = activePlaylist },
                                    )
                                } else {
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        itemsIndexed(plSongs, key = { _, s -> s.id }) { idx, song ->
                                            SongRowItem(
                                                song = song,
                                                isCurrent = currentSong?.uri == song.uri,
                                                accentColor = palette.accent,
                                                onClick = { onPlaySongs(plSongs, idx) },
                                                trailingAction = {
                                                    IconButton(onClick = {
                                                        onRemoveSongFromPlaylist(activePlaylist.id, song)
                                                    }) {
                                                        Icon(
                                                            Icons.Rounded.Close,
                                                            contentDescription = "Remove",
                                                            tint = Color.White.copy(alpha = 0.6f),
                                                        )
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (playlists.isEmpty()) {
                            EmptyLibraryView(
                                title = "No Playlists Yet",
                                subtitle = "Create custom playlists to organize your favorite tracks.",
                                actionLabel = "Create New Playlist",
                                accentColor = palette.accent,
                                onAction = { showCreatePlaylistDialog = true },
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${playlists.size} playlists",
                                        fontSize = 13.sp,
                                        color = Color.White.copy(alpha = 0.7f),
                                    )
                                    TextButton(onClick = { showCreatePlaylistDialog = true }) {
                                        Icon(Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("New Playlist", color = palette.accent)
                                    }
                                }
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    itemsIndexed(playlists, key = { _, p -> p.id }) { _, pl ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedPlaylistId = pl.id }
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.White.copy(alpha = 0.12f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.QueueMusic,
                                                    contentDescription = null,
                                                    tint = palette.accent,
                                                )
                                            }
                                            Spacer(Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pl.name,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White,
                                                )
                                                Text(
                                                    text = "${pl.songUris.size} songs",
                                                    fontSize = 12.sp,
                                                    color = Color.White.copy(alpha = 0.65f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LibraryTab.ARTISTS -> {
                        val artistGroups = remember(allSongs) {
                            allSongs.groupBy { it.artist }
                                .entries
                                .sortedBy { it.key.lowercase() }
                                .map { it.key to it.value }
                        }

                        if (selectedArtistName != null) {
                            val artistSongs = remember(artistGroups, selectedArtistName) {
                                artistGroups.find { it.first == selectedArtistName }?.second ?: emptyList()
                            }
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(onClick = { selectedArtistName = null }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedArtistName ?: "",
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${artistSongs.size} songs",
                                            fontSize = 12.sp,
                                            color = Color.White.copy(alpha = 0.65f),
                                        )
                                    }
                                    if (artistSongs.isNotEmpty()) {
                                        IconButton(onClick = { onPlaySongs(artistSongs, 0) }) {
                                            Icon(Icons.Rounded.PlayArrow, "Play artist", tint = palette.accent)
                                        }
                                    }
                                }
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    itemsIndexed(artistSongs, key = { _, s -> s.id }) { idx, song ->
                                        SongRowItem(
                                            song = song,
                                            isCurrent = currentSong?.uri == song.uri,
                                            accentColor = palette.accent,
                                            onClick = { onPlaySongs(artistSongs, idx) },
                                        )
                                    }
                                }
                            }
                        } else if (artistGroups.isEmpty()) {
                            EmptyLibraryView(
                                title = "No Artists",
                                subtitle = "Add songs to browse by artist.",
                                actionLabel = null,
                                accentColor = palette.accent,
                                onAction = {},
                            )
                        } else {
                            ArtistsListWithAlphabetBar(
                                artists = artistGroups,
                                listState = artistsListState,
                                accentColor = palette.accent,
                                onSelectArtist = { selectedArtistName = it },
                            )
                        }
                    }
                }
            }
        }
    }

    // Create Playlist Dialog
    if (showCreatePlaylistDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = Color(0xFF241F1C),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("Playlist name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreatePlaylist(newName.trim())
                            showCreatePlaylistDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.Black),
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel", color = Color.White)
                }
            },
        )
    }

    // Add single song to playlist dialog
    songToAddToPlaylist?.let { targetSong ->
        AlertDialog(
            onDismissRequest = { songToAddToPlaylist = null },
            containerColor = Color(0xFF241F1C),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("Add to Playlist") },
            text = {
                if (playlists.isEmpty()) {
                    Text("No playlists yet. Create one first in the Playlists tab.")
                } else {
                    Column {
                        playlists.forEach { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddSongsToPlaylist(pl.id, listOf(targetSong))
                                        songToAddToPlaylist = null
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = palette.accent)
                                Spacer(Modifier.width(12.dp))
                                Text(pl.name, color = Color.White)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    songToAddToPlaylist = null
                    showCreatePlaylistDialog = true
                }) {
                    Text("+ New Playlist", color = palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { songToAddToPlaylist = null }) {
                    Text("Close", color = Color.White)
                }
            },
        )
    }

    // Multi-select searchable song picker for a playlist
    playlistForSongPicker?.let { pl ->
        var pickerQuery by remember { mutableStateOf("") }
        val chosen = remember { mutableStateListOf<Song>() }
        val existingSet = remember(pl) { pl.songUris.toSet() }
        val candidates = remember(allSongs, pickerQuery, existingSet) {
            allSongs.filter { s ->
                s.uri.toString() !in existingSet && (
                    pickerQuery.isBlank() ||
                        s.title.contains(pickerQuery, ignoreCase = true) ||
                        s.artist.contains(pickerQuery, ignoreCase = true)
                    )
            }
        }

        AlertDialog(
            onDismissRequest = { playlistForSongPicker = null },
            containerColor = Color(0xFF241F1C),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("Add Songs to ${pl.name}") },
            text = {
                Column(modifier = Modifier.height(340.dp)) {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        placeholder = { Text("Filter songs...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                        ),
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        itemsIndexed(candidates, key = { _, s -> s.id }) { _, song ->
                            val checked = chosen.any { it.id == song.id }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) chosen.removeAll { it.id == song.id }
                                        else chosen.add(song)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) chosen.add(song)
                                        else chosen.removeAll { it.id == song.id }
                                    },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(song.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                                    Text(song.artist, color = Color.White.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddSongsToPlaylist(pl.id, chosen)
                        playlistForSongPicker = null
                    },
                    enabled = chosen.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.Black),
                ) {
                    Text("Add (${chosen.size})")
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistForSongPicker = null }) {
                    Text("Cancel", color = Color.White)
                }
            },
        )
    }
}

@Composable
private fun ArtistsListWithAlphabetBar(
    artists: List<Pair<String, List<Song>>>,
    listState: LazyListState,
    accentColor: Color,
    onSelectArtist: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val letterIndexMap = remember(artists) {
        val map = linkedMapOf<Char, Int>()
        artists.forEachIndexed { idx, (name, _) ->
            val first = name.trim().firstOrNull()?.uppercaseChar() ?: '#'
            val key = if (first in 'A'..'Z') first else '#'
            if (key !in map) {
                map[key] = idx
            }
        }
        map
    }
    val letters = remember(letterIndexMap) { letterIndexMap.keys.toList() }

    Row(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            itemsIndexed(artists, key = { _, pair -> pair.first }) { _, (artist, songs) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectArtist(artist) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = artist,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${songs.size} ${if (songs.size == 1) "song" else "songs"}",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.62f),
                        )
                    }
                }
            }
        }

        // Contacts-style A-Z quick-jump sidebar (tap or vertical drag)
        if (letters.size > 1) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(26.dp)
                    .padding(vertical = 8.dp, horizontal = 2.dp)
                    .pointerInput(letters) {
                        detectVerticalDragGestures { change, _ ->
                            change.consume()
                            val idx = ((change.position.y / size.height.toFloat()) * letters.size)
                                .toInt()
                                .coerceIn(0, letters.lastIndex)
                            val targetRow = letterIndexMap[letters[idx]] ?: return@detectVerticalDragGestures
                            scope.launch { listState.scrollToItem(targetRow) }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                letters.forEach { letter ->
                    Text(
                        text = letter.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor.copy(alpha = 0.9f),
                        modifier = Modifier
                            .clickable {
                                val targetRow = letterIndexMap[letter] ?: return@clickable
                                scope.launch { listState.scrollToItem(targetRow) }
                            }
                            .padding(horizontal = 3.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SongRowItem(
    song: Song,
    isCurrent: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isCurrent) Color.White.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 1:1 square center-cropped thumbnail
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            if (song.albumArtUri != null) {
                AsyncImage(
                    model = song.albumArtUri,
                    contentDescription = song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                fontSize = 14.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                color = if (isCurrent) accentColor else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${song.artist} • ${formatTimeMs(song.durationMs)}",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isCurrent) {
            Icon(
                Icons.Rounded.GraphicEq,
                contentDescription = "Now playing",
                tint = accentColor,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(20.dp),
            )
        }

        trailingAction?.invoke()
    }
}

@Composable
private fun EmptyLibraryView(
    title: String,
    subtitle: String,
    actionLabel: String?,
    accentColor: Color,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.68f),
        )
        if (actionLabel != null) {
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.Black),
            ) {
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
