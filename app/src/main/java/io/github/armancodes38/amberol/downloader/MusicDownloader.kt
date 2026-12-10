package io.github.armancodes38.amberol.downloader

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import io.github.armancodes38.amberol.data.LibraryScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File

data class DownloadUiState(
    val isDownloading: Boolean = false,
    val isUpdatingEngine: Boolean = false,
    val progress: Float = 0f,
    val statusText: String = "",
    val logs: List<String> = emptyList(),
    val lastError: String? = null,
    val lastSuccessCount: Int = 0,
)

class MusicDownloader(private val context: Context) {

    private val _state = MutableStateFlow(DownloadUiState())
    val state: StateFlow<DownloadUiState> = _state

    private val activeProcessId = "amberol_dl"

    fun cancelDownload() {
        runCatching {
            YoutubeDL.getInstance().destroyProcessById(activeProcessId)
        }
        _state.value = _state.value.copy(
            isDownloading = false,
            statusText = "Download cancelled",
        )
    }

    suspend fun updateYtDlp(): Result<String> = withContext(Dispatchers.IO) {
        _state.value = _state.value.copy(
            isUpdatingEngine = true,
            statusText = "Updating yt-dlp engine...",
            lastError = null,
        )
        try {
            val status = YoutubeDL.getInstance().updateYoutubeDL(
                context,
                YoutubeDL.UpdateChannel.STABLE,
            )
            val msg = when (status) {
                YoutubeDL.UpdateStatus.DONE -> "yt-dlp updated to latest version"
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "yt-dlp is already up to date"
                else -> "yt-dlp update check finished"
            }
            _state.value = _state.value.copy(
                isUpdatingEngine = false,
                statusText = msg,
            )
            Result.success(msg)
        } catch (e: Exception) {
            val err = e.message ?: "Update failed"
            _state.value = _state.value.copy(
                isUpdatingEngine = false,
                lastError = err,
                statusText = "Update failed",
            )
            Result.failure(e)
        }
    }

    suspend fun downloadAudio(
        url: String,
        allowPlaylist: Boolean,
        outputDir: File = LibraryScanner.defaultDownloadDir(),
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please paste a valid YouTube or YouTube Music link"))
        }

        // Download into app-private staging dir first (avoids Android 11+ Scoped Storage EPERM
        // when yt-dlp/FFmpeg create temporary .webm/.webp/.jpg files), then export to Music/Amberol via MediaStore.
        val stagingDir = File(context.cacheDir, "ytdl_staging_${System.currentTimeMillis()}")
        stagingDir.mkdirs()

        _state.value = DownloadUiState(
            isDownloading = true,
            progress = 0f,
            statusText = if (allowPlaylist) "Fetching playlist..." else "Fetching track...",
            logs = listOf("Preparing download..."),
        )

        try {
            val request = YoutubeDLRequest(cleanUrl).apply {
                if (!allowPlaylist) {
                    addOption("--no-playlist")
                } else {
                    addOption("--yes-playlist")
                }
                addOption("-x")
                addOption("--audio-format", "opus")
                addOption("--audio-quality", "0")
                addOption("--add-metadata")
                addOption("--embed-thumbnail")
                addOption("--convert-thumbnails", "jpg")
                addOption(
                    "--ppa",
                    "ThumbnailsConvertor+ffmpeg_o:-vf scale=w=720:h=720:force_original_aspect_ratio=increase,crop=720:720",
                )
                addOption("--ignore-errors")
                addOption("--no-overwrites")
                addOption(
                    "-o",
                    File(stagingDir, "%(artist,uploader)s - %(title)s.%(ext)s").absolutePath,
                )
            }

            YoutubeDL.getInstance().execute(request, activeProcessId) { progress, etaInSeconds, line ->
                val p = if (progress >= 0f) (progress / 100f).coerceIn(0f, 1f) else _state.value.progress
                val status = buildString {
                    if (progress >= 0f) {
                        append("Downloading ${progress.toInt()}%")
                        if (etaInSeconds > 0) append(" • ETA ${etaInSeconds}s")
                    } else if (line.isNotBlank()) {
                        append(line.take(70))
                    } else {
                        append("Processing audio & cover art...")
                    }
                }
                val newLogs = if (line.isNotBlank()) {
                    (_state.value.logs + line).takeLast(25)
                } else {
                    _state.value.logs
                }
                _state.value = _state.value.copy(
                    progress = p,
                    statusText = status,
                    logs = newLogs,
                )
            }

            _state.value = _state.value.copy(
                statusText = "Saving to Music/Amberol...",
            )

            val audioExts = setOf("opus", "m4a", "mp3", "ogg", "flac", "wav", "aac")
            val downloadedFiles = stagingDir.listFiles()
                ?.filter { it.isFile && it.extension.lowercase() in audioExts }
                ?: emptyList()

            if (downloadedFiles.isEmpty()) {
                throw IllegalStateException("No audio file was produced by yt-dlp")
            }

            var savedCount = 0
            for (file in downloadedFiles) {
                if (saveFileToMusicAmberol(file, outputDir)) {
                    savedCount++
                }
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                LibraryScanner.scanFolderToMediaStore(context, outputDir)
            }

            _state.value = _state.value.copy(
                isDownloading = false,
                progress = 1f,
                statusText = "Done! Added $savedCount track(s) to Music/Amberol",
                lastError = null,
                lastSuccessCount = savedCount,
            )
            Result.success(outputDir)
        } catch (e: Exception) {
            val err = e.message ?: "Download failed"
            _state.value = _state.value.copy(
                isDownloading = false,
                lastError = err,
                statusText = "Download failed",
                logs = (_state.value.logs + "ERROR: $err").takeLast(25),
            )
            Result.failure(e)
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    private fun saveFileToMusicAmberol(source: File, legacyDir: File): Boolean {
        val mime = when (source.extension.lowercase()) {
            "opus" -> "audio/ogg"
            "ogg" -> "audio/ogg"
            "m4a", "aac" -> "audio/mp4"
            "mp3" -> "audio/mpeg"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            else -> "audio/*"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, source.name)
                put(MediaStore.Audio.Media.MIME_TYPE, mime)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Amberol")
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    source.inputStream().use { input ->
                        input.copyTo(out)
                    }
                } ?: return false
                val doneValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
                return true
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
                return false
            }
        } else {
            if (!legacyDir.exists()) legacyDir.mkdirs()
            val dest = File(legacyDir, source.name)
            source.copyTo(dest, overwrite = true)
            return true
        }
    }
}
