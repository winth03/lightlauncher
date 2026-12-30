package com.lightlauncher.app.service

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import com.lightlauncher.app.model.NowPlayingState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Declared as a notification listener solely so the user's notification-access grant
 * lets us call MediaSessionManager.getActiveSessions(). Media sessions are read
 * directly by polling; no listener callbacks are used.
 */
class MediaListenerService : NotificationListenerService() {

    companion object {
        private val _nowPlaying = MutableStateFlow<NowPlayingState?>(null)
        val nowPlaying: StateFlow<NowPlayingState?> = _nowPlaying
        val isConnected = MutableStateFlow(false)

        private fun hasAccess(context: Context): Boolean =
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?.split(':')
                ?.any { ComponentName.unflattenFromString(it)?.packageName == context.packageName } == true

        fun diagnostics(context: Context): String {
            val direct = directSessions(context).fold(
                { list -> "works (" + list.joinToString { it.packageName }.ifEmpty { "nothing playing" } + ")" },
                { error -> "blocked: " + error.javaClass.simpleName }
            )
            return "Direct player read: $direct\n" +
                "Android API level: ${Build.VERSION.SDK_INT}\n" +
                "Access granted: ${if (hasAccess(context)) "yes" else "NO"}"
        }

        /**
         * Reads media players directly. Android only requires notification access to be
         * switched on for this, so it works when the firmware never starts the listener.
         */
        fun pollDirectly(context: Context) {
            val result = directSessions(context)
            isConnected.value = result.isSuccess
            val sessions = result.getOrDefault(emptyList())
            val active = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
            updateFromController(active)
        }

        private fun directSessions(context: Context): Result<List<MediaController>> = runCatching {
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            manager.getActiveSessions(ComponentName(context, MediaListenerService::class.java))
        }

        private fun updateFromController(controller: MediaController?) {
            if (controller == null) { _nowPlaying.value = null; return }
            val meta = controller.metadata
            val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?: "Unknown"
            val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                ?: ""
            val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION)
                ?: ""
            val artUri = meta?.getString(MediaMetadata.METADATA_KEY_ART_URI)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
            val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)
                ?.takeIf { it > 0L } ?: 0L
            val playback = controller.playbackState
            val isPlaying = playback?.state == PlaybackState.STATE_PLAYING
            val positionMs = playback?.position?.coerceAtLeast(0L) ?: 0L
            val playbackSpeed = playback?.playbackSpeed?.takeIf { it > 0f } ?: 1f
            val now = SystemClock.elapsedRealtime()

            val prev = _nowPlaying.value
            val sameTrack = prev != null &&
                prev.controller?.sessionToken == controller.sessionToken &&
                prev.title == title && prev.artist == artist &&
                prev.album == album && prev.durationMs == durationMs &&
                prev.artUri == artUri

            // Reuse the existing bitmap when only playback position moved, and don't
            // keep re-reading it from metadata. Still retry while no artwork exists
            // so late-arriving covers are picked up.
            val art = if (sameTrack && (prev!!.albumArt != null || artUri != null)) {
                prev.albumArt
            } else {
                try {
                    listOfNotNull(
                        meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART),
                        meta?.getBitmap(MediaMetadata.METADATA_KEY_ART),
                        meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                    ).maxByOrNull { it.width * it.height }
                } catch (_: Exception) { null }
            }
            val sameArtPresence = sameTrack && (prev!!.albumArt != null) == (art != null)

            if (sameArtPresence && prev.isPlaying == isPlaying && prev.playbackSpeed == playbackSpeed) {
                val predicted = prev.positionMs +
                    if (prev.isPlaying) {
                        ((now - prev.updatedAtMs).coerceAtLeast(0L) * prev.playbackSpeed).toLong()
                    } else 0L
                if (kotlin.math.abs(positionMs - predicted) < 750L) return
                // Keep the old bitmap reference; only the clock changed.
                _nowPlaying.value = prev.copy(
                    positionMs = positionMs,
                    updatedAtMs = now
                )
                return
            }

            _nowPlaying.value = NowPlayingState(
                title        = title,
                artist       = artist,
                album        = album,
                albumArt     = art,
                artUri       = artUri,
                isPlaying    = isPlaying,
                controller   = controller,
                durationMs   = durationMs,
                positionMs   = positionMs,
                playbackSpeed = playbackSpeed,
                updatedAtMs  = now
            )
        }
    }
}
