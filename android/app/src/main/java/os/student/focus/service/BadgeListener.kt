package os.student.focus.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object BadgeStore {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts
    fun publish(active: Array<StatusBarNotification>?) {
        val map = active.orEmpty().groupBy { it.packageName }.mapValues { it.value.size }
        _counts.value = map
    }
}

class BadgeListener : NotificationListenerService() {
    override fun onListenerConnected() {
        BadgeStore.publish(activeNotifications)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        BadgeStore.publish(activeNotifications)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        BadgeStore.publish(activeNotifications)
    }
}
