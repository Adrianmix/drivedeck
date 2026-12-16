package com.example.media

import android.service.notification.NotificationListenerService

/**
 * Lightweight NotificationListenerService enabling [android.media.session.MediaSessionManager]
 * to observe and control active third-party and Bluetooth AVRCP media sessions on the head unit.
 */
class HeadUnitNotificationListenerService : NotificationListenerService()
