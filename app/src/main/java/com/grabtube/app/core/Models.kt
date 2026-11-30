package com.grabtube.app.core

/** One selectable quality. progressive=true means already muxed → no FFmpeg needed. */
data class MediaFormat(
    val id: String,
    val label: String,
    val ext: String,
    val height: Int,          // 0 for audio-only
    val hasAudio: Boolean,
    val hasVideo: Boolean,
    val directUrl: String,
    val filesize: Long,
    val progressive: Boolean = false
)

data class ClipInfo(
    val id: String,
    val title: String,
    val thumbnail: String,
    val durationSec: Long,
    val webpageUrl: String,
    val videoFormats: List<MediaFormat>,
    val audioFormats: List<MediaFormat>
)
