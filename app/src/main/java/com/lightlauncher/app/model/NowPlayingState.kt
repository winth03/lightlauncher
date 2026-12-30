package com.lightlauncher.app.model

import android.graphics.Bitmap
import android.media.session.MediaController
import android.os.SystemClock

data class NowPlayingState(
    val title: String,
    val artist: String,
    val album: String = "",
    val albumArt: Bitmap?,
    // Full-resolution artwork URI when the source app provides one —
    // preferred over the (often downscaled) metadata bitmap
    val artUri: String? = null,
    val isPlaying: Boolean,
    val controller: MediaController?,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val updatedAtMs: Long = SystemClock.elapsedRealtime()
)
