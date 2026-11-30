package com.mytvhome.launcher

import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.service.notification.NotificationListenerService

/**
 * Spec section 10 (Now Playing). Reading another app's media session is
 * gated by Android behind Notification Access — this is a real OS security
 * boundary, not something any app (including this one) can skip. The user
 * grants it once from Settings > Now Playing > "Enable Now Playing access",
 * which deep-links to Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS.
 *
 * Once granted, MainActivity can call MediaListenerService.getActiveController(context)
 * to read title/artist/artwork/playback state for a Now Playing card.
 */
class MediaListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        instance = null
    }

    companion object {
        private var instance: MediaListenerService? = null

        fun getActiveController(context: android.content.Context): MediaController? {
            val service = instance ?: return null
            val manager = context.getSystemService(android.content.Context.MEDIA_SESSION_SERVICE)
                    as MediaSessionManager
            val component = android.content.ComponentName(context, MediaListenerService::class.java)
            return try {
                manager.getActiveSessions(component).firstOrNull()
            } catch (e: SecurityException) {
                // Notification access not granted yet.
                null
            }
        }
    }
}
