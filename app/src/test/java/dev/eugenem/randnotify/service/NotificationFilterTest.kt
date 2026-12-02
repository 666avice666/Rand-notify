package dev.eugenem.randnotify.service

import android.app.Notification
import android.app.NotificationManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationFilterTest {

    private fun baseCandidate(
        packageName: String = "org.telegram.messenger",
        ownPackageName: String = "dev.eugenem.randnotify",
        key: String = "0|org.telegram.messenger|1|null|1000",
        flags: Int = 0,
        isAlreadyActive: Boolean = false,
        importance: Int? = NotificationManager.IMPORTANCE_DEFAULT,
        isAmbient: Boolean = false,
    ) = NotificationCandidate(
        packageName = packageName,
        ownPackageName = ownPackageName,
        key = key,
        flags = flags,
        isAlreadyActive = isAlreadyActive,
        importance = importance,
        isAmbient = isAmbient,
    )

    @Test
    fun playsForValidNotification() {
        assertTrue(
            NotificationFilter.shouldPlaySound(
                isEnabled = true,
                hasSounds = true,
                candidate = baseCandidate(),
            ),
        )
    }

    @Test
    fun skipsWhenDisabledOrNoSounds() {
        assertFalse(NotificationFilter.shouldPlaySound(false, true, baseCandidate()))
        assertFalse(NotificationFilter.shouldPlaySound(true, false, baseCandidate()))
    }

    @Test
    fun skipsOwnPackage() {
        assertFalse(
            NotificationFilter.shouldPlaySound(
                isEnabled = true,
                hasSounds = true,
                candidate = baseCandidate(packageName = "dev.eugenem.randnotify"),
            ),
        )
    }

    @Test
    fun skipsOngoingForegroundAndGroupSummary() {
        assertFalse(
            NotificationFilter.shouldPlaySound(
                true,
                true,
                baseCandidate(flags = Notification.FLAG_ONGOING_EVENT),
            ),
        )
        assertFalse(
            NotificationFilter.shouldPlaySound(
                true,
                true,
                baseCandidate(flags = Notification.FLAG_FOREGROUND_SERVICE),
            ),
        )
        assertFalse(
            NotificationFilter.shouldPlaySound(
                true,
                true,
                baseCandidate(flags = Notification.FLAG_GROUP_SUMMARY),
            ),
        )
    }

    @Test
    fun handlesOnlyAlertOnceCorrectly() {
        assertTrue(
            NotificationFilter.shouldPlaySound(
                true,
                true,
                baseCandidate(flags = Notification.FLAG_ONLY_ALERT_ONCE, isAlreadyActive = false),
            ),
        )
        assertFalse(
            NotificationFilter.shouldPlaySound(
                true,
                true,
                baseCandidate(flags = Notification.FLAG_ONLY_ALERT_ONCE, isAlreadyActive = true),
            ),
        )
    }

    @Test
    fun skipsLowImportanceAndAmbient() {
        assertFalse(
            NotificationFilter.shouldPlaySound(
                true,
                true,
                baseCandidate(importance = NotificationManager.IMPORTANCE_LOW),
            ),
        )
        assertFalse(
            NotificationFilter.shouldPlaySound(
                true,
                true,
                baseCandidate(importance = NotificationManager.IMPORTANCE_MIN),
            ),
        )
        assertFalse(
            NotificationFilter.shouldPlaySound(
                true,
                true,
                baseCandidate(isAmbient = true),
            ),
        )
    }
}
