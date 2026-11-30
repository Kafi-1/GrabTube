package com.grabtube.app

import android.app.Application
import android.util.Log
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class GrabTubeApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Unpacks Python + yt-dlp + FFmpeg. Slow on 1–1.5 GB devices.
        // Never call YoutubeDL until ready becomes true.
        GlobalScope.launch(Dispatchers.IO) {
            try {
                YoutubeDL.getInstance().init(this@GrabTubeApp)
                FFmpeg.getInstance().init(this@GrabTubeApp)
                readyDeferred.complete(true)
                ready = true
                Log.i(TAG, "Engine ready")
            } catch (e: Exception) {
                Log.e(TAG, "Engine init failed", e)
                readyDeferred.complete(false)
            }
        }
    }

    companion object {
        private const val TAG = "GrabTube"

        @Volatile
        var ready: Boolean = false
            private set

        private val readyDeferred = CompletableDeferred<Boolean>()

        suspend fun awaitReady(timeoutMs: Long = 60_000L): Boolean {
            if (ready) return true
            return withTimeoutOrNull(timeoutMs) { readyDeferred.await() } ?: false
        }
    }
}
