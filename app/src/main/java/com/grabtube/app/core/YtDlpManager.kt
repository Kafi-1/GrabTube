package com.grabtube.app.core

import com.grabtube.app.GrabTubeApp
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Low-end focused yt-dlp wrapper.
 * Priority: progressive (already muxed) formats → avoid FFmpeg merge on 1–1.5 GB devices.
 */
object YtDlpManager {

    private fun baseRequest(url: String) = YoutubeDLRequest(url).apply {
        addOption("--no-warnings")
        addOption("--no-playlist")
        addOption("--concurrent-fragments", "1")   // lowest memory
        addOption("--no-check-certificates")
    }

    suspend fun fetchInfo(url: String): ClipInfo = withContext(Dispatchers.IO) {
        ensureReady()
        val request = baseRequest(url).apply { addOption("-J") }
        val response = YoutubeDL.getInstance().execute(request, null, null)
        val out = response.out
        if (out.isNullOrBlank ()) throw IllegalStateException("Empty response from extractor")
        parse(JSONObject(out))
    }

    private fun parse(json: JSONObject): ClipInfo {
        val title = json.optString("title", "Untitled")
        val thumb = json.optString("thumbnail").ifBlank {
            json.optJSONArray("thumbnails")?.let { arr ->
                if (arr.length() > 0) arr.getJSONObject(arr.length() - 1).optString("url") else ""
            } ?: ""
        }
        val duration = json.optDouble("duration", 0.0)
        val webpage = json.optString("webpage_url", json.optString("original_url", ""))

        val byHeight = LinkedHashMap<Int, MediaFormat>()
        val audio = ArrayList<MediaFormat>()
        val formats: JSONArray = json.optJSONArray("formats") ?: JSONArray()

        for (i in 0 until formats.length()) {
            val f = formats.optJSONObject(i) ?: continue
            val directUrl = f.optString("url")
            if (!directUrl.startsWith("http") continue

            val vcodec = f.optString("vcodec", "none")
            val acodec = f.optString("acodec", "none")
            val ext = f.optString("ext", "mp4")
            val height = f.optInt("height", 0)
            val hasVideo = vcodec.isNotBlank() && vcodec != "none"
            val hasAudio = acodec.isNotBlank() && acodec != "none"
            val size = f.optLong("filesize", 0L).takeIf { it > 0 }
                ?: f.optLong("filesize_approx", 0L)
            val id = f.optString("format_id", "$i")
            val progressive = hasVideo && hasAudio   // already muxed → no FFmpeg needed

            if (hasVideo && height > 0) {
                val label = if (progressive) "${height}p • $ext" else "${height}p • $ext (merge)"
                val mf = MediaFormat(id, label, ext, height, hasAudio, true, directUrl, size, progressive)
                val prev = byHeight[height]
                // Prefer progressive (with audio) heavily for low-end
                when {
                    prev == null -> byHeight[height] = mf
                    progressive && !prev.progressive -> byHeight[height] = mf
                    progressive == prev.progressive && hasAudio && !prev.hasAudio -> byHeight[height] = mf
                }
            } else if (hasAudio && !hasVideo) {
                audio.add(MediaFormat(id, "Audio • $ext", ext, 0, true, false, directUrl, size, true))
            }
        }

        return ClipInfo(
            id = json.optString("id", ""),
            title = title,
            thumbnail = thumb,
            durationSec = duration.toLong(),
            webpageUrl = webpage,
            videoFormats = byHeight.values.sortedByDescending { it.height },
            audioFormats = audio.sortedByDescending { it.filesize }
        )
    }

    /**
     * Download. On low-end we strongly prefer progressive formats so FFmpeg is never called.
     */
    fun download(
        url: String,
        height: Int,
        outputDir: File,
        processId: String,
        onProgress: (Float, Long, String) -> Unit
    ) {
        if (!GrabTubeApp.ready) throw IllegalStateException("Engine not ready")
        outputDir.mkdirs()

        val selector = if (height <= 0) {
            "bestaudio/best"
        } else {
            // 1) progressive (already has audio+video)  → no merge, lowest RAM
            // 2) bestvideo+bestaudio only as last resort
            "best[height<=$height][vcodec!=none][acodec!=none]/best[height<=$height]/bestvideo[height<=$height]+bestaudio/best"
        }

        val request = baseRequest(url).apply {
            addOption("-f", selector)
            addOption("--merge-output-format", "mp4")
            addOption("-o", File(outputDir, "%(title).100B.%(ext)s").absolutePath)
            addOption("--newline")
            addOption("--buffersize", "512")          // tiny buffer for 1GB devices
            addOption("--http-chunk-size", "1048576") // 1 MB chunks
        }

        YoutubeDL.getInstance().execute(request, processId) { progress, eta, line ->
            onProgress(progress, eta, line ?: "")
        }
    }

    fun cancel(processId: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }
    }

    private suspend fun ensureReady() {
        val ok = GrabTubeApp.awaitReady(60_000L)  // longer timeout for very slow devices
        if (!ok) {
            throw IllegalStateException(
                "Engine failed to start. Close other apps, free RAM and try again."
            )
        }
    }
}
