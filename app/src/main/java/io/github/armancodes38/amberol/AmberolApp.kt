package io.github.armancodes38.amberol

import android.app.Application
import android.util.Log
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AmberolApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        initDownloaderEngine()
    }

    private fun initDownloaderEngine() {
        appScope.launch {
            try {
                YoutubeDL.getInstance().init(this@AmberolApp)
                FFmpeg.getInstance().init(this@AmberolApp)
                _downloaderReady.value = true
                _downloaderInitError.value = null
            } catch (e: Exception) {
                Log.e("AmberolApp", "Failed to initialize yt-dlp/FFmpeg", e)
                _downloaderInitError.value = e.message ?: "Downloader initialization failed"
            }
        }
    }

    companion object {
        private val _downloaderReady = MutableStateFlow(false)
        val downloaderReady: StateFlow<Boolean> = _downloaderReady

        private val _downloaderInitError = MutableStateFlow<String?>(null)
        val downloaderInitError: StateFlow<String?> = _downloaderInitError
    }
}
