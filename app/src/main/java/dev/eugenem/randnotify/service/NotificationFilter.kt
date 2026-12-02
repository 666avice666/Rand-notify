package dev.eugenem.randnotify.service

import android.app.Notification
import android.app.NotificationManager

data class NotificationCandidate(
    val packageName: String,
    val ownPackageName: String,
    val key: String,
    val flags: Int,
    val isAlreadyActive: Boolean,
    val importance: Int?,
    val isAmbient: Boolean,
)

object NotificationFilter {

    fun shouldPlaySound(
        isEnabled: Boolean,
        hasSounds: Boolean,
        candidate: NotificationCandidate,
    ): Boolean {
        if (!isEnabled || !hasSounds) return false
        if (candidate.packageName == candidate.ownPackageName) return false

        if ((candidate.flags and Notification.FLAG_ONGOING_EVENT) != 0) return false
        if ((candidate.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) return false
        if ((candidate.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return false

        if ((candidate.flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0 && candidate.isAlreadyActive) {
            return false
        }

        if (candidate.isAmbient) return false

        // Do NOT reject based on channel.sound == null, because muting the default system sound
        // makes channels return null sound while preserving IMPORTANCE_DEFAULT / IMPORTANCE_HIGH.
        if (candidate.importance != null && candidate.importance < NotificationManager.IMPORTANCE_DEFAULT) {
            return false
        }

        return true
    }
}
