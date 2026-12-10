package io.github.armancodes38.amberol.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

object LibraryScanner {

    fun defaultDownloadDir(): File {
        val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
        val amberolDir = File(musicDir, "Amberol")
        if (!amberolDir.exists()) {
            amberolDir.mkdirs()
        }
        return amberolDir
    }

    suspend fun scanFolderToMediaStore(context: Context, dir: File) = withContext(Dispatchers.IO) {
        val audioExts = setOf("opus", "mp3", "m4a", "flac", "ogg", "wav", "aac", "webm")
        val files = dir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in audioExts }
            ?.map { it.absolutePath }
            ?.toTypedArray()
            ?: return@withContext
        if (files.isEmpty()) return@withContext

        suspendCancellableCoroutine<Unit> { cont ->
            var remaining = files.size
            MediaScannerConnection.scanFile(context, files, null) { _, _ ->
                remaining--
                if (remaining <= 0 && cont.isActive) {
                    cont.resume(Unit)
                }
            }
        }
    }

    suspend fun loadSongs(context: Context, folderFilter: String? = null): List<Song> =
        withContext(Dispatchers.IO) {
            val songs = mutableListOf<Song>()
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.DATE_ADDED,
            )

            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= 10000"
            val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                val artworkBase = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val path = cursor.getString(dataCol) ?: ""
                    val duration = cursor.getLong(durationCol)
                    if (duration < 5_000L) continue

                    val parentName = File(path).parentFile?.name ?: "Music"
                    if (!folderFilter.isNullOrBlank() && !parentName.equals(folderFilter, ignoreCase = true)) {
                        continue
                    }

                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val albumId = cursor.getLong(albumIdCol)
                    val albumArtUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(artworkBase, albumId)
                    } else null

                    val rawTitle = cursor.getString(titleCol).orEmpty().trim()
                    val rawArtist = cursor.getString(artistCol).orEmpty().trim()
                    val rawAlbum = cursor.getString(albumCol).orEmpty().trim()

                    val title = if (rawTitle.isBlank()) {
                        File(path).nameWithoutExtension
                    } else rawTitle

                    val artist = if (rawArtist.isBlank() || rawArtist == "<unknown>") {
                        "Unknown Artist"
                    } else rawArtist

                    val album = if (rawAlbum.isBlank() || rawAlbum == "<unknown>") {
                        parentName
                    } else rawAlbum

                    songs.add(
                        Song(
                            id = id,
                            uri = contentUri,
                            filePath = path,
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = duration,
                            albumArtUri = albumArtUri,
                            folderName = parentName,
                            dateAddedSec = cursor.getLong(dateCol),
                        )
                    )
                }
            }
            songs
        }

    /**
     * Loads embedded cover art directly from the audio file (with center-crop to 1:1 square),
     * falling back to MediaStore album art.
     */
    suspend fun loadSquareCoverBitmap(context: Context, song: Song): Bitmap? =
        withContext(Dispatchers.IO) {
            var raw: Bitmap? = null
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, song.uri)
                val bytes = retriever.embeddedPicture
                if (bytes != null) {
                    raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }

            if (raw == null && song.albumArtUri != null) {
                raw = runCatching {
                    context.contentResolver.openInputStream(song.albumArtUri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()
            }

            raw?.let { centerCropSquare(it) }
        }

    private fun centerCropSquare(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return src
        if (w == h) return src
        val side = minOf(w, h)
        val x = (w - side) / 2
        val y = (h - side) / 2
        return Bitmap.createBitmap(src, x, y, side, side)
    }
}
