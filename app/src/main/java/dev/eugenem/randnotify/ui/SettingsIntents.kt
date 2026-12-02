package dev.eugenem.randnotify.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

object SettingsIntents {

    fun openNotificationAccess(context: Context) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    fun openSoundSettings(context: Context) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
        }
    }

    fun openAppInfo(context: Context) {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            )
            context.startActivity(intent)
        }
    }
}
