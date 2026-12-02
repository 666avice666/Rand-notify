package dev.eugenem.randnotify.service

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat

enum class PlaybackBlockReason {
    ACTIVE_CALL,
    RINGER_NOT_NORMAL,
    NOTIFICATION_VOLUME_ZERO,
    DO_NOT_DISTURB,
}

object SystemStateChecker {

    fun isNotificationAccessGranted(context: Context): Boolean {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        return context.packageName in enabledPackages
    }

    fun getBlockReason(
        context: Context,
        matchesInterruptionFilter: Boolean? = null,
    ): PlaybackBlockReason? {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val audioMode = audioManager.mode
        val isCallScreening = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            audioMode == AudioManager.MODE_CALL_SCREENING

        return evaluatePlaybackBlockReason(
            ringerMode = audioManager.ringerMode,
            notificationVolume = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION),
            matchesInterruptionFilter = matchesInterruptionFilter,
            currentInterruptionFilter = notificationManager.currentInterruptionFilter,
            audioMode = audioMode,
            isCallScreeningMode = isCallScreening,
        )
    }

    internal fun evaluatePlaybackBlockReason(
        ringerMode: Int,
        notificationVolume: Int,
        matchesInterruptionFilter: Boolean?,
        currentInterruptionFilter: Int,
        audioMode: Int,
        isCallScreeningMode: Boolean = false,
    ): PlaybackBlockReason? {
        val isInCall = isCallScreeningMode ||
            audioMode == AudioManager.MODE_IN_CALL ||
            audioMode == AudioManager.MODE_IN_COMMUNICATION ||
            audioMode == AudioManager.MODE_RINGTONE

        if (isInCall) {
            return PlaybackBlockReason.ACTIVE_CALL
        }

        if (ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return PlaybackBlockReason.RINGER_NOT_NORMAL
        }

        if (notificationVolume <= 0) {
            return PlaybackBlockReason.NOTIFICATION_VOLUME_ZERO
        }

        val blockedByDnd = if (matchesInterruptionFilter != null) {
            !matchesInterruptionFilter
        } else {
            currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        }

        if (blockedByDnd) {
            return PlaybackBlockReason.DO_NOT_DISTURB
        }

        return null
    }
}
