package dev.eugenem.randnotify.service

import android.app.NotificationManager
import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SystemStateCheckerTest {

    @Test
    fun allowsPlaybackInNormalState() {
        val reason = SystemStateChecker.evaluatePlaybackBlockReason(
            ringerMode = AudioManager.RINGER_MODE_NORMAL,
            notificationVolume = 5,
            matchesInterruptionFilter = true,
            currentInterruptionFilter = NotificationManager.INTERRUPTION_FILTER_ALL,
            audioMode = AudioManager.MODE_NORMAL,
        )
        assertNull(reason)
    }

    @Test
    fun blocksDuringSilentAndVibrate() {
        assertEquals(
            PlaybackBlockReason.RINGER_NOT_NORMAL,
            SystemStateChecker.evaluatePlaybackBlockReason(
                ringerMode = AudioManager.RINGER_MODE_VIBRATE,
                notificationVolume = 5,
                matchesInterruptionFilter = true,
                currentInterruptionFilter = NotificationManager.INTERRUPTION_FILTER_ALL,
                audioMode = AudioManager.MODE_NORMAL,
            ),
        )
        assertEquals(
            PlaybackBlockReason.RINGER_NOT_NORMAL,
            SystemStateChecker.evaluatePlaybackBlockReason(
                ringerMode = AudioManager.RINGER_MODE_SILENT,
                notificationVolume = 5,
                matchesInterruptionFilter = true,
                currentInterruptionFilter = NotificationManager.INTERRUPTION_FILTER_ALL,
                audioMode = AudioManager.MODE_NORMAL,
            ),
        )
    }

    @Test
    fun blocksWhenNotificationVolumeIsZero() {
        assertEquals(
            PlaybackBlockReason.NOTIFICATION_VOLUME_ZERO,
            SystemStateChecker.evaluatePlaybackBlockReason(
                ringerMode = AudioManager.RINGER_MODE_NORMAL,
                notificationVolume = 0,
                matchesInterruptionFilter = true,
                currentInterruptionFilter = NotificationManager.INTERRUPTION_FILTER_ALL,
                audioMode = AudioManager.MODE_NORMAL,
            ),
        )
    }

    @Test
    fun blocksDuringDndViaRankingOrFallback() {
        assertEquals(
            PlaybackBlockReason.DO_NOT_DISTURB,
            SystemStateChecker.evaluatePlaybackBlockReason(
                ringerMode = AudioManager.RINGER_MODE_NORMAL,
                notificationVolume = 5,
                matchesInterruptionFilter = false,
                currentInterruptionFilter = NotificationManager.INTERRUPTION_FILTER_ALL,
                audioMode = AudioManager.MODE_NORMAL,
            ),
        )
        assertEquals(
            PlaybackBlockReason.DO_NOT_DISTURB,
            SystemStateChecker.evaluatePlaybackBlockReason(
                ringerMode = AudioManager.RINGER_MODE_NORMAL,
                notificationVolume = 5,
                matchesInterruptionFilter = null,
                currentInterruptionFilter = NotificationManager.INTERRUPTION_FILTER_PRIORITY,
                audioMode = AudioManager.MODE_NORMAL,
            ),
        )
    }

    @Test
    fun blocksDuringActiveCallOrVoip() {
        assertEquals(
            PlaybackBlockReason.ACTIVE_CALL,
            SystemStateChecker.evaluatePlaybackBlockReason(
                ringerMode = AudioManager.RINGER_MODE_NORMAL,
                notificationVolume = 5,
                matchesInterruptionFilter = true,
                currentInterruptionFilter = NotificationManager.INTERRUPTION_FILTER_ALL,
                audioMode = AudioManager.MODE_IN_COMMUNICATION,
            ),
        )
        assertEquals(
            PlaybackBlockReason.ACTIVE_CALL,
            SystemStateChecker.evaluatePlaybackBlockReason(
                ringerMode = AudioManager.RINGER_MODE_NORMAL,
                notificationVolume = 5,
                matchesInterruptionFilter = true,
                currentInterruptionFilter = NotificationManager.INTERRUPTION_FILTER_ALL,
                audioMode = AudioManager.MODE_NORMAL,
                isCallScreeningMode = true,
            ),
        )
    }
}
