package com.example.media

import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.navigation.NavigationNotificationRepository

/**
 * NotificationListenerService enabling [android.media.session.MediaSessionManager]
 * to observe active media sessions and forwarding live navigation notifications
 * to [NavigationNotificationRepository] for the swipeable home card.
 */
class HeadUnitNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        runCatching {
            val active = activeNotifications
            NavigationNotificationRepository.onListenerConnected(this, active)
            LegacyMediaNotificationRepository.onListenerConnected(this, active)
        }
    }

    override fun onListenerDisconnected() {
        instance = null
        NavigationNotificationRepository.onListenerDisconnected()
        LegacyMediaNotificationRepository.onListenerDisconnected()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        runCatching {
            NavigationNotificationRepository.onNotificationPosted(this, sbn)
            LegacyMediaNotificationRepository.onNotificationPosted(this, sbn)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        runCatching {
            NavigationNotificationRepository.onNotificationRemoved(sbn)
            LegacyMediaNotificationRepository.onNotificationRemoved(sbn)
        }
    }

    companion object {
        @Volatile
        private var instance: HeadUnitNotificationListenerService? = null

        fun refreshNavigationNotifications(context: Context? = null) {
            val service = instance
            if (service != null) {
                runCatching {
                    val active = service.activeNotifications
                    NavigationNotificationRepository.reevaluateFromSystem(service, active)
                    LegacyMediaNotificationRepository.reevaluateFromSystem(service, active)
                }
            } else if (context != null) {
                // Request rebind after in-place app updates where Android may leave the listener detached.
                runCatching {
                    requestRebind(
                        ComponentName(
                            context.applicationContext,
                            HeadUnitNotificationListenerService::class.java,
                        ),
                    )
                }
            }
        }
    }
}
