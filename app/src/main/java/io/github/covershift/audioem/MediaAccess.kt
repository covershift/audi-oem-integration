package io.github.covershift.audioem

import android.service.notification.NotificationListenerService

// Only enables the platform media-session API. Never inspect notifications.
class MediaAccess : NotificationListenerService()
