package io.github.armancodes38.amberol.data

import android.net.Uri

data class Song(
    val id: Long,
    val uri: Uri,
    val filePath: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val albumArtUri: Uri?,
    val folderName: String,
    val dateAddedSec: Long = 0L,
)

data class UserPlaylist(
    val id: String,
    val name: String,
    val songUris: List<String>,
)

enum class SortOption(val label: String) {
    TITLE_ASC("Title (A–Z)"),
    TITLE_DESC("Title (Z–A)"),
    ARTIST_ASC("Artist (A–Z)"),
    ALBUM_ASC("Album (A–Z)"),
    DURATION_ASC("Shortest first"),
    DURATION_DESC("Longest first"),
    RECENT("Recently added"),
}

enum class RepeatState {
    OFF,
    ALL,
    ONE,
}

enum class LibraryTab(val label: String) {
    ALL_SONGS("All Songs"),
    PLAYLISTS("Playlists"),
    ARTISTS("Artists"),
}
