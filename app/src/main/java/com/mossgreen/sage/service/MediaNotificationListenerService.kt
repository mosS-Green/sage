package com.mossgreen.sage.service

import android.service.notification.NotificationListenerService

/**
 * Bound by the system when the user grants Notification Access to Sage.
 * Required by [android.media.session.MediaSessionManager.getActiveSessions]
 * to read currently playing local media metadata for the ?rn command.
 */
class MediaNotificationListenerService : NotificationListenerService()
