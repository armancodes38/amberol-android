package io.github.armancodes38.amberol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.armancodes38.amberol.downloader.DownloadUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloaderSheet(
    initialUrl: String,
    engineReady: Boolean,
    engineError: String?,
    downloadState: DownloadUiState,
    accentColor: Color,
    onDismiss: () -> Unit,
    onStartDownload: (url: String, allowPlaylist: Boolean) -> Unit,
    onCancelDownload: () -> Unit,
    onUpdateEngine: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var urlText by remember(initialUrl) { mutableStateOf(initialUrl) }
    var allowPlaylist by remember(initialUrl) {
        mutableStateOf(initialUrl.contains("list=", ignoreCase = true))
    }

    LaunchedEffect(urlText) {
        if (urlText.contains("playlist?list=", ignoreCase = true)) {
            allowPlaylist = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1E1A18),
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Music Downloader",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "Saves .opus with 1:1 square cover art → Music/Amberol",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.62f),
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            Spacer(Modifier.height(14.dp))

            if (!engineReady && engineError == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(12.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = accentColor,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Initializing built-in yt-dlp + FFmpeg engine...",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Spacer(Modifier.height(12.dp))
            } else if (engineError != null) {
                Text(
                    text = "Engine error: $engineError",
                    color = Color(0xFFFF8A80),
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(10.dp))
            }

            OutlinedTextField(
                value = urlText,
                onValueChange = { urlText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("YouTube or YouTube Music link") },
                placeholder = { Text("https://music.youtube.com/watch?v=...") },
                singleLine = true,
                trailingIcon = {
                    IconButton(
                        onClick = {
                            clipboard.getText()?.text?.let { pasted ->
                                urlText = pasted.trim()
                            }
                        },
                    ) {
                        Icon(
                            Icons.Rounded.ContentPaste,
                            contentDescription = "Paste",
                            tint = Color.White.copy(alpha = 0.85f),
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedLabelColor = accentColor,
                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                ),
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Download full playlist",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                    )
                    Text(
                        text = if (allowPlaylist) "Downloads every track in a playlist URL"
                        else "Downloads only the single track",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                }
                Switch(
                    checked = allowPlaylist,
                    onCheckedChange = { allowPlaylist = it },
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (downloadState.isDownloading) {
                    OutlinedButton(
                        onClick = onCancelDownload,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Cancel", color = Color(0xFFFF8A80))
                    }
                } else {
                    Button(
                        onClick = { onStartDownload(urlText, allowPlaylist) },
                        enabled = engineReady && urlText.isNotBlank() && !downloadState.isUpdatingEngine,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color(0xFF141110),
                        ),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Download Audio", fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedButton(
                    onClick = onUpdateEngine,
                    enabled = engineReady && !downloadState.isDownloading && !downloadState.isUpdatingEngine,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        Icons.Rounded.SystemUpdateAlt,
                        contentDescription = "Update yt-dlp",
                        modifier = Modifier.size(18.dp),
                        tint = Color.White,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Update yt-dlp", color = Color.White, fontSize = 13.sp)
                }
            }

            if (downloadState.isDownloading || downloadState.isUpdatingEngine || downloadState.statusText.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                if (downloadState.isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadState.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = accentColor,
                        trackColor = Color.White.copy(alpha = 0.14f),
                    )
                    Spacer(Modifier.height(8.dp))
                } else if (downloadState.isUpdatingEngine) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = accentColor,
                        trackColor = Color.White.copy(alpha = 0.14f),
                    )
                    Spacer(Modifier.height(8.dp))
                }

                Text(
                    text = downloadState.statusText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (downloadState.lastError != null) Color(0xFFFF8A80) else Color.White,
                )
            }

            if (downloadState.logs.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(10.dp),
                ) {
                    downloadState.logs.takeLast(8).forEach { line ->
                        Text(
                            text = line,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 2,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
